package chesslegends.domain.skills;

import chesslegends.domain.model.GameState;
import chesslegends.domain.model.pieces.ChessPiece;
import java.util.Objects;

public abstract class AbstractCooldownSkill implements Skill {
    protected final String name;
    protected final int cooldownTurns;
    protected int remainingCooldown;

    protected AbstractCooldownSkill(String name, int cooldownTurns) {
        this.name = Objects.requireNonNull(name, "name must not be null");
        if (cooldownTurns < 0) {
            throw new IllegalArgumentException("cooldownTurns must be >= 0: " + cooldownTurns);
        }
        this.cooldownTurns = cooldownTurns;
        this.remainingCooldown = 0;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public int getCooldownTurns() {
        return cooldownTurns;
    }

    @Override
    public int getRemainingCooldown() {
        return remainingCooldown;
    }

    @Override
    public boolean isReady() {
        return remainingCooldown == 0;
    }

    @Override
    public boolean isUnstoppable() {
        return false;
    }

    @Override
    public boolean canActivate(GameState state, ChessPiece caster) {
        if (state == null || caster == null) {
            return false;
        }
        if (!state.isSkillsUnlocked()) {
            return false;
        }
        if (!isReady()) {
            return false;
        }
        if (!isUnstoppable() && caster.isSilenced()) {
            return false;
        }
        return canCasterUseSkill(state, caster);
    }

    @Override
    public void markActivated() {
        this.remainingCooldown = this.cooldownTurns;
    }

    @Override
    public void tickOnOwnerTurnStart() {
        if (this.remainingCooldown > 0) {
            this.remainingCooldown--;
        }
    }

    protected boolean canCasterUseSkill(GameState state, ChessPiece caster) {
        return true;
    }

    protected void copyCooldownStateTo(AbstractCooldownSkill targetCopy) {
        targetCopy.remainingCooldown = this.remainingCooldown;
    }
}
