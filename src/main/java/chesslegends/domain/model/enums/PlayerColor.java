package chesslegends.domain.model.enums;

public enum PlayerColor {
    WHITE(-1, 0, 7),
    BLACK(1, 7, 0);

    private final int pawnDirection;
    private final int promotionRow;
    private final int backRankRow;

    PlayerColor(int pawnDirection, int promotionRow, int backRankRow) {
        this.pawnDirection = pawnDirection;
        this.promotionRow = promotionRow;
        this.backRankRow = backRankRow;
    }

    public PlayerColor opponent() {
        return this == WHITE ? BLACK : WHITE;
    }

    public int getPawnDirection() {
        return pawnDirection;
    }

    public int getPromotionRow() {
        return promotionRow;
    }

    public int getBackRankRow() {
        return backRankRow;
    }

    public boolean isOnOwnHalf(int row) {
        if (this == WHITE) {
            return row >= 4 && row <= 7;
        }
        return row >= 0 && row <= 3;
    }
}
