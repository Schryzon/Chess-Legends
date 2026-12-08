package chesslegends.domain.model.enums;

public enum StatusType {
    SHIELDED(2, true, false),
    IMMUNE(4, true, true),
    ROOTED(4, false, false),
    SILENCED(4, false, true);

    private final int durationPlies;
    private final boolean buff;
    private final boolean allowedOnKing;

    StatusType(int durationPlies, boolean buff, boolean allowedOnKing) {
        this.durationPlies = durationPlies;
        this.buff = buff;
        this.allowedOnKing = allowedOnKing;
    }

    public int getDurationPlies() {
        return durationPlies;
    }

    public boolean isBuff() {
        return buff;
    }

    public boolean isDebuff() {
        return !buff;
    }

    public boolean isAllowedOnKing() {
        return allowedOnKing;
    }
}
