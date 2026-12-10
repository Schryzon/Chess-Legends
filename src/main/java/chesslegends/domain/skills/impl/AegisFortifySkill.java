package chesslegends.domain.skills.impl;

import chesslegends.domain.model.GameState;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.enums.StatusType;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.skills.AbstractCooldownSkill;
import java.util.Collections;
import java.util.List;

public final class AegisFortifySkill extends AbstractCooldownSkill {
    public static final int COOLDOWN = 5;

    public AegisFortifySkill() {
        super("Aegis Fortify", COOLDOWN);
    }

    @Override
    public List<Position> getLegalTargets(GameState state, ChessPiece caster) {
        if (!canActivate(state, caster)) {
            return Collections.emptyList();
        }
        return List.of(caster.getPosition());
    }

    @Override
    public void applyEffect(GameState state, ChessPiece caster, Position target) {
        long expiresAt = state.getCurrentPly() + StatusType.SHIELDED.getDurationPlies();
        caster.applyStatus(StatusType.SHIELDED, expiresAt);
        markActivated();
    }

    @Override
    public AegisFortifySkill deepCopy() {
        AegisFortifySkill copy = new AegisFortifySkill();
        copyCooldownStateTo(copy);
        return copy;
    }
}
