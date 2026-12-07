# CHESS LEGENDS: BENG BENG
## Blueprint Proposal Proyek Praktikum Pemrograman Berorientasi Objek (Java)

> **Konsep:** Chess variant berbasis giliran. Setiap bidak mempunyai kemampuan khusus dengan cooldown, pemain dapat bertanding secara lokal pada satu perangkat atau melawan AI berbasis algoritma pencarian dan heuristik.

| Informasi | Rancangan |
|---|---|
| Nama proyek | **Chess Legends: Beng Beng** |
| Platform | Desktop application |
| Bahasa | Java |
| GUI | Java Swing + Java AWT (khusus presentasi dan input GUI) |
| Database | SQLite melalui JDBC |
| Mode permainan | Local Player vs Player dan Player vs AI |
| AI | Rule-based tactical policy + Minimax + Alpha-Beta Pruning |
| Concurrency | ExecutorService, Future, ReentrantReadWriteLock, synchronized, Swing Timer |
| Fokus PBO | Abstraction, inheritance, polymorphism, interfaces, composition, encapsulation |

---

# 1. Ringkasan Proyek

**Chess Legends: Beng Beng** adalah permainan catur berbasis desktop yang mempertahankan konsep dasar catur, tetapi menambahkan kemampuan khusus pada setiap jenis bidak. Kemampuan tersebut dapat digunakan secara strategis dan memiliki aturan penggunaan serta cooldown masing-masing.

Aplikasi menyediakan dua mode utama:

1. **Local PvP:** dua pemain bermain bergantian pada satu komputer. Setelah Pemain 1 melakukan aksi, giliran berpindah ke Pemain 2. Tidak diperlukan koneksi jaringan.
2. **Player vs AI:** satu pemain melawan komputer. AI menganalisis kondisi papan dan memilih langkah berdasarkan aturan taktis serta algoritma pencarian.

Proyek ini bukan sekadar permainan. Sistem dirancang untuk mendemonstrasikan penerapan OOP, pemrosesan asynchronous, pengelolaan state, penyimpanan data melalui JDBC, dan pemisahan antara GUI dengan business logic.

## 1.1 Tujuan

- Menerapkan abstract class, interface, inheritance, polymorphism, dan composition pada objek bidak serta skill.
- Membuat GUI interaktif menggunakan Swing dan AWT.
- Mengimplementasikan sistem giliran, validasi langkah, skill, dan cooldown.
- Membuat AI yang mengambil keputusan secara algoritmis tanpa machine learning.
- Menggunakan multithreading agar proses AI dan database tidak membekukan GUI.
- Menyimpan profil pemain, statistik, dan riwayat pertandingan menggunakan JDBC.

## 1.2 Nilai Guna

Aplikasi dapat digunakan sebagai:

- Permainan strategi lokal untuk dua pemain.
- Demonstrasi algoritma pencarian dan evaluasi state permainan.
- Demonstrasi pemrograman konkuren pada aplikasi desktop.
- Studi penerapan OOP melalui objek bidak, skill, pemain, dan repository.

---

# 2. Bentuk Aplikasi dan Gameplay

## 2.1 Alur Umum

```text
Main Menu
   |
   +--> Local PvP
   |      |
   |      +--> Input nama Pemain 1 dan Pemain 2
   |      +--> Mulai pertandingan
   |      +--> Pemain 1 bermain
   |      +--> Pemain 2 bermain
   |      +--> Bergantian sampai pertandingan selesai
   |
   +--> Player vs AI
   |      |
   |      +--> Pilih nama dan tingkat kesulitan AI
   |      +--> Mulai pertandingan
   |      +--> Pemain melakukan aksi
   |      +--> AI berpikir di background thread
   |      +--> AI melakukan aksi
   |      +--> Giliran kembali ke pemain
   |
   +--> Leaderboard / Player Statistics
   |
   +--> Match History
```

## 2.2 Siklus Satu Giliran

Satu giliran terdiri dari satu aksi utama:

1. Pemain memilih bidak.
2. GUI menampilkan langkah normal dan/atau skill yang tersedia.
3. Pemain memilih langkah atau mengaktifkan skill.
4. `GameController` mengirim perintah ke game engine.
5. Engine memvalidasi aksi, termasuk cooldown dan keselamatan Raja.
6. Jika valid, state papan diperbarui.
7. Sistem memeriksa check, checkmate, stalemate, atau kondisi akhir lainnya.
8. Cooldown diperbarui sesuai giliran pemilik bidak.
9. Giliran berpindah ke pemain berikutnya.

**Prinsip penting:** skill yang aktif umumnya mengonsumsi satu giliran penuh. Skill yang memberikan aksi bonus harus menyebutkan aturan bonus tersebut secara eksplisit. Ini mencegah satu pemain melakukan aksi tanpa batas dalam satu giliran.

## 2.3 Mode Local PvP pada Satu Perangkat

Local PvP menggunakan **satu `GameState` dan satu papan yang sama**. Tidak ada dua board terpisah.

- Pemain 1 dan Pemain 2 menggunakan perangkat yang sama.
- Setelah aksi legal Pemain 1 selesai, `TurnManager` mengubah pemain aktif menjadi Pemain 2.
- Label giliran, warna aktif, dan panel skill diperbarui.
- Kedua pemain tidak dapat melakukan aksi bersamaan.
- Tidak memerlukan socket, server, atau networking.

## 2.4 Aturan Skill dan Cooldown

- Cooldown dihitung berdasarkan **giliran pemilik bidak**, bukan detik dunia nyata.
- Skill hanya dapat digunakan jika syarat aktivasi terpenuhi.
- Skill tetap harus menjaga keselamatan Raja. Pemain tidak boleh mengakhiri aksinya dalam posisi check.
- Skill tidak otomatis mengabaikan aturan check, checkmate, atau validasi papan.
- Cooldown dan status skill merupakan bagian dari `GameState`, sehingga dapat diperiksa AI dan disimpan sebagai bagian dari state pertandingan bila diperlukan.

### Rancangan awal skill

Rancangan di bawah mengikuti diskusi sebelumnya. Angka cooldown masih dapat disesuaikan setelah playtest.

| Bidak | Skill | Efek awal | Cooldown / batas |
|---|---|---|---|
| Pawn | **Double March** | Pawn dapat melakukan dua langkah maju satu petak dalam satu aksi. Kedua petak harus kosong; ini bukan kemampuan melompati bidak. | Setiap 4 giliran pemilik |
| Knight | **Double Impact** | Knight dapat melakukan dua lompatan legal secara berurutan dalam satu aksi. Titik pendaratan kedua tetap divalidasi. | Setiap 4 giliran pemilik |
| Knight | **Phantom Rider** | Membuat efek decoy sementara yang mengganggu skill lawan berikutnya terhadap Knight tersebut. | Setiap 5 giliran pemilik |
| Rook | **Siege Mode** | Menghancurkan penghalang sementara yang dibuat oleh skill lain pada satu garis serang Rook. | Setiap 4 giliran pemilik |
| Rook | **Fortify** | Rook tidak dapat bergerak selama satu giliran lawan, tetapi terlindungi dari efek skill lawan. Tetap dapat ditangani oleh aturan capture normal sesuai aturan final. | Setiap 5 giliran pemilik |
| Menteri* | **Divine Intervention** | Menghapus satu efek negatif yang sedang menempel pada bidak kawan. | Setiap 4 giliran pemilik |
| Menteri* | **Blessing** | Memberi perlindungan terhadap satu aktivasi skill lawan pada satu bidak kawan. | Setiap 5 giliran pemilik |
| Ratu | **Phantom Blink** | Berpindah ke petak kosong dalam radius dua petak. Posisi tujuan tetap harus legal bagi keselamatan Raja. | Setiap 5 giliran pemilik |
| Ratu | **Royal Decree** | Memberi satu aksi gerak normal bonus kepada bidak kawan yang dipilih, dengan batasan satu kali aktivasi dan validasi legal. | Setiap 6 giliran pemilik |
| Ratu | **Checkmate Aura** | Menonaktifkan penggunaan skill bidak lawan dalam area tertentu selama satu giliran lawan. Tidak otomatis menghasilkan checkmate. | Setiap 7 giliran pemilik |
| Raja | **Royal Ascension** | Ultimate satu kali per pertandingan: membersihkan efek negatif dan memberi perlindungan terbatas terhadap efek skill selama satu giliran lawan. Tidak membuat Raja kebal terhadap check atau capture normal. | Sekali per pertandingan |

**Catatan penamaan bidak:** pada blueprint ini, *Menteri* sementara diperlakukan sebagai bidak diagonal setara **Bishop/Gajah**, sedangkan *Ratu* adalah **Queen**. Dalam istilah catur Indonesia, “Menteri” sering digunakan sebagai sinonim “Ratu”. Jadi, penamaan ini perlu disepakati kelompok sebelum implementasi. Jika keduanya sebenarnya bidak yang sama, kelas Menteri dapat digabung ke Queen dan daftar skill disesuaikan.

**Catatan scope:** Siege Mode membutuhkan konsep penghalang sementara yang dibuat oleh skill lain. Jika penghalang tidak jadi dimasukkan ke versi MVP, skill ini sebaiknya diganti dengan efek Rook yang tidak membutuhkan objek penghalang.

---

# 3. Arsitektur Sistem

Gunakan pemisahan berlapis agar GUI, aturan permainan, AI, dan database tidak saling bergantung secara langsung.

```text
+----------------------------------------------------+
|                    PRESENTATION                    |
| MainFrame | BoardPanel | SkillPanel | Menu | Dialog |
|              Java Swing + Java AWT                 |
+--------------------------+-------------------------+
                           |
                           v
+----------------------------------------------------+
|                   APPLICATION                      |
| GameController | TurnManager | GameSession         |
| Mengatur alur aksi dan menghubungkan komponen       |
+--------------------------+-------------------------+
                           |
                           v
+----------------------------------------------------+
|                       DOMAIN                       |
| GameState | ChessBoard | ChessPiece | Skill         |
| RuleEngine | MoveValidator | AIEngine               |
| Seluruh aturan dan keputusan permainan             |
+--------------------------+-------------------------+
                           |
                           v
+----------------------------------------------------+
|                  INFRASTRUCTURE                    |
| JdbcGameRepository | SQLite | Data access          |
| Menyimpan profil, statistik, dan riwayat            |
+----------------------------------------------------+
```

## 3.1 Tanggung Jawab Setiap Layer

| Layer | Tanggung jawab | Contoh class |
|---|---|---|
| Presentation | Menggambar papan, tombol, panel skill, dialog, dan menerima input | `MainFrame`, `BoardPanel`, `SkillPanel` |
| Application | Mengatur alur permainan dan pergantian giliran | `GameController`, `GameSession`, `TurnManager` |
| Domain | Menyimpan state serta menjalankan aturan dan AI | `GameState`, `ChessBoard`, `ChessPiece`, `RuleEngine`, `AlphaBetaAI` |
| Infrastructure | Komunikasi dengan database | `GameRepository`, `JdbcGameRepository`, `DatabaseManager` |

**Aturan dependensi:** domain tidak boleh mengimpor `JFrame`, `JPanel`, `JButton`, `Graphics2D`, atau class Swing/AWT lainnya. Domain juga tidak boleh menjalankan SQL secara langsung.

---

# 4. Penerapan Abstract Class, Interface, dan OOP

## 4.1 Abstract Class: `ChessPiece`

`ChessPiece` adalah representasi umum seluruh bidak. Class ini menyimpan properti yang sama, tetapi tidak menentukan satu pola gerakan untuk semua bidak.

Properti umum:

- `pieceId`
- `ownerId` atau warna pemain
- `position`
- `hasMoved`
- daftar skill yang dimiliki

Method abstrak yang dapat disediakan:

- `getPieceType()`
- `getPseudoLegalMoves(board)`
- `getMaterialValue()`

Class turunan:

- `Pawn`
- `Knight`
- `Rook`
- `Minister`
- `Queen`
- `King`

**Mengapa abstract class?** Semua bidak memiliki identitas, pemilik, posisi, dan state dasar yang sama, tetapi cara bergerak dan nilai strategisnya berbeda. Polymorphism memungkinkan engine memanggil method yang sama pada jenis bidak berbeda.

## 4.2 Abstract Class: `AbstractCooldownSkill`

Class ini menyediakan perilaku umum skill yang menggunakan cooldown.

Properti:

- `skillId`
- `name`
- `cooldownTurns`
- `remainingCooldown`

Method umum:

- `canActivate(context)`
- `activate(context)`
- `onOwnerTurnPassed()`
- `getRemainingCooldown()`

Skill spesifik mengimplementasikan efeknya sendiri, misalnya `DoubleMarchSkill`, `PhantomBlinkSkill`, dan `BlessingSkill`.

## 4.3 Interface: Kontrak Perilaku

| Interface | Fungsi | Implementasi |
|---|---|---|
| `Skill` | Kontrak aktivasi skill | `AbstractCooldownSkill` |
| `AIEngine` | Kontrak pemilihan aksi AI | `AlphaBetaAI` |
| `PlayerAgent` | Kontrak jenis agen yang mengisi sisi pertandingan | `HumanAgent`, `AIPlayer` |
| `GameRepository` | Kontrak operasi penyimpanan dan pengambilan data | `JdbcGameRepository` |
| `GameListener` | Kontrak pemberitahuan perubahan state ke UI | `MainFrame` atau presenter UI |

## 4.4 Composition: Bidak Memiliki Skill

Skill sebaiknya tidak dibuat sebagai subclass bidak. Gunakan **composition**:

```text
ChessPiece
   |
   +--- has a List<Skill>
             |
             +--- DoubleMarchSkill
             +--- PhantomBlinkSkill
             +--- BlessingSkill
```

Dengan begitu, skill dapat ditambahkan, diganti, atau diseimbangkan tanpa membuat hierarki class bidak menjadi sangat besar.

## 4.5 Polymorphism

Contoh pemanggilan:

```java
ChessPiece piece = board.getPiece(position);
List<Move> moves = piece.getPseudoLegalMoves(board);
```

Engine tidak perlu mengetahui detail implementasi setiap jenis bidak. Java akan menjalankan method yang sesuai dengan objek sebenarnya.

Contoh kontrak skill:

```java
public interface Skill {
    String getName();
    int getRemainingCooldown();
    boolean canActivate(GameContext context);
    SkillResult activate(GameContext context);
    void onOwnerTurnPassed();
}
```

Contoh abstract class:

```java
public abstract class ChessPiece {
    protected final String pieceId;
    protected final PlayerColor owner;
    protected Position position;
    protected boolean hasMoved;
    protected final List<Skill> skills = new ArrayList<>();

    protected ChessPiece(String pieceId, PlayerColor owner, Position position) {
        this.pieceId = pieceId;
        this.owner = owner;
        this.position = position;
    }

    public abstract PieceType getPieceType();
    public abstract List<Move> getPseudoLegalMoves(ChessBoard board);
    public abstract int getMaterialValue();

    public List<Skill> getSkills() {
        return Collections.unmodifiableList(skills);
    }
}
```

> Potongan kode ini adalah ilustrasi struktur, bukan implementasi lengkap. Validasi langkah legal tetap dilakukan oleh `RuleEngine`, bukan oleh GUI.

---

# 5. Class Diagram

Diagram berikut menunjukkan struktur utama. Skill konkret dapat ditambahkan secara bertahap tanpa perlu mengubah struktur inti.

```mermaid
classDiagram
    direction TB

    class MainFrame {
      -GameController controller
      +showMainMenu()
      +renderState(snapshot)
      +showMessage(message)
    }
    class BoardPanel {
      +paintComponent(Graphics g)
      +handleSquareClick(Position p)
    }
    class SkillPanel {
      +renderSkills(List~SkillView~ skills)
      +onSkillSelected(skillId)
    }

    class GameController {
      -GameSession session
      -AIEngine aiEngine
      -GameRepository repository
      +submitMove(move)
      +activateSkill(skillId, target)
      +startNewMatch(config)
      +requestAiTurn()
      +finishMatch(result)
    }
    class GameSession {
      -GameState state
      -TurnManager turnManager
      +getSnapshot()
      +applyAction(action)
    }
    class GameState {
      -ChessBoard board
      -PlayerAgent whitePlayer
      -PlayerAgent blackPlayer
      -GameStatus status
      -long revision
      +copySnapshot()
    }
    class ChessBoard {
      -ChessPiece[][] squares
      +getPiece(position)
      +placePiece(piece, position)
      +removePiece(position)
    }
    class TurnManager {
      -PlayerColor activePlayer
      +getActivePlayer()
      +switchTurn()
    }

    class ChessPiece {
      <<abstract>>
      #String pieceId
      #PlayerColor owner
      #Position position
      #List~Skill~ skills
      +getPseudoLegalMoves(board)*
      +getMaterialValue()*
    }
    class Pawn
    class Knight
    class Rook
    class Minister
    class Queen
    class King

    class Skill {
      <<interface>>
      +canActivate(context) bool
      +activate(context) SkillResult
      +getRemainingCooldown() int
    }
    class AbstractCooldownSkill {
      <<abstract>>
      #int cooldownTurns
      #int remainingCooldown
      +canActivate(context) bool
      +onOwnerTurnPassed()
    }
    class DoubleMarchSkill
    class DoubleImpactSkill
    class PhantomBlinkSkill
    class BlessingSkill
    class RoyalAscensionSkill

    class PlayerAgent {
      <<interface>>
      +getDisplayName() String
      +isHuman() bool
    }
    class HumanAgent
    class AIPlayer
    class AIEngine {
      <<interface>>
      +chooseAction(snapshot) GameAction
    }
    class AlphaBetaAI {
      -int searchDepth
      +chooseAction(snapshot) GameAction
      +evaluate(state) int
    }

    class GameRepository {
      <<interface>>
      +saveMatch(matchRecord)
      +getLeaderboard(limit)
      +getPlayerStats(playerId)
    }
    class JdbcGameRepository

    MainFrame *-- BoardPanel
    MainFrame *-- SkillPanel
    MainFrame --> GameController
    GameController --> GameSession
    GameController --> AIEngine
    GameController --> GameRepository
    GameSession *-- GameState
    GameSession *-- TurnManager
    GameState *-- ChessBoard
    GameState --> PlayerAgent
    ChessBoard o-- ChessPiece

    ChessPiece <|-- Pawn
    ChessPiece <|-- Knight
    ChessPiece <|-- Rook
    ChessPiece <|-- Minister
    ChessPiece <|-- Queen
    ChessPiece <|-- King
    ChessPiece o-- Skill

    Skill <|.. AbstractCooldownSkill
    AbstractCooldownSkill <|-- DoubleMarchSkill
    AbstractCooldownSkill <|-- DoubleImpactSkill
    AbstractCooldownSkill <|-- PhantomBlinkSkill
    AbstractCooldownSkill <|-- BlessingSkill
    AbstractCooldownSkill <|-- RoyalAscensionSkill

    PlayerAgent <|.. HumanAgent
    PlayerAgent <|.. AIPlayer
    AIEngine <|.. AlphaBetaAI
    GameRepository <|.. JdbcGameRepository
    AIPlayer --> AIEngine
```

### Cara membaca diagram

- Panah segitiga kosong menunjukkan inheritance atau implementasi interface.
- Diamond hitam menunjukkan composition: bagian tersebut dimiliki oleh objek induknya.
- Diamond putih menunjukkan aggregation: objek memiliki atau menampung objek lain, tetapi siklus hidupnya tidak harus sama.
- `ChessPiece` tidak mengetahui Swing maupun JDBC.
- `GameController` menjadi penghubung antara input UI, game session, AI, dan repository.

---

# 6. Use Case Diagram

Aktor utama adalah pemain. Dalam Local PvP, terdapat dua pemain manusia yang berbagi satu perangkat. Dalam mode AI, AI menjadi lawan yang dikendalikan sistem.

```plantuml
@startuml
left to right direction
actor "Player 1" as P1
actor "Player 2" as P2
actor "AI Opponent" as AI

rectangle "Chess Legends: Beng Beng" {
  usecase "Start New Match" as UC1
  usecase "Choose Game Mode" as UC2
  usecase "Make Normal Move" as UC3
  usecase "Activate Piece Skill" as UC4
  usecase "View Skill Cooldown" as UC5
  usecase "View Turn / Board State" as UC6
  usecase "Pause / Resume Match" as UC7
  usecase "Finish Match" as UC8
  usecase "Save Match Result" as UC9
  usecase "View Leaderboard" as UC10
  usecase "View Player Statistics" as UC11
  usecase "View Match History" as UC12
  usecase "Calculate Best Action" as UC13
}

P1 --> UC1
P1 --> UC2
P1 --> UC3
P1 --> UC4
P1 --> UC5
P1 --> UC6
P1 --> UC7
P1 --> UC10
P1 --> UC11
P1 --> UC12

P2 --> UC3
P2 --> UC4
P2 --> UC5
P2 --> UC6
P2 --> UC7

AI --> UC13
UC13 ..> UC3 : returns selected action
UC8 ..> UC9 : <<include>>
UC4 ..> UC5 : <<include>>
UC1 ..> UC2 : <<include>>
@enduml
```

### Deskripsi use case penting

| Use case | Aktor | Hasil |
|---|---|---|
| Start New Match | Player | Membuat `GameSession` dan state papan baru |
| Choose Game Mode | Player | Memilih Local PvP atau Player vs AI |
| Make Normal Move | Player / AI | Engine memvalidasi dan menjalankan langkah normal |
| Activate Piece Skill | Player / AI | Engine memvalidasi syarat, target, dan cooldown skill |
| View Skill Cooldown | Player | Menampilkan skill yang tersedia atau sedang cooldown |
| Finish Match | System | Menentukan hasil dan memicu penyimpanan riwayat |
| View Leaderboard | Player | Mengambil peringkat pemain dari database |
| View Player Statistics | Player | Menampilkan jumlah match, win, loss, draw, dan statistik lain |

---

# 7. Database Design dan ERD

## 7.1 Pilihan Database

Gunakan **SQLite + JDBC**. SQLite cocok untuk aplikasi desktop satu perangkat karena database berupa file lokal dan tidak membutuhkan server database terpisah.

Untuk scope proyek ini, dua tabel inti sudah cukup:

1. `players`: profil dan ringkasan statistik pemain.
2. `match_history`: catatan pertandingan.

Leaderboard tidak perlu menjadi tabel tersendiri. Leaderboard dapat dihasilkan dengan query terhadap tabel `players`, diurutkan berdasarkan kemenangan atau rating points.

## 7.2 ERD

```mermaid
erDiagram
    PLAYERS ||--o{ MATCH_HISTORY : "plays as white"
    PLAYERS ||--o{ MATCH_HISTORY : "plays as black"

    PLAYERS {
      INTEGER player_id PK
      TEXT username UK
      TEXT created_at
      INTEGER games_played
      INTEGER wins
      INTEGER losses
      INTEGER draws
      INTEGER rating_points
    }

    MATCH_HISTORY {
      INTEGER match_id PK
      INTEGER white_player_id FK
      INTEGER black_player_id FK
      TEXT game_mode
      TEXT result
      TEXT started_at
      TEXT finished_at
      INTEGER duration_seconds
      INTEGER total_moves
      TEXT moves_record
    }
```

`white_player_id` atau `black_player_id` boleh bernilai `NULL` jika sisi tersebut dikendalikan oleh AI. Minimal satu sisi harus merujuk ke pemain manusia. Untuk Local PvP, kedua kolom berisi ID pemain.

## 7.3 Struktur Tabel

### `players`

| Kolom | Tipe | Keterangan |
|---|---|---|
| `player_id` | INTEGER, PK | ID pemain |
| `username` | TEXT, UNIQUE | Nama pemain lokal |
| `created_at` | TEXT | Waktu profil dibuat |
| `games_played` | INTEGER | Total pertandingan |
| `wins` | INTEGER | Total kemenangan |
| `losses` | INTEGER | Total kekalahan |
| `draws` | INTEGER | Total hasil seri |
| `rating_points` | INTEGER | Poin leaderboard sederhana |

### `match_history`

| Kolom | Tipe | Keterangan |
|---|---|---|
| `match_id` | INTEGER, PK | ID pertandingan |
| `white_player_id` | INTEGER, FK, nullable | Pemain pada sisi putih; `NULL` jika AI |
| `black_player_id` | INTEGER, FK, nullable | Pemain pada sisi hitam; `NULL` jika AI |
| `game_mode` | TEXT | `LOCAL_PVP` atau `VS_AI` |
| `result` | TEXT | `WHITE_WIN`, `BLACK_WIN`, atau `DRAW` |
| `started_at` | TEXT | Waktu pertandingan dimulai |
| `finished_at` | TEXT | Waktu pertandingan selesai |
| `duration_seconds` | INTEGER | Durasi pertandingan |
| `total_moves` | INTEGER | Jumlah aksi yang dijalankan |
| `moves_record` | TEXT | Catatan langkah untuk riwayat atau replay sederhana |

## 7.4 Kenapa Tidak Membuat Tabel Leaderboard?

Leaderboard adalah **hasil query**, bukan data yang perlu disimpan terpisah. Contoh:

```sql
SELECT
    username,
    games_played,
    wins,
    losses,
    draws,
    rating_points
FROM players
ORDER BY wins DESC, rating_points DESC, username ASC
LIMIT ?;
```

Dengan demikian, leaderboard selalu membaca statistik terbaru dan tidak membutuhkan sinkronisasi tabel tambahan.

## 7.5 Kapan Statistik Di-update?

Ketika pertandingan selesai:

1. Insert satu record ke `match_history`.
2. Update `games_played` untuk pemain manusia yang terlibat.
3. Update `wins`, `losses`, atau `draws` sesuai hasil.
4. Commit seluruh operasi dalam satu transaksi.

Jika salah satu langkah gagal, lakukan rollback agar riwayat dan statistik tidak berbeda.

## 7.6 Contoh Pola JDBC

```java
public void saveCompletedMatch(MatchRecord match) throws SQLException {
    String insertMatch = """
        INSERT INTO match_history
        (white_player_id, black_player_id, game_mode, result,
         started_at, finished_at, duration_seconds, total_moves, moves_record)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

    try (Connection connection = dataSource.getConnection()) {
        connection.setAutoCommit(false);

        try (PreparedStatement statement = connection.prepareStatement(insertMatch)) {
            // Bind seluruh nilai menggunakan setInt(), setString(), atau setNull().
            // Hindari menyusun SQL dengan string concatenation.
            bindMatch(statement, match);
            statement.executeUpdate();

            updateHumanPlayerStatistics(connection, match);
            connection.commit();
        } catch (SQLException exception) {
            connection.rollback();
            throw exception;
        }
    }
}
```

Gunakan `PreparedStatement`, `try-with-resources`, foreign key, dan transaksi. Jangan menahan koneksi database selama AI sedang berpikir.

---

# 8. AI Design: Expert Algorithm, Bukan Machine Learning

## 8.1 Konsep AI

AI pada proyek ini **tidak dilatih menggunakan dataset** dan tidak menggunakan neural network. AI menggunakan algoritma deterministik yang mengevaluasi kemungkinan langkah berdasarkan aturan permainan.

Rancangan yang disarankan:

**Tactical Rule Layer + Minimax + Alpha-Beta Pruning + Heuristic Evaluation**

Ini lebih tepat untuk permainan papan yang memiliki aturan eksplisit dan state yang dapat disimulasikan.

## 8.2 Alur Pengambilan Keputusan

```text
AI receives a snapshot of the board
              |
              v
Generate all legal actions
(normal moves + available skills)
              |
              v
Check immediate tactical conditions
              |
              +--> Can win immediately? Prioritize it
              +--> In check? Find legal escape
              +--> Can avoid forced loss? Prioritize defense
              |
              v
Minimax search with Alpha-Beta pruning
              |
              v
Evaluate resulting board states
              |
              v
Choose the action with the best score
              |
              v
Return selected action to GameController
```

## 8.3 Minimax dan Alpha-Beta Pruning

Minimax mengasumsikan kedua pihak akan berusaha memperoleh hasil terbaik untuk dirinya sendiri:

- AI memilih aksi yang memaksimalkan nilai posisi.
- Lawan diasumsikan memilih aksi yang meminimalkan nilai posisi AI.
- Pencarian dilakukan beberapa ply ke depan.
- Alpha-Beta Pruning memangkas cabang yang tidak mungkin mengubah keputusan akhir.

Untuk MVP, gunakan depth sekitar **2 sampai 3 ply**, lalu tambah sesuai performa. Jangan langsung mengejar depth besar karena skill dapat memperbanyak jumlah kemungkinan aksi.

## 8.4 Heuristic Evaluation

Contoh nilai material awal:

| Bidak | Nilai contoh |
|---|---:|
| Pawn | 100 |
| Knight | 320 |
| Menteri / Bishop | 330 |
| Rook | 500 |
| Queen | 900 |
| King | Sangat besar / kondisi menang-kalah |

Nilai akhir posisi dapat menghitung:

- **Material:** jumlah dan nilai bidak yang masih ada.
- **King Safety:** apakah Raja terancam atau terlindungi.
- **Mobility:** jumlah langkah legal yang tersedia.
- **Center Control:** penguasaan petak tengah.
- **Threats:** ancaman terhadap bidak lawan.
- **Promotion Threat:** peluang Pawn mencapai sisi promosi.
- **Skill Availability:** skill yang siap dipakai dan nilai taktisnya.
- **Cooldown Cost:** apakah memakai skill sekarang lebih baik daripada menyimpannya.

Contoh formula konseptual:

```text
Score = Material
      + Position
      + Mobility
      + KingSafety
      + TacticalThreats
      + SkillValue
```

Angka bobotnya perlu diuji lewat pertandingan otomatis dan playtest. AI tidak harus sempurna; yang penting keputusan konsisten, dapat dijelaskan, dan tidak menggunakan langkah ilegal.

## 8.5 AI State Machine

State machine mengatur kapan AI boleh berpikir dan kapan hasilnya boleh diterapkan.

```text
IDLE
  |
  | giliran AI dimulai
  v
THINKING
  |
  +--> hasil ditemukan --> ACTION_READY --> EXECUTING --> IDLE
  |
  +--> dibatalkan ------> CANCELLED ------> IDLE
  |
  +--> waktu habis ------> gunakan hasil pencarian terdalam terakhir
```

`AIState` dapat berupa enum:

```java
public enum AIState {
    IDLE,
    THINKING,
    ACTION_READY,
    EXECUTING,
    CANCELLED
}
```

## 8.6 Iterative Deepening

AI dapat mencari depth 1, lalu 2, lalu 3, dan seterusnya selama jatah waktu masih tersedia. Jika pencarian harus dihentikan, AI tetap memiliki hasil dari depth terakhir yang selesai.

Fitur ini membuat AI terasa sedang “berpikir”, tetapi perhitungan sebenarnya berjalan di background thread sehingga GUI tetap responsif.

---

# 9. Java AWT dan Swing: Khusus GUI

Semua penggunaan `java.awt` dan `javax.swing` dibatasi pada package `ui`.

## 9.1 Swing Components

| Komponen | Penggunaan |
|---|---|
| `JFrame` | Jendela utama aplikasi |
| `JPanel` | Container papan, sidebar, dan panel status |
| `JButton` | Tombol New Game, Undo, Pause, dan aktivasi skill |
| `JLabel` | Nama pemain, giliran aktif, status check, dan cooldown |
| `JMenuBar` | Menu permainan dan pengaturan |
| `JDialog` | Dialog konfigurasi pertandingan |
| `JOptionPane` | Konfirmasi keluar, hasil pertandingan, dan pesan kesalahan |
| `JTable` | Leaderboard atau riwayat pertandingan |
| `JComboBox` | Pemilihan mode atau tingkat kesulitan AI |
| `Timer` | Update tampilan jam atau animasi berkala di GUI |

## 9.2 AWT Components

| Komponen AWT | Penggunaan |
|---|---|
| `Graphics2D` | Menggambar petak papan, bidak, highlight, dan efek sederhana |
| `Color` | Warna papan, bidak, highlight, dan status |
| `Font` | Tipografi pada papan dan panel |
| `Dimension` | Ukuran komponen |
| `Point` | Koordinat pointer mouse |
| `MouseEvent` / `MouseAdapter` | Membaca klik petak pada papan |
| `ActionEvent` | Event dari kontrol GUI |

## 9.3 Custom Chessboard

Disarankan membuat `BoardPanel extends JPanel` dan menggambar papan melalui `paintComponent(Graphics g)`.

Tugas `BoardPanel` hanya:

- Menggambar 64 petak.
- Menggambar bidak berdasarkan snapshot dari game engine.
- Menggambar petak terpilih dan tujuan langkah legal.
- Menerjemahkan klik mouse menjadi `Position`.
- Mengirim input ke `GameController`.

**BoardPanel tidak boleh memutuskan apakah langkah itu legal.** Validasi tetap dilakukan oleh domain layer.

---

# 10. Multithreading dan Concurrency Design

Multithreading digunakan untuk mencegah operasi yang berat mengunci Event Dispatch Thread (EDT). Jangan membuat satu thread untuk setiap bidak.

## 10.1 Pembagian Thread

| Komponen | Thread / mekanisme | Tanggung jawab |
|---|---|---|
| Swing UI | Event Dispatch Thread (EDT) | Menerima input dan menggambar ulang GUI |
| Game command executor | `ExecutorService` single-thread | Menjalankan perintah permainan secara berurutan |
| AI worker | `ExecutorService` | Menjalankan pencarian Minimax di background |
| Database worker | `ExecutorService` single-thread | Menjalankan query dan penyimpanan tanpa memblokir UI |
| GUI clock | `javax.swing.Timer` | Memperbarui jam atau countdown pada EDT |
| Autosave / scheduled task (opsional) | `ScheduledExecutorService` | Menjalankan pekerjaan berkala di background jika dibutuhkan |

## 10.2 Kenapa Game Command Executor Single-Thread?

Semua aksi yang mengubah state permainan dikirim ke satu antrean dan diproses satu per satu. Dengan cara ini, dua aksi tidak dapat mengubah papan secara bersamaan.

Contohnya:

```text
UI click
   |
   v
Game command queue
   |
   +--> Validate move
   +--> Apply move
   +--> Update cooldown
   +--> Check game status
   +--> Change turn
   |
   v
Publish immutable snapshot to UI
```

Ini adalah bentuk **serialization of state changes**. Lebih aman daripada membiarkan banyak thread mengubah `ChessBoard` secara langsung.

## 10.3 Penggunaan Lock

Gunakan `ReentrantReadWriteLock` pada `GameState` apabila snapshot dapat dibaca dari beberapa thread sementara state juga dapat berubah.

- Read lock: mengambil snapshot untuk UI atau AI.
- Write lock: menerapkan langkah atau skill dan memperbarui revision.
- Setelah snapshot dibuat, AI bekerja pada salinan/immutable snapshot, bukan pada board hidup.
- Jangan menahan lock ketika Minimax sedang berjalan atau ketika JDBC melakukan query.

Contoh pola:

```java
private final ReentrantReadWriteLock stateLock =
        new ReentrantReadWriteLock();

public GameSnapshot createSnapshot() {
    stateLock.readLock().lock();
    try {
        return GameSnapshot.from(gameState);
    } finally {
        stateLock.readLock().unlock();
    }
}

public void applyAction(GameAction action) {
    stateLock.writeLock().lock();
    try {
        ruleEngine.validateAndApply(gameState, action);
        gameState.incrementRevision();
    } finally {
        stateLock.writeLock().unlock();
    }
}
```

Contoh ini mengasumsikan `GameSnapshot.from()` membuat salinan data yang aman untuk dibaca. Jangan hanya membungkus referensi board asli lalu menyebutnya immutable.

## 10.4 Penggunaan `synchronized`

Gunakan `synchronized` secara terbatas pada pengelola task AI, untuk memastikan hanya satu task berpikir yang aktif untuk satu pertandingan.

```java
public synchronized void cancelCurrentTask() {
    if (currentTask != null && !currentTask.isDone()) {
        currentTask.cancel(true);
    }
    currentTask = null;
}
```

Jangan menggunakan `synchronized` pada seluruh proses pencarian AI. Itu akan menahan thread lain terlalu lama.

## 10.5 Penggunaan Future dan Cancellation

Ketika AI mulai berpikir:

1. Ambil `GameSnapshot` beserta `revision` saat ini.
2. Submit pencarian AI ke `ExecutorService`.
3. Simpan `Future` agar proses dapat dibatalkan.
4. Saat hasil kembali, periksa apakah pertandingan masih aktif dan revision masih sesuai.
5. Jika state sudah berubah atau pertandingan dibatalkan, buang hasil AI yang sudah stale.
6. Jika valid, kirim aksi AI ke game command executor.

Pemeriksaan revision mencegah AI menerapkan langkah berdasarkan kondisi papan yang sudah tidak berlaku.

## 10.6 Timer

- Gunakan `javax.swing.Timer` untuk countdown atau refresh jam pada GUI. Event-nya berjalan di EDT, sehingga pekerjaan callback harus ringan.
- Gunakan `ScheduledExecutorService` hanya untuk tugas background berkala, misalnya autosave atau batas waktu proses tertentu.
- Cooldown skill **bukan timer real-time**. Cooldown berkurang ketika giliran pemilik bidak berlalu.

**Jangan menjalankan Minimax, SQL, atau `Thread.sleep()` pada EDT.**

## 10.7 Alur Thread Saat Pemain Melawan AI

```mermaid
sequenceDiagram
    actor Player
    participant UI as Swing EDT
    participant GC as GameController
    participant GE as Game Executor
    participant AI as AI Worker
    participant DB as DB Worker

    Player->>UI: Klik dan pilih langkah
    UI->>GC: submitMove(action)
    GC->>GE: enqueue action
    GE->>GE: Validate and apply action
    GE-->>GC: State snapshot + active player
    GC-->>UI: Render melalui EDT

    alt Giliran AI
        GC->>AI: submit(snapshot, revision)
        Note over AI: Minimax + Alpha-Beta berjalan di background
        AI-->>GC: Best action + source revision
        GC->>GE: enqueue AI action jika revision masih valid
        GE->>GE: Validate ulang dan apply action
        GE-->>UI: Publish snapshot melalui EDT
    end

    opt Match selesai
        GC->>DB: Simpan match dan update statistik
        DB-->>GC: Save result
        GC-->>UI: Tampilkan hasil dan leaderboard terbaru
    end
```

---

# 11. Struktur Folder yang Disarankan

```text
ChessLegendsBengBeng/
└── src/
    └── main/
        ├── java/
        │   └── bengbeng/
        │       ├── app/
        │       │   └── Main.java
        │       ├── ui/
        │       │   ├── MainFrame.java
        │       │   ├── BoardPanel.java
        │       │   ├── SkillPanel.java
        │       │   ├── StatusPanel.java
        │       │   ├── LeaderboardPanel.java
        │       │   └── dialogs/
        │       ├── controller/
        │       │   ├── GameController.java
        │       │   └── GameListener.java
        │       ├── domain/
        │       │   ├── model/
        │       │   │   ├── GameState.java
        │       │   │   ├── GameSession.java
        │       │   │   ├── ChessBoard.java
        │       │   │   ├── Position.java
        │       │   │   ├── Move.java
        │       │   │   └── pieces/
        │       │   ├── skills/
        │       │   │   ├── Skill.java
        │       │   │   ├── AbstractCooldownSkill.java
        │       │   │   └── concrete/
        │       │   ├── rules/
        │       │   │   ├── RuleEngine.java
        │       │   │   └── MoveValidator.java
        │       │   └── ai/
        │       │       ├── AIEngine.java
        │       │       ├── AlphaBetaAI.java
        │       │       ├── Evaluator.java
        │       │       └── AIState.java
        │       ├── infrastructure/
        │       │   └── persistence/
        │       │       ├── DatabaseManager.java
        │       │       ├── GameRepository.java
        │       │       └── JdbcGameRepository.java
        │       └── concurrency/
        │           ├── GameExecutor.java
        │           ├── AIExecutor.java
        │           └── PersistenceExecutor.java
        └── resources/
            ├── icons/
            └── database/
```

Nama package dan folder dapat disederhanakan sesuai kebutuhan. Prinsip utamanya: **UI, domain, dan persistence tetap terpisah.**

---

# 12. Batasan Scope dan Prioritas Implementasi

Agar proyek tetap selesai dalam waktu praktikum yang singkat, jangan menjadikan semua fitur sebagai syarat MVP.

## 12.1 MVP (Wajib Berfungsi)

- Board 8x8 dan bidak dapat digambar.
- Local PvP dengan pergantian giliran.
- Player vs AI.
- Langkah normal dan validasi dasar.
- Check dan checkmate.
- Skill, target skill, serta cooldown.
- AI Minimax sederhana dengan heuristic evaluation.
- Penyimpanan hasil match dan statistik pemain.
- Leaderboard.
- AI dan operasi database tidak membekukan GUI.

## 12.2 Fitur Tambahan Jika Waktu Memungkinkan

- Animasi perpindahan bidak.
- Replay dari `moves_record`.
- Undo / redo.
- Jam pertandingan.
- Efek suara.
- Pengaturan tingkat kesulitan AI.
- Transposition table untuk mempercepat AI.
- Castling dan en passant apabila belum tercakup pada implementasi awal.

## 12.3 Saran Pengendalian Scope

Implementasi aturan catur standar secara lengkap cukup kompleks. Kelompok harus memilih sejak awal:

- Menggunakan library chess Java untuk aturan standar, jika diperbolehkan dosen dan kompatibel dengan skill custom; atau
- Mengimplementasikan sendiri aturan dasar sebagai bagian utama praktikum.

Jangan menghabiskan sebagian besar waktu untuk animasi sebelum validasi langkah, pergantian giliran, dan kondisi check selesai. Bila membuat engine sendiri, prioritaskan aturan yang menjadi syarat penilaian dan dokumentasikan fitur standar yang belum didukung.

---

# 13. Rencana Pengerjaan 6 Hari

| Hari | Fokus | Target selesai |
|---|---|---|
| 1 | Desain domain dan OOP | Class inti, enum, board 8x8, struktur project |
| 2 | Game engine | Pergerakan bidak, validasi, turn manager, kondisi check dasar |
| 3 | GUI Swing/AWT | Main menu, board panel, klik bidak, highlight, Local PvP |
| 4 | Skill system | Interface skill, abstract cooldown, aktivasi skill, cooldown |
| 5 | AI dan concurrency | Minimax dasar, heuristic, AI worker, game executor |
| 6 | JDBC dan integrasi | SQLite, statistik, leaderboard, test, bug fixing, demo |

Jika implementasi aturan standar lebih kompleks dari perkiraan, sederhanakan skill dan tampilan terlebih dahulu. Jangan mengorbankan konsistensi game state atau validasi langkah.

---

# 14. Rencana Pengujian

| Area | Skenario uji | Hasil yang diharapkan |
|---|---|---|
| Turn system | Pemain 1 melakukan langkah legal | Giliran berpindah ke Pemain 2 |
| Turn system | Pemain mencoba bergerak dua kali tanpa bonus action | Aksi kedua ditolak |
| Move validation | Pemain memilih langkah ilegal | Board tidak berubah dan pesan ditampilkan |
| King safety | Pemain mencoba mengakhiri aksi dengan Raja tetap dalam check | Aksi ditolak |
| Skill | Skill masih cooldown | Aktivasi ditolak |
| Skill | Skill memenuhi syarat | Efek diterapkan tepat satu kali |
| Skill | Skill menghabiskan giliran | Turn berpindah setelah skill selesai |
| AI | AI mendapat giliran | UI tetap responsif dan AI mengembalikan aksi legal |
| AI cancellation | Match di-reset saat AI berpikir | Hasil AI lama tidak diterapkan |
| JDBC | Match selesai | Riwayat dan statistik tersimpan |
| JDBC transaction | Penyimpanan gagal di tengah transaksi | Perubahan di-rollback |
| Local PvP | Dua pemain bermain pada perangkat yang sama | Satu board digunakan dan giliran bergantian |
| GUI | Pemain melakukan banyak klik cepat | Tidak terjadi perubahan state ganda atau crash |

---

# 15. Risiko Teknis dan Mitigasi

| Risiko | Dampak | Mitigasi |
|---|---|---|
| Skill terlalu kuat atau ambigu | Permainan tidak seimbang | Definisikan target, durasi, cooldown, dan counter sebelum coding |
| AI terlalu lambat | UI terasa hang | AI berjalan di worker thread, gunakan depth terbatas dan alpha-beta pruning |
| AI mengirim aksi dari state lama | Board dapat rusak | Sertakan revision pada snapshot dan validasi ulang sebelum commit |
| GUI bercampur dengan logic | Sulit diuji dan dikembangkan | Semua aturan dipusatkan di domain layer |
| Database mengunci UI | Aplikasi terasa freeze | Jalankan JDBC pada persistence executor |
| Race condition pada board | State tidak konsisten | Serialisasi perubahan state dan gunakan lock pada akses bersama |
| Scope terlalu besar | Proyek tidak selesai | Prioritaskan MVP dan tunda fitur dekoratif |
| Istilah Menteri/Ratu tidak konsisten | Salah desain bidak | Sepakati terminologi sebelum membuat class dan skill |

---

# 16. Skenario Demo Presentasi

1. Jalankan aplikasi dan tampilkan menu utama.
2. Pilih **Local PvP**.
3. Masukkan nama dua pemain.
4. Tunjukkan bahwa Pemain 1 dan Pemain 2 bermain pada board yang sama secara bergantian.
5. Pilih bidak Pawn dan tampilkan skill Double March beserta cooldown.
6. Gunakan satu skill dan tunjukkan perubahan state serta pergantian giliran.
7. Mulai pertandingan kedua dengan mode **Player vs AI**.
8. Lakukan satu langkah dan tunjukkan indikator “AI Thinking”. GUI tetap dapat merender dan menerima input yang tidak mengubah pertandingan.
9. Tunjukkan AI memilih langkah legal.
10. Akhiri pertandingan, lalu buka leaderboard dan statistik.
11. Jelaskan secara singkat class diagram, interface/abstract class, JDBC transaction, serta pembagian thread.

---

# 17. Kesimpulan Proposal

**Chess Legends: Beng Beng** merupakan proyek desktop Java yang menggabungkan permainan strategi dengan penerapan konsep OOP dan concurrency.

Desain teknis utamanya adalah:

- `ChessPiece` dan `AbstractCooldownSkill` sebagai abstract classes.
- `Skill`, `AIEngine`, `PlayerAgent`, dan `GameRepository` sebagai interfaces.
- Skill dipasang pada bidak melalui composition.
- Swing dan AWT hanya digunakan pada presentation layer.
- JDBC + SQLite menyimpan dua entitas inti: pemain dan riwayat pertandingan.
- Leaderboard dihitung melalui query, bukan tabel terpisah.
- AI menggunakan aturan taktis, Minimax, Alpha-Beta Pruning, dan heuristic evaluation, bukan machine learning.
- AI dan database dijalankan secara asynchronous agar GUI tetap responsif.
- Local PvP menggunakan satu board dan satu game state dengan pergantian giliran.

Dengan pembatasan scope yang tepat, proyek ini dapat menunjukkan pemahaman Java tingkat lanjut tanpa harus membangun sistem yang terlalu besar untuk praktikum.

---

## Keputusan yang Harus Disepakati Sebelum Coding

1. **Terminologi bidak:** apakah Menteri adalah bidak diagonal/Bishop yang berbeda dari Ratu, atau Menteri dan Ratu sebenarnya satu jenis bidak?
2. **Aturan catur standar:** apakah castling dan en passant harus tersedia pada versi pertama?
3. **Aturan skill:** apakah skill hanya menambah aksi khusus, atau boleh menggantikan gerakan normal?
4. **Cooldown:** jumlah cooldown final untuk setiap skill dan apakah dihitung pada setiap giliran pemilik.
5. **AI scope:** target awal depth 2–3 ply dengan waktu berpikir yang dibatasi.

**Rekomendasi:** kunci lima keputusan ini sebelum implementasi. Setelah itu, class diagram dan struktur database dapat dijadikan kontrak kerja tim.
