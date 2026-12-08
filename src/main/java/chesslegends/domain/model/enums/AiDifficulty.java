package chesslegends.domain.model.enums;

public enum AiDifficulty {
    EASY(1, 900),
    MEDIUM(3, 1200),
    HARD(4, 1500);

    private final int maxDepth;
    private final int virtualElo;

    AiDifficulty(int maxDepth, int virtualElo) {
        this.maxDepth = maxDepth;
        this.virtualElo = virtualElo;
    }

    public int getMaxDepth() {
        return maxDepth;
    }

    public int getVirtualElo() {
        return virtualElo;
    }
}
