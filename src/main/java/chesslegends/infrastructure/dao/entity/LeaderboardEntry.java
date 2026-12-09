package chesslegends.infrastructure.dao.entity;

// Read-only row of the v_leaderboard view; win/loss/draw counts are derived, never stored.
public class LeaderboardEntry {

    private long playerId;
    private String username;
    private int eloRating;
    private int gamesPlayed;
    private int wins;
    private int losses;
    private int draws;

    public LeaderboardEntry() {
    }

    public LeaderboardEntry(long playerId, String username, int eloRating,
            int gamesPlayed, int wins, int losses, int draws) {
        this.playerId = playerId;
        this.username = username;
        this.eloRating = eloRating;
        this.gamesPlayed = gamesPlayed;
        this.wins = wins;
        this.losses = losses;
        this.draws = draws;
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

    public int getEloRating() {
        return eloRating;
    }

    public void setEloRating(int eloRating) {
        this.eloRating = eloRating;
    }

    public int getGamesPlayed() {
        return gamesPlayed;
    }

    public void setGamesPlayed(int gamesPlayed) {
        this.gamesPlayed = gamesPlayed;
    }

    public int getWins() {
        return wins;
    }

    public void setWins(int wins) {
        this.wins = wins;
    }

    public int getLosses() {
        return losses;
    }

    public void setLosses(int losses) {
        this.losses = losses;
    }

    public int getDraws() {
        return draws;
    }

    public void setDraws(int draws) {
        this.draws = draws;
    }

    public double getWinRate() {
        return gamesPlayed == 0 ? 0.0 : (double) wins / gamesPlayed;
    }

    @Override
    public String toString() {
        return username + " (" + eloRating + ") W" + wins + " L" + losses + " D" + draws;
    }
}
