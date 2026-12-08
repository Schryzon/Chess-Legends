package chesslegends.domain.model.enums;

public enum RankTier {
    WARRIOR("Warrior"),
    ELITE("Elite"),
    MASTER("Master"),
    GRANDMASTER("Grandmaster"),
    EPIC("Epic"),
    LEGEND("Legend"),
    MYTHICAL_BENG_BENG("Mythical Beng Beng");

    private final String displayName;

    RankTier(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static RankTier fromElo(int elo) {
        if (elo < 1000) {
            return WARRIOR;
        }
        if (elo < 1200) {
            return ELITE;
        }
        if (elo < 1400) {
            return MASTER;
        }
        if (elo < 1600) {
            return GRANDMASTER;
        }
        if (elo < 1800) {
            return EPIC;
        }
        if (elo < 2000) {
            return LEGEND;
        }
        return MYTHICAL_BENG_BENG;
    }
}
