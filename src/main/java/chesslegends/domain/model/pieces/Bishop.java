package chesslegends.domain.model.pieces;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.actions.NormalMove;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.skills.impl.PurifySkill;
import java.util.List;

public final class Bishop extends ChessPiece {
    private static final int[][] DIAGONAL_DIRECTIONS = {
        {-1, -1}, {-1, 1}, {1, -1}, {1, 1}
    };

    public Bishop(String pieceId, PlayerColor owner, Position position) {
        super(pieceId, owner, position, new PurifySkill());
    }

    @Override
    public PieceType getPieceType() {
        return PieceType.BISHOP;
    }

    @Override
    public List<NormalMove> getPseudoLegalMoves(ChessBoard board) {
        return addSlidingMoves(board, DIAGONAL_DIRECTIONS);
    }

    @Override
    public boolean attacksSquare(ChessBoard board, Position target) {
        return attacksAlongDirections(board, target, DIAGONAL_DIRECTIONS);
    }

    @Override
    public Bishop deepCopy() {
        Bishop copy = new Bishop(pieceId, owner, position);
        copyBaseStateTo(copy);
        return copy;
    }
}
