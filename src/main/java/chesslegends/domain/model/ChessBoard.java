package chesslegends.domain.model;

import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.pieces.Bishop;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.model.pieces.King;
import chesslegends.domain.model.pieces.Knight;
import chesslegends.domain.model.pieces.Pawn;
import chesslegends.domain.model.pieces.Queen;
import chesslegends.domain.model.pieces.Rook;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ChessBoard {
    private final ChessPiece[][] squares = new ChessPiece[Position.BOARD_SIZE][Position.BOARD_SIZE];

    public static ChessBoard createStandardBoard() {
        ChessBoard board = new ChessBoard();
        board.populateSide(PlayerColor.BLACK, 0, 1);
        board.populateSide(PlayerColor.WHITE, 7, 6);
        return board;
    }

    public ChessPiece getPiece(Position position) {
        if (position == null || !position.isValid()) {
            return null;
        }
        return squares[position.row()][position.col()];
    }

    public boolean isEmpty(Position position) {
        return position != null && position.isValid() && getPiece(position) == null;
    }

    public void placePiece(ChessPiece piece, Position position) {
        Objects.requireNonNull(piece, "piece must not be null");
        requireValid(position);
        squares[position.row()][position.col()] = piece;
        piece.setPosition(position);
    }

    public ChessPiece removePiece(Position position) {
        requireValid(position);
        ChessPiece removed = squares[position.row()][position.col()];
        squares[position.row()][position.col()] = null;
        return removed;
    }

    public ChessPiece movePiece(Position from, Position to) {
        requireValid(from);
        requireValid(to);
        ChessPiece moving = squares[from.row()][from.col()];
        if (moving == null) {
            throw new IllegalStateException("No piece at source square: " + from.toAlgebraic());
        }
        ChessPiece captured = squares[to.row()][to.col()];
        squares[from.row()][from.col()] = null;
        squares[to.row()][to.col()] = moving;
        moving.setPosition(to);
        moving.markMoved();
        return captured;
    }

    public King findKing(PlayerColor color) {
        for (int row = 0; row < Position.BOARD_SIZE; row++) {
            for (int col = 0; col < Position.BOARD_SIZE; col++) {
                ChessPiece piece = squares[row][col];
                if (piece != null && piece.getOwner() == color && piece.getPieceType() == PieceType.KING) {
                    return (King) piece;
                }
            }
        }
        return null;
    }

    public List<ChessPiece> getPieces(PlayerColor color) {
        List<ChessPiece> result = new ArrayList<>();
        for (int row = 0; row < Position.BOARD_SIZE; row++) {
            for (int col = 0; col < Position.BOARD_SIZE; col++) {
                ChessPiece piece = squares[row][col];
                if (piece != null && piece.getOwner() == color) {
                    result.add(piece);
                }
            }
        }
        return result;
    }

    public List<ChessPiece> getAllPieces() {
        List<ChessPiece> result = new ArrayList<>();
        for (int row = 0; row < Position.BOARD_SIZE; row++) {
            for (int col = 0; col < Position.BOARD_SIZE; col++) {
                ChessPiece piece = squares[row][col];
                if (piece != null) {
                    result.add(piece);
                }
            }
        }
        return result;
    }

    public ChessBoard deepCopy() {
        ChessBoard copy = new ChessBoard();
        for (int row = 0; row < Position.BOARD_SIZE; row++) {
            for (int col = 0; col < Position.BOARD_SIZE; col++) {
                ChessPiece piece = squares[row][col];
                if (piece != null) {
                    copy.squares[row][col] = piece.deepCopy();
                }
            }
        }
        return copy;
    }

    public String toAsciiString() {
        StringBuilder sb = new StringBuilder();
        for (int row = 0; row < Position.BOARD_SIZE; row++) {
            sb.append(Position.BOARD_SIZE - row).append("  ");
            for (int col = 0; col < Position.BOARD_SIZE; col++) {
                ChessPiece piece = squares[row][col];
                if (piece == null) {
                    sb.append(". ");
                    continue;
                }
                char symbol = piece.getPieceType().getSymbol();
                if (piece.getOwner() == PlayerColor.BLACK) {
                    symbol = Character.toLowerCase(symbol);
                }
                sb.append(symbol).append(' ');
            }
            sb.append('\n');
        }
        sb.append("   a b c d e f g h\n");
        return sb.toString();
    }

    private void populateSide(PlayerColor color, int backRow, int pawnRow) {
        String prefix = color == PlayerColor.WHITE ? "W_" : "B_";
        placePiece(new Rook(prefix + "ROOK_A", color, new Position(backRow, 0)), new Position(backRow, 0));
        placePiece(new Knight(prefix + "KNIGHT_B", color, new Position(backRow, 1)), new Position(backRow, 1));
        placePiece(new Bishop(prefix + "BISHOP_C", color, new Position(backRow, 2)), new Position(backRow, 2));
        placePiece(new Queen(prefix + "QUEEN_D", color, new Position(backRow, 3)), new Position(backRow, 3));
        placePiece(new King(prefix + "KING_E", color, new Position(backRow, 4)), new Position(backRow, 4));
        placePiece(new Bishop(prefix + "BISHOP_F", color, new Position(backRow, 5)), new Position(backRow, 5));
        placePiece(new Knight(prefix + "KNIGHT_G", color, new Position(backRow, 6)), new Position(backRow, 6));
        placePiece(new Rook(prefix + "ROOK_H", color, new Position(backRow, 7)), new Position(backRow, 7));

        for (int col = 0; col < Position.BOARD_SIZE; col++) {
            char file = (char) ('A' + col);
            Position pawnPos = new Position(pawnRow, col);
            placePiece(new Pawn(prefix + "PAWN_" + file, color, pawnPos), pawnPos);
        }
    }

    private static void requireValid(Position position) {
        if (position == null || !position.isValid()) {
            throw new IllegalArgumentException("Position out of bounds: " + position);
        }
    }
}
