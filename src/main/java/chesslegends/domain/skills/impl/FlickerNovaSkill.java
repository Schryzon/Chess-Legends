package chesslegends.domain.skills.impl;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.StatusType;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.model.pieces.King;
import chesslegends.domain.skills.AbstractCooldownSkill;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class FlickerNovaSkill extends AbstractCooldownSkill {
    public static final int COOLDOWN = 6;
    private static final int BLINK_RADIUS = 2;
    private static final int SILENCE_RADIUS = 1;

    public FlickerNovaSkill() {
        super("Flicker Nova", COOLDOWN);
    }

    @Override
    protected boolean canCasterUseSkill(GameState state, ChessPiece caster) {
        return !caster.isImmobilized();
    }

    @Override
    public List<Position> getLegalTargets(GameState state, ChessPiece caster) {
        if (!canActivate(state, caster)) {
            return Collections.emptyList();
        }
        ChessBoard board = state.getBoard();
        List<Position> targets = new ArrayList<>();
        for (int dr = -BLINK_RADIUS; dr <= BLINK_RADIUS; dr++) {
            for (int dc = -BLINK_RADIUS; dc <= BLINK_RADIUS; dc++) {
                if (dr == 0 && dc == 0) {
                    continue;
                }
                Position landing = caster.getPosition().offset(dr, dc);
                if (!board.isEmpty(landing)) {
                    continue;
                }
                if (putsEnemyKingInCheck(board, caster, landing)) {
                    continue;
                }
                targets.add(landing);
            }
        }
        return targets;
    }

    @Override
    public void applyEffect(GameState state, ChessPiece caster, Position target) {
        ChessBoard board = state.getBoard();
        board.movePiece(caster.getPosition(), target);

        long expiresAt = state.getCurrentPly() + StatusType.SILENCED.getDurationPlies();
        for (int dr = -SILENCE_RADIUS; dr <= SILENCE_RADIUS; dr++) {
            for (int dc = -SILENCE_RADIUS; dc <= SILENCE_RADIUS; dc++) {
                if (dr == 0 && dc == 0) {
                    continue;
                }
                Position adjacent = target.offset(dr, dc);
                ChessPiece occupant = board.getPiece(adjacent);
                if (occupant != null && occupant.getOwner() != caster.getOwner()) {
                    occupant.applyStatus(StatusType.SILENCED, expiresAt);
                }
            }
        }
        markActivated();
    }

    @Override
    public FlickerNovaSkill deepCopy() {
        FlickerNovaSkill copy = new FlickerNovaSkill();
        copyCooldownStateTo(copy);
        return copy;
    }

    // Prevents teleport-checkmate exploits over intact pawn walls.
    private boolean putsEnemyKingInCheck(ChessBoard board, ChessPiece caster, Position landing) {
        ChessBoard simulation = board.deepCopy();
        simulation.movePiece(caster.getPosition(), landing);
        PlayerColor casterColor = caster.getOwner();
        King enemyKing = simulation.findKing(casterColor.opponent());
        if (enemyKing == null) {
            return false;
        }
        for (ChessPiece ally : simulation.getPieces(casterColor)) {
            if (ally.attacksSquare(simulation, enemyKing.getPosition())) {
                return true;
            }
        }
        return false;
    }
}
