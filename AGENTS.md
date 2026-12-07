# AGENTS.md: System Architecture and Engineering Contract

This document is the authoritative technical reference for AI agents and contributors working on Chess Legends: Beng Beng, a turn-based tactical chess parody of *Mobile Legends: Bang Bang* built for a Java Object-Oriented Programming practicum.

Read and follow every constraint in this file before planning, generating, refactoring, or reviewing code and documentation.

## 1. Hard Technology Constraints

### 1.1 Permitted Stack
- Language: Java (JDK 17+ recommended for text blocks and records).
- GUI: `java.awt.*` and `javax.swing.*` exclusively.
- Concurrency: Core Java threads (`java.lang.Thread`, `java.lang.Runnable`, `synchronized`, `volatile`, `Object.wait`/`notifyAll`, and `javax.swing.SwingUtilities.invokeLater`).
- Database and Driver: MariaDB / MySQL accessed strictly through raw JDBC (`java.sql.*`) using the official MariaDB Connector/J driver (`org.mariadb.jdbc.Driver`, URL scheme `jdbc:mariadb://`).
- Data Access Architecture: Data Access Object (DAO) pattern over a Third Normal Form (3NF) relational schema.
- Standard Library Utilities: `java.util.*`, `java.time.*`, `java.io.*`, `java.nio.*`, and `java.security.MessageDigest` (for SHA-256 4-digit PIN hashing).

### 1.2 Forbidden Dependencies
- Do not use SQLite or file-embedded databases.
- Do not add connection pool libraries (HikariCP, Apache DBCP, c3p0) or ORM frameworks (Hibernate, JPA, MyBatis).
- Do not use external chess rule or move-generation libraries (`chesslib`, `jcpi`, Stockfish). All board representation and move validation must be written in pure Java inside `domain`.
- Do not use JavaFX, SWT, or third-party Swing look-and-feel JARs unless explicitly approved.
- Do not use machine learning libraries.
- Do not put emojis in any Markdown documentation, SQL scripts, source comments, or Javadoc.

## 2. Coding and Documentation Standards

1. Java Identifier Naming (Group Practicum Standard):
   - Classes, Abstract Classes, Interfaces, Enums: `PascalCase` (e.g., `ChessPiece`, `AbstractCooldownSkill`, `MatchClockThread`, `PlayerDao`, `JdbcPlayerDao`).
   - Methods, Fields, Parameters, Local Variables: `camelCase` (e.g., `currentPly`, `expiresAtPly`, `remainingTimeMs`, `generateAllLegalActions`).
   - Enum Values and `static final` Constants: `UPPER_SNAKE_CASE` (e.g., `SHIELDED`, `FLASH`, `MYTHICAL_BENG_BENG`, `INITIAL_ELO`).
   - MariaDB Tables, Views, and Columns: `snake_case` (e.g., `players`, `time_controls`, `matches`, `match_moves`, `v_leaderboard`).
2. Flat Logic (Anti-Deep-Nesting):
   - Prefer guard clauses and early `return` or `continue` statements over nested `if-else` blocks.
   - Keep indentation shallow and state transitions deterministic.
3. Clean Documentation Style (Minimal Formatting and Humanizer Indonesia Rules):
   - Avoid visual noise: do not scatter mid-sentence bolding, decorative blockquotes, horizontal rule dividers (`---`), or backticks around plain numbers (`4`, `10:00`, `1200`). Reserve backticks strictly for code identifiers, SQL identifiers, and file paths.
   - For Indonesian prose (`Chess_Legends_Brief_Blueprint.md` and reports), follow `adhiprib/humanizer-indonesia` conventions: zero em dashes or en dashes in prose, zero `di mana`/`yang mana` as relative pronouns, zero anticipatory negations (*bukan sekadar X, melainkan Y*), zero light-verb nominalizations (*melakukan validasi*), zero software personification, number all tables (`Tabel 1`, `Tabel 2`, ...) and cite them by number, and prefer cohesive paragraphs over fragmented bullet lists.
4. Reference Files:
   - Primary concise specification: `Chess_Legends_Brief_Blueprint.md`
   - Legacy initial draft: `Chess_Legends_Beng_Beng_Blueprint.md`
   - 3NF MariaDB DDL script: `database/schema.sql`
   - Default JDBC properties: `database/db.properties` (local overrides go in untracked `db.local.properties`)

## 3. Four-Layer Architecture and DAO Pattern

```text
ui (Swing + AWT)
  |
  v
controller + concurrency (GameController, MatchClockThread, AiWorkerThread, DbWorkerThread)
  |
  +---> domain (GameSession, GameState, ChessBoard, ChessPiece, Skill, StatusEffect, RuleEngine, AlphaBetaAi)
  |
  +---> infrastructure.dao (MariaDbConnectionFactory, PinHasher, MatchPersistenceService, *Dao interfaces, Jdbc*Dao impls, entities)
```

### Mandatory Layer Rules
- `chesslegends.domain`:
  - Must have zero imports from `javax.swing.*`, `java.awt.*`, or `java.sql.*`.
  - Every mutable domain state object (`GameState`, `ChessBoard`, `ChessPiece`, `Skill`, `StatusEffect`) must implement deterministic deep copying (`deepCopy()`) so `AlphaBetaAi` and UI `GameSnapshot` readers never share mutable references with the live board.
- `chesslegends.ui`:
  - Renders immutable `GameSnapshot` instances and forwards user gestures (`Position` clicks, skill activations, lobby inputs) to `GameController`.
  - Must never determine move legality, decrement cooldowns directly, or execute SQL queries.
- `chesslegends.infrastructure.dao`:
  - Implements the DAO pattern with dedicated interfaces and JDBC implementations per 3NF table:
    - `PlayerDao` and `JdbcPlayerDao` (`insert`, `findById`, `findByUsername`, `updateElo(Connection, ...)`, `findLeaderboard(int limit)` querying `v_leaderboard`)
    - `TimeControlDao` and `JdbcTimeControlDao` (`findAll`, `findByCode`)
    - `MatchDao` and `JdbcMatchDao` (`insert(Connection, MatchEntity)` returning generated `match_id`, `findRecent`, `findByPlayerId`)
    - `MatchMoveDao` and `JdbcMatchMoveDao` (`insertBatch(Connection, long matchId, List<MatchMoveEntity>)` using `PreparedStatement.addBatch()`, `findByMatchId`)
  - `MariaDbConnectionFactory` encapsulates `DriverManager.getConnection(...)` using `database/db.properties` overlaid by `db.local.properties`.
  - `MatchPersistenceService` coordinates multi-DAO post-match writes inside a single JDBC transaction (`setAutoCommit(false)`, `commit()`, and `rollback()` on `SQLException`).

## 4. Deterministic Gameplay, Status Effect, and Skill Laws

### 4.1 Turn Lifecycle and King-Safety Supremacy
1. One Turn = One `GameAction`: A player's turn executes either one `NormalMove` or one `SkillAction`. No skill grants extra chained turns.
2. Opening Skill Warmup (`currentPly >= 6`): All `SkillAction`s remain locked during the first 6 plies (`currentPly < 6`, i.e., White Moves 1..3 and Black Moves 1..3) so both sides complete standard opening development first.
3. King-Safety Supremacy: Before committing any `GameAction`, `RuleEngine` simulates the action on a cloned `GameState`. If the acting player's `King` is attacked after the simulated action, the action is illegal and rejected.
4. Start-of-Turn Cooldown Tick:
   - Casting a skill sets `remainingCooldown = cooldownTurns`.
   - At the start of the active player's turn, every friendly piece with `remainingCooldown > 0` decrements `remainingCooldown` by 1.
5. End-of-Turn Ply Advancement and Status Sweep:
   - `currentPly` begins at 0 when a match starts.
   - Immediately after a valid `GameAction` resolves, increment `currentPly` by 1, remove all status effects with `status.getExpiresAtPly() <= currentPly`, tick start-of-turn cooldowns for the newly active player, and evaluate terminal match outcomes (`CHECKMATE`, `STALEMATE`, `INSUFFICIENT_MATERIAL`, `FIFTY_MOVE_RULE`).

### 4.2 Status Effect Rules (`StatusType`)
`SHIELDED` sets `expiresAtPly = state.getCurrentPly() + 2` (1 opponent turn), whereas `IMMUNE`, `ROOTED`, and `SILENCED` set `expiresAtPly = state.getCurrentPly() + 4` (2 opponent turns) so crowd-control skills enable follow-up play and `PurifySkill` / `RoyalSanctuarySkill` carry meaningful cleansing value. Re-applying an existing `StatusType` on the same piece updates `expiresAtPly = Math.max(existing, incoming)`.

| `StatusType` | Type | Duration | Legal Targets | Exact Rule |
|---|---|---|---|---|
| `SHIELDED` | Buff | 2 plies | Non-King pieces only | Cannot be captured by normal moves; immune to enemy skills (`ROOTED`, `SILENCED`). Still projects normal attack lines. |
| `IMMUNE` | Buff | 4 plies | Any piece (including `King`) | Immune to enemy skills (`ROOTED`, `SILENCED`), but can still be captured by normal chess moves. |
| `ROOTED` | Debuff | 4 plies | Non-King pieces only | Cannot execute `NormalMove` or movement skills (`DoubleMarchSkill`, `FlickerNovaSkill`). Still projects geometric attack lines for enemy King-safety check detection. |
| `SILENCED` | Debuff | 4 plies | Any piece (including `King`) | Cannot activate skills, except King's `RoyalSanctuarySkill` (Unstoppable). Normal chess moves remain legal. |

### 4.3 Six Signature Skills (1 per Piece Type, Unlocked at `currentPly >= 6`)

| `PieceType` | Role | Skill Class | Cooldown | Exact Mechanics |
|---|---|---|---|---|
| `PAWN` | Minion | `DoubleMarchSkill` | 4 | Requires `currentPly >= 6`, caster on own half of board (ranks 2..4 for White, ranks 7..5 for Black), and not `ROOTED`/`SILENCED`. Moves 2 empty squares straight forward (both intermediate and target squares must be empty; no capture; cannot reach promotion rank directly). |
| `KNIGHT` | Assassin | `ShadowPinSkill` | 5 | Requires `currentPly >= 6`, caster not `SILENCED` (usable while `ROOTED`). Targets 1 enemy non-King piece at Knight L-jump offset that is not `SHIELDED`/`IMMUNE`. Applies `ROOTED` (4 plies). Knight does not move. |
| `BISHOP` | Support | `PurifySkill` | 4 | Requires `currentPly >= 6`, caster not `SILENCED`. Targets self or 1 allied piece (including `King`) within Chebyshev distance <= 2. Removes `ROOTED` and `SILENCED`, then applies `IMMUNE` (4 plies). |
| `ROOK` | Tank | `AegisFortifySkill` | 5 | Requires `currentPly >= 6`, caster not `SILENCED`. Self-target. Applies `SHIELDED` (2 plies) to self without moving. |
| `QUEEN` | Mage | `FlickerNovaSkill` | 6 | Requires `currentPly >= 6`, caster not `ROOTED`/`SILENCED`. Teleports Queen to 1 empty square within Chebyshev distance <= 2 that does not directly put the enemy `King` in Check (may pass over pieces; no capture), then applies `SILENCED` (4 plies) to all enemy pieces within Chebyshev distance <= 1 of the landing square unless `SHIELDED`/`IMMUNE`. |
| `KING` | Lord | `RoyalSanctuarySkill` | 1x match | Requires `currentPly >= 6`. Unstoppable (usable even while `SILENCED` if `chargesRemaining == 1`). King does not move (illegal while in Check because King remains in Check). Removes `ROOTED`/`SILENCED` and applies `IMMUNE` (4 plies) to King and all friendly pieces within Chebyshev distance <= 1. |

### 4.4 Standard Chess Rules Contract
- Supported: 8x8 board, standard movement and capture geometry, Check, Checkmate (0 legal `GameAction`s while in Check), Castling (`!king.hasMoved && !rook.hasMoved && !rook.hasStatus(ROOTED)`, clear path, King not in Check and not crossing or landing on attacked squares), Auto-Promotion to `Queen` on final rank, Stalemate (0 legal `GameAction`s while not in Check), Insufficient Material (`K vs K`, `K+B vs K`, `K+N vs K`), and 50-Move Rule (100 consecutive plies with no capture and no `Pawn` movement).
- Excluded: En Passant and under-promotion dialogs.

## 5. Time Controls, Clocks, AI Budgets, and UI Rules

### 5.1 Sudden-Death Time Controls (`TimeControl`)
No increment is added after moves:
- `NORMAL`: `600_000 ms` (10:00) per side | AI think budget: `Math.min(2000L, aiRemainingMs / 10)`
- `BLITZ`: `180_000 ms` (03:00) per side | AI think budget: `Math.min(900L, aiRemainingMs / 10)`
- `FLASH`: `60_000 ms` (01:00) per side | AI think budget: `Math.min(250L, aiRemainingMs / 10)`

Enforce a floor of `50 ms` on the AI budget so Iterative Deepening always completes at least `depth = 1` before `remainingTimeMs` reaches 0.

### 5.2 Clock Precision and Anti-Popup Rule
- Measure elapsed time using `System.nanoTime()` deltas inside `MatchClockThread` sleeping ~100 ms per iteration. Never decrement `1000 ms` blindly on a `javax.swing.Timer` tick.
- Format clocks as `mm:ss`, switching to tenths (`00:09.4`) when `remainingTimeMs < 10_000` in `BLITZ` and `FLASH`.
- Never display modal `JOptionPane` dialogs while a match clock is running. Route all skill notices, check warnings, and rejected-action messages to the inline `BattleLogPanel`.

## 6. Concurrency Contract (4 Threads Total)

1. Swing EDT: All widget mutations and repaints. Must never block on `AlphaBetaAi` or `DriverManager.getConnection`.
2. `MatchClockThread`: Single daemon `Thread` per active session. Calls `session.tickClockSynchronized(deltaMs)` and schedules UI label updates via `SwingUtilities.invokeLater`. Stops immediately on terminal match state or pause.
3. `AiWorkerThread`: Spawned per AI turn with `(GameState snapshotCopy, long expectedRevision, long budgetMs)`. Checks `volatile boolean cancelled` and `System.nanoTime() >= deadlineNs` inside recursive Alpha-Beta nodes. Commits via `session.applyActionSynchronized(bestAction, expectedRevision)`; stale revisions are discarded.
4. `DbWorkerThread`: Spawns a worker `Thread` for each DAO / persistence service call, opening and closing its `Connection` inside `try-with-resources`, then marshaling results onto the EDT via `SwingUtilities.invokeLater`.

## 7. 3NF MariaDB Schema, Lobby Auth, and ELO Rules

### 7.1 Third Normal Form (3NF) Schema Invariants
Maintain strict 3NF across the four base tables in `database/schema.sql`:
- `players(player_id, username, pin_hash, elo_rating, created_at)`: Do not add `games_played`, `wins`, `losses`, `draws`, or `rank_tier` columns to `players`; aggregate W/L/D counts via `v_leaderboard` and derive `RankTier` in Java.
- `time_controls(time_control_code, initial_time_ms, ai_max_think_ms)`: Holds mode clock parameters once instead of repeating them in `matches`.
- `matches(match_id, white_player_id, black_player_id, time_control_code, ai_difficulty, winner_color, end_reason, white_elo_delta, black_elo_delta, started_at, finished_at)`: Do not add `moves_record` (violates 1NF), `duration_seconds` (derived from timestamps), `total_plies` (derived from `match_moves`), or `opponent_mode` (`ai_difficulty IS NULL` uniquely identifies Local PvP). `winner_color IS NULL` represents a Draw.
- `match_moves(match_id, ply_number, piece_type, action_type, from_square, to_square, captured_piece)`: Composite PK `(match_id, ply_number)`. Do not add `actor_color` (partial dependency on `ply_number` parity, violating 2NF) or `skill_code` (transitive dependency `skill_code -> piece_type` and `skill_code -> action_type`, violating 3NF).

### 7.2 Lobby Authentication, Offline Fallback, and ELO
- If MariaDB is unreachable, catch `SQLException`, surface a non-fatal offline status indicator, and allow `Guest (Unranked)` play.
- Players register with `username` (3..32 chars, unique) + 4-digit numeric PIN hashed via `SHA-256` (`java.security.MessageDigest`) to 64 lowercase hex characters.
- Ranked matches occur only when all human seats are authenticated as distinct registered players:
  - Local PvP (`ai_difficulty == null`): White and Black are distinct registered accounts (`K = 32`).
  - Vs AI (`ai_difficulty != null`): Human seat is a registered account (`K = 16`, against virtual AI ELO: `EASY = 900`, `MEDIUM = 1200`, `HARD = 1500`).
- Starting ELO is `1200` with a floor of `100`:
  - `expectedA = 1.0 / (1.0 + Math.pow(10.0, (ratingB - ratingA) / 400.0))`
  - `deltaA = (int) Math.round(kFactor * (actualScoreA - expectedA))`
- Derived `RankTier` brackets: `< 1000` `WARRIOR`, `1000..1199` `ELITE`, `1200..1399` `MASTER`, `1400..1599` `GRANDMASTER`, `1600..1799` `EPIC`, `1800..1999` `LEGEND`, `>= 2000` `MYTHICAL_BENG_BENG`.
