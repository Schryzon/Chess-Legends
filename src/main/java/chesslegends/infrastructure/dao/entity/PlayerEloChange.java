package chesslegends.infrastructure.dao.entity;

// New rating is computed by EloCalculator before persistence; this layer only stores it.
public final class PlayerEloChange {

    private final long playerId;
    private final int newElo;

    public PlayerEloChange(long playerId, int newElo) {
        if (playerId <= 0) {
            throw new IllegalArgumentException("playerId must be positive: " + playerId);
        }
        this.playerId = playerId;
        this.newElo = newElo;
    }

    public long getPlayerId() {
        return playerId;
    }

    public int getNewElo() {
        return newElo;
    }

    @Override
    public String toString() {
        return "PlayerEloChange{playerId=" + playerId + ", newElo=" + newElo + "}";
    }
}
