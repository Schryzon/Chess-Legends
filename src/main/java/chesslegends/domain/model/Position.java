package chesslegends.domain.model;

// Row 0 is rank 8 (Black back rank); row 7 is rank 1 (White back rank).
public record Position(int row, int col) {
    public static final int BOARD_SIZE = 8;

    public boolean isValid() {
        return row >= 0 && row < BOARD_SIZE && col >= 0 && col < BOARD_SIZE;
    }

    public Position offset(int rowDelta, int colDelta) {
        return new Position(row + rowDelta, col + colDelta);
    }

    public int chebyshevDistance(Position other) {
        int rowDiff = Math.abs(this.row - other.row);
        int colDiff = Math.abs(this.col - other.col);
        return Math.max(rowDiff, colDiff);
    }

    public String toAlgebraic() {
        if (!isValid()) {
            throw new IllegalStateException("Position out of bounds: " + row + "," + col);
        }
        char file = (char) ('a' + col);
        int rank = BOARD_SIZE - row;
        return "" + file + rank;
    }

    public static Position fromAlgebraic(String square) {
        if (square == null || square.length() != 2) {
            throw new IllegalArgumentException("Invalid square notation: " + square);
        }
        char file = Character.toLowerCase(square.charAt(0));
        char rankChar = square.charAt(1);
        if (file < 'a' || file > 'h' || rankChar < '1' || rankChar > '8') {
            throw new IllegalArgumentException("Square out of board range: " + square);
        }
        int col = file - 'a';
        int row = BOARD_SIZE - (rankChar - '0');
        return new Position(row, col);
    }
}
