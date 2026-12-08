# Rencana Kerja Tim: Chess Legends: Beng Beng

Dokumen ini membagi pengerjaan proyek praktikum Pemrograman Berorientasi Objek ke dalam tiga jalur yang terpisah agar ketiga anggota tim dapat menulis kode secara paralel tanpa sering menyentuh berkas yang sama. Seluruh keputusan teknis di dalam rencana ini mengacu pada `Chess_Legends_Brief_Blueprint.md` sebagai satu-satunya blueprint proyek. Proyek ini didampingi oleh asisten berkode `INYA` pada branch utama `master`, dengan batas pembekuan kode pada 13 Desember 2026 pukul 23:59 WITA. Seluruh fitur wajib tuntas sebelum 14 Desember 2026.

## 1. Pembagian Jalur Kerja dan Kepemilikan Kode

Pemisahan direktori pada Tabel 1 diselaraskan langsung dengan aturan `.github/CODEOWNERS` dan `AGENTS.md`. Setiap anggota bertanggung jawab penuh atas kestabilan paket pada jalurnya. Sebelum menyunting suatu berkas, agen AI maupun kontributor wajib memeriksa kecocokan nama pengguna GitHub terhadap daftar kepemilikan tersebut. Pengerjaan lintas jalur itu ditolak secara bawaan, kecuali pengguna memberi instruksi *override* secara eksplisit pada sesi yang sedang berjalan.

Tabel 1. Pembagian tanggung jawab dan kepemilikan direktori tim

| Jalur | Penanggung Jawab | Direktori Milik | Ruang Lingkup Utama |
|---|---|---|---|
| Jalur 1 | `@Schryzon` (I Nyoman Widiyasa Jayananda) | `src/main/java/chesslegends/domain/` | Model papan dan bidak, `GameState.deepCopy()`, `RuleEngine`, 4 `StatusType`, 6 kelas `Skill`, `EloCalculator`, `AlphaBetaAi`, dan `BoardEvaluator`. |
| Jalur 2 | `@MuhammadAkbar-Arthur` (Muhammad Akbar) | `database/`, `src/main/java/chesslegends/infrastructure/dao/` | Skema 3NF MariaDB, `MariaDbConnectionFactory`, `PinHasher`, kelas entitas DTO, keempat pasang `Dao` dan `Jdbc*Dao`, serta `MatchPersistenceService`. |
| Jalur 3 | `@samarawards` (Samara Wardasadiya) | `src/main/java/chesslegends/app/`, `controller/`, `concurrency/`, `ui/`, `assets/` | Kelas `Main`, `GameController`, `MatchClockThread`, `AiWorkerThread`, `DbWorkerThread`, `MainFrame`, `BoardPanel`, panel skill/log, serta seluruh dialog Swing. |

Untuk berkas tata kelola bersama (`README.md`, `PLAN.md`, `AGENTS.md`, `Chess_Legends_Brief_Blueprint.md`, dan `.github/CODEOWNERS`), perubahan akan dilakukan lewat koordinasi ketiga anggota agar kontrak arsitektur tetap sinkron. Selain itu, seluruh anggota wajib mematuhi konvensi Java standar (`PascalCase`, `camelCase`, `UPPER_SNAKE_CASE`, dan indentasi 4 spasi). Aturan gaya kode baku tersebut tidak dapat ditimpa oleh gaya pribadi satu orang.

## 2. Kontrak Integrasi Antar-Jalur

Ketergantungan antar-paket dikunci pada tiga batas antarmuka sempit supaya tidak ada anggota yang harus menunggu jalur lain selesai. Pada batas pertama, lapisan `domain` milik `@Schryzon` tidak boleh mengimpor kelas Swing, AWT, ataupun JDBC. Karena itu, aturan gerak, simulasi `RuleEngine`, dan pencarian AI dapat diuji sendiri lewat kelas uji konsol sejak hari pertama.

Pada batas kedua, paket `infrastructure.dao` milik `@MuhammadAkbar-Arthur` mengekspos empat antarmuka (`PlayerDao`, `TimeControlDao`, `MatchDao`, `MatchMoveDao`) beserta `MatchPersistenceService` yang seluruh metodenya hanya menerima objek entitas murni tanpa bergantung pada kelas papan catur. Pengujian simpan langkah batch, pembacaan `v_leaderboard`, dan *rollback* transaksi dapat langsung dijalankan ke peladen MariaDB lokal memakai `database/schema.sql`.

Pada batas ketiga, paket `ui`, `controller`, dan `concurrency` milik `@samarawards` hanya berinteraksi dengan domain lewat `GameSession` dan `GameSnapshot` yang tidak dapat diubah, sedangkan pemanggilan database dibungkus di dalam `DbWorkerThread` supaya Swing EDT tetap responsif saat MariaDB lambat atau sedang mati. Untuk kualitas tampilan, kontras warna, navigasi papan ketik, serta komentar kode, seluruh agen AI wajib merujuk pada panduan `https://github.com/miqdadbadjuber/anti-slop`. Ketentuan tersebut berlaku untuk semua berkas baru.

## 3. Jadwal Harian Menuju Tenggat 14 Desember 2026

Dengan waktu efektif enam hari sejak 8 Desember hingga 13 Desember 2026, pengerjaan disusun per hari pada Tabel 2 agar integrasi selesai sehari sebelum tenggat.

Tabel 2. Linimasa harian pengerjaan per jalur (8 sampai 13 Desember 2026)

| Tanggal | Jalur 1 (`@Schryzon`) | Jalur 2 (`@MuhammadAkbar-Arthur`) | Jalur 3 (`@samarawards`) |
|---|---|---|---|
| 8 Des 2026 | Enumerasi inti, `Position`, `ChessPiece`, 6 kelas bidak, dan `ChessBoard`. | Finalisasi `schema.sql`, `MariaDbConnectionFactory`, `PinHasher`, dan kelas entitas DTO. | Kelas `Main`, kerangka `MainFrame` dengan ikon `assets/App-Icon.png`, dan struktur `GameController`. |
| 9 Des 2026 | `GameState.deepCopy()`, `GameSession`, dan `RuleEngine` (gerak standar, rokade, promosi Queen, `currentPly`). | Implementasi `JdbcPlayerDao`, `JdbcTimeControlDao`, `JdbcMatchDao`, dan `JdbcMatchMoveDao`. | Penggambaran `BoardPanel` (`Graphics2D`), konversi klik petak, dan sorotan langkah legal. |
| 10 Des 2026 | Enam kelas `Skill` konkret (warmup `currentPly >= 6`, durasi 2/4 ply) dan `EloCalculator`. | `MatchPersistenceService` atomik (`commit`/`rollback`) serta pengujian query `v_leaderboard`. | `SkillPanel`, `BattleLogPanel`, dan `MatchClockThread` untuk `NORMAL`, `BLITZ`, `FLASH` (Local PvP aktif). |
| 11 Des 2026 | `BoardEvaluator` dan `AlphaBetaAi` (*Iterative Deepening* dengan batas waktu per mode). | Uji ketahanan koneksi gagal, query riwayat langkah, dan penyelarasan kontrak DTO dengan controller. | `AiWorkerThread`, `DbWorkerThread`, `MatchLobbyDialog`, `QuickRegisterDialog`, dan `LeaderboardDialog`. |
| 12 Des 2026 | Penyetelan bobot heuristik AI dan perbaikan kasus tepi *checkmate*, *stalemate*, dan 50 langkah. | Uji beban simpan batch `match_moves` dan verifikasi akurasi pembaruan ELO pada laga PvP maupun AI. | Integrasi penuh ketiga jalur, uji mode offline `Guest`, serta audit UI dan komentar mengikuti `anti-slop`. |
| 13 Des 2026 | Uji regresi menyeluruh lintas jalur, penutupan bug terakhir, gladi demo untuk asisten `INYA`, dan pembekuan `master` sebelum 14 Desember. | Uji regresi menyeluruh lintas jalur, verifikasi skrip impor MariaDB bersih, dan pembekuan `master`. | Uji regresi menyeluruh lintas jalur, pemeriksaan tata letak akhir, dan pembekuan `master`. |

## 4. Disiplin Ukuran Commit dan Irisan Kerja

Supaya grafik kontribusi GitHub setiap anggota mencerminkan kemajuan harian yang nyata, setiap commit ditargetkan berkisar pada `++400` dan/atau `--400` baris. Rentang praktisnya adalah sekitar 250 sampai 500 baris bersih per potongan fitur yang sudah terkompilasi agar riwayat perubahan juga mudah ditinjau oleh asisten `INYA`. Penggabungan ribuan baris sekaligus di akhir pekan harus dihindari, begitu pula pemecahan paksa menjadi commit satu baris. Tabel 3 menyediakan patokan pembagian commit per jalur untuk menjaga konsistensi ukuran perubahan tersebut.

Tabel 3. Rencana irisan commit terukur per anggota (target sekitar 400 baris per commit)

| Anggota | Urutan Irisan Commit yang Disarankan |
|---|---|
| `@Schryzon` | (1) Enum domain, `Position`, `ChessPiece`, dan 6 subclass bidak; (2) `ChessBoard`, `GameState.deepCopy()`, `GameSnapshot`, dan `GameSession`; (3) `RuleEngine` catur standar, rokade, dan siklus `currentPly`; (4) Enam kelas `Skill` konkret dan `EloCalculator`; (5) `BoardEvaluator` dan `AlphaBetaAi`; (6) Pengujian aturan tepi dan penyesuaian akhir. |
| `@MuhammadAkbar-Arthur` | (1) `MariaDbConnectionFactory`, `PinHasher`, dan kelas entitas DTO; (2) Antarmuka `PlayerDao` + `TimeControlDao` beserta implementasi JDBC; (3) Antarmuka `MatchDao` + `MatchMoveDao` beserta batch insert JDBC; (4) `MatchPersistenceService` transaksional dan kelas uji integrasi MariaDB. |
| `@samarawards` | (1) `Main`, `MainFrame`, tema visual, dan kerangka `GameController`; (2) `BoardPanel` (`Graphics2D`) dan interaksi pemilihan petak; (3) `SkillPanel`, `BattleLogPanel`, dan `MatchClockThread`; (4) `AiWorkerThread`, `DbWorkerThread`, dan sinkronisasi snapshot; (5) `MatchLobbyDialog`, `QuickRegisterDialog`, dan `LeaderboardDialog`; (6) Integrasi akhir dan audit aksesibilitas UI. |

Jika terdapat keraguan mengenai spesifikasi suatu fitur saat menulis kode, anggota tim wajib memeriksa kembali `Chess_Legends_Brief_Blueprint.md` alih-alih menambahkan mekanika di luar rancangan.
