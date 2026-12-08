package chesslegends.domain.model.actions;

import chesslegends.domain.model.Position;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;

public interface GameAction {
    PlayerColor getActorColor();

    Position getFrom();

    Position getTo();

    PieceType getPieceType();

    boolean isSkillAction();
}
