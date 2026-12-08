package chesslegends.domain.model.enums;

public enum MatchStatus {
    IN_PROGRESS,
    PAUSED,
    WHITE_WIN,
    BLACK_WIN,
    DRAW;

    public boolean isTerminal() {
        return this == WHITE_WIN || this == BLACK_WIN || this == DRAW;
    }

    public PlayerColor getWinnerColor() {
        if (this == WHITE_WIN) {
            return PlayerColor.WHITE;
        }
        if (this == BLACK_WIN) {
            return PlayerColor.BLACK;
        }
        return null;
    }
}
