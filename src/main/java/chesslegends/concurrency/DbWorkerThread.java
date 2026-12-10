package chesslegends.concurrency;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;

public final class DbWorkerThread {

    private static final AtomicInteger THREAD_SEQ = new AtomicInteger(1);

    private DbWorkerThread() {
    }

    public static <T> Thread runAsync(
            String taskName,
            Callable<T> task,
            Consumer<T> onSuccessEdt,
            Consumer<Throwable> onErrorEdt) {
        Objects.requireNonNull(task, "task must not be null");
        Objects.requireNonNull(onSuccessEdt, "onSuccessEdt must not be null");
        Objects.requireNonNull(onErrorEdt, "onErrorEdt must not be null");

        String name = "DbWorkerThread-" + THREAD_SEQ.getAndIncrement() + (taskName == null || taskName.isBlank() ? "" : "-" + taskName);

        Thread worker = new Thread(() -> {
            try {
                T result = task.call();
                SwingUtilities.invokeLater(() -> onSuccessEdt.accept(result));
            } catch (Throwable ex) {
                SwingUtilities.invokeLater(() -> onErrorEdt.accept(ex));
            }
        }, name);
        worker.setDaemon(true);
        worker.start();
        return worker;
    }
}
