package chesslegends.domain.model;

import chesslegends.domain.model.enums.AiDifficulty;
import chesslegends.domain.model.enums.EndReason;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.TimeControl;
import chesslegends.domain.model.pieces.ChessPiece;
import java.time.Instant;
import java.util.List;

// Read-only UI snapshot holding a detached deep copy of the live ChessBoard.
public final class GameSnapshot {
    private final ChessBoard boardCopy;
    private final PlayerColor activeColor;
    private final TimeControl timeControl;
    private final AiDifficulty aiDifficulty;
    private final MatchStatus status;
    private final EndReason endReason;
    private final long currentPly;
    private final long revision;
    private final long whiteTimeMs;
    private final long blackTimeMs;
    private final boolean activeKingInCheck;
    private final boolean skillsUnlocked;
    private final Instant startedAt;
    private final Instant finishedAt;
    private final List<RecordedMove> moveHistory;
    private final List<String> moveNotations;
    private final String lastEventSummary;

    private GameSnapshot(
            ChessBoard boardCopy,
            PlayerColor activeColor,
            TimeControl timeControl,
            AiDifficulty aiDifficulty,
            MatchStatus status,
            EndReason endReason,
            long currentPly,
            long revision,
            long whiteTimeMs,
            long blackTimeMs,
            boolean activeKingInCheck,
            boolean skillsUnlocked,
            Instant startedAt,
            Instant finishedAt,
            List<RecordedMove> moveHistory,
            List<String> moveNotations,
            String lastEventSummary) {
        this.boardCopy = boardCopy;
        this.activeColor = activeColor;
        this.timeControl = timeControl;
        this.aiDifficulty = aiDifficulty;
        this.status = status;
        this.endReason = endReason;
        this.currentPly = currentPly;
        this.revision = revision;
        this.whiteTimeMs = whiteTimeMs;
        this.blackTimeMs = blackTimeMs;
        this.activeKingInCheck = activeKingInCheck;
        this.skillsUnlocked = skillsUnlocked;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.moveHistory = List.copyOf(moveHistory);
        this.moveNotations = List.copyOf(moveNotations);
        this.lastEventSummary = lastEventSummary;
    }

    public static GameSnapshot from(GameState state, boolean activeKingInCheck) {
        return new GameSnapshot(
                state.getBoard().deepCopy(),
                state.getActiveColor(),
                state.getTimeControl(),
                state.getAiDifficulty(),
                state.getStatus(),
                state.getEndReason(),
                state.getCurrentPly(),
                state.getRevision(),
                state.getWhiteTimeMs(),
                state.getBlackTimeMs(),
                activeKingInCheck,
                state.isSkillsUnlocked(),
                state.getStartedAt(),
                state.getFinishedAt(),
                state.getMoveHistory(),
                state.getMoveNotations(),
                state.getLastEventSummary());
    }

    public ChessPiece getPieceAt(Position position) {
        return boardCopy.getPiece(position);
    }

    public List<ChessPiece> getPieces(PlayerColor color) {
        return boardCopy.getPieces(color);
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

    public EndReason getEndReason() {
        return endReason;
    }

    public long getCurrentPly() {
        return currentPly;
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

    public boolean isActiveKingInCheck() {
        return activeKingInCheck;
    }

    public boolean isSkillsUnlocked() {
        return skillsUnlocked;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public List<RecordedMove> getMoveHistory() {
        return moveHistory;
    }

    public List<String> getMoveNotations() {
        return moveNotations;
    }

    public String getLastEventSummary() {
        return lastEventSummary;
    }
}
