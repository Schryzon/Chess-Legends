package chesslegends.domain.model.pieces;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.actions.NormalMove;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.skills.impl.FlickerNovaSkill;
import java.util.List;

public final class Queen extends ChessPiece {
    private static final int[][] ALL_DIRECTIONS = {
        {-1, -1}, {-1, 0}, {-1, 1},
        {0, -1}, {0, 1},
        {1, -1}, {1, 0}, {1, 1}
    };

    public Queen(String pieceId, PlayerColor owner, Position position) {
        super(pieceId, owner, position, new FlickerNovaSkill());
    }

    @Override
    public PieceType getPieceType() {
        return PieceType.QUEEN;
    }

    @Override
    public List<NormalMove> getPseudoLegalMoves(ChessBoard board) {
        return addSlidingMoves(board, ALL_DIRECTIONS);
    }

    @Override
    public boolean attacksSquare(ChessBoard board, Position target) {
        return attacksAlongDirections(board, target, ALL_DIRECTIONS);
    }

    @Override
    public Queen deepCopy() {
        Queen copy = new Queen(pieceId, owner, position);
        copyBaseStateTo(copy);
        return copy;
    }
}
