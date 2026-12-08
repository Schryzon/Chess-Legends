package chesslegends.domain.model.enums;

public enum PieceType {
    PAWN("Minion", 100, 'P'),
    KNIGHT("Assassin", 320, 'N'),
    BISHOP("Support", 330, 'B'),
    ROOK("Tank", 500, 'R'),
    QUEEN("Mage", 900, 'Q'),
    KING("Lord", 20_000, 'K');

    private final String roleName;
    private final int materialValue;
    private final char symbol;

    PieceType(String roleName, int materialValue, char symbol) {
        this.roleName = roleName;
        this.materialValue = materialValue;
        this.symbol = symbol;
    }

    public String getRoleName() {
        return roleName;
    }

    public int getMaterialValue() {
        return materialValue;
    }

    public char getSymbol() {
        return symbol;
    }
}
