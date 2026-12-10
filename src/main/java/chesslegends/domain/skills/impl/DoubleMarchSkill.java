package chesslegends.domain.skills.impl;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.skills.AbstractCooldownSkill;
import java.util.Collections;
import java.util.List;

public final class DoubleMarchSkill extends AbstractCooldownSkill {
    public static final int COOLDOWN = 4;

    public DoubleMarchSkill() {
        super("Double March", COOLDOWN);
    }

    @Override
    protected boolean canCasterUseSkill(GameState state, ChessPiece caster) {
        if (caster.isImmobilized()) {
            return false;
        }
        return caster.getOwner().isOnOwnHalf(caster.getPosition().row());
    }

    @Override
    public List<Position> getLegalTargets(GameState state, ChessPiece caster) {
        if (!canActivate(state, caster)) {
            return Collections.emptyList();
        }
        ChessBoard board = state.getBoard();
        int dir = caster.getOwner().getPawnDirection();
        Position oneStep = caster.getPosition().offset(dir, 0);
        Position twoStep = caster.getPosition().offset(dir * 2, 0);
        if (!board.isEmpty(oneStep) || !board.isEmpty(twoStep)) {
            return Collections.emptyList();
        }
        if (twoStep.row() == caster.getOwner().getPromotionRow()) {
            return Collections.emptyList();
        }
        return List.of(twoStep);
    }

    @Override
    public void applyEffect(GameState state, ChessPiece caster, Position target) {
        state.getBoard().movePiece(caster.getPosition(), target);
        markActivated();
    }

    @Override
    public DoubleMarchSkill deepCopy() {
        DoubleMarchSkill copy = new DoubleMarchSkill();
        copyCooldownStateTo(copy);
        return copy;
    }
}
