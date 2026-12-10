package chesslegends.domain.skills.impl;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.enums.StatusType;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.skills.AbstractCooldownSkill;
import java.util.Collections;
import java.util.List;

public final class RoyalSanctuarySkill extends AbstractCooldownSkill {
    private static final int RADIUS = 1;
    private int chargesRemaining;

    public RoyalSanctuarySkill() {
        this(1);
    }

    private RoyalSanctuarySkill(int chargesRemaining) {
        super("Royal Sanctuary", 0);
        this.chargesRemaining = chargesRemaining;
    }

    public int getChargesRemaining() {
        return chargesRemaining;
    }

    @Override
    public boolean isUnstoppable() {
        return true;
    }

    @Override
    public boolean isReady() {
        return chargesRemaining > 0;
    }

    @Override
    public void markActivated() {
        if (chargesRemaining > 0) {
            chargesRemaining--;
        }
    }

    @Override
    public void tickOnOwnerTurnStart() {
        // Single-use ultimate does not recharge on turns.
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
        ChessBoard board = state.getBoard();
        long expiresAt = state.getCurrentPly() + StatusType.IMMUNE.getDurationPlies();
        for (int dr = -RADIUS; dr <= RADIUS; dr++) {
            for (int dc = -RADIUS; dc <= RADIUS; dc++) {
                Position candidate = caster.getPosition().offset(dr, dc);
                ChessPiece occupant = board.getPiece(candidate);
                if (occupant != null && occupant.getOwner() == caster.getOwner()) {
                    occupant.cleanseDebuffs();
                    occupant.applyStatus(StatusType.IMMUNE, expiresAt);
                }
            }
        }
        markActivated();
    }

    @Override
    public RoyalSanctuarySkill deepCopy() {
        return new RoyalSanctuarySkill(chargesRemaining);
    }
}
