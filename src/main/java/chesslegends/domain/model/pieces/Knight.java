package chesslegends.domain.model.pieces;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.actions.NormalMove;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.skills.impl.ShadowPinSkill;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Knight extends ChessPiece {
    public static final int[][] JUMP_OFFSETS = {
        {-2, -1}, {-2, 1}, {-1, -2}, {-1, 2},
        {1, -2}, {1, 2}, {2, -1}, {2, 1}
    };

    public Knight(String pieceId, PlayerColor owner, Position position) {
        super(pieceId, owner, position, new ShadowPinSkill());
    }

    @Override
    public PieceType getPieceType() {
        return PieceType.KNIGHT;
    }

    @Override
    public List<NormalMove> getPseudoLegalMoves(ChessBoard board) {
        if (isImmobilized()) {
            return Collections.emptyList();
        }
        List<NormalMove> moves = new ArrayList<>();
        for (int[] offset : JUMP_OFFSETS) {
            Position target = position.offset(offset[0], offset[1]);
            if (canLandOnForNormalMove(board, target)) {
                moves.add(NormalMove.standard(owner, position, target, PieceType.KNIGHT));
            }
        }
        return moves;
    }

    @Override
    public boolean attacksSquare(ChessBoard board, Position target) {
        int rowDiff = Math.abs(target.row() - position.row());
        int colDiff = Math.abs(target.col() - position.col());
        return (rowDiff == 2 && colDiff == 1) || (rowDiff == 1 && colDiff == 2);
    }

    @Override
    public Knight deepCopy() {
        Knight copy = new Knight(pieceId, owner, position);
        copyBaseStateTo(copy);
        return copy;
    }
}
