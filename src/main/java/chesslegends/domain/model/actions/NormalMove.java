package chesslegends.domain.model.actions;

import chesslegends.domain.model.Position;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import java.util.Objects;

public record NormalMove(
        PlayerColor actorColor,
        Position from,
        Position to,
        PieceType pieceType,
        boolean promotionToQueen,
        boolean castling,
        boolean enPassant) implements GameAction {

    public NormalMove {
        Objects.requireNonNull(actorColor, "actorColor must not be null");
        Objects.requireNonNull(from, "from must not be null");
        Objects.requireNonNull(to, "to must not be null");
        Objects.requireNonNull(pieceType, "pieceType must not be null");
    }

    public static NormalMove standard(PlayerColor actorColor, Position from, Position to, PieceType pieceType) {
        return new NormalMove(actorColor, from, to, pieceType, false, false, false);
    }

    public static NormalMove promotion(PlayerColor actorColor, Position from, Position to) {
        return new NormalMove(actorColor, from, to, PieceType.PAWN, true, false, false);
    }

    public static NormalMove castle(PlayerColor actorColor, Position kingFrom, Position kingTo) {
        return new NormalMove(actorColor, kingFrom, kingTo, PieceType.KING, false, true, false);
    }

    public static NormalMove enPassant(PlayerColor actorColor, Position from, Position targetSquare) {
        return new NormalMove(actorColor, from, targetSquare, PieceType.PAWN, false, false, true);
    }

    @Override
    public PlayerColor getActorColor() {
        return actorColor;
    }

    @Override
    public Position getFrom() {
        return from;
    }

    @Override
    public Position getTo() {
        return to;
    }

    @Override
    public PieceType getPieceType() {
        return pieceType;
    }

    @Override
    public boolean isSkillAction() {
        return false;
    }
}
