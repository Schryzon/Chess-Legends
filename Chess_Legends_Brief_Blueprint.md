# Chess Legends: Beng Beng
## Blueprint Ringkas Proyek Praktikum Pemrograman Berorientasi Objek

Chess Legends: Beng Beng adalah permainan catur taktis berbasis giliran di desktop yang memparodikan permainan *Mobile Legends: Bang Bang*. Aturan dasar catur tetap dipertahankan pada papan 8x8, tetapi setiap jenis bidak mewakili peran (*role*) karakter dengan satu kemampuan aktif ber-*cooldown* dan sistem efek status (*status effect*) yang deterministik. Aplikasi ini dibangun sepenuhnya dengan pustaka standar Java (`java.awt`, `javax.swing`, dan `java.lang.Thread`) serta konektor JDBC resmi MariaDB (`org.mariadb.jdbc.Driver`). Seluruh aturan papan maupun mesin keputusan ditulis sendiri tanpa pustaka catur pihak ketiga, tanpa *connection pool* eksternal, dan tanpa pemelajaran mesin.

Untuk menjaga keterpisahan tanggung jawab pada kode program, arsitektur sistem dibagi ke dalam empat lapisan, sedangkan akses basis data diimplementasikan mengikuti pola Data Access Object (DAO) di atas skema MariaDB yang memenuhi bentuk normal ketiga (3NF). Tabel 1 merangkum cakupan spesifikasi teknis yang menjadi batasan proyek ini.

Tabel 1. Ringkasan spesifikasi teknis proyek

| Komponen | Ketentuan Implementasi |
|---|---|
| Bahasa dan Antarmuka | Java (JDK 17+) dengan `java.awt` dan `javax.swing` murni pada paket `ui` |
| Konkurensi | Core Java Threads (`Thread`, `Runnable`, `synchronized`, `volatile`, `SwingUtilities.invokeLater`) |
| Basis Data dan Pola Akses | MariaDB (`InnoDB`, `utf8mb4`) melalui JDBC murni dan pola DAO di atas skema 3NF |
| Mode Lawan | Pertandingan dua pemain pada satu perangkat (Local PvP) dan melawan komputer (Easy, Medium, Hard) |
| Kontrol Waktu | Jam *sudden-death* tanpa tambahan waktu: Normal (10 menit), Blitz (3 menit), dan Flash (1 menit) |
| Profil dan Peringkat | Login kursi pertandingan dengan PIN empat digit (`SHA-256`), pendaftaran cepat, mode tamu, dan rating ELO |
| Mesin Keputusan AI | Aturan taktis satu langkah ditambah pencarian Iterative Deepening Minimax dengan pemangkasan Alpha-Beta |

## 1. Mode Permainan, Kontrol Waktu, dan Batasan Aturan Catur

Pengaturan sesi permainan memisahkan pilihan lawan dari kecepatan jam pertandingan agar keduanya dapat dipasangkan secara bebas. Pemain dapat bertanding melawan rekan di perangkat yang sama melalui satu papan bersama atau menghadapi lawan komputer pada tiga tingkat kesulitan. Sebelum laga dimulai, pemain juga memilih satu dari tiga mode waktu *sudden-death* yang disajikan pada Tabel 2, termasuk mode Flash yang memparodikan istilah *Bullet* sekaligus mantra *Flicker*.

Tabel 2. Parameter kontrol waktu dan anggaran komputasi AI

| Kode Mode | Waktu Awal per Sisi | Format Tampilan Jam | Batas Waktu Hitung AI per Giliran |
|---|---|---|---|
| `NORMAL` | 10:00 (600.000 ms) | `mm:ss` | Maksimum 2.000 ms (kedalaman 3 sampai 4 ply) |
| `BLITZ` | 03:00 (180.000 ms) | `mm:ss`, beralih ke `ss.d` di bawah 10 detik | Maksimum 900 ms (kedalaman 2 sampai 3 ply) |
| `FLASH` | 01:00 (60.000 ms) | `mm:ss`, beralih ke `ss.d` di bawah 10 detik | Maksimum 250 ms (kedalaman 2 ply dan aturan taktis) |

Jam pemain yang sedang mendapat giliran terus berjalan hingga aksinya tuntas divalidasi, termasuk ketika giliran itu dipegang oleh AI. Selain itu, jam tidak memberi tambahan waktu seusai melangkah. Agar sisa waktu tidak meleset ketika antarmuka sedang menggambar ulang papan, selisih waktu diukur memakai `System.nanoTime()` di dalam `MatchClockThread` tiap 100 ms. Nilai terbarunya kemudian dikirim ke layar lewat `SwingUtilities.invokeLater`. Apabila sisa waktu salah satu pihak habis, sesi permainan langsung ditutup dengan status `TIMEOUT` sehingga lawan dinyatakan menang. Selama jam masih aktif, antarmuka dilarang membuka dialog modal `JOptionPane` karena jendela itu akan mengalihkan fokus kursor pada mode `FLASH`. Setiap peringatan *check*, pemakaian *skill*, atau penolakan langkah cukup ditampilkan pada panel log di sisi papan.

Untuk menghindari kerancuan penamaan bidak bahasa Indonesia antara istilah Menteri dan Gajah, seluruh kode program serta antarmuka memakai istilah internasional: Pawn, Knight, Bishop, Rook, Queen, dan King. Gerak dasar, penangkapan bidak, *check*, dan *checkmate* berlaku penuh. Rokade (*castling*) dapat dipakai jika King dan Rook terkait belum pernah berpindah, Rook itu tidak berstatus `ROOTED`, dan jalur di antara keduanya kosong. Syarat itu juga menuntut King tidak sedang terancam serta tidak melintasi petak di jalur serang lawan. Pawn yang mencapai baris ujung akan langsung berubah menjadi Queen secara otomatis supaya pemain tidak kehilangan waktu untuk menutup jendela pilihan promosi. Aturan *en passant* standar juga berlaku satu ply sesudah Pawn lawan melangkah maju dua petak pada gerak normal pertamanya, selama Pawn lawan itu tidak sedang `SHIELDED`; aktivasi *skill* `Double March` tidak membuka kerentanan *en passant*. Pertandingan berakhir seri (`DRAW`) jika terjadi *stalemate*, yakni saat pemain aktif tidak sedang *check* tetapi kehabisan langkah biasa maupun *skill* yang sah. Hasil seri juga ditetapkan apabila materi bidak tidak lagi cukup untuk mematikan lawan, atau ketika permainan melewati 100 ply berturut-turut tanpa penangkapan bidak dan tanpa gerak Pawn. Sebaliknya, dialog promosi ke selain Queen sengaja tidak dimasukkan ke dalam proyek ini.

## 2. Sistem Efek Status dan Kemampuan Aktif Bidak

Setiap giliran hanya mengizinkan satu `GameAction`, yakni satu langkah catur biasa (`NormalMove`) atau satu pengaktifan kemampuan (`SkillAction`). Agar pembukaan catur tetap berjalan wajar tanpa serangan kemampuan mendadak pada langkah awal, seluruh `SkillAction` itu baru akan terbuka sesudah tiga langkah pengembangan pertama selesai dijalankan, yakni mulai `currentPly >= 6` (giliran keempat Putih). Sebelum suatu aksi diterapkan untuk mengubah papan utama, `RuleEngine` akan menyimulasikan hasilnya lebih dahulu pada salinan `GameState`. Apabila hasil simulasi tersebut memperlihatkan bahwa King milik pemain yang baru saja bertindak masih dapat diserang lawan, aksi itu langsung ditolak. Aturan keselamatan Raja ini berlaku mutlak pada setiap giliran.

Masa berlaku efek status sering memicu kutu selisih satu giliran jika durasinya dihitung pada akhir giliran pemilik bidak. Dalam skema semacam itu, *buff* pertahanan yang baru dipasang pada giliran sendiri akan langsung gugur begitu giliran itu ditutup sebelum lawan sempat bergerak. Untuk mencegah hal tersebut, `GameState` menyimpan penghitung setengah-giliran bernama `currentPly` yang dimulai dari 0 dan akan naik 1 setiap kali suatu giliran tuntas. Tameng tak tertangkap `SHIELDED` diberi batas `expiresAtPly = currentPly + 2` (satu giliran lawan) untuk menjaga agar permainan tidak terhambat terlalu lama. Sebaliknya, status `ROOTED`, `SILENCED`, dan `IMMUNE` itu diberi durasi `expiresAtPly = currentPly + 4` (dua giliran lawan). Durasi tersebut memberi waktu bagi pemilik bidak untuk menyusun serangan lanjutan di giliran berikutnya, sekaligus membuat pemakaian `Purify` benar-benar berguna untuk menyelamatkan kawan dari sisa durasi kuncian. Sebagai gambaran, apabila pemain Putih memasang `SHIELDED` pada `currentPly = 6`, angka itu akan naik menjadi 7 saat giliran Putih selesai sehingga efek tersebut aktif sepanjang giliran Hitam, lalu dihapus ketika giliran Hitam berakhir pada `currentPly = 8`. Jika suatu bidak menerima status yang sama saat efek lamanya belum habis, nilai `expiresAtPly` itu cukup diperbarui ke angka terbesar agar durasinya tidak menumpuk.

Sementara itu, perhitungan waktu tunggu (*cooldown*) kemampuan diletakkan pada awal giliran pemilik bidak. Ketika suatu kemampuan dengan masa tunggu empat giliran dipakai, nilai `remainingCooldown` itu akan langsung diatur menjadi 4. Setiap kali giliran pemilik bidak tersebut dimulai kembali, seluruh bidak miliknya yang masih memiliki `remainingCooldown > 0` akan dikurangi 1. Mekanisme itu membuat angka pada tombol antarmuka turun secara berurutan dari 4, 3, 2, 1, sampai kemampuan tersebut siap untuk dipakai kembali. Tabel 3 merinci keempat efek status yang dipakai di dalam permainan ini.

Tabel 3. Spesifikasi empat efek status (`StatusType`)

| Kode Status | Kategori | Durasi | Sasaran yang Diizinkan | Dampak Mekanis dan Interaksi terhadap Aturan Check |
|---|---|---|---|---|
| `SHIELDED` | Buff | 2 ply | Semua bidak selain King | Bidak tidak dapat ditangkap lewat langkah biasa dan kebal terhadap *skill* lawan (`ROOTED`, `SILENCED`). Garis serangnya tetap aktif. King dilarang menerima status ini agar aturan *checkmate* tetap utuh. |
| `IMMUNE` | Buff | 4 ply | Semua bidak termasuk King | Bidak kebal terhadap sasaran maupun efek *skill* lawan, tetapi tetap dapat ditangkap melalui langkah catur biasa. Aman diberikan kepada King karena aturan *check* tetap berjalan normal. |
| `ROOTED` | Debuff | 4 ply | Semua bidak selain King | Bidak tidak dapat menjalankan gerak biasa maupun *skill* perpindahan (`Double March`, `Flicker Nova`). Namun, bidak ini tetap mengancam petak di jalur serangnya sehingga King lawan tetap dilarang melangkah ke petak tersebut. |
| `SILENCED` | Debuff | 4 ply | Semua bidak termasuk King | Bidak tidak dapat mengaktifkan *skill*, kecuali kemampuan pamungkas `Royal Sanctuary` milik King yang bersifat tidak terhentikan. Langkah catur biasa dan penangkapan bidak tetap dapat dijalankan. |

Di atas keempat efek status tersebut, setiap jenis bidak dibekali tepat satu kemampuan khas (*signature skill*) yang mencerminkan pembagian peran permainan MOBA. Pembatasan satu kemampuan per jenis bidak ini menjaga antarmuka tetap ringkas karena pemain paling banyak hanya perlu melakukan satu klik sasaran sesudah menekan tombol kemampuan. Selain itu, faktor percabangan pencarian AI tetap terkendali di kisaran 40 sampai 50 aksi per ply. Rincian syarat dan efek keenam kemampuan tersebut disajikan pada Tabel 4.

Tabel 4. Daftar kemampuan khas setiap jenis bidak

| Bidak (Peran) | Nama Skill | Cooldown | Sasaran Klik | Syarat Aktivasi dan Efek Deterministik |
|---|---|---|---|---|
| Pawn (Minion) | Double March | 4 giliran | 1 petak kosong lurus 2 langkah di depan | Aktif mulai `currentPly >= 6`. Pawn masih berada di separuh wilayah sendiri (baris 2 sampai 4 bagi Putih, baris 7 sampai 5 bagi Hitam) serta tidak `ROOTED` atau `SILENCED`. Kedua petak di depannya harus kosong tanpa penangkapan maupun lompatan. Dorongan ke baris promosi tetap harus ditempuh lewat langkah biasa. |
| Knight (Assassin) | Shadow Pin | 5 giliran | 1 bidak lawan non-King pada pola huruf L | Aktif mulai `currentPly >= 6`. Knight tidak `SILENCED` (tetap sah dipakai walau sedang `ROOTED` karena tidak berpindah petak). Sasaran tidak berstatus `SHIELDED` atau `IMMUNE`. Memberikan efek `ROOTED` selama 4 ply (2 giliran lawan) pada sasaran. |
| Bishop (Support) | Purify | 4 giliran | Diri sendiri atau 1 kawan dalam jarak Chebyshev <= 2 | Aktif mulai `currentPly >= 6`. Bishop tidak `SILENCED`. Menghapus status `ROOTED` dan `SILENCED` dari bidak kawan terpilih (termasuk King), kemudian memberikan status `IMMUNE` selama 4 ply. |
| Rook (Tank) | Aegis Fortify | 5 giliran | Diri sendiri | Aktif mulai `currentPly >= 6`. Rook tidak `SILENCED`. Memberikan status `SHIELDED` selama 2 ply kepada diri sendiri tanpa berpindah petak. Karena Rook diam di tempat saat pengaktifan, aksi ini secara matematis tidak mungkin menciptakan ancaman *check* mendadak yang tak dapat ditangkap. |
| Queen (Mage) | Flicker Nova | 6 giliran | 1 petak kosong dalam jarak Chebyshev <= 2 | Aktif mulai `currentPly >= 6`. Queen tidak `ROOTED` atau `SILENCED`. Memindahkan Queen ke petak kosong tujuan yang tidak langsung menempatkan King lawan dalam kondisi *check* (dapat melewati bidak lain, tanpa penangkapan), lalu memberi `SILENCED` selama 4 ply ke seluruh bidak lawan di sekitar pendaratan (jarak Chebyshev <= 1) yang tidak `SHIELDED` atau `IMMUNE`. |
| King (Lord) | Royal Sanctuary | 1 kali per laga | Diri sendiri beserta kawan pada jarak Chebyshev <= 1 | Aktif mulai `currentPly >= 6` dan tetap dapat dipakai walau King sedang `SILENCED` selama kuota satu kali belum habis. King tidak berpindah petak sehingga aksi ini otomatis tertolak apabila King sedang mengalami *check*. Menghapus `ROOTED` dan `SILENCED` lalu memberi `IMMUNE` (4 ply) pada King dan kawan di sekitarnya. |

## 3. Autentikasi Kursi Pertandingan dan Perhitungan Rating ELO

Layar login penuh yang mengunci menu utama kurang praktis untuk permainan dua orang di satu komputer. Namun, ketiadaan autentikasi sama sekali akan memudahkan orang lain mengubah catatan peringkat milik rekannya. Oleh sebab itu, menu utama langsung terbuka saat aplikasi dijalankan, sedangkan autentikasi diletakkan pada dialog persiapan laga (`MatchLobbyDialog`). Dialog itu menyediakan kartu kursi Putih dan kursi Hitam, atau pilihan kesulitan AI jika pemain memilih melawan komputer. Pada tiap kursi manusia, pemain dapat masuk memakai `username` dan PIN empat digit, membuat akun baru di tempat, atau masuk sebagai tamu (`Guest`). PIN tersebut dicincang satu arah dengan `SHA-256` dari `java.security.MessageDigest` menjadi teks heksadesimal 64 karakter sebelum disimpan ke kolom `pin_hash`.

Sebuah pertandingan dihitung sebagai laga berperingkat (*ranked*) hanya jika seluruh kursi manusia diisi akun terdaftar yang berbeda. Jika salah satu kursi memakai mode tamu, atau jika peladen MariaDB sedang mati ketika aplikasi dibuka, permainan tetap dapat berjalan sampai tuntas tanpa mengubah ELO siapa pun. Setiap akun baru memperoleh nilai awal `elo_rating` sebesar 400 (mengikuti progresi awal Chess.com). Untuk pemain $A$ berating $R_A$ yang menghadapi lawan $B$ berating $R_B$, peluang harapan $E_A$ dan selisih poin $\Delta_A$ dihitung dengan rumus berikut:

$$E_A = \frac{1}{1 + 10^{(R_B - R_A) / 400}}, \qquad \Delta_A = \text{round}\big(K \cdot (S_A - E_A)\big), \qquad R'_A = \max(100, R_A + \Delta_A)$$

Skor aktual $S_A$ bernilai $1{,}0$ saat menang, $0{,}5$ saat seri, dan $0{,}0$ saat kalah, dengan batas bawah rating di angka 100. Untuk pertandingan antar-manusia terdaftar, perhitungan itu memakai bobot $K = 32$. Sebaliknya, laga melawan komputer memakai bobot $K = 16$ terhadap rating virtual AI (500 untuk `EASY`, 1000 untuk `MEDIUM`, dan 1500 untuk `HARD`). Pengaturan bobot tersebut menjaga agar demo satu pemain tetap memperlihatkan perubahan angka ELO tanpa melampaui bobot pertandingan antar-manusia. Dari nilai `elo_rating` itu, pangkat parodi MOBA ditentukan langsung di kode Java melalui enum `RankTier` tanpa menambah kolom di basis data. Batas pangkatnya terbagi atas `WARRIOR` (di bawah 600), `ELITE` (600-799), `MASTER` (800-1099), `GRANDMASTER` (1100-1399), `EPIC` (1400-1699), `LEGEND` (1700-1999), serta `MYTHICAL_BENG_BENG` (2000 ke atas).

## 4. Arsitektur OOP Empat Lapis dan Pola DAO

Kode program ini dipisahkan ke dalam empat lapisan searah agar aturan permainan tersebut mudah untuk diuji tanpa harus bergantung pada tampilan maupun peladen basis data. Lapisan presentasi (`chesslegends.ui`) memakai `Graphics2D` untuk menggambar papan, panel tombol kemampuan, log pertarungan, serta dialog lobi dan papan peringkat. Lapisan itu hanya membaca objek `GameSnapshot` yang tidak dapat diubah (*immutable*) lalu meneruskan klik petak ke `GameController`, sehingga bagian antarmuka ini tidak pernah memutuskan sah tidaknya suatu langkah. Di bawah lapisan itu, paket `controller` dan `concurrency` akan mengatur siklus hidup thread pekerja serta pemanggilan layanan penyimpanan.

Seluruh aturan permainan diletakkan di dalam lapisan domain (`chesslegends.domain`) yang sama sekali tidak boleh mengimpor paket `javax.swing`, `java.awt`, maupun `java.sql`. Pada lapisan inilah konsep pemrograman berorientasi objek dipakai untuk memodelkan bidak dan kemampuannya. Kelas abstrak `ChessPiece` menyimpan identitas, warna pemilik, posisi, penanda `hasMoved`, daftar `StatusEffect`, serta komposisi objek `Skill`. Adapun pola gerak tiap bidak akan dijalankan secara polimorfik oleh enam kelas turunannya, yaitu `Pawn`, `Knight`, `Bishop`, `Rook`, `Queen`, dan `King`. Kelas abstrak kedua, `AbstractCooldownSkill`, bertugas untuk menurunkan angka `remainingCooldown` serta memeriksa status `SILENCED` pada keenam kelas kemampuan konkret yang mengimplementasikan antarmuka `Skill`. Selain itu, langkah biasa (`NormalMove`) dan pemakaian kemampuan (`SkillAction`) sama-sama memakai kontrak `GameAction` agar `RuleEngine` maupun AI dapat memproses seluruh aksi itu dalam satu alur yang sama. Setiap objek state pada lapisan ini juga wajib menyediakan `deepCopy()` supaya simulasi langkah tidak ikut mengubah papan yang sedang dimainkan.

Pada lapisan infrastruktur (`chesslegends.infrastructure.dao`), akses ke MariaDB disusun memakai pola Data Access Object (DAO) agar tiap tabel memiliki antarmuka dan implementasi JDBC sendiri. Kelas `MariaDbConnectionFactory` akan membaca berkas `database/db.properties` (beserta `db.local.properties` jika berkas itu tersedia) untuk membuka koneksi lewat `DriverManager`. Di atas pabrik koneksi tersebut disiapkan empat pasang antarmuka dan kelas DAO: `PlayerDao` (`JdbcPlayerDao`), `TimeControlDao` (`JdbcTimeControlDao`), `MatchDao` (`JdbcMatchDao`), serta `MatchMoveDao` (`JdbcMatchMoveDao`). Keempatnya memakai objek data murni (`PlayerEntity`, `TimeControlEntity`, `MatchEntity`, `MatchMoveEntity`, dan `LeaderboardEntry`) untuk memindahkan baris tabel ke memori. Koordinasi transaksi lintas tabel sewaktu laga selesai akan dijalankan oleh `MatchPersistenceService`. Hubungan kelas-kelas tersebut dapat kita lihat pada diagram kelas dan diagram *use case* berikut.

```mermaid
classDiagram
    direction TB

    class MainFrame {
        -GameController controller
        +renderSnapshot(GameSnapshot snapshot)
        +appendBattleLog(String message)
    }
    class BoardPanel {
        +paintComponent(Graphics g)
    }
    class GameController {
        -GameSession session
        -AiEngine aiEngine
        -PlayerDao playerDao
        -MatchPersistenceService persistenceService
        +startMatch(MatchConfig config)
        +submitAction(GameAction action)
    }
    class GameSession {
        -GameState state
        +applyActionSynchronized(GameAction action, long expectedRevision)
        +tickClockSynchronized(long elapsedMs)
        +createSnapshotSynchronized() GameSnapshot
    }
    class GameState {
        -ChessBoard board
        -PlayerColor activeColor
        -long currentPly
        -long revision
        +deepCopy() GameState
    }
    class ChessPiece {
        <<abstract>>
        #PlayerColor owner
        #Position position
        #boolean hasMoved
        #Skill signatureSkill
        #List~StatusEffect~ statuses
        +getPieceType()* PieceType
        +getPseudoLegalMoves(ChessBoard board)* List~NormalMove~
    }
    class Skill {
        <<interface>>
        +getLegalTargets(GameState state, ChessPiece caster) List~Position~
        +applyEffect(GameState state, ChessPiece caster, Position target)
    }
    class AbstractCooldownSkill {
        <<abstract>>
        #int cooldownTurns
        #int remainingCooldown
        +tickOnOwnerTurnStart()
    }
    class GameAction {
        <<interface>>
        +getActorColor() PlayerColor
    }
    class RuleEngine {
        +generateAllLegalActions(GameState state) List~GameAction~
        +isKingInCheck(GameState state, PlayerColor kingColor) boolean
    }
    class AiEngine {
        <<interface>>
        +chooseAction(GameState snapshot, long budgetMs) GameAction
    }
    class AlphaBetaAi
    class PlayerDao {
        <<interface>>
        +insert(PlayerEntity player) long
        +findByUsername(String username) PlayerEntity
        +updateElo(Connection conn, long playerId, int newElo)
        +findLeaderboard(int limit) List~LeaderboardEntry~
    }
    class MatchDao {
        <<interface>>
        +insert(Connection conn, MatchEntity match) long
        +findRecent(int limit) List~MatchEntity~
    }
    class MatchMoveDao {
        <<interface>>
        +insertBatch(Connection conn, long matchId, List~MatchMoveEntity~ moves)
        +findByMatchId(long matchId) List~MatchMoveEntity~
    }
    class MatchPersistenceService {
        -MariaDbConnectionFactory connectionFactory
        -MatchDao matchDao
        -MatchMoveDao matchMoveDao
        -PlayerDao playerDao
        +recordCompletedMatch(MatchEntity match, List~MatchMoveEntity~ moves, EloUpdate elo)
    }
    class JdbcPlayerDao
    class JdbcMatchDao
    class JdbcMatchMoveDao

    MainFrame *-- BoardPanel
    MainFrame --> GameController
    GameController --> GameSession
    GameController --> AiEngine
    GameController --> PlayerDao
    GameController --> MatchPersistenceService
    GameSession *-- GameState
    GameSession --> RuleEngine
    GameState o-- ChessPiece
    ChessPiece *-- Skill
    Skill <|.. AbstractCooldownSkill
    GameAction <|.. NormalMove
    GameAction <|.. SkillAction
    AiEngine <|.. AlphaBetaAi
    MatchPersistenceService --> MatchDao
    MatchPersistenceService --> MatchMoveDao
    MatchPersistenceService --> PlayerDao
    PlayerDao <|.. JdbcPlayerDao
    MatchDao <|.. JdbcMatchDao
    MatchMoveDao <|.. JdbcMatchMoveDao
```

```mermaid
flowchart LR
    P1["Pemain 1"]
    P2["Pemain 2 Lokal"]
    AI["Lawan AI"]

    subgraph App["Chess Legends: Beng Beng"]
        UC1["Daftar Akun PIN / Masuk Kursi / Tamu"]
        UC2["Atur Lawan dan Kontrol Waktu"]
        UC3["Jalankan Langkah Catur Normal"]
        UC4["Aktifkan Signature Skill Bidak"]
        UC5["Pantau Jam Sudden-Death dan Log Laga"]
        UC6["Cari Aksi Terbaik dengan Alpha-Beta"]
        UC7["Simpan Transaksi Laga dan ELO lewat DAO"]
        UC8["Lihat Leaderboard dan Riwayat Langkah"]
    end

    P1 --> UC1
    P1 --> UC2
    P1 --> UC3
    P1 --> UC4
    P1 --> UC5
    P1 --> UC8

    P2 --> UC1
    P2 --> UC3
    P2 --> UC4
    P2 --> UC5

    AI --> UC6
    UC6 -.-> UC3
    UC6 -.-> UC4
    UC3 -.-> UC7
    UC4 -.-> UC7
```

## 5. Mesin AI dan Model Konkurensi Empat Thread

Keputusan lawan komputer dibangun secara algoritmis tanpa jaringan saraf tiruan. Ketika giliran AI tiba, sistem memeriksa aturan taktis satu langkah pada objek `GameState.deepCopy()`. Apabila ada aksi sah yang langsung menghasilkan *checkmate*, aksi itu segera dipilih. Jika belum ada kemenangan instan, `AlphaBetaAi` mencari langkah terbaik memakai Minimax dan pemangkasan Alpha-Beta secara bertahap lewat *Iterative Deepening* dari kedalaman 1 ply sampai batas kesulitan (`EASY` = 1, `MEDIUM` = 3, `HARD` = 4). Di setiap simpul rekursi, algoritma memeriksa penanda `volatile boolean cancelled` serta batas waktu `System.nanoTime() >= deadlineNs`. Tenggat itu diambil dari nilai terkecil antara batas waktu pada Tabel 2 dan sepersepuluh sisa jam milik AI. Jika waktu habis di tengah jalan, iterasi yang belum tuntas dihentikan dan AI memakai hasil terbaik dari kedalaman utuh terakhir. Fungsi evaluasinya menghitung selisih material bidak (`Pawn` 100, `Knight` 320, `Bishop` 330, `Rook` 500, `Queen` 900, `King` 20000) beserta bonus posisi petak dan keamanan Raja. Nilai itu kemudian ditambah bobot status aktif serta kesiapan *cooldown*.

Supaya antarmuka Swing tidak pernah membeku sewaktu AI menghitung cabang langkah ataupun sewaktu koneksi TCP MariaDB bekerja, aplikasi membagi eksekusi ke dalam empat jalur thread yang dirangkum pada Tabel 5. Seluruh perubahan terhadap `GameState` utama wajib melewati metode `synchronized` pada `GameSession` yang sekaligus menaikkan nomor urut `revision`. Dengan pemeriksaan `expectedRevision == currentRevision`, hasil pencarian `AiWorkerThread` yang terlambat selesai sesudah pemain menekan tombol mulai ulang atau sesudah jam habis akan langsung dibuang secara aman.

Tabel 5. Pembagian tanggung jawab empat thread aplikasi

| Nama Thread | Siklus Hidup | Tugas Utama dan Aturan Sinkronisasi |
|---|---|---|
| Swing EDT | Sepanjang aplikasi berjalan | Menggambar komponen UI dan menangkap masukan klik; dilarang menjalankan query JDBC atau rekursi AI. |
| `MatchClockThread` | Satu thread daemon per laga aktif | Mengukur selisih `System.nanoTime()` tiap 100 ms, memotong jam pemain aktif via `GameSession`, dan memicu `TIMEOUT`. |
| `AiWorkerThread` | Satu thread baru setiap giliran AI | Menjalankan `AlphaBetaAi` pada salinan `deepCopy()`, lalu mengirim aksi jika nomor `revision` sesi belum berubah. |
| `DbWorkerThread` | Satu thread pekerja per operasi DB | Menjalankan metode DAO di latar belakang dan mengirim hasilnya kembali ke EDT lewat `SwingUtilities.invokeLater`. |

```mermaid
sequenceDiagram
    actor Player
    participant EDT as "Swing EDT"
    participant GS as "GameSession (synchronized)"
    participant CLK as "MatchClockThread"
    participant AI as "AiWorkerThread"
    participant DB as "DbWorkerThread (DAO)"

    loop Tiap 100 ms selama pertandingan berjalan
        CLK->>GS: tickClockSynchronized(elapsedMs)
        GS-->>EDT: invokeLater(updateClockLabels)
    end

    Player->>EDT: Klik langkah atau sasaran skill
    EDT->>GS: applyActionSynchronized(action, revision)
    GS->>GS: Validasi RuleEngine, naikkan currentPly, sapu status
    GS-->>EDT: invokeLater(renderSnapshot)

    alt Giliran AI dan laga masih berlangsung
        GS->>AI: start Thread(deepCopyState, expectedRevision, budgetMs)
        AI->>AI: Iterative Deepening Alpha-Beta hingga deadlineNs
        AI->>GS: applyActionSynchronized(bestAction, expectedRevision)
        GS-->>EDT: invokeLater(renderSnapshot)
    end

    opt Pertandingan mencapai status akhir
        GS->>CLK: stopClock()
        GS->>DB: start Thread(MatchPersistenceService.recordCompletedMatch)
        DB->>DB: INSERT matches + batch match_moves + UPDATE players ELO (COMMIT)
        DB-->>EDT: invokeLater(showMatchSummary)
    end
```

## 6. Normalisasi Basis Data MariaDB (3NF) dan Transaksi DAO

Skema basis data pada berkas `database/schema.sql` dirancang memenuhi bentuk normal ketiga (3NF) di atas mesin penyimpanan `InnoDB`. Untuk mencapai bentuk normal pertama (1NF), rekaman riwayat langkah tidak lagi ditumpuk sebagai satu kolom teks panjang di dalam tabel pertandingan, melainkan dipecah menjadi baris-baris langkah atomik pada tabel `match_moves`. Untuk memenuhi bentuk normal kedua (2NF) pada kunci utama komposit `(match_id, ply_number)` di tabel `match_moves`, kolom warna pelaku sengaja ditiadakan sebab paritas nomor `ply_number` (ganjil untuk Putih, genap untuk Hitam) sudah menentukan pihak yang melangkah secara pasti tanpa ketergantungan parsial.

Selanjutnya, ketergantungan transitif antar-atribut non-kunci dihapus agar skema memenuhi syarat 3NF. Pada tabel `players`, data yang disimpan hanya atribut inti akun (`player_id`, `username`, `pin_hash`, `elo_rating`, `created_at`) tanpa kolom agregat kemenangan atau kekalahan. Seluruh statistik tersebut dihitung lewat `VIEW` `v_leaderboard` langsung dari tabel `matches` supaya tidak pernah berselisih dengan riwayat laga. Parameter durasi jam awal dan batas waktu AI juga dipisahkan ke tabel referensi `time_controls`, sehingga `matches` cukup merujuk kunci asing `time_control_code`. Di dalam tabel `matches`, kolom durasi detik dan jumlah langkah tidak lagi disimpan karena keduanya dapat dihitung dari selisih waktu mulai-selesai serta cacah baris `match_moves`. Kolom pembeda mode lawan pun tidak diperlukan lagi sebab kolom `ai_difficulty` yang bernilai `NULL` sudah menandakan laga Local PvP secara tunggal. Terakhir, tabel `match_moves` cukup memuat `piece_type` dan `action_type` (`NORMAL_MOVE` atau `SKILL`) tanpa nama *skill* terpisah, karena setiap jenis bidak hanya memiliki satu kemampuan khas. Hubungan keempat tabel itu disajikan pada diagram relasi entitas berikut.

```mermaid
erDiagram
    PLAYERS ||--o{ MATCHES : "white_player_id"
    PLAYERS ||--o{ MATCHES : "black_player_id"
    TIME_CONTROLS ||--o{ MATCHES : "time_control_code"
    MATCHES ||--o{ MATCH_MOVES : "match_id"

    PLAYERS {
        INT_UNSIGNED player_id PK
        VARCHAR_32 username UK
        CHAR_64 pin_hash
        INT elo_rating
        DATETIME created_at
    }

    TIME_CONTROLS {
        VARCHAR_16 time_control_code PK
        INT_UNSIGNED initial_time_ms
        INT_UNSIGNED ai_max_think_ms
    }

    MATCHES {
        INT_UNSIGNED match_id PK
        INT_UNSIGNED white_player_id FK
        INT_UNSIGNED black_player_id FK
        VARCHAR_16 time_control_code FK
        ENUM ai_difficulty
        ENUM winner_color
        ENUM end_reason
        SMALLINT white_elo_delta
        SMALLINT black_elo_delta
        DATETIME started_at
        DATETIME finished_at
    }

    MATCH_MOVES {
        INT_UNSIGNED match_id PK, FK
        SMALLINT_UNSIGNED ply_number PK
        ENUM piece_type
        ENUM action_type
        CHAR_2 from_square
        CHAR_2 to_square
        ENUM captured_piece
    }
```

Ketika pertandingan berakhir, `MatchPersistenceService` membuka satu koneksi dari `MariaDbConnectionFactory` di dalam `DbWorkerThread` dan mematikan *auto-commit*. Layanan itu memanggil `matchDao.insert(conn, match)` untuk mengambil `match_id` baru, lalu meneruskannya ke `matchMoveDao.insertBatch(conn, matchId, moves)` yang menyimpan daftar langkah lewat `PreparedStatement.addBatch()`. Sesudahnya, layanan memanggil `playerDao.updateElo(conn, playerId, newElo)` bagi akun terdaftar yang bertanding sebelum menjalankan `conn.commit()`. Apabila muncul galat SQL di salah satu tahap, seluruh perubahan tadi dibatalkan dengan `conn.rollback()`.

```java
public void recordCompletedMatch(
        MatchEntity match,
        List<MatchMoveEntity> moves,
        List<PlayerEloChange> eloChanges) throws SQLException {
    try (Connection conn = connectionFactory.openConnection()) {
        conn.setAutoCommit(false);
        try {
            long matchId = matchDao.insert(conn, match);
            matchMoveDao.insertBatch(conn, matchId, moves);
            for (PlayerEloChange change : eloChanges) {
                playerDao.updateElo(conn, change.playerId(), change.newElo());
            }
            conn.commit();
        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        }
    }
}
```

## 7. Susunan Paket dan Jadwal Pengerjaan Enam Hari

Susunan direktori kode memisahkan keempat lapisan beserta komponen DAO agar anggota tim dapat bekerja secara paralel tanpa sering mengalami benturan penggabungan berkas:

```text
Chess-Legends/
├── database/
│   ├── schema.sql
│   └── db.properties
└── src/main/java/chesslegends/
    ├── app/Main.java
    ├── ui/
    │   ├── MainFrame.java
    │   ├── BoardPanel.java
    │   ├── SkillPanel.java
    │   ├── BattleLogPanel.java
    │   └── dialogs/ (MatchLobbyDialog, QuickRegisterDialog, LeaderboardDialog)
    ├── controller/ (GameController, GameSessionListener)
    ├── concurrency/ (MatchClockThread, AiWorkerThread, DbWorkerThread)
    ├── domain/
    │   ├── model/ (GameSession, GameState, GameSnapshot, ChessBoard, Position, StatusEffect, pieces/, actions/, enums/)
    │   ├── skills/ (Skill, AbstractCooldownSkill, impl/)
    │   ├── rules/ (RuleEngine, EloCalculator)
    │   └── ai/ (AiEngine, AlphaBetaAi, BoardEvaluator)
    └── infrastructure/dao/
        ├── MariaDbConnectionFactory.java
        ├── PinHasher.java
        ├── MatchPersistenceService.java
        ├── entity/ (PlayerEntity, TimeControlEntity, MatchEntity, MatchMoveEntity, LeaderboardEntry)
        ├── PlayerDao.java & JdbcPlayerDao.java
        ├── TimeControlDao.java & JdbcTimeControlDao.java
        ├── MatchDao.java & JdbcMatchDao.java
        └── MatchMoveDao.java & JdbcMatchMoveDao.java
```

Pengerjaan proyek ini dibagi menjadi enam tahapan harian yang disusun pada Tabel 6 dengan mengutamakan kebenaran aturan domain sebelum kita memoles tampilan antarmuka.

Tabel 6. Pembagian target implementasi enam hari

| Hari | Fokus Pengerjaan | Keluaran yang Harus Teruji |
|---|---|---|
| Hari 1 | Pemodelan domain dan OOP | Enumerasi inti, `ChessPiece` beserta 6 kelas turunan, `ChessBoard`, `GameState.deepCopy()`, dan kontrak `Skill`. |
| Hari 2 | Mesin aturan catur dan siklus ply | Validasi langkah biasa, rokade, promosi otomatis Queen, *check*, *checkmate*, seri, serta sapuan `expiresAtPly`. |
| Hari 3 | Enam kemampuan khas bidak | Keenam kelas `Skill` konkret, uji interaksi ke-4 `StatusType`, dan pemeriksaan mutlak keselamatan Raja. |
| Hari 4 | Antarmuka Swing/AWT dan jam laga | `MainFrame`, penggambaran `BoardPanel`, sorotan sasaran *skill*, panel log, dan `MatchClockThread` untuk Local PvP. |
| Hari 5 | Mesin AI dan thread pekerja AI | Fungsi evaluasi papan, pencarian Iterative Deepening `AlphaBetaAi`, batas waktu per mode, dan pembatalan aman. |
| Hari 6 | Lapisan DAO MariaDB, lobi PIN, ELO | Keempat kelas `Jdbc*Dao`, transaksi `MatchPersistenceService`, dialog lobi kursi PIN/tamu, dan papan peringkat `v_leaderboard`. |
