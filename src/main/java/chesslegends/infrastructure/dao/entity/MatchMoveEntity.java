package chesslegends.infrastructure.dao.entity;

// Actor color is not stored (3NF): odd plyNumber = WHITE, even plyNumber = BLACK.
public class MatchMoveEntity {

    public static final String ACTION_NORMAL_MOVE = "NORMAL_MOVE";
    public static final String ACTION_SKILL = "SKILL";

    private long matchId;
    private int plyNumber;
    private String pieceType;
    private String actionType;
    private String fromSquare;
    private String toSquare;
    private String capturedPiece;

    public MatchMoveEntity() {
    }

    public MatchMoveEntity(int plyNumber, String pieceType, String actionType,
            String fromSquare, String toSquare, String capturedPiece) {
        this.plyNumber = plyNumber;
        this.pieceType = pieceType;
        this.actionType = actionType;
        this.fromSquare = fromSquare;
        this.toSquare = toSquare;
        this.capturedPiece = capturedPiece;
    }

    public long getMatchId() {
        return matchId;
    }

    public void setMatchId(long matchId) {
        this.matchId = matchId;
    }

    public int getPlyNumber() {
        return plyNumber;
    }

    public void setPlyNumber(int plyNumber) {
        this.plyNumber = plyNumber;
    }

    public String getPieceType() {
        return pieceType;
    }

    public void setPieceType(String pieceType) {
        this.pieceType = pieceType;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getFromSquare() {
        return fromSquare;
    }

    public void setFromSquare(String fromSquare) {
        this.fromSquare = fromSquare;
    }

    public String getToSquare() {
        return toSquare;
    }

    public void setToSquare(String toSquare) {
        this.toSquare = toSquare;
    }

    public String getCapturedPiece() {
        return capturedPiece;
    }

    public void setCapturedPiece(String capturedPiece) {
        this.capturedPiece = capturedPiece;
    }

    public String getActorColor() {
        return plyNumber % 2 == 1 ? "WHITE" : "BLACK";
    }

    @Override
    public String toString() {
        return "MatchMoveEntity{ply=" + plyNumber + ", " + pieceType + " " + actionType + " "
                + fromSquare + "->" + toSquare + (capturedPiece == null ? "" : " x" + capturedPiece) + "}";
    }
}
