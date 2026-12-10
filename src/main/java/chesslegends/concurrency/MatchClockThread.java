package chesslegends.concurrency;

import chesslegends.domain.model.GameSession;
import chesslegends.domain.model.GameSnapshot;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;

public final class MatchClockThread extends Thread {

    private static final long TICK_INTERVAL_MS = 100L;

    private final GameSession session;
    private final Consumer<GameSnapshot> onClockTick;
    private final Consumer<GameSnapshot> onTimeout;
    private volatile boolean running = true;

    public MatchClockThread(
            GameSession session,
            Consumer<GameSnapshot> onClockTick,
            Consumer<GameSnapshot> onTimeout) {
        super("MatchClockThread");
        setDaemon(true);
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.onClockTick = Objects.requireNonNull(onClockTick, "onClockTick must not be null");
        this.onTimeout = Objects.requireNonNull(onTimeout, "onTimeout must not be null");
    }

    public void requestStop() {
        running = false;
        interrupt();
    }

    @Override
    public void run() {
        long lastTickNs = System.nanoTime();
        while (running) {
            try {
                Thread.sleep(TICK_INTERVAL_MS);
            } catch (InterruptedException ex) {
                if (!running) {
                    return;
                }
                lastTickNs = System.nanoTime();
                continue;
            }
            if (!running) {
                return;
            }
            long nowNs = System.nanoTime();
            long elapsedMs = Math.max(0L, (nowNs - lastTickNs) / 1_000_000L);
            lastTickNs = nowNs;

            boolean timedOut = session.tickClockSynchronized(elapsedMs);
            GameSnapshot snapshot = session.createSnapshotSynchronized();

            SwingUtilities.invokeLater(() -> {
                onClockTick.accept(snapshot);
                if (timedOut) {
                    onTimeout.accept(snapshot);
                }
            });

            if (timedOut || snapshot.getStatus().isTerminal()) {
                running = false;
                return;
            }
        }
    }
}
