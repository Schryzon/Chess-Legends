package chesslegends.infrastructure.dao.entity;

public class TimeControlEntity {

    private String timeControlCode;
    private int initialTimeMs;
    private int aiMaxThinkMs;

    public TimeControlEntity() {
    }

    public TimeControlEntity(String timeControlCode, int initialTimeMs, int aiMaxThinkMs) {
        this.timeControlCode = timeControlCode;
        this.initialTimeMs = initialTimeMs;
        this.aiMaxThinkMs = aiMaxThinkMs;
    }

    public String getTimeControlCode() {
        return timeControlCode;
    }

    public void setTimeControlCode(String timeControlCode) {
        this.timeControlCode = timeControlCode;
    }

    public int getInitialTimeMs() {
        return initialTimeMs;
    }

    public void setInitialTimeMs(int initialTimeMs) {
        this.initialTimeMs = initialTimeMs;
    }

    public int getAiMaxThinkMs() {
        return aiMaxThinkMs;
    }

    public void setAiMaxThinkMs(int aiMaxThinkMs) {
        this.aiMaxThinkMs = aiMaxThinkMs;
    }

    @Override
    public String toString() {
        return "TimeControlEntity{code='" + timeControlCode + "', initialTimeMs=" + initialTimeMs
                + ", aiMaxThinkMs=" + aiMaxThinkMs + "}";
    }
}
