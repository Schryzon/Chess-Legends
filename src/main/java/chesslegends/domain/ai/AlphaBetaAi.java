package chesslegends.domain.ai;

import chesslegends.domain.model.ChessBoard;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.RecordedMove;
import chesslegends.domain.model.actions.GameAction;
import chesslegends.domain.model.actions.NormalMove;
import chesslegends.domain.model.enums.AiDifficulty;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PieceType;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.TimeControl;
import chesslegends.domain.model.pieces.ChessPiece;
import chesslegends.domain.rules.RuleEngine;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;

public final class AlphaBetaAi implements AiEngine {
    private static final int INF = 10_000_000;
    private static final int EASY_JITTER_CP = 65;
    private static final int MAX_QUIESCENCE_DEPTH = 3;
    private static final int REVERSAL_PENALTY_CP = 18;

    private final RuleEngine ruleEngine;
    private final BoardEvaluator evaluator;
    private final AiDifficulty fixedDifficulty;

    public AlphaBetaAi() {
        this(new RuleEngine(), null);
    }

    public AlphaBetaAi(AiDifficulty fixedDifficulty) {
        this(new RuleEngine(), fixedDifficulty);
    }

    public AlphaBetaAi(RuleEngine ruleEngine, AiDifficulty fixedDifficulty) {
        this.ruleEngine = Objects.requireNonNull(ruleEngine, "ruleEngine must not be null");
        this.evaluator = new BoardEvaluator(this.ruleEngine);
        this.fixedDifficulty = fixedDifficulty;
    }

    @Override
    public GameAction chooseAction(GameState snapshot, long timeBudgetMs, BooleanSupplier cancelled) {
        Objects.requireNonNull(snapshot, "snapshot must not be null");
        BooleanSupplier stopSignal = cancelled == null ? () -> false : cancelled;
        if (snapshot.getStatus() != MatchStatus.IN_PROGRESS) {
            return null;
        }

        List<GameAction> rootActions = ruleEngine.generateLegalActions(snapshot);
        if (rootActions.isEmpty()) {
            return null;
        }
        if (rootActions.size() == 1) {
            return rootActions.get(0);
        }

        PlayerColor aiColor = snapshot.getActiveColor();
        AiDifficulty difficulty = resolveDifficulty(snapshot);
        int maxDepth = difficulty.getMaxDepth();
        long safeBudgetMs = Math.max(TimeControl.MIN_AI_BUDGET_MS, timeBudgetMs);
        long deadlineNs = System.nanoTime() + safeBudgetMs * 1_000_000L;

        List<GameAction> ordered = orderActions(snapshot, rootActions, null);

        // Tactical rule layer: commit immediate checkmate in 1 ply without full tree search.
        for (GameAction candidate : ordered) {
            GameState sim = snapshot.deepCopy();
            if (ruleEngine.applyAction(sim, candidate)
                    && sim.getStatus().isTerminal()
                    && sim.getStatus().getWinnerColor() == aiColor) {
                return candidate;
            }
        }

        GameAction bestOverall = ordered.get(0);
        for (int depth = 1; depth <= maxDepth; depth++) {
            if (depth > 1 && isTimeUp(deadlineNs, stopSignal)) {
                break;
            }
            try {
                List<GameAction> searchOrder = orderActions(snapshot, rootActions, bestOverall);
                SearchOutcome outcome = searchRoot(
                        snapshot,
                        searchOrder,
                        depth,
                        aiColor,
                        difficulty,
                        deadlineNs,
                        stopSignal,
                        depth > 1);
                if (outcome.action != null) {
                    bestOverall = outcome.action;
                }
                if (outcome.score >= BoardEvaluator.CHECKMATE_SCORE - 500) {
                    break;
                }
            } catch (SearchAbortedException aborted) {
                break;
            }
        }
        return bestOverall;
    }

    private SearchOutcome searchRoot(
            GameState rootState,
            List<GameAction> actions,
            int depth,
            PlayerColor aiColor,
            AiDifficulty difficulty,
            long deadlineNs,
            BooleanSupplier stopSignal,
            boolean allowAbort) {
        int alpha = -INF;
        int beta = INF;
        int bestScore = -INF;
        GameAction bestAction = actions.get(0);
        RecordedMove previousOwnQuiet = findPreviousOwnQuietMove(rootState, aiColor);

        for (GameAction action : actions) {
            if (allowAbort && isTimeUp(deadlineNs, stopSignal)) {
                throw SearchAbortedException.INSTANCE;
            }
            GameState next = rootState.deepCopy();
            if (!ruleEngine.applyAction(next, action)) {
                continue;
            }
            int score = alphaBeta(next, depth - 1, alpha, beta, false, aiColor, deadlineNs, stopSignal, allowAbort);
            if (score > 50 && isImmediateReversal(rootState.getBoard(), action, previousOwnQuiet)) {
                score -= REVERSAL_PENALTY_CP;
            }
            if (difficulty == AiDifficulty.EASY && Math.abs(score) < BoardEvaluator.CHECKMATE_SCORE / 2) {
                score += ThreadLocalRandom.current().nextInt(-EASY_JITTER_CP, EASY_JITTER_CP + 1);
            }
            if (score > bestScore) {
                bestScore = score;
                bestAction = action;
            }
            alpha = Math.max(alpha, bestScore);
        }
        return new SearchOutcome(bestAction, bestScore);
    }

    private int alphaBeta(
            GameState state,
            int depth,
            int alpha,
            int beta,
            boolean maximizing,
            PlayerColor aiColor,
            long deadlineNs,
            BooleanSupplier stopSignal,
            boolean allowAbort) {
        if (allowAbort && isTimeUp(deadlineNs, stopSignal)) {
            throw SearchAbortedException.INSTANCE;
        }
        if (state.getStatus().isTerminal()) {
            return evaluator.evaluate(state, aiColor);
        }
        if (depth <= 0) {
            return quiescence(state, MAX_QUIESCENCE_DEPTH, alpha, beta, maximizing, aiColor, deadlineNs, stopSignal, allowAbort);
        }

        List<GameAction> legal = ruleEngine.generateLegalActions(state);
        if (legal.isEmpty()) {
            return evaluator.evaluate(state, aiColor);
        }
        List<GameAction> ordered = orderActions(state, legal, null);

        if (maximizing) {
            int value = -INF;
            for (GameAction action : ordered) {
                GameState next = state.deepCopy();
                if (!ruleEngine.applyAction(next, action)) {
                    continue;
                }
                int child = alphaBeta(next, depth - 1, alpha, beta, false, aiColor, deadlineNs, stopSignal, allowAbort);
                value = Math.max(value, child);
                alpha = Math.max(alpha, value);
                if (alpha >= beta) {
                    break;
                }
            }
            return value;
        }

        int value = INF;
        for (GameAction action : ordered) {
            GameState next = state.deepCopy();
            if (!ruleEngine.applyAction(next, action)) {
                continue;
            }
            int child = alphaBeta(next, depth - 1, alpha, beta, true, aiColor, deadlineNs, stopSignal, allowAbort);
            value = Math.min(value, child);
            beta = Math.min(beta, value);
            if (beta <= alpha) {
                break;
            }
        }
        return value;
    }

    // Depth-capped tactical quiescence eliminates capture horizon blunders within strict clock budgets.
    private int quiescence(
            GameState state,
            int qDepth,
            int alpha,
            int beta,
            boolean maximizing,
            PlayerColor aiColor,
            long deadlineNs,
            BooleanSupplier stopSignal,
            boolean allowAbort) {
        if (allowAbort && isTimeUp(deadlineNs, stopSignal)) {
            throw SearchAbortedException.INSTANCE;
        }
        int standPat = evaluator.evaluate(state, aiColor);
        if (qDepth <= 0 || state.getStatus().isTerminal()) {
            return standPat;
        }

        if (maximizing) {
            if (standPat >= beta) {
                return standPat;
            }
            alpha = Math.max(alpha, standPat);
        } else {
            if (standPat <= alpha) {
                return standPat;
            }
            beta = Math.min(beta, standPat);
        }

        List<NormalMove> tacticalMoves = ruleEngine.generateLegalTacticalMoves(state);
        if (tacticalMoves.isEmpty()) {
            return standPat;
        }
        List<GameAction> ordered = orderActions(state, new ArrayList<>(tacticalMoves), null);

        if (maximizing) {
            int best = standPat;
            for (GameAction move : ordered) {
                if (allowAbort && isTimeUp(deadlineNs, stopSignal)) {
                    throw SearchAbortedException.INSTANCE;
                }
                GameState next = state.deepCopy();
                if (!ruleEngine.applyAction(next, move)) {
                    continue;
                }
                int score = quiescence(next, qDepth - 1, alpha, beta, false, aiColor, deadlineNs, stopSignal, allowAbort);
                best = Math.max(best, score);
                alpha = Math.max(alpha, best);
                if (alpha >= beta) {
                    break;
                }
            }
            return best;
        }

        int best = standPat;
        for (GameAction move : ordered) {
            if (allowAbort && isTimeUp(deadlineNs, stopSignal)) {
                throw SearchAbortedException.INSTANCE;
            }
            GameState next = state.deepCopy();
            if (!ruleEngine.applyAction(next, move)) {
                continue;
            }
            int score = quiescence(next, qDepth - 1, alpha, beta, true, aiColor, deadlineNs, stopSignal, allowAbort);
            best = Math.min(best, score);
            beta = Math.min(beta, best);
            if (beta <= alpha) {
                break;
            }
        }
        return best;
    }

    private static RecordedMove findPreviousOwnQuietMove(GameState state, PlayerColor aiColor) {
        List<RecordedMove> history = state.getMoveHistory();
        for (int i = history.size() - 1; i >= 0; i--) {
            RecordedMove move = history.get(i);
            if (move.getActorColor() == aiColor) {
                return (!move.skillAction() && move.capturedPiece() == null) ? move : null;
            }
        }
        return null;
    }

    private static boolean isImmediateReversal(ChessBoard board, GameAction action, RecordedMove previousOwnQuiet) {
        if (previousOwnQuiet == null || !(action instanceof NormalMove move)) {
            return false;
        }
        if (move.enPassant() || move.promotionToQueen() || move.castling() || board.getPiece(move.to()) != null) {
            return false;
        }
        return move.pieceType() == previousOwnQuiet.pieceType()
                && move.from().toAlgebraic().equals(previousOwnQuiet.toSquare())
                && move.to().toAlgebraic().equals(previousOwnQuiet.fromSquare());
    }

    private List<GameAction> orderActions(GameState state, List<GameAction> actions, GameAction pvBest) {
        ChessBoard board = state.getBoard();
        List<ScoredAction> scored = new ArrayList<>(actions.size());
        for (GameAction action : actions) {
            int priority = scoreMoveForOrdering(board, action, pvBest);
            scored.add(new ScoredAction(action, priority));
        }
        scored.sort(Comparator.comparingInt(ScoredAction::priority).reversed());
        List<GameAction> result = new ArrayList<>(scored.size());
        for (ScoredAction item : scored) {
            result.add(item.action());
        }
        return result;
    }

    private int scoreMoveForOrdering(ChessBoard board, GameAction action, GameAction pvBest) {
        if (action.equals(pvBest)) {
            return 100_000;
        }
        int score = 0;
        if (action instanceof NormalMove move) {
            ChessPiece target = board.getPiece(move.to());
            if (target != null && target.getOwner() != move.actorColor()) {
                score += 10 * target.getMaterialValue() - move.pieceType().getMaterialValue();
            }
            if (move.enPassant()) {
                score += 900;
            }
            if (move.promotionToQueen()) {
                score += 9_000;
            }
            if (move.castling()) {
                score += 350;
            }
            return score;
        }
        return switch (action.getPieceType()) {
            case KNIGHT -> 420;
            case QUEEN -> 380;
            case BISHOP -> 320;
            case ROOK -> 260;
            case PAWN -> 220;
            case KING -> 140;
        };
    }

    private AiDifficulty resolveDifficulty(GameState snapshot) {
        if (fixedDifficulty != null) {
            return fixedDifficulty;
        }
        return snapshot.getAiDifficulty() == null ? AiDifficulty.MEDIUM : snapshot.getAiDifficulty();
    }

    private static boolean isTimeUp(long deadlineNs, BooleanSupplier stopSignal) {
        return stopSignal.getAsBoolean() || System.nanoTime() >= deadlineNs;
    }

    private record ScoredAction(GameAction action, int priority) {
    }

    private record SearchOutcome(GameAction action, int score) {
    }

    private static final class SearchAbortedException extends RuntimeException {
        private static final SearchAbortedException INSTANCE = new SearchAbortedException();

        private SearchAbortedException() {
            super(null, null, false, false);
        }
    }
}
