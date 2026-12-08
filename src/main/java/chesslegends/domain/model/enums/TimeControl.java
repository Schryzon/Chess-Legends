package chesslegends.domain.model.enums;

public enum TimeControl {
    NORMAL(600_000L, 2_000L),
    BLITZ(180_000L, 900L),
    FLASH(60_000L, 250L);

    public static final long MIN_AI_BUDGET_MS = 50L;

    private final long initialTimeMs;
    private final long aiMaxThinkMs;

    TimeControl(long initialTimeMs, long aiMaxThinkMs) {
        this.initialTimeMs = initialTimeMs;
        this.aiMaxThinkMs = aiMaxThinkMs;
    }

    public long getInitialTimeMs() {
        return initialTimeMs;
    }

    public long getAiMaxThinkMs() {
        return aiMaxThinkMs;
    }

    public boolean showsTenthsUnderTenSeconds() {
        return this == BLITZ || this == FLASH;
    }

    public long computeAiBudgetMs(long aiRemainingMs) {
        long share = Math.max(0L, aiRemainingMs / 10L);
        return Math.max(MIN_AI_BUDGET_MS, Math.min(aiMaxThinkMs, share));
    }
}
