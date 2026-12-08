package chesslegends.domain.model;

import chesslegends.domain.model.actions.GameAction;
import chesslegends.domain.model.enums.AiDifficulty;
import chesslegends.domain.model.enums.EndReason;
import chesslegends.domain.model.enums.MatchStatus;
import chesslegends.domain.model.enums.PlayerColor;
import chesslegends.domain.model.enums.TimeControl;
import chesslegends.domain.rules.RuleEngine;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

// Serializes all canonical GameState mutations across EDT, MatchClockThread, and AiWorkerThread.
public final class GameSession {
    private final GameState state;
    private final RuleEngine ruleEngine;

    public GameSession(TimeControl timeControl, AiDifficulty aiDifficulty) {
        this(GameState.createNewMatch(timeControl, aiDifficulty), new RuleEngine());
    }

    public GameSession(GameState initialState, RuleEngine ruleEngine) {
        this.state = Objects.requireNonNull(initialState, "initialState must not be null");
        this.ruleEngine = Objects.requireNonNull(ruleEngine, "ruleEngine must not be null");
    }

    public synchronized GameSnapshot createSnapshotSynchronized() {
        boolean inCheck = ruleEngine.isKingInCheck(state.getBoard(), state.getActiveColor());
        return GameSnapshot.from(state, inCheck);
    }

    public synchronized GameState getStateCopySynchronized() {
        return state.deepCopy();
    }

    public synchronized long getCurrentRevisionSynchronized() {
        return state.getRevision();
    }

    public synchronized List<GameAction> getLegalActionsForPieceSynchronized(Position position) {
        if (state.getStatus() != MatchStatus.IN_PROGRESS) {
            return Collections.emptyList();
        }
        return ruleEngine.generateLegalActionsForPiece(state, position);
    }

    public synchronized List<GameAction> getAllLegalActionsSynchronized() {
        if (state.getStatus() != MatchStatus.IN_PROGRESS) {
            return Collections.emptyList();
        }
        return ruleEngine.generateLegalActions(state);
    }

    public synchronized boolean applyActionSynchronized(GameAction action, long expectedRevision) {
        if (state.getStatus() != MatchStatus.IN_PROGRESS) {
            return false;
        }
        if (state.getRevision() != expectedRevision) {
            return false;
        }
        return ruleEngine.applyAction(state, action);
    }

    // Returns true if the active side ran out of time and ended the match.
    public synchronized boolean tickClockSynchronized(long elapsedMs) {
        if (state.getStatus() != MatchStatus.IN_PROGRESS || elapsedMs <= 0L) {
            return false;
        }
        PlayerColor active = state.getActiveColor();
        long remaining = state.deductTimeMs(active, elapsedMs);
        if (remaining > 0L) {
            return false;
        }
        PlayerColor winner = active.opponent();
        MatchStatus winStatus = winner == PlayerColor.WHITE ? MatchStatus.WHITE_WIN : MatchStatus.BLACK_WIN;
        state.markFinished(winStatus, EndReason.TIMEOUT, Instant.now());
        state.setLastEventSummary(active + " flagged on time; " + winner + " wins");
        state.incrementRevision();
        return true;
    }

    public synchronized boolean pauseSynchronized() {
        if (state.getStatus() != MatchStatus.IN_PROGRESS) {
            return false;
        }
        state.setStatus(MatchStatus.PAUSED);
        state.setLastEventSummary("Match paused");
        state.incrementRevision();
        return true;
    }

    public synchronized boolean resumeSynchronized() {
        if (state.getStatus() != MatchStatus.PAUSED) {
            return false;
        }
        state.setStatus(MatchStatus.IN_PROGRESS);
        state.setLastEventSummary("Match resumed");
        state.incrementRevision();
        return true;
    }

    public synchronized boolean resignSynchronized(PlayerColor resigningColor) {
        Objects.requireNonNull(resigningColor, "resigningColor must not be null");
        if (state.getStatus().isTerminal()) {
            return false;
        }
        PlayerColor winner = resigningColor.opponent();
        MatchStatus winStatus = winner == PlayerColor.WHITE ? MatchStatus.WHITE_WIN : MatchStatus.BLACK_WIN;
        state.markFinished(winStatus, EndReason.RESIGNATION, Instant.now());
        state.setLastEventSummary(resigningColor + " resigned; " + winner + " wins");
        state.incrementRevision();
        return true;
    }
}
