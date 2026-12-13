<p align="center">
  <img src="assets/Logo-Wide.png" alt="Chess Legends: Beng Beng" width="760" />
</p>

<div align="center">

# Chess Legends: Beng Beng

Permainan catur taktis desktop berbasis Java yang memparodikan *Mobile Legends: Bang Bang* untuk proyek praktikum Pemrograman Berorientasi Objek.

[Tentang](#tentang-proyek) · [Mode dan Mekanika](#mode-permainan-dan-mekanika-skill) · [Arsitektur dan 3NF](#arsitektur-empat-lapis-dan-basis-data-3nf) · [Tim dan Pembagian Kerja](#tim-pengembang-dan-pembagian-kerja) · [Setup MariaDB](#persiapan-basis-data-dan-menjalankan-proyek) · [Dokumen Acuan](#dokumen-acuan-dan-aturan-kontribusi)

![Java](https://img.shields.io/badge/Java-JDK%2017%2B-ED8B00?style=flat-square)
![GUI](https://img.shields.io/badge/GUI-AWT%20%2B%20Swing-1E293B?style=flat-square)
![Database](https://img.shields.io/badge/Database-MariaDB%20JDBC%20(3NF%20%2B%20DAO)-003545?style=flat-square)
![Asisten](https://img.shields.io/badge/Asisten%20Pembimbing-INYA-B45309?style=flat-square)
![Tenggat](https://img.shields.io/badge/Tenggat-Sebelum%2014%20Desember%202026-991B1B?style=flat-square)

</div>

## Tentang Proyek

Chess Legends: Beng Beng adalah permainan catur taktis pada papan 8x8 yang memadukan enam kemampuan aktif peran MOBA, empat efek status deterministik, serta jam pertandingan *sudden-death*. Proyek praktikum ini dibimbing oleh asisten berkode `INYA` pada branch utama `master`. Seluruh fitur dan pengujiannya wajib tuntas sebelum 14 Desember 2026.

Implementasi proyek ini mengikuti batasan teknologi praktikum secara ketat. Antarmuka dibangun murni memakai `java.awt` dan `javax.swing`. Untuk pemrosesan latar belakang, aplikasi hanya memakai thread inti Java (`Thread`, `Runnable`, `synchronized`, `volatile`, dan `SwingUtilities.invokeLater`). Penyimpanan data dijalankan lewat konektor JDBC resmi MariaDB (`org.mariadb.jdbc.Driver`) dengan pola Data Access Object (DAO) di atas skema bentuk normal ketiga (3NF). Proyek ini tidak memakai pustaka catur pihak ketiga, tidak memakai *connection pool* eksternal, dan tidak memakai pemelajaran mesin.

## Mode Permainan dan Mekanika Skill

Pengaturan pertandingan memisahkan jenis lawan dari kecepatan jam agar keduanya dapat dipasangkan secara bebas. Pemain dapat bertanding berdua pada satu komputer (`LOCAL_PVP`) atau melawan komputer (`VS_AI`) pada tingkat `EASY`, `MEDIUM`, dan `HARD`. Kontrol waktu yang tersedia berupa jam *sudden-death* tanpa tambahan detik seusai melangkah: `NORMAL` (10:00, batas hitung AI 2.000 ms), `BLITZ` (03:00, batas hitung AI 900 ms), serta `FLASH` sebagai parodi mode *Bullet* (01:00, batas hitung AI 250 ms). Jam dihitung memakai `System.nanoTime()` di dalam `MatchClockThread`. Selain itu, seluruh pesan *check* dan pemakaian *skill* masuk ke panel log di sisi papan supaya dialog modal tidak mengganggu giliran pemain.

Agar pembukaan catur tetap berjalan wajar, seluruh kemampuan aktif baru akan terbuka mulai `currentPly >= 6` (giliran keempat Putih). Setiap giliran hanya mengizinkan satu aksi (`NormalMove` atau `SkillAction`), dan `RuleEngine` menolak setiap aksi yang meninggalkan King sendiri dalam kondisi *check*. Durasi efek status dihitung lewat `currentPly`: tameng `SHIELDED` aktif selama 2 ply (satu giliran lawan), sedangkan `IMMUNE`, `ROOTED`, dan `SILENCED` aktif selama 4 ply (dua giliran lawan). Durasi dua giliran lawan itu memberi ruang bagi serangan lanjutan dan membuat pembersihan lewat `Purify` tetap berguna. Tabel 1 merangkum keenam kemampuan aktif bidak beserta batasannya.

Tabel 1. Ringkasan enam kemampuan aktif bidak (terbuka mulai `currentPly >= 6`)

| Bidak (Peran) | Nama Skill | Cooldown | Efek Utama dan Batasan Fair-Play |
|---|---|---|---|
| Pawn (Minion) | Double March | 4 giliran | Maju 2 petak kosong lurus ke depan dari separuh wilayah sendiri (baris 2 sampai 4 Putih, baris 7 sampai 5 Hitam) tanpa menangkap maupun melompati bidak. |
| Knight (Assassin) | Shadow Pin | 5 giliran | Memasang `ROOTED` (4 ply) pada satu bidak lawan non-King dalam jangkauan huruf L tanpa memindahkan Knight. |
| Bishop (Support) | Purify | 4 giliran | Menghapus `ROOTED` dan `SILENCED` pada diri sendiri atau satu kawan dalam jarak Chebyshev <= 2 (termasuk King), lalu memasang `IMMUNE` (4 ply). |
| Rook (Tank) | Aegis Fortify | 5 giliran | Memasang `SHIELDED` (2 ply) pada diri sendiri tanpa berpindah petak sehingga kebal tangkapan biasa maupun *skill* lawan selama satu giliran lawan. |
| Queen (Mage) | Flicker Nova | 6 giliran | Berpindah ke satu petak kosong dalam jarak Chebyshev <= 2 yang tidak langsung menghasilkan *check*, lalu memasang `SILENCED` (4 ply) pada lawan di jarak <= 1. |
| King (Lord) | Royal Sanctuary | 1 kali per laga | Tetap dapat dipakai meski King sedang `SILENCED` (selama tidak sedang *check*). Membersihkan debuff dan memberi `IMMUNE` (4 ply) pada King serta kawan di jarak <= 1. |

Autentikasi pemain diletakkan pada dialog persiapan laga (`MatchLobbyDialog`) agar menu utama tetap terbuka cepat. Pada tiap kursi manusia, pemain dapat masuk memakai `username` dan PIN 4 digit yang di-hash dengan `SHA-256` (`java.security.MessageDigest`), mendaftar akun baru di tempat, atau bermain sebagai `Guest`. Untuk pertandingan antar-akun terdaftar, perhitungan ELO memakai bobot $K = 32$. Sebaliknya, laga akun terdaftar melawan komputer memakai bobot $K = 16$ terhadap rating virtual AI sebesar 500 (`EASY`), 1000 (`MEDIUM`), dan 1500 (`HARD`). Setiap akun baru dimulai dari `elo_rating` 400 mengikuti progresi awal Chess.com. Dari nilai tersebut, pangkat parodi MOBA diturunkan di kode Java mulai dari `WARRIOR` (di bawah 600) hingga `MYTHICAL_BENG_BENG` (2000 ke atas).

## Arsitektur Empat Lapis dan Basis Data 3NF

Struktur kode memisahkan tampilan, orkestrasi thread, aturan domain, dan akses JDBC supaya tiap bagian mudah diuji secara terpisah. Paket `chesslegends.domain` tidak boleh mengimpor kelas Swing, AWT, ataupun SQL. Seluruh perubahan papan utama juga harus melewati metode `synchronized` pada `GameSession`.

```text
chesslegends.ui (Swing + AWT, membaca GameSnapshot)
  |
  v
chesslegends.controller + concurrency (GameController, MatchClockThread, AiWorkerThread, DbWorkerThread)
  |
  +---> chesslegends.domain (GameSession, GameState.deepCopy, RuleEngine, Skill, StatusEffect, AlphaBetaAi)
  |
  +---> chesslegends.infrastructure.dao (MariaDbConnectionFactory, PinHasher, 4 pasang Dao/Jdbc*Dao, MatchPersistenceService)
```

Skema basis data pada `database/schema.sql` disusun dalam bentuk normal ketiga (3NF) dengan empat tabel dasar dan satu `VIEW`. Tabel `players` hanya menyimpan data inti akun karena statistik menang, kalah, dan seri dihitung lewat `v_leaderboard`. Tabel `time_controls` menyimpan parameter waktu awal dan batas pikir AI agar data itu tidak berulang di tabel pertandingan. Selain itu, tabel `matches` mencatat hasil laga beserta selisih ELO tanpa kolom turunan durasi atau jumlah langkah, sedangkan `match_moves` memecah tiap ply secara atomik pada kunci `(match_id, ply_number)`. Saat pertandingan berakhir, `MatchPersistenceService` akan menyimpan header laga, batch langkah (`PreparedStatement.addBatch()`), serta pembaruan `elo_rating` itu di dalam satu transaksi JDBC (`commit` atau `rollback`).

## Tim Pengembang dan Pembagian Kerja

Pengerjaan dibagi ke dalam tiga jalur yang tercatat pada `PLAN.md` dan dijaga oleh `.github/CODEOWNERS`. Pembagian jalur dan kepemilikan direktori tiap anggota tercantum pada Tabel 2.

Tabel 2. Daftar tim pengembang dan kepemilikan modul (Asisten Pembimbing: `INYA`)

| GitHub | Nama | Jalur dan Kepemilikan Modul |
|---|---|---|
| [`@Schryzon`](https://github.com/Schryzon) | I Nyoman Widiyasa Jayananda | Jalur 1 (`src/main/java/chesslegends/domain/`): model papan dan bidak, `RuleEngine`, 6 `Skill`, `EloCalculator`, dan `AlphaBetaAi`. |
| [`@MuhammadAkbar-Arthur`](https://github.com/MuhammadAkbar-Arthur) | Muhammad Akbar | Jalur 2 (`database/`, `src/main/java/chesslegends/infrastructure/dao/`): skema 3NF MariaDB, `PinHasher`, entitas DTO, keempat `Jdbc*Dao`, dan `MatchPersistenceService`. |
| [`@samarawards`](https://github.com/samarawards) | Samara Wardasadiya | Jalur 3 (`app/`, `controller/`, `concurrency/`, `ui/`, `assets/`): antarmuka Swing/AWT, `GameController`, `MatchClockThread`, `AiWorkerThread`, `DbWorkerThread`, dan aset visual. |

## Persiapan Basis Data dan Menjalankan Proyek

Pastikan JDK 17 ke atas, peladen MariaDB lokal (lewat XAMPP, Laragon, atau layanan bawaan), serta berkas JAR MariaDB Connector/J sudah tersedia di direktori `lib/`.

1. Impor skema 3NF dan data awal kontrol waktu dari berkas `database/schema.sql` ke MariaDB:

```sql
SOURCE database/schema.sql;
```

2. Salin `database/db.properties` menjadi `db.local.properties` (sudah diabaikan oleh `.gitignore`) untuk mengatur kredensial lokal tanpa mengubah berkas bawaan:

```properties
db.driver=org.mariadb.jdbc.Driver
db.url=jdbc:mariadb://localhost:3306/chess_legends?useUnicode=true&characterEncoding=utf8
db.user=root
db.password=
db.connectTimeoutMs=3000
```

3. Apabila peladen MariaDB belum dinyalakan saat aplikasi dibuka, permainan tetap dapat dijalankan pada mode `Guest (Unranked)` dengan penanda status *offline* di layar.

4. Setelah berkas sumber di `src/main/java` lengkap terisi sesuai jadwal `PLAN.md`, kompilasi dan eksekusi aplikasi dapat dijalankan dari akar proyek memakai perintah berikut (Windows PowerShell):

```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
$sources = Get-ChildItem -Recurse -Path src/main/java -Filter *.java | ForEach-Object { $_.FullName }
javac -cp "lib/*" -d out $sources
java -cp "out;lib/*" chesslegends.app.Main
```

## Dokumen Acuan dan Aturan Kontribusi

Seluruh kontributor dan agen AI wajib mematuhi berkas tata kelola yang sudah ditetapkan pada Tabel 3 agar proyek tetap selaras dengan rancangan dan tuntas sebelum 14 Desember 2026.

Tabel 3. Peta dokumen acuan proyek

| Berkas | Fungsi Utama |
|---|---|
| `Chess_Legends_Brief_Blueprint.md` | Satu-satunya blueprint spesifikasi mekanika, arsitektur OOP, AI, thread, dan 3NF DAO. |
| `PLAN.md` | Pemisahan jalur kerja, kontrak integrasi, jadwal 8 sampai 13 Desember 2026, dan rencana irisan commit. |
| `AGENTS.md` | Kontrak teknis dan tata kelola wajib bagi agen AI (konvensi Java standar, gerbang kepemilikan, pengingat tenggat, dan referensi `anti-slop`). |
| `.github/CODEOWNERS` | Pemetaan kepemilikan direktori per anggota tim pada branch `master`. |
| `database/schema.sql` | Skrip DDL MariaDB 3NF beserta *seed* `time_controls` dan `VIEW` `v_leaderboard`. |

Aturan kerja bersama untuk seluruh anggota dirangkum pada empat poin berikut:

1. Konvensi kode memakai standar baku Java (`PascalCase`, `camelCase`, `UPPER_SNAKE_CASE`, indentasi 4 spasi) dan aturan ini tidak dapat ditimpa oleh gaya pribadi satu kontributor.
2. Setiap anggota hanya mengerjakan paket miliknya sesuai `.github/CODEOWNERS` dan `PLAN.md`, sedangkan perubahan lintas paket wajib memakai instruksi *override* yang eksplisit.
3. Setiap commit dijaga pada kisaran `++400` dan/atau `--400` baris untuk satu potongan fitur yang sudah terkompilasi agar grafik kontribusi harian tetap terpantau jelas.
4. Pekerjaan tampilan UI, teks antarmuka, dan komentar kode harus merujuk pada `https://github.com/miqdadbadjuber/anti-slop`, sementara dokumen berbahasa Indonesia mengikuti kaidah `https://github.com/adhiprib/humanizer-indonesia`.
