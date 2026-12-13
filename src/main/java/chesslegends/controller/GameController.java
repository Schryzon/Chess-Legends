package chesslegends.controller;

import chesslegends.concurrency.AiActionSolver;
import chesslegends.concurrency.AiWorkerThread;
import chesslegends.concurrency.DbWorkerThread;
import chesslegends.concurrency.MatchClockThread;
import chesslegends.domain.ai.AlphaBetaAi;
import chesslegends.domain.model.GameSession;
import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.actions.GameAction;
import chesslegends.domain.model.enums.AiDifficulty;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.TimeControl;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.rules.EloOutcome;
import chesslegends.infrastructure.dao.JdbcPlayerDao;
import chesslegends.infrastructure.dao.MariaDbConnectionFactory;
import chesslegends.infrastructure.dao.PinHasher;
import chesslegends.infrastructure.dao.PlayerDao;
import chesslegends.infrastructure.dao.entity.LeaderboardEntry;
import chesslegends.infrastructure.dao.entity.PlayerEntity;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class GameController {

    private final MariaDbConnectionFactory connectionFactory;
    private final PlayerDao playerDao;
    private final MatchRecorder matchRecorder;

    private GameSessionListener listener;
    private MatchConfig currentConfig;
    private GameSession currentSession;
    private MatchClockThread clockThread;
    private AiWorkerThread aiWorkerThread;
    private AiActionSolver aiSolver;

    private volatile AiDifficulty liveAiDifficulty = AiDifficulty.MEDIUM;
    private volatile boolean databaseOnline;
    private volatile boolean terminalHandled;

    public GameController() {
        this(createSafeConnectionFactory());
    }

    public GameController(MariaDbConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
        this.playerDao = connectionFactory == null ? null : new JdbcPlayerDao(connectionFactory);
        this.matchRecorder = connectionFactory == null ? null : new MatchRecorder(connectionFactory);
        this.aiSolver = this::solveWithAlphaBetaAi;
    }

    public void setListener(GameSessionListener listener) {
        this.listener = listener;
    }

    public void setAiSolver(AiActionSolver aiSolver) {
        this.aiSolver = Objects.requireNonNull(aiSolver, "aiSolver must not be null");
    }

    public boolean isDatabaseOnline() {
        return databaseOnline;
    }

    public MatchConfig getCurrentConfig() {
        return currentConfig;
    }

    public EloOutcome getRankedEloOutcome(GameSnapshot finalSnapshot) {
        if (currentConfig == null
                || finalSnapshot == null
                || !currentConfig.isRankedMatch(databaseOnline)) {
            return null;
        }
        return MatchRecorder.calculateEloOutcome(currentConfig, finalSnapshot.getStatus());
    }

    public AiDifficulty getLiveAiDifficulty() {
        return liveAiDifficulty;
    }

    public void setLiveAiDifficulty(AiDifficulty difficulty) {
        if (difficulty == null) {
            return;
        }
        this.liveAiDifficulty = difficulty;
        if (currentConfig != null && currentConfig.isVsAi()) {
            PlayerSeat nextWhite = currentConfig.whiteSeat().ai()
                    ? PlayerSeat.ai(PlayerColor.WHITE, difficulty)
                    : currentConfig.whiteSeat();
            PlayerSeat nextBlack = currentConfig.blackSeat().ai()
                    ? PlayerSeat.ai(PlayerColor.BLACK, difficulty)
                    : currentConfig.blackSeat();
            this.currentConfig = new MatchConfig(
                    currentConfig.timeControl(),
                    difficulty,
                    nextWhite,
                    nextBlack);
            notifyBattleLog("AI difficulty set to " + difficulty.name()
                    + " (max depth " + difficulty.getMaxDepth() + ").");
        }
    }

    public void startQuickMatch(boolean vsAi, AiDifficulty difficulty, TimeControl timeControl) {
        TimeControl chosenClock = timeControl == null ? TimeControl.NORMAL : timeControl;
        AiDifficulty chosenDifficulty = difficulty == null ? liveAiDifficulty : difficulty;
        PlayerSeat whiteSeat = (currentConfig != null && currentConfig.whiteSeat().isRegisteredHuman())
                ? currentConfig.whiteSeat()
                : PlayerSeat.guest(PlayerColor.WHITE);
        PlayerSeat blackSeat;
        if (vsAi) {
            blackSeat = PlayerSeat.ai(PlayerColor.BLACK, chosenDifficulty);
        } else if (currentConfig != null && !currentConfig.isVsAi() && currentConfig.blackSeat().isRegisteredHuman()) {
            blackSeat = currentConfig.blackSeat();
        } else {
            blackSeat = PlayerSeat.guest(PlayerColor.BLACK);
        }
        startMatch(new MatchConfig(chosenClock, vsAi ? chosenDifficulty : null, whiteSeat, blackSeat));
    }

    public void checkDatabaseAvailabilityAsync() {
        checkDatabaseAvailabilityAsync(null);
    }

    public void checkDatabaseAvailabilityAsync(Consumer<Boolean> onComplete) {
        if (connectionFactory == null) {
            databaseOnline = false;
            notifyDatabaseStatus(false, "Database config missing - Guest (Unranked) mode");
            if (onComplete != null) {
                onComplete.accept(false);
            }
            return;
        }
        DbWorkerThread.runAsync(
                "check-db",
                connectionFactory::isAvailable,
                available -> {
                    databaseOnline = Boolean.TRUE.equals(available);
                    if (databaseOnline) {
                        notifyDatabaseStatus(true, "MariaDB connected (Ranked ready)");
                    } else {
                        notifyDatabaseStatus(false, "MariaDB offline - Guest (Unranked) mode");
                    }
                    if (onComplete != null) {
                        onComplete.accept(databaseOnline);
                    }
                },
                err -> {
                    databaseOnline = false;
                    notifyDatabaseStatus(false, "MariaDB offline - Guest (Unranked) mode");
                    if (onComplete != null) {
                        onComplete.accept(false);
                    }
                });
    }

    public void startMatch(MatchConfig config) {
        Objects.requireNonNull(config, "config must not be null");
        stopActiveWorkers();

        this.currentConfig = config;
        if (config.isVsAi()) {
            this.liveAiDifficulty = config.aiDifficulty();
        }
        this.currentSession = new GameSession(config.timeControl(), config.aiDifficulty());
        this.terminalHandled = false;

        GameSnapshot initial = currentSession.createSnapshotSynchronized();
        if (listener != null) {
            listener.onMatchStarted(config, initial);
            listener.onClockUpdated(
                    initial.getWhiteTimeMs(),
                    initial.getBlackTimeMs(),
                    initial.getTimeControl(),
                    initial.getActiveColor());
            String modeLabel = config.isVsAi()
                    ? "Vs AI (" + config.aiDifficulty().name() + ")"
                    : "Local PvP";
            String rankedLabel = config.isRankedMatch(databaseOnline) ? "Ranked" : "Unranked";
            listener.onBattleLog("Match started: " + modeLabel + " | " + config.timeControl().name() + " | " + rankedLabel);
            listener.onBattleLog("White: " + config.whiteSeat().getDisplayName()
                    + " vs Black: " + config.blackSeat().getDisplayName());
        }

        clockThread = new MatchClockThread(
                currentSession,
                this::handleClockTickOnEdt,
                this::handleTimeoutOnEdt);
        clockThread.start();

        if (config.isAiTurn(initial.getActiveColor())) {
            launchAiTurn(initial);
        }
    }

    public GameSnapshot getCurrentSnapshot() {
        if (currentSession == null) {
            return null;
        }
        return currentSession.createSnapshotSynchronized();
    }

    public List<GameAction> getLegalActionsForPiece(Position position) {
        if (currentSession == null || position == null) {
            return Collections.emptyList();
        }
        return currentSession.getLegalActionsForPieceSynchronized(position);
    }

    public boolean isHumanTurn() {
        if (currentSession == null || currentConfig == null) {
            return false;
        }
        GameSnapshot snapshot = currentSession.createSnapshotSynchronized();
        if (snapshot.getStatus() != MatchStatus.IN_PROGRESS) {
            return false;
        }
        return !currentConfig.isAiTurn(snapshot.getActiveColor());
    }

    public void submitHumanAction(GameAction action) {
        if (currentSession == null || currentConfig == null) {
            return;
        }
        if (action == null) {
            return;
        }
        GameSnapshot before = currentSession.createSnapshotSynchronized();
        if (before.getStatus() != MatchStatus.IN_PROGRESS) {
            notifyBattleLog("Match is not active (" + before.getStatus() + ").");
            return;
        }
        if (currentConfig.isAiTurn(before.getActiveColor())) {
            notifyBattleLog("Wait for the AI turn to finish.");
            return;
        }

        long expectedRevision = before.getRevision();
        boolean applied;
        try {
            applied = currentSession.applyActionSynchronized(action, expectedRevision);
        } catch (UnsupportedOperationException ex) {
            notifyBattleLog("Skill execution is not yet enabled in RuleEngine.");
            return;
        }

        if (!applied) {
            notifyBattleLog("Illegal move or stale turn state: "
                    + action.getFrom().toAlgebraic() + " -> " + action.getTo().toAlgebraic());
            return;
        }

        GameSnapshot after = currentSession.createSnapshotSynchronized();
        handlePostActionOnEdt(after);
    }

    public void togglePause() {
        if (currentSession == null) {
            return;
        }
        GameSnapshot snapshot = currentSession.createSnapshotSynchronized();
        if (snapshot.getStatus().isTerminal()) {
            return;
        }
        boolean changed;
        if (snapshot.getStatus() == MatchStatus.IN_PROGRESS) {
            cancelAiWorker();
            changed = currentSession.pauseSynchronized();
        } else {
            changed = currentSession.resumeSynchronized();
        }
        if (!changed) {
            return;
        }
        GameSnapshot updated = currentSession.createSnapshotSynchronized();
        if (listener != null) {
            listener.onSnapshotUpdated(updated);
            listener.onBattleLog(updated.getLastEventSummary());
        }
        if (updated.getStatus() == MatchStatus.IN_PROGRESS
                && currentConfig != null
                && currentConfig.isAiTurn(updated.getActiveColor())) {
            launchAiTurn(updated);
        }
    }

    public void resignCurrentMatch() {
        if (currentSession == null || currentConfig == null) {
            return;
        }
        GameSnapshot snapshot = currentSession.createSnapshotSynchronized();
        if (snapshot.getStatus().isTerminal()) {
            return;
        }
        PlayerColor resigning = currentConfig.isVsAi()
                ? currentConfig.getHumanColorInVsAi()
                : snapshot.getActiveColor();
        stopActiveWorkers();
        if (!currentSession.resignSynchronized(resigning)) {
            return;
        }
        GameSnapshot finalSnapshot = currentSession.createSnapshotSynchronized();
        if (listener != null) {
            listener.onSnapshotUpdated(finalSnapshot);
            listener.onBattleLog(finalSnapshot.getLastEventSummary());
        }
        finalizeTerminalMatch(finalSnapshot);
    }

    public void authenticatePlayerAsync(
            String username,
            String pin,
            Consumer<PlayerEntity> onSuccess,
            Consumer<String> onFailure) {
        if (playerDao == null) {
            onFailure.accept("Database configuration unavailable.");
            return;
        }
        String cleanUser = username == null ? "" : username.trim();
        if (cleanUser.length() < 3 || cleanUser.length() > PlayerEntity.MAX_USERNAME_LENGTH) {
            onFailure.accept("Username must be 3 to 32 characters.");
            return;
        }
        if (!PinHasher.isValidPin(pin)) {
            onFailure.accept("PIN must be exactly 4 numeric digits.");
            return;
        }

        DbWorkerThread.runAsync(
                "auth-player",
                () -> {
                    Optional<PlayerEntity> found = playerDao.findByUsername(cleanUser);
                    databaseOnline = true;
                    return found;
                },
                foundOpt -> {
                    notifyDatabaseStatus(true, "MariaDB connected (Ranked ready)");
                    if (foundOpt.isEmpty()) {
                        onFailure.accept("Account not found: " + cleanUser);
                        return;
                    }
                    PlayerEntity player = foundOpt.get();
                    if (!PinHasher.matches(pin, player.getPinHash())) {
                        onFailure.accept("Incorrect 4-digit PIN for " + cleanUser + ".");
                        return;
                    }
                    onSuccess.accept(player);
                },
                err -> {
                    databaseOnline = false;
                    notifyDatabaseStatus(false, "MariaDB offline - Guest (Unranked) mode");
                    onFailure.accept("Database error: " + rootMessage(err));
                });
    }

    public void registerPlayerAsync(
            String username,
            String pin,
            Consumer<PlayerEntity> onSuccess,
            Consumer<String> onFailure) {
        if (playerDao == null) {
            onFailure.accept("Database configuration unavailable.");
            return;
        }
        String cleanUser = username == null ? "" : username.trim();
        if (cleanUser.length() < 3 || cleanUser.length() > PlayerEntity.MAX_USERNAME_LENGTH) {
            onFailure.accept("Username must be 3 to 32 characters.");
            return;
        }
        if (!PinHasher.isValidPin(pin)) {
            onFailure.accept("PIN must be exactly 4 numeric digits.");
            return;
        }

        String pinHash = PinHasher.hash(pin);
        DbWorkerThread.runAsync(
                "register-player",
                () -> {
                    if (playerDao.existsByUsername(cleanUser)) {
                        throw new IllegalArgumentException("Username '" + cleanUser + "' is already taken.");
                    }
                    PlayerEntity entity = new PlayerEntity(cleanUser, pinHash);
                    long id = playerDao.insert(entity);
                    entity.setPlayerId(id);
                    databaseOnline = true;
                    return entity;
                },
                created -> {
                    notifyDatabaseStatus(true, "MariaDB connected (Ranked ready)");
                    onSuccess.accept(created);
                },
                err -> {
                    if (err instanceof IllegalArgumentException) {
                        onFailure.accept(err.getMessage());
                        return;
                    }
                    if (err instanceof SQLException) {
                        databaseOnline = false;
                        notifyDatabaseStatus(false, "MariaDB offline - Guest (Unranked) mode");
                    }
                    onFailure.accept("Registration failed: " + rootMessage(err));
                });
    }

    public void loadLeaderboardAsync(
            int limit,
            Consumer<List<LeaderboardEntry>> onSuccess,
            Consumer<String> onFailure) {
        if (playerDao == null) {
            onFailure.accept("Database configuration unavailable.");
            return;
        }
        DbWorkerThread.runAsync(
                "load-leaderboard",
                () -> {
                    List<LeaderboardEntry> rows = playerDao.findLeaderboard(limit);
                    databaseOnline = true;
                    return rows;
                },
                rows -> {
                    notifyDatabaseStatus(true, "MariaDB connected (Ranked ready)");
                    onSuccess.accept(rows);
                },
                err -> {
                    databaseOnline = false;
                    notifyDatabaseStatus(false, "MariaDB offline - Guest (Unranked) mode");
                    onFailure.accept("Cannot load leaderboard: " + rootMessage(err));
                });
    }

    public void shutdown() {
        stopActiveWorkers();
    }

    private void handlePostActionOnEdt(GameSnapshot snapshot) {
        if (listener != null) {
            listener.onSnapshotUpdated(snapshot);
            listener.onClockUpdated(
                    snapshot.getWhiteTimeMs(),
                    snapshot.getBlackTimeMs(),
                    snapshot.getTimeControl(),
                    snapshot.getActiveColor());
            if (!snapshot.getLastEventSummary().isBlank()) {
                listener.onBattleLog(snapshot.getLastEventSummary());
            }
            if (snapshot.getStatus() == MatchStatus.IN_PROGRESS && snapshot.isActiveKingInCheck()) {
                listener.onBattleLog("CHECK: " + snapshot.getActiveColor() + " King is under attack!");
            }
        }

        if (snapshot.getStatus().isTerminal()) {
            stopActiveWorkers();
            finalizeTerminalMatch(snapshot);
            return;
        }

        if (currentConfig != null
                && snapshot.getStatus() == MatchStatus.IN_PROGRESS
                && currentConfig.isAiTurn(snapshot.getActiveColor())) {
            launchAiTurn(snapshot);
        }
    }

    private void launchAiTurn(GameSnapshot currentSnapshot) {
        cancelAiWorker();
        GameState stateCopy = currentSession.getStateCopySynchronized();
        long expectedRevision = stateCopy.getRevision();
        TimeControl timeControl = stateCopy.getTimeControl();
        long aiRemainingMs = stateCopy.getActiveColor() == PlayerColor.WHITE
                ? stateCopy.getWhiteTimeMs()
                : stateCopy.getBlackTimeMs();
        long budgetMs = timeControl.computeAiBudgetMs(aiRemainingMs);
        long minThinkMs = computeNaturalAiDelayMs(timeControl, liveAiDifficulty, aiRemainingMs, budgetMs);

        if (listener != null) {
            listener.onAiThinkingChanged(true);
        }

        aiWorkerThread = new AiWorkerThread(
                currentSession,
                stateCopy,
                expectedRevision,
                budgetMs,
                minThinkMs,
                aiSolver,
                this::handlePostActionOnEdt,
                () -> {
                    if (listener != null) {
                        listener.onAiThinkingChanged(false);
                    }
                });
        aiWorkerThread.start();
    }

    private static long computeNaturalAiDelayMs(
            TimeControl timeControl,
            AiDifficulty difficulty,
            long aiRemainingMs,
            long budgetMs) {
        AiDifficulty level = difficulty == null ? AiDifficulty.MEDIUM : difficulty;
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        long rawDelay = switch (timeControl) {
            case NORMAL -> {
                if (aiRemainingMs < 15_000L) {
                    yield 0L;
                }
                long base = switch (level) {
                    case EASY -> rng.nextLong(850L, 1250L);
                    case MEDIUM -> rng.nextLong(1150L, 1650L);
                    case HARD -> rng.nextLong(1400L, 1950L);
                };
                yield Math.min(base, aiRemainingMs / 12L);
            }
            case BLITZ -> {
                if (aiRemainingMs < 10_000L) {
                    yield 0L;
                }
                long base = switch (level) {
                    case EASY -> rng.nextLong(450L, 680L);
                    case MEDIUM -> rng.nextLong(580L, 840L);
                    case HARD -> rng.nextLong(700L, 890L);
                };
                yield Math.min(base, aiRemainingMs / 15L);
            }
            case FLASH -> {
                if (aiRemainingMs < 8_000L) {
                    yield 0L;
                }
                long base = rng.nextLong(160L, 240L);
                yield Math.min(base, aiRemainingMs / 20L);
            }
        };
        return Math.max(0L, Math.min(rawDelay, budgetMs));
    }

    private void handleClockTickOnEdt(GameSnapshot snapshot) {
        if (listener != null) {
            listener.onClockUpdated(
                    snapshot.getWhiteTimeMs(),
                    snapshot.getBlackTimeMs(),
                    snapshot.getTimeControl(),
                    snapshot.getActiveColor());
        }
    }

    private void handleTimeoutOnEdt(GameSnapshot finalSnapshot) {
        cancelAiWorker();
        if (listener != null) {
            listener.onSnapshotUpdated(finalSnapshot);
            listener.onBattleLog(finalSnapshot.getLastEventSummary());
        }
        finalizeTerminalMatch(finalSnapshot);
    }

    private void finalizeTerminalMatch(GameSnapshot finalSnapshot) {
        if (terminalHandled) {
            return;
        }
        terminalHandled = true;
        String summary = buildMatchEndSummary(finalSnapshot);
        if (listener != null) {
            listener.onMatchEnded(finalSnapshot, summary);
        }
        if (matchRecorder != null && databaseOnline) {
            MatchConfig savedConfig = currentConfig;
            matchRecorder.saveAsync(savedConfig, finalSnapshot, this::notifyBattleLog, () -> {
                if (listener != null && savedConfig != null) {
                    listener.onSeatsUpdated(savedConfig);
                }
            });
        }
    }

    private String buildMatchEndSummary(GameSnapshot snapshot) {
        String result;
        if (snapshot.getStatus() == MatchStatus.WHITE_WIN) {
            result = currentConfig != null
                    ? currentConfig.whiteSeat().getDisplayName() + " (White) wins"
                    : "White wins";
        } else if (snapshot.getStatus() == MatchStatus.BLACK_WIN) {
            result = currentConfig != null
                    ? currentConfig.blackSeat().getDisplayName() + " (Black) wins"
                    : "Black wins";
        } else {
            result = "Draw";
        }
        String reason = snapshot.getEndReason() == null ? "COMPLETED" : snapshot.getEndReason().name();
        return result + " by " + reason + " (" + snapshot.getCurrentPly() + " plies)";
    }

    private void stopActiveWorkers() {
        cancelAiWorker();
        if (clockThread != null) {
            clockThread.requestStop();
            clockThread = null;
        }
    }

    private void cancelAiWorker() {
        if (aiWorkerThread != null) {
            aiWorkerThread.cancel();
            aiWorkerThread = null;
        }
        if (listener != null) {
            listener.onAiThinkingChanged(false);
        }
    }

    private void notifyBattleLog(String message) {
        if (listener != null) {
            listener.onBattleLog(message);
        }
    }

    private void notifyDatabaseStatus(boolean online, String message) {
        if (listener != null) {
            listener.onDatabaseStatusChanged(online, message);
        }
    }

    private GameAction solveWithAlphaBetaAi(
            GameState stateCopy,
            long budgetMs,
            BooleanSupplier cancelled) {
        AiDifficulty difficulty = liveAiDifficulty != null
                ? liveAiDifficulty
                : (stateCopy.getAiDifficulty() != null ? stateCopy.getAiDifficulty() : AiDifficulty.MEDIUM);
        AlphaBetaAi engine = new AlphaBetaAi(difficulty);
        return engine.chooseAction(stateCopy, budgetMs, cancelled);
    }

    private static MariaDbConnectionFactory createSafeConnectionFactory() {
        try {
            return new MariaDbConnectionFactory();
        } catch (IllegalStateException ex) {
            return null;
        }
    }

    private static String rootMessage(Throwable err) {
        Throwable cur = err;
        while (cur.getCause() != null) {
            cur = cur.getCause();
        }
        String msg = cur.getMessage();
        return (msg == null || msg.isBlank()) ? cur.getClass().getSimpleName() : msg;
    }
}
