package chesslegends.domain.model.pieces;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.actions.NormalMove;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.skills.impl.DoubleMarchSkill;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Pawn extends ChessPiece {
    public Pawn(String pieceId, PlayerColor owner, Position position) {
        super(pieceId, owner, position, new DoubleMarchSkill());
    }

    @Override
    public PieceType getPieceType() {
        return PieceType.PAWN;
    }

    @Override
    public List<NormalMove> getPseudoLegalMoves(ChessBoard board) {
        if (isImmobilized()) {
            return Collections.emptyList();
        }
        List<NormalMove> moves = new ArrayList<>();
        int dir = owner.getPawnDirection();

        Position oneStep = position.offset(dir, 0);
        if (board.isEmpty(oneStep)) {
            moves.add(createPawnMove(oneStep));
            Position twoStep = position.offset(dir * 2, 0);
            if (!hasMoved && board.isEmpty(twoStep)) {
                moves.add(NormalMove.standard(owner, position, twoStep, PieceType.PAWN));
            }
        }

        int[] captureCols = {-1, 1};
        for (int colDelta : captureCols) {
            Position diagonal = position.offset(dir, colDelta);
            if (!diagonal.isValid()) {
                continue;
            }
            ChessPiece occupant = board.getPiece(diagonal);
            if (occupant != null && occupant.getOwner() != owner && !occupant.isProtectedFromCapture()) {
                moves.add(createPawnMove(diagonal));
            }
        }
        return moves;
    }

    @Override
    public boolean attacksSquare(ChessBoard board, Position target) {
        int expectedRow = position.row() + owner.getPawnDirection();
        return target.row() == expectedRow && Math.abs(target.col() - position.col()) == 1;
    }

    @Override
    public Pawn deepCopy() {
        Pawn copy = new Pawn(pieceId, owner, position);
        copyBaseStateTo(copy);
        return copy;
    }

    private NormalMove createPawnMove(Position target) {
        if (target.row() == owner.getPromotionRow()) {
            return NormalMove.promotion(owner, position, target);
        }
        return NormalMove.standard(owner, position, target, PieceType.PAWN);
    }
}
