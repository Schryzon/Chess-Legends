package chesslegends.domain.model;

import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import java.util.Objects;

// Maps 1-to-1 to the 3NF match_moves table (odd plyNumber = WHITE, even = BLACK).
public record RecordedMove(
        int plyNumber,
        PieceType pieceType,
        boolean skillAction,
        String fromSquare,
        String toSquare,
        PieceType capturedPiece) {

    public RecordedMove {
        if (plyNumber < 1) {
            throw new IllegalArgumentException("plyNumber must be >= 1: " + plyNumber);
        }
        Objects.requireNonNull(pieceType, "pieceType must not be null");
        Objects.requireNonNull(fromSquare, "fromSquare must not be null");
        Objects.requireNonNull(toSquare, "toSquare must not be null");
    }

    public PlayerColor getActorColor() {
        return (plyNumber % 2 == 1) ? PlayerColor.WHITE : PlayerColor.BLACK;
    }

    public String getActionTypeCode() {
        return skillAction ? "SKILL" : "NORMAL_MOVE";
    }
}
