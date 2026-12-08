package chesslegends.domain.model;

import chesslegends.domain.model.enums.StatusType;
import java.util.Objects;

public final class StatusEffect {
    private final StatusType type;
    private long expiresAtPly;

    public StatusEffect(StatusType type, long expiresAtPly) {
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.expiresAtPly = expiresAtPly;
    }

    public StatusType getType() {
        return type;
    }

    public long getExpiresAtPly() {
        return expiresAtPly;
    }

    public boolean isExpiredAt(long currentPly) {
        return expiresAtPly <= currentPly;
    }

    public void extendExpiry(long incomingExpiresAtPly) {
        this.expiresAtPly = Math.max(this.expiresAtPly, incomingExpiresAtPly);
    }

    public StatusEffect deepCopy() {
        return new StatusEffect(type, expiresAtPly);
    }

    @Override
    public String toString() {
        return type + "@" + expiresAtPly;
    }
}
