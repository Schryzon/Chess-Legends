package chesslegends.domain.model.pieces;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.actions.NormalMove;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.skills.impl.RoyalSanctuarySkill;
import java.util.ArrayList;
import java.util.List;

public final class King extends ChessPiece {
    private static final int[][] STEP_OFFSETS = {
        {-1, -1}, {-1, 0}, {-1, 1},
        {0, -1}, {0, 1},
        {1, -1}, {1, 0}, {1, 1}
    };

    public King(String pieceId, PlayerColor owner, Position position) {
        super(pieceId, owner, position, new RoyalSanctuarySkill());
    }

    @Override
    public PieceType getPieceType() {
        return PieceType.KING;
    }

    @Override
    public List<NormalMove> getPseudoLegalMoves(ChessBoard board) {
        List<NormalMove> moves = new ArrayList<>();
        for (int[] offset : STEP_OFFSETS) {
            Position target = position.offset(offset[0], offset[1]);
            if (canLandOnForNormalMove(board, target)) {
                moves.add(NormalMove.standard(owner, position, target, PieceType.KING));
            }
        }
        return moves;
    }

    @Override
    public boolean attacksSquare(ChessBoard board, Position target) {
        int rowDiff = Math.abs(target.row() - position.row());
        int colDiff = Math.abs(target.col() - position.col());
        return (rowDiff != 0 || colDiff != 0) && Math.max(rowDiff, colDiff) == 1;
    }

    @Override
    public King deepCopy() {
        King copy = new King(pieceId, owner, position);
        copyBaseStateTo(copy);
        return copy;
    }
}
