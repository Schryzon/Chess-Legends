package chesslegends.concurrency;

import chesslegends.domain.model.GameSession;
import chesslegends.domain.model.GameSnapshot;
import chesslegends.domain.model.GameState;
import chesslegends.domain.model.actions.GameAction;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;

public final class AiWorkerThread extends Thread {

    private final GameSession session;
    private final GameState snapshotCopy;
    private final long expectedRevision;
    private final long budgetMs;
    private final long minThinkMs;
    private final AiActionSolver solver;
    private final Consumer<GameSnapshot> onActionCommitted;
    private final Runnable onWorkerFinished;
    private volatile boolean cancelled;

    public AiWorkerThread(
            GameSession session,
            GameState snapshotCopy,
            long expectedRevision,
            long budgetMs,
            AiActionSolver solver,
            Consumer<GameSnapshot> onActionCommitted,
            Runnable onWorkerFinished) {
        this(session, snapshotCopy, expectedRevision, budgetMs, 0L, solver, onActionCommitted, onWorkerFinished);
    }

    public AiWorkerThread(
            GameSession session,
            GameState snapshotCopy,
            long expectedRevision,
            long budgetMs,
            long minThinkMs,
            AiActionSolver solver,
            Consumer<GameSnapshot> onActionCommitted,
            Runnable onWorkerFinished) {
        super("AiWorkerThread-rev" + expectedRevision);
        setDaemon(true);
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.snapshotCopy = Objects.requireNonNull(snapshotCopy, "snapshotCopy must not be null");
        this.expectedRevision = expectedRevision;
        this.budgetMs = Math.max(1L, budgetMs);
        this.minThinkMs = Math.max(0L, Math.min(minThinkMs, this.budgetMs));
        this.solver = Objects.requireNonNull(solver, "solver must not be null");
        this.onActionCommitted = Objects.requireNonNull(onActionCommitted, "onActionCommitted must not be null");
        this.onWorkerFinished = Objects.requireNonNull(onWorkerFinished, "onWorkerFinished must not be null");
    }

    public void cancel() {
        cancelled = true;
        interrupt();
    }

    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void run() {
        try {
            long startNs = System.nanoTime();
            long deadlineNs = startNs + budgetMs * 1_000_000L;
            GameAction chosen = solver.chooseAction(
                    snapshotCopy,
                    budgetMs,
                    () -> cancelled || System.nanoTime() >= deadlineNs);
            if (cancelled || chosen == null) {
                return;
            }
            waitRemainingHumanPace(startNs);
            if (cancelled) {
                return;
            }
            boolean applied = session.applyActionSynchronized(chosen, expectedRevision);
            if (!applied || cancelled) {
                return;
            }
            GameSnapshot updated = session.createSnapshotSynchronized();
            SwingUtilities.invokeLater(() -> onActionCommitted.accept(updated));
        } finally {
            SwingUtilities.invokeLater(onWorkerFinished);
        }
    }

    // Holds fast early searches briefly in interruptible slices so players can read the board or premove.
    private void waitRemainingHumanPace(long startNs) {
        if (minThinkMs <= 0L) {
            return;
        }
        long targetEndNs = startNs + minThinkMs * 1_000_000L;
        while (!cancelled) {
            long remainingNs = targetEndNs - System.nanoTime();
            if (remainingNs <= 0L) {
                return;
            }
            long sleepMs = Math.min(25L, (remainingNs + 999_999L) / 1_000_000L);
            try {
                Thread.sleep(sleepMs);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}
