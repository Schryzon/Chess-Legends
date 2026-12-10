import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

// Cross-platform JDK single-file launcher for Chess Legends: Beng Beng (Windows, macOS, Linux).
// Usage: java scripts/DemoLauncher.java [start|stop|restart|status|build|fg|help]
public final class DemoLauncher {

    private static final String MAIN_CLASS = "chesslegends.app.Main";
    private static final String PID_FILE_NAME = ".demo.pid";
    private static final String LOG_FILE_NAME = ".demo.log";

    private DemoLauncher() {
    }

    public static void main(String[] args) throws Exception {
        String command = (args.length == 0 || args[0].isBlank())
                ? "start"
                : args[0].trim().toLowerCase(Locale.ROOT);

        Path root = resolveProjectRoot();
        int exitCode = switch (command) {
            case "start" -> startDemo(root, false);
            case "fg", "foreground" -> startDemo(root, true);
            case "stop" -> stopDemo(root);
            case "restart" -> {
                stopDemo(root);
                yield startDemo(root, false);
            }
            case "status" -> showStatus(root);
            case "build", "compile" -> compileSources(root, true) ? 0 : 1;
            case "help", "-h", "--help" -> {
                printUsage();
                yield 0;
            }
            default -> {
                System.err.println("Unknown command: " + command);
                printUsage();
                yield 1;
            }
        };
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    private static int startDemo(Path root, boolean foreground) throws Exception {
        Optional<ProcessHandle> existing = findRunningDemo(root);
        if (existing.isPresent()) {
            System.out.println("Chess Legends is already running (PID " + existing.get().pid() + ").");
            System.out.println("Use 'stop' or 'restart' to control it.");
            return 0;
        }

        if (needsCompile(root)) {
            System.out.println("Compiling Chess Legends sources...");
            if (!compileSources(root, false)) {
                return 1;
            }
        }

        String javaBin = resolveJdkTool("java");
        String classpath = "out" + File.pathSeparator + "lib" + File.separator + "*";
        ProcessBuilder pb = new ProcessBuilder(javaBin, "-cp", classpath, MAIN_CLASS);
        pb.directory(root.toFile());

        if (foreground) {
            pb.inheritIO();
            System.out.println("Launching Chess Legends in foreground (press Ctrl+C or close window to stop)...");
            Process proc = pb.start();
            writePid(root, proc.pid());
            try {
                return proc.waitFor();
            } finally {
                deleteQuietly(root.resolve(PID_FILE_NAME));
            }
        }

        Path logFile = root.resolve(LOG_FILE_NAME);
        pb.redirectErrorStream(true);
        pb.redirectOutput(ProcessBuilder.Redirect.to(logFile.toFile()));

        Process proc = pb.start();
        writePid(root, proc.pid());

        // Brief startup health check so immediate launch errors surface directly in the terminal.
        boolean exitedEarly = proc.waitFor(450, TimeUnit.MILLISECONDS);
        if (exitedEarly) {
            deleteQuietly(root.resolve(PID_FILE_NAME));
            System.err.println("Chess Legends exited immediately (code " + proc.exitValue() + ").");
            if (Files.isRegularFile(logFile)) {
                System.err.println(Files.readString(logFile, StandardCharsets.UTF_8));
            }
            return 1;
        }

        System.out.println("Started Chess Legends: Beng Beng (PID " + proc.pid() + ").");
        System.out.println("Log file: " + logFile.getFileName());
        System.out.println("Stop anytime with: ./demo.sh stop (macOS/Linux) or .\\demo.bat stop (Windows)");
        return 0;
    }

    private static int stopDemo(Path root) throws Exception {
        Path pidFile = root.resolve(PID_FILE_NAME);
        Optional<ProcessHandle> running = findRunningDemo(root);
        if (running.isEmpty()) {
            deleteQuietly(pidFile);
            System.out.println("Chess Legends is not running.");
            return 0;
        }

        ProcessHandle handle = running.get();
        long pid = handle.pid();
        handle.destroy();
        try {
            handle.onExit().get(2500, TimeUnit.MILLISECONDS);
        } catch (Exception ignored) {
            if (handle.isAlive()) {
                handle.destroyForcibly();
                try {
                    handle.onExit().get(1500, TimeUnit.MILLISECONDS);
                } catch (Exception ignoredAgain) {
                    // Best-effort forced shutdown.
                }
            }
        }

        deleteQuietly(pidFile);
        System.out.println("Stopped Chess Legends (PID " + pid + ").");
        return 0;
    }

    private static int showStatus(Path root) {
        Optional<ProcessHandle> running = findRunningDemo(root);
        if (running.isPresent()) {
            System.out.println("Status: RUNNING (PID " + running.get().pid() + ")");
            return 0;
        }
        deleteQuietly(root.resolve(PID_FILE_NAME));
        System.out.println("Status: STOPPED");
        return 0;
    }

    private static boolean needsCompile(Path root) throws IOException {
        Path outDir = root.resolve("out");
        Path mainClassFile = outDir.resolve("chesslegends").resolve("app").resolve("Main.class");
        if (!Files.isRegularFile(mainClassFile)) {
            return true;
        }
        FileTime newestSource = newestModifiedTime(root.resolve("src").resolve("main").resolve("java"), ".java");
        FileTime oldestOrLatestClass = newestModifiedTime(outDir, ".class");
        if (newestSource == null || oldestOrLatestClass == null) {
            return true;
        }
        return newestSource.compareTo(oldestOrLatestClass) > 0;
    }

    private static boolean compileSources(Path root, boolean clean) throws Exception {
        Path srcDir = root.resolve("src").resolve("main").resolve("java");
        Path outDir = root.resolve("out");
        if (clean && Files.exists(outDir)) {
            deleteDirectory(outDir);
        }
        Files.createDirectories(outDir);

        List<String> sourcePaths = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(srcDir)) {
            stream.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".java"))
                    .sorted()
                    .forEach(p -> sourcePaths.add(p.toAbsolutePath().toString()));
        }
        if (sourcePaths.isEmpty()) {
            System.err.println("No Java sources found under " + srcDir);
            return false;
        }

        Path argFile = Files.createTempFile("chesslegends-javac-", ".args");
        try {
            List<String> lines = new ArrayList<>();
            lines.add("-encoding");
            lines.add("UTF-8");
            lines.add("-cp");
            lines.add(quoteArg("lib" + File.separator + "*"));
            lines.add("-d");
            lines.add(quoteArg(outDir.toAbsolutePath().toString()));
            for (String src : sourcePaths) {
                lines.add(quoteArg(src));
            }
            Files.write(argFile, lines, StandardCharsets.UTF_8);

            String javacBin = resolveJdkTool("javac");
            ProcessBuilder pb = new ProcessBuilder(javacBin, "@" + argFile.toAbsolutePath());
            pb.directory(root.toFile());
            pb.inheritIO();
            int exit = pb.start().waitFor();
            if (exit != 0) {
                System.err.println("Compilation failed with exit code " + exit + ".");
                return false;
            }
            System.out.println("Compiled " + sourcePaths.size() + " Java source files cleanly.");
            return true;
        } finally {
            deleteQuietly(argFile);
        }
    }

    private static Optional<ProcessHandle> findRunningDemo(Path root) {
        Path pidFile = root.resolve(PID_FILE_NAME);
        if (!Files.isRegularFile(pidFile)) {
            return Optional.empty();
        }
        try {
            String raw = Files.readString(pidFile, StandardCharsets.UTF_8).trim();
            if (raw.isEmpty()) {
                return Optional.empty();
            }
            long pid = Long.parseLong(raw);
            Optional<ProcessHandle> opt = ProcessHandle.of(pid);
            if (opt.isEmpty() || !opt.get().isAlive()) {
                return Optional.empty();
            }
            // Guard against recycled PIDs belonging to an unrelated OS process.
            String cmd = opt.get().info().command().orElse("").toLowerCase(Locale.ROOT);
            if (!cmd.isEmpty() && !cmd.contains("java")) {
                return Optional.empty();
            }
            return opt;
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private static Path resolveProjectRoot() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (Files.isDirectory(cwd.resolve("src").resolve("main").resolve("java"))) {
            return cwd;
        }
        Path parent = cwd.getParent();
        if (parent != null && Files.isDirectory(parent.resolve("src").resolve("main").resolve("java"))) {
            return parent;
        }
        throw new IllegalStateException("Cannot locate Chess Legends project root (expected src/main/java).");
    }

    private static String resolveJdkTool(String toolName) {
        boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        String exe = windows ? toolName + ".exe" : toolName;
        Path candidate = Path.of(System.getProperty("java.home"), "bin", exe);
        if (Files.isExecutable(candidate)) {
            return candidate.toAbsolutePath().toString();
        }
        return toolName;
    }

    private static FileTime newestModifiedTime(Path dir, String suffix) throws IOException {
        if (!Files.isDirectory(dir)) {
            return null;
        }
        try (Stream<Path> stream = Files.walk(dir)) {
            return stream.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(suffix))
                    .map(p -> {
                        try {
                            return Files.getLastModifiedTime(p);
                        } catch (IOException ex) {
                            return FileTime.fromMillis(0L);
                        }
                    })
                    .max(Comparator.naturalOrder())
                    .orElse(null);
        }
    }

    private static void writePid(Path root, long pid) throws IOException {
        Files.writeString(root.resolve(PID_FILE_NAME), Long.toString(pid) + System.lineSeparator(), StandardCharsets.UTF_8);
    }

    private static void deleteDirectory(Path dir) throws IOException {
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(DemoLauncher::deleteQuietly);
        }
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // Ignore transient lock on cleanup.
        }
    }

    private static String quoteArg(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private static void printUsage() {
        System.out.println("Chess Legends: Beng Beng - Cross-OS Demo Launcher");
        System.out.println();
        System.out.println("Commands:");
        System.out.println("  start     Build if needed and launch demo in background (default)");
        System.out.println("  stop      Stop the running demo cleanly");
        System.out.println("  restart   Stop, rebuild if needed, and start fresh");
        System.out.println("  status    Check whether the demo is currently running");
        System.out.println("  build     Force a clean recompile into out/");
        System.out.println("  fg        Run demo in foreground attached to this terminal");
        System.out.println();
        System.out.println("Examples:");
        System.out.println("  Windows:      .\\demo.bat start   |   .\\demo.bat stop");
        System.out.println("  macOS/Linux:  ./demo.sh start    |   ./demo.sh stop");
        System.out.println("  Any OS (JDK): java scripts/DemoLauncher.java start");
    }
}
