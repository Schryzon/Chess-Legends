package chesslegends.domain.rules;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.actions.GameAction;
import chesslegends.domain.model.actions.NormalMove;
import chesslegends.domain.model.actions.SkillAction;
import chesslegends.domain.model.enums.EndReason;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.pieces.ChessPiece;

// Formats moves in FIDE Standard Algebraic Notation (SAN) and custom ASCII skill notation.
public final class AlgebraicNotationFormatter {

    private AlgebraicNotationFormatter() {
    }

    public static String skillCode(PieceType type) {
        return switch (type) {
            case PAWN -> "DM";
            case KNIGHT -> "SP";
            case BISHOP -> "PF";
            case ROOK -> "AF";
            case QUEEN -> "FN";
            case KING -> "RS";
        };
    }

    public static String skillDisplayName(PieceType type) {
        return switch (type) {
            case PAWN -> "Double March";
            case KNIGHT -> "Shadow Pin";
            case BISHOP -> "Purify";
            case ROOK -> "Aegis Fortify";
            case QUEEN -> "Flicker Nova";
            case KING -> "Royal Sanctuary";
        };
    }

    // Computes SAN disambiguation against pre-move legal contenders before the board mutates.
    public static String computeDisambiguation(GameState preMoveState, RuleEngine ruleEngine, GameAction action) {
        if (!(action instanceof NormalMove move)) {
            return "";
        }
        PieceType type = move.pieceType();
        if (move.castling() || type == PieceType.PAWN || type == PieceType.KING) {
            return "";
        }

        ChessBoard board = preMoveState.getBoard();
        boolean conflict = false;
        boolean sameFile = false;
        boolean sameRank = false;

        for (ChessPiece other : board.getPieces(move.actorColor())) {
            if (other.getPieceType() != type || other.getPosition().equals(move.from())) {
                continue;
            }
            if (!canPseudoReach(other, board, move.to())) {
                continue;
            }
            NormalMove contender = NormalMove.standard(move.actorColor(), other.getPosition(), move.to(), type);
            if (!ruleEngine.isActionLegal(preMoveState, contender)) {
                continue;
            }
            conflict = true;
            if (other.getPosition().col() == move.from().col()) {
                sameFile = true;
            }
            if (other.getPosition().row() == move.from().row()) {
                sameRank = true;
            }
        }

        if (!conflict) {
            return "";
        }
        if (!sameFile) {
            return String.valueOf(fileChar(move.from()));
        }
        if (!sameRank) {
            return String.valueOf(rankChar(move.from()));
        }
        return move.from().toAlgebraic();
    }

    public static String formatBaseNotation(
            GameAction action,
            PieceType capturedType,
            String disambiguation) {
        if (action instanceof SkillAction skillAction) {
            return skillCode(skillAction.casterPieceType()) + "@" + skillAction.targetPosition().toAlgebraic();
        }
        if (!(action instanceof NormalMove move)) {
            return action.getFrom().toAlgebraic() + "-" + action.getTo().toAlgebraic();
        }
        if (move.castling()) {
            return move.to().col() == 6 ? "O-O" : "O-O-O";
        }

        StringBuilder sb = new StringBuilder();
        boolean isCapture = capturedType != null || move.enPassant();
        if (move.pieceType() == PieceType.PAWN) {
            if (isCapture) {
                sb.append(fileChar(move.from())).append('x');
            }
            sb.append(move.to().toAlgebraic());
            if (move.promotionToQueen()) {
                sb.append("=Q");
            }
            return sb.toString();
        }

        sb.append(move.pieceType().getSymbol());
        if (disambiguation != null && !disambiguation.isEmpty()) {
            sb.append(disambiguation);
        }
        if (isCapture) {
            sb.append('x');
        }
        sb.append(move.to().toAlgebraic());
        return sb.toString();
    }

    public static String appendCheckSuffix(String baseNotation, GameState postMoveState, RuleEngine ruleEngine) {
        if (postMoveState.getStatus().isTerminal() && postMoveState.getEndReason() == EndReason.CHECKMATE) {
            return baseNotation + "#";
        }
        if (postMoveState.getStatus() == MatchStatus.IN_PROGRESS
                && ruleEngine.isKingInCheck(postMoveState.getBoard(), postMoveState.getActiveColor())) {
            return baseNotation + "+";
        }
        return baseNotation;
    }

    public static String formatIndexedMove(int plyNumber, String notation) {
        int fullMove = (plyNumber + 1) / 2;
        return (plyNumber % 2 == 1)
                ? fullMove + ". " + notation
                : fullMove + "... " + notation;
    }

    public static String resultToken(MatchStatus status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case WHITE_WIN -> "1-0";
            case BLACK_WIN -> "0-1";
            case DRAW -> "1/2-1/2";
            default -> "";
        };
    }

    private static boolean canPseudoReach(ChessPiece piece, ChessBoard board, Position target) {
        for (NormalMove candidate : piece.getPseudoLegalMoves(board)) {
            if (candidate.to().equals(target)) {
                return true;
            }
        }
        return false;
    }

    private static char fileChar(Position pos) {
        return (char) ('a' + pos.col());
    }

    private static char rankChar(Position pos) {
        return (char) ('0' + (Position.BOARD_SIZE - pos.row()));
    }
}
