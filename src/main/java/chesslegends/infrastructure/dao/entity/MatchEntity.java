package chesslegends.infrastructure.dao.entity;

import java.time.LocalDateTime;

// Enum columns are kept as String so this layer never imports domain classes.
// Null player id = Guest or AI seat, null aiDifficulty = Local PvP, null winnerColor = draw.
public class MatchEntity {

    private long matchId;
    private Long whitePlayerId;
    private Long blackPlayerId;
    private String timeControlCode;
    private String aiDifficulty;
    private String winnerColor;
    private String endReason;
    private int whiteEloDelta;
    private int blackEloDelta;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;

    public MatchEntity() {
    }

    public long getMatchId() {
        return matchId;
    }

    public void setMatchId(long matchId) {
        this.matchId = matchId;
    }

    public Long getWhitePlayerId() {
        return whitePlayerId;
    }

    public void setWhitePlayerId(Long whitePlayerId) {
        this.whitePlayerId = whitePlayerId;
    }

    public Long getBlackPlayerId() {
        return blackPlayerId;
    }

    public void setBlackPlayerId(Long blackPlayerId) {
        this.blackPlayerId = blackPlayerId;
    }

    public String getTimeControlCode() {
        return timeControlCode;
    }

    public void setTimeControlCode(String timeControlCode) {
        this.timeControlCode = timeControlCode;
    }

    public String getAiDifficulty() {
        return aiDifficulty;
    }

    public void setAiDifficulty(String aiDifficulty) {
        this.aiDifficulty = aiDifficulty;
    }

    public String getWinnerColor() {
        return winnerColor;
    }

    public void setWinnerColor(String winnerColor) {
        this.winnerColor = winnerColor;
    }

    public String getEndReason() {
        return endReason;
    }

    public void setEndReason(String endReason) {
        this.endReason = endReason;
    }

    public int getWhiteEloDelta() {
        return whiteEloDelta;
    }

    public void setWhiteEloDelta(int whiteEloDelta) {
        this.whiteEloDelta = whiteEloDelta;
    }

    public int getBlackEloDelta() {
        return blackEloDelta;
    }

    public void setBlackEloDelta(int blackEloDelta) {
        this.blackEloDelta = blackEloDelta;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }

    public boolean isVsAi() {
        return aiDifficulty != null;
    }

    public boolean isDraw() {
        return winnerColor == null;
    }

    @Override
    public String toString() {
        return "MatchEntity{id=" + matchId + ", white=" + whitePlayerId + ", black=" + blackPlayerId
                + ", timeControl='" + timeControlCode + "', ai=" + aiDifficulty
                + ", winner=" + winnerColor + ", reason=" + endReason + "}";
    }
}
