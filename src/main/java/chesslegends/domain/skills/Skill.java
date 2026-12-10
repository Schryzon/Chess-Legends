package chesslegends.domain.skills;

import chesslegends.domain.model.GameState;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.pieces.ChessPiece;
import java.util.List;

public interface Skill {
    String getName();

    int getCooldownTurns();

    int getRemainingCooldown();

    boolean isReady();

    boolean isUnstoppable();

    boolean canActivate(GameState state, ChessPiece caster);

    List<Position> getLegalTargets(GameState state, ChessPiece caster);

    void applyEffect(GameState state, ChessPiece caster, Position target);

    void markActivated();

    void tickOnOwnerTurnStart();

    Skill deepCopy();
}
