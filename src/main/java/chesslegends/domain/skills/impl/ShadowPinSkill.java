package chesslegends.domain.skills.impl;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.StatusType;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.model.pieces.Knight;
import chesslegends.domain.skills.AbstractCooldownSkill;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ShadowPinSkill extends AbstractCooldownSkill {
    public static final int COOLDOWN = 5;

    public ShadowPinSkill() {
        super("Shadow Pin", COOLDOWN);
    }

    @Override
    public List<Position> getLegalTargets(GameState state, ChessPiece caster) {
        if (!canActivate(state, caster)) {
            return Collections.emptyList();
        }
        ChessBoard board = state.getBoard();
        List<Position> targets = new ArrayList<>();
        for (int[] offset : Knight.JUMP_OFFSETS) {
            Position candidate = caster.getPosition().offset(offset[0], offset[1]);
            if (!candidate.isValid()) {
                continue;
            }
            ChessPiece occupant = board.getPiece(candidate);
            if (occupant == null || occupant.getOwner() == caster.getOwner()) {
                continue;
            }
            if (occupant.getPieceType() == PieceType.KING || occupant.isProtectedFromEnemySkills()) {
                continue;
            }
            targets.add(candidate);
        }
        return targets;
    }

    @Override
    public void applyEffect(GameState state, ChessPiece caster, Position target) {
        ChessPiece enemy = state.getBoard().getPiece(target);
        if (enemy != null) {
            long expiresAt = state.getCurrentPly() + StatusType.ROOTED.getDurationPlies();
            enemy.applyStatus(StatusType.ROOTED, expiresAt);
        }
        markActivated();
    }

    @Override
    public ShadowPinSkill deepCopy() {
        ShadowPinSkill copy = new ShadowPinSkill();
        copyCooldownStateTo(copy);
        return copy;
    }
}
