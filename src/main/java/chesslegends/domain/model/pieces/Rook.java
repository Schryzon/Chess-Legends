package chesslegends.domain.model.pieces;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.actions.NormalMove;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.skills.impl.AegisFortifySkill;
import java.util.List;

public final class Rook extends ChessPiece {
    private static final int[][] ORTHOGONAL_DIRECTIONS = {
        {-1, 0}, {1, 0}, {0, -1}, {0, 1}
    };

    public Rook(String pieceId, PlayerColor owner, Position position) {
        super(pieceId, owner, position, new AegisFortifySkill());
    }

    @Override
    public PieceType getPieceType() {
        return PieceType.ROOK;
    }

    @Override
    public List<NormalMove> getPseudoLegalMoves(ChessBoard board) {
        return addSlidingMoves(board, ORTHOGONAL_DIRECTIONS);
    }

    @Override
    public boolean attacksSquare(ChessBoard board, Position target) {
        return attacksAlongDirections(board, target, ORTHOGONAL_DIRECTIONS);
    }

    @Override
    public Rook deepCopy() {
        Rook copy = new Rook(pieceId, owner, position);
        copyBaseStateTo(copy);
        return copy;
    }
}
