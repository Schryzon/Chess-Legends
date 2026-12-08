package chesslegends.domain.model.actions;

import chesslegends.domain.model.Position;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import java.util.Objects;

public record SkillAction(
        PlayerColor actorColor,
        Position casterPosition,
        Position targetPosition,
        PieceType casterPieceType) implements GameAction {

    public SkillAction {
        Objects.requireNonNull(actorColor, "actorColor must not be null");
        Objects.requireNonNull(casterPosition, "casterPosition must not be null");
        Objects.requireNonNull(targetPosition, "targetPosition must not be null");
        Objects.requireNonNull(casterPieceType, "casterPieceType must not be null");
    }

    @Override
    public PlayerColor getActorColor() {
        return actorColor;
    }

    @Override
    public Position getFrom() {
        return casterPosition;
    }

    @Override
    public Position getTo() {
        return targetPosition;
    }

    @Override
    public PieceType getPieceType() {
        return casterPieceType;
    }

    @Override
    public boolean isSkillAction() {
        return true;
    }
}
