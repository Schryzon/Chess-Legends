package chesslegends.domain.model;

import chesslegends.domain.model.enums.AiDifficulty;
import chesslegends.domain.model.enums.EndReason;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.TimeControl;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class GameState {
    public static final long MIN_SKILL_PLY = 6L;
    public static final int FIFTY_MOVE_MAX_PLIES = 100;

    private final ChessBoard board;
    private PlayerColor activeColor;
    private final TimeControl timeControl;
    private final AiDifficulty aiDifficulty;
    private MatchStatus status;
    private EndReason endReason;
    private long currentPly;
    private int halfMoveClock;
    private long revision;
    private long whiteTimeMs;
    private long blackTimeMs;
    private final Instant startedAt;
    private Instant finishedAt;
    private final List<RecordedMove> moveHistory;
    private final List<String> moveNotations;
    private String lastEventSummary;
    private Position enPassantTarget;

    public GameState(
            ChessBoard board,
            PlayerColor activeColor,
            TimeControl timeControl,
            AiDifficulty aiDifficulty,
            MatchStatus status,
            EndReason endReason,
            long currentPly,
            int halfMoveClock,
            long revision,
            long whiteTimeMs,
            long blackTimeMs,
            Instant startedAt,
            Instant finishedAt,
            List<RecordedMove> moveHistory,
            String lastEventSummary) {
        this(board, activeColor, timeControl, aiDifficulty, status, endReason, currentPly, halfMoveClock,
                revision, whiteTimeMs, blackTimeMs, startedAt, finishedAt, moveHistory, lastEventSummary, null);
    }

    public GameState(
            ChessBoard board,
            PlayerColor activeColor,
            TimeControl timeControl,
            AiDifficulty aiDifficulty,
            MatchStatus status,
            EndReason endReason,
            long currentPly,
            int halfMoveClock,
            long revision,
            long whiteTimeMs,
            long blackTimeMs,
            Instant startedAt,
            Instant finishedAt,
            List<RecordedMove> moveHistory,
            String lastEventSummary,
            Position enPassantTarget) {
        this(board, activeColor, timeControl, aiDifficulty, status, endReason, currentPly, halfMoveClock,
                revision, whiteTimeMs, blackTimeMs, startedAt, finishedAt, moveHistory,
                Collections.emptyList(), lastEventSummary, enPassantTarget);
    }

    public GameState(
            ChessBoard board,
            PlayerColor activeColor,
            TimeControl timeControl,
            AiDifficulty aiDifficulty,
            MatchStatus status,
            EndReason endReason,
            long currentPly,
            int halfMoveClock,
            long revision,
            long whiteTimeMs,
            long blackTimeMs,
            Instant startedAt,
            Instant finishedAt,
            List<RecordedMove> moveHistory,
            List<String> moveNotations,
            String lastEventSummary,
            Position enPassantTarget) {
        this.board = Objects.requireNonNull(board, "board must not be null");
        this.activeColor = Objects.requireNonNull(activeColor, "activeColor must not be null");
        this.timeControl = Objects.requireNonNull(timeControl, "timeControl must not be null");
        this.aiDifficulty = aiDifficulty;
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.endReason = endReason;
        this.currentPly = currentPly;
        this.halfMoveClock = halfMoveClock;
        this.revision = revision;
        this.whiteTimeMs = whiteTimeMs;
        this.blackTimeMs = blackTimeMs;
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt must not be null");
        this.finishedAt = finishedAt;
        this.moveHistory = new ArrayList<>(moveHistory);
        this.moveNotations = new ArrayList<>(moveNotations == null ? Collections.emptyList() : moveNotations);
        this.lastEventSummary = lastEventSummary == null ? "" : lastEventSummary;
        this.enPassantTarget = enPassantTarget;
    }

    public static GameState createNewMatch(TimeControl timeControl, AiDifficulty aiDifficulty) {
        Objects.requireNonNull(timeControl, "timeControl must not be null");
        long initialMs = timeControl.getInitialTimeMs();
        return new GameState(
                ChessBoard.createStandardBoard(),
                PlayerColor.WHITE,
                timeControl,
                aiDifficulty,
                MatchStatus.IN_PROGRESS,
                null,
                0L,
                0,
                0L,
                initialMs,
                initialMs,
                Instant.now(),
                null,
                Collections.emptyList(),
                "Match started");
    }

    public GameState deepCopy() {
        return new GameState(
                board.deepCopy(),
                activeColor,
                timeControl,
                aiDifficulty,
                status,
                endReason,
                currentPly,
                halfMoveClock,
                revision,
                whiteTimeMs,
                blackTimeMs,
                startedAt,
                finishedAt,
                moveHistory,
                moveNotations,
                lastEventSummary,
                enPassantTarget);
    }

    public ChessBoard getBoard() {
        return board;
    }

    public PlayerColor getActiveColor() {
        return activeColor;
    }

    public TimeControl getTimeControl() {
        return timeControl;
    }

    public AiDifficulty getAiDifficulty() {
        return aiDifficulty;
    }

    public boolean isVsAi() {
        return aiDifficulty != null;
    }

    public MatchStatus getStatus() {
        return status;
    }

    public void setStatus(MatchStatus status) {
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    public EndReason getEndReason() {
        return endReason;
    }

    public long getCurrentPly() {
        return currentPly;
    }

    public boolean isSkillsUnlocked() {
        return currentPly >= MIN_SKILL_PLY;
    }

    public int getHalfMoveClock() {
        return halfMoveClock;
    }

    public long getRevision() {
        return revision;
    }

    public long getWhiteTimeMs() {
        return whiteTimeMs;
    }

    public long getBlackTimeMs() {
        return blackTimeMs;
    }

    public long getRemainingTimeMs(PlayerColor color) {
        return color == PlayerColor.WHITE ? whiteTimeMs : blackTimeMs;
    }

    public long deductTimeMs(PlayerColor color, long elapsedMs) {
        if (elapsedMs <= 0L) {
            return getRemainingTimeMs(color);
        }
        if (color == PlayerColor.WHITE) {
            whiteTimeMs = Math.max(0L, whiteTimeMs - elapsedMs);
            return whiteTimeMs;
        }
        blackTimeMs = Math.max(0L, blackTimeMs - elapsedMs);
        return blackTimeMs;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public List<RecordedMove> getMoveHistory() {
        return Collections.unmodifiableList(moveHistory);
    }

    public void recordMove(RecordedMove move) {
        moveHistory.add(Objects.requireNonNull(move, "move must not be null"));
    }

    public List<String> getMoveNotations() {
        return Collections.unmodifiableList(moveNotations);
    }

    public void recordMoveNotation(String notation) {
        if (notation != null && !notation.isBlank()) {
            moveNotations.add(notation);
        }
    }

    public String getLastEventSummary() {
        return lastEventSummary;
    }

    public void setLastEventSummary(String summary) {
        this.lastEventSummary = summary == null ? "" : summary;
    }

    public Position getEnPassantTarget() {
        return enPassantTarget;
    }

    public void setEnPassantTarget(Position enPassantTarget) {
        this.enPassantTarget = enPassantTarget;
    }

    public void resetHalfMoveClock() {
        this.halfMoveClock = 0;
    }

    public void incrementHalfMoveClock() {
        this.halfMoveClock++;
    }

    public void advancePly() {
        this.currentPly++;
    }

    public void switchActiveColor() {
        this.activeColor = this.activeColor.opponent();
    }

    public void incrementRevision() {
        this.revision++;
    }

    public void markFinished(MatchStatus terminalStatus, EndReason reason, Instant finishedAt) {
        if (!terminalStatus.isTerminal()) {
            throw new IllegalArgumentException("Expected terminal MatchStatus, got: " + terminalStatus);
        }
        this.status = terminalStatus;
        this.endReason = Objects.requireNonNull(reason, "reason must not be null");
        this.finishedAt = Objects.requireNonNull(finishedAt, "finishedAt must not be null");
    }
}
