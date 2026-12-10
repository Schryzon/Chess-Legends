package chesslegends.domain.skills.impl;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.enums.StatusType;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.skills.AbstractCooldownSkill;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PurifySkill extends AbstractCooldownSkill {
    public static final int COOLDOWN = 4;
    private static final int RADIUS = 2;

    public PurifySkill() {
        super("Purify", COOLDOWN);
    }

    @Override
    public List<Position> getLegalTargets(GameState state, ChessPiece caster) {
        if (!canActivate(state, caster)) {
            return Collections.emptyList();
        }
        ChessBoard board = state.getBoard();
        List<Position> targets = new ArrayList<>();
        for (int dr = -RADIUS; dr <= RADIUS; dr++) {
            for (int dc = -RADIUS; dc <= RADIUS; dc++) {
                Position candidate = caster.getPosition().offset(dr, dc);
                if (!candidate.isValid()) {
                    continue;
                }
                ChessPiece occupant = board.getPiece(candidate);
                if (occupant != null && occupant.getOwner() == caster.getOwner()) {
                    targets.add(candidate);
                }
            }
        }
        return targets;
    }

    @Override
    public void applyEffect(GameState state, ChessPiece caster, Position target) {
        ChessPiece ally = state.getBoard().getPiece(target);
        if (ally != null) {
            ally.cleanseDebuffs();
            long expiresAt = state.getCurrentPly() + StatusType.IMMUNE.getDurationPlies();
            ally.applyStatus(StatusType.IMMUNE, expiresAt);
        }
        markActivated();
    }

    @Override
    public PurifySkill deepCopy() {
        PurifySkill copy = new PurifySkill();
        copyCooldownStateTo(copy);
        return copy;
    }
}
