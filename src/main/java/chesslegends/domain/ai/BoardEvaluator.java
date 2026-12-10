package chesslegends.domain.ai;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.Position;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.StatusType;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.rules.RuleEngine;
import chesslegends.domain.skills.Skill;

public final class BoardEvaluator {
    public static final int CHECKMATE_SCORE = 1_000_000;

    private static final int[][] PAWN_PST = {
        {0, 0, 0, 0, 0, 0, 0, 0},
        {50, 50, 50, 50, 50, 50, 50, 50},
        {10, 10, 20, 30, 30, 20, 10, 10},
        {5, 5, 10, 27, 27, 10, 5, 5},
        {0, 0, 0, 24, 24, 0, 0, 0},
        {5, -5, -10, 0, 0, -10, -5, 5},
        {5, 10, 10, -20, -20, 10, 10, 5},
        {0, 0, 0, 0, 0, 0, 0, 0}
    };

    private static final int[][] KNIGHT_PST = {
        {-50, -40, -30, -30, -30, -30, -40, -50},
        {-40, -20, 0, 5, 5, 0, -20, -40},
        {-30, 5, 15, 20, 20, 15, 5, -30},
        {-30, 5, 20, 25, 25, 20, 5, -30},
        {-30, 0, 20, 25, 25, 20, 0, -30},
        {-30, 5, 15, 20, 20, 15, 5, -30},
        {-40, -20, 0, 0, 0, 0, -20, -40},
        {-50, -40, -30, -30, -30, -30, -40, -50}
    };

    private static final int[][] BISHOP_PST = {
        {-20, -10, -10, -10, -10, -10, -10, -20},
        {-10, 0, 0, 0, 0, 0, 0, -10},
        {-10, 0, 10, 12, 12, 10, 0, -10},
        {-10, 5, 10, 14, 14, 10, 5, -10},
        {-10, 0, 12, 14, 14, 12, 0, -10},
        {-10, 10, 10, 10, 10, 10, 10, -10},
        {-10, 5, 0, 0, 0, 0, 5, -10},
        {-20, -10, -10, -10, -10, -10, -10, -20}
    };

    private static final int[][] ROOK_PST = {
        {0, 0, 0, 5, 5, 0, 0, 0},
        {5, 10, 10, 10, 10, 10, 10, 5},
        {-5, 0, 0, 0, 0, 0, 0, -5},
        {-5, 0, 0, 0, 0, 0, 0, -5},
        {-5, 0, 0, 0, 0, 0, 0, -5},
        {-5, 0, 0, 0, 0, 0, 0, -5},
        {-5, 0, 0, 0, 0, 0, 0, -5},
        {0, 0, 5, 10, 10, 5, 0, 0}
    };

    private static final int[][] QUEEN_PST = {
        {-20, -10, -10, -5, -5, -10, -10, -20},
        {-10, 0, 0, 0, 0, 0, 0, -10},
        {-10, 0, 5, 5, 5, 5, 0, -10},
        {-5, 0, 5, 8, 8, 5, 0, -5},
        {0, 0, 5, 8, 8, 5, 0, -5},
        {-10, 5, 5, 5, 5, 5, 0, -10},
        {-10, 0, 5, 0, 0, 0, 0, -10},
        {-20, -10, -10, -5, -5, -10, -10, -20}
    };

    private static final int[][] KING_PST = {
        {-30, -40, -40, -50, -50, -40, -40, -30},
        {-30, -40, -40, -50, -50, -40, -40, -30},
        {-30, -40, -40, -50, -50, -40, -40, -30},
        {-30, -40, -40, -50, -50, -40, -40, -30},
        {-20, -30, -30, -40, -40, -30, -30, -20},
        {-10, -20, -20, -20, -20, -20, -20, -10},
        {20, 20, 0, 0, 0, 0, 20, 20},
        {20, 30, 10, 0, 0, 10, 30, 20}
    };

    private final RuleEngine ruleEngine;

    public BoardEvaluator(RuleEngine ruleEngine) {
        this.ruleEngine = ruleEngine;
    }

    public int evaluate(GameState state, PlayerColor perspective) {
        MatchStatus status = state.getStatus();
        if (status.isTerminal()) {
            if (status == MatchStatus.DRAW) {
                return 0;
            }
            int mateMagnitude = CHECKMATE_SCORE - (int) Math.min(1000L, state.getCurrentPly());
            return status.getWinnerColor() == perspective ? mateMagnitude : -mateMagnitude;
        }

        ChessBoard board = state.getBoard();
        int score = 0;
        boolean skillsActive = state.isSkillsUnlocked();

        for (ChessPiece piece : board.getAllPieces()) {
            int pieceScore = scorePiece(piece, skillsActive);
            if (piece.getOwner() == perspective) {
                score += pieceScore;
            } else {
                score -= pieceScore;
            }
        }

        if (ruleEngine.isKingInCheck(board, perspective.opponent())) {
            score += 45;
        }
        if (ruleEngine.isKingInCheck(board, perspective)) {
            score -= 55;
        }
        return score;
    }

    private int scorePiece(ChessPiece piece, boolean skillsActive) {
        int value = piece.getMaterialValue() + pieceSquareBonus(piece);
        value += statusValue(piece);
        if (skillsActive) {
            Skill skill = piece.getSignatureSkill();
            if (skill != null && skill.isReady()) {
                value += readySkillBonus(piece.getPieceType());
            }
        }
        return value;
    }

    private int pieceSquareBonus(ChessPiece piece) {
        Position pos = piece.getPosition();
        int row = piece.getOwner() == PlayerColor.WHITE ? pos.row() : (7 - pos.row());
        int col = pos.col();
        return switch (piece.getPieceType()) {
            case PAWN -> PAWN_PST[row][col];
            case KNIGHT -> KNIGHT_PST[row][col];
            case BISHOP -> BISHOP_PST[row][col];
            case ROOK -> ROOK_PST[row][col];
            case QUEEN -> QUEEN_PST[row][col];
            case KING -> KING_PST[row][col];
        };
    }

    private int statusValue(ChessPiece piece) {
        int total = 0;
        PieceType type = piece.getPieceType();
        if (piece.hasStatus(StatusType.SHIELDED)) {
            total += (type == PieceType.ROOK ? 85 : 50);
        }
        if (piece.hasStatus(StatusType.IMMUNE)) {
            total += (type == PieceType.KING || type == PieceType.QUEEN ? 32 : 18);
        }
        if (piece.hasStatus(StatusType.ROOTED)) {
            total -= switch (type) {
                case QUEEN -> 95;
                case ROOK -> 65;
                case KNIGHT, BISHOP -> 45;
                default -> 15;
            };
        }
        if (piece.hasStatus(StatusType.SILENCED)) {
            total -= switch (type) {
                case QUEEN -> 42;
                case BISHOP, ROOK, KNIGHT -> 28;
                case KING -> 18;
                default -> 8;
            };
        }
        return total;
    }

    private int readySkillBonus(PieceType type) {
        return switch (type) {
            case QUEEN -> 18;
            case KNIGHT, ROOK, BISHOP -> 12;
            case KING -> 15;
            case PAWN -> 4;
        };
    }
}
