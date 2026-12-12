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

    private static final int[][] KING_ENDGAME_PST = {
        {-40, -30, -25, -20, -20, -25, -30, -40},
        {-30, -10, 0, 5, 5, 0, -10, -30},
        {-25, 0, 15, 22, 22, 15, 0, -25},
        {-20, 5, 22, 30, 30, 22, 5, -20},
        {-20, 5, 22, 30, 30, 22, 5, -20},
        {-25, 0, 15, 22, 22, 15, 0, -25},
        {-30, -10, 0, 5, 5, 0, -10, -30},
        {-40, -30, -25, -20, -20, -25, -30, -40}
    };

    private static final int[] PASSED_PAWN_RANK_BONUS = {0, 5, 10, 18, 32, 58, 95, 0};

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
        boolean skillsActive = state.isSkillsUnlocked();
        BoardSummary summary = summarizeBoard(board);
        int score = 0;

        for (ChessPiece piece : board.getAllPieces()) {
            boolean enemyHasDebuffCaster = piece.getOwner() == PlayerColor.WHITE
                    ? summary.blackHasDebuffCaster
                    : summary.whiteHasDebuffCaster;
            int pieceScore = scorePiece(board, piece, skillsActive, summary.endgame, enemyHasDebuffCaster);
            if (piece.getOwner() == perspective) {
                score += pieceScore;
            } else {
                score -= pieceScore;
            }
        }

        if (summary.endgame) {
            score += mopUpBonus(summary, perspective);
        }

        if (ruleEngine.isKingInCheck(board, perspective.opponent())) {
            score += 45;
        }
        if (ruleEngine.isKingInCheck(board, perspective)) {
            score -= 55;
        }

        // Dampen winning evaluations as the 50-move clock climbs to encourage decisive progress.
        int halfMoveClock = state.getHalfMoveClock();
        if (halfMoveClock >= 20 && Math.abs(score) > 100) {
            int keepPercent = Math.max(40, 100 - (halfMoveClock - 16));
            score = (score * keepPercent) / 100;
        }
        return score;
    }

    private int scorePiece(
            ChessBoard board,
            ChessPiece piece,
            boolean skillsActive,
            boolean endgame,
            boolean enemyHasDebuffCaster) {
        int value = piece.getMaterialValue() + pieceSquareBonus(piece, endgame);
        if (piece.getPieceType() == PieceType.PAWN && isPassedPawn(board, piece)) {
            int progress = piece.getOwner() == PlayerColor.WHITE
                    ? (7 - piece.getPosition().row())
                    : piece.getPosition().row();
            value += PASSED_PAWN_RANK_BONUS[progress];
        }
        value += statusValue(board, piece, enemyHasDebuffCaster);
        if (skillsActive) {
            Skill skill = piece.getSignatureSkill();
            if (skill != null && skill.isReady()) {
                value += readySkillBonus(piece.getPieceType());
            }
        }
        return value;
    }

    private int pieceSquareBonus(ChessPiece piece, boolean endgame) {
        Position pos = piece.getPosition();
        int row = piece.getOwner() == PlayerColor.WHITE ? pos.row() : (7 - pos.row());
        int col = pos.col();
        return switch (piece.getPieceType()) {
            case PAWN -> PAWN_PST[row][col];
            case KNIGHT -> KNIGHT_PST[row][col];
            case BISHOP -> BISHOP_PST[row][col];
            case ROOK -> ROOK_PST[row][col];
            case QUEEN -> QUEEN_PST[row][col];
            case KING -> endgame ? KING_ENDGAME_PST[row][col] : KING_PST[row][col];
        };
    }

    // Contextual status values prevent wasting cooldowns or the King ultimate when unthreatened.
    private int statusValue(ChessBoard board, ChessPiece piece, boolean enemyHasDebuffCaster) {
        int total = 0;
        PieceType type = piece.getPieceType();
        if (piece.hasStatus(StatusType.SHIELDED)) {
            total += 14;
            if (ruleEngine.isSquareAttacked(board, piece.getPosition(), piece.getOwner().opponent())) {
                total += (type == PieceType.ROOK ? 65 : 42);
            }
        }
        if (piece.hasStatus(StatusType.IMMUNE)) {
            if (enemyHasDebuffCaster) {
                total += (type == PieceType.KING || type == PieceType.QUEEN ? 10 : 6);
            } else {
                total += 2;
            }
        }
        if (piece.hasStatus(StatusType.ROOTED)) {
            total -= switch (type) {
                case QUEEN -> 95;
                case ROOK -> 65;
                case KNIGHT, BISHOP -> 45;
                default -> 18;
            };
        }
        if (piece.hasStatus(StatusType.SILENCED)) {
            total -= switch (type) {
                case QUEEN -> 38;
                case BISHOP, ROOK, KNIGHT -> 24;
                case KING -> 14;
                default -> 6;
            };
        }
        return total;
    }

    private int readySkillBonus(PieceType type) {
        return switch (type) {
            case KING -> 90;
            case QUEEN -> 22;
            case ROOK -> 18;
            case BISHOP -> 16;
            case KNIGHT -> 14;
            case PAWN -> 4;
        };
    }

    private boolean isPassedPawn(ChessBoard board, ChessPiece pawn) {
        PlayerColor enemy = pawn.getOwner().opponent();
        int dir = pawn.getOwner().getPawnDirection();
        int startRow = pawn.getPosition().row() + dir;
        int col = pawn.getPosition().col();
        for (int r = startRow; r >= 0 && r < Position.BOARD_SIZE; r += dir) {
            for (int dc = -1; dc <= 1; dc++) {
                int c = col + dc;
                if (c < 0 || c >= Position.BOARD_SIZE) {
                    continue;
                }
                ChessPiece other = board.getPiece(new Position(r, c));
                if (other != null && other.getOwner() == enemy && other.getPieceType() == PieceType.PAWN) {
                    return false;
                }
            }
        }
        return true;
    }

    private int mopUpBonus(BoardSummary summary, PlayerColor perspective) {
        if (summary.whiteKing == null || summary.blackKing == null) {
            return 0;
        }
        int materialDiff = summary.whiteNonKingMaterial - summary.blackNonKingMaterial;
        int scoreWhite = 0;
        if (materialDiff >= 400 && summary.blackNonKingMaterial <= 350) {
            scoreWhite = edgeDistanceBonus(summary.whiteKing, summary.blackKing);
        } else if (-materialDiff >= 400 && summary.whiteNonKingMaterial <= 350) {
            scoreWhite = -edgeDistanceBonus(summary.blackKing, summary.whiteKing);
        }
        return perspective == PlayerColor.WHITE ? scoreWhite : -scoreWhite;
    }

    private static int edgeDistanceBonus(Position winningKing, Position losingKing) {
        int centerDist = Math.abs(losingKing.row() - 3) + Math.abs(losingKing.col() - 3);
        int kingDist = Math.abs(winningKing.row() - losingKing.row())
                + Math.abs(winningKing.col() - losingKing.col());
        return centerDist * 12 + (14 - kingDist) * 6;
    }

    private static BoardSummary summarizeBoard(ChessBoard board) {
        int whiteMat = 0;
        int blackMat = 0;
        boolean whiteHasQueen = false;
        boolean blackHasQueen = false;
        boolean whiteHasDebuff = false;
        boolean blackHasDebuff = false;
        Position whiteKing = null;
        Position blackKing = null;

        for (ChessPiece piece : board.getAllPieces()) {
            PieceType type = piece.getPieceType();
            if (piece.getOwner() == PlayerColor.WHITE) {
                if (type == PieceType.KING) {
                    whiteKing = piece.getPosition();
                } else {
                    whiteMat += piece.getMaterialValue();
                    if (type == PieceType.QUEEN) {
                        whiteHasQueen = true;
                        whiteHasDebuff = true;
                    } else if (type == PieceType.KNIGHT) {
                        whiteHasDebuff = true;
                    }
                }
            } else {
                if (type == PieceType.KING) {
                    blackKing = piece.getPosition();
                } else {
                    blackMat += piece.getMaterialValue();
                    if (type == PieceType.QUEEN) {
                        blackHasQueen = true;
                        blackHasDebuff = true;
                    } else if (type == PieceType.KNIGHT) {
                        blackHasDebuff = true;
                    }
                }
            }
        }
        boolean endgame = (!whiteHasQueen && !blackHasQueen) || (whiteMat + blackMat <= 2400);
        return new BoardSummary(whiteMat, blackMat, endgame, whiteHasDebuff, blackHasDebuff, whiteKing, blackKing);
    }

    private record BoardSummary(
            int whiteNonKingMaterial,
            int blackNonKingMaterial,
            boolean endgame,
            boolean whiteHasDebuffCaster,
            boolean blackHasDebuffCaster,
            Position whiteKing,
            Position blackKing) {
    }
}
