package chesslegends.infrastructure.dao.entity;

import java.time.LocalDateTime;

public class PlayerEntity {

    public static final int INITIAL_ELO = 1200;
    public static final int MAX_USERNAME_LENGTH = 32;

    private long playerId;
    private String username;
    private String pinHash;
    private int eloRating;
    private LocalDateTime createdAt;

    public PlayerEntity() {
        this.eloRating = INITIAL_ELO;
    }

    public PlayerEntity(String username, String pinHash) {
        this(0L, username, pinHash, INITIAL_ELO, null);
    }

    public PlayerEntity(long playerId, String username, String pinHash, int eloRating, LocalDateTime createdAt) {
        this.playerId = playerId;
        this.username = username;
        this.pinHash = pinHash;
        this.eloRating = eloRating;
        this.createdAt = createdAt;
    }

    public long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(long playerId) {
        this.playerId = playerId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPinHash() {
        return pinHash;
    }

    public void setPinHash(String pinHash) {
        this.pinHash = pinHash;
    }

    public int getEloRating() {
        return eloRating;
    }

    public void setEloRating(int eloRating) {
        this.eloRating = eloRating;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "PlayerEntity{id=" + playerId + ", username='" + username + "', elo=" + eloRating + "}";
    }
}
