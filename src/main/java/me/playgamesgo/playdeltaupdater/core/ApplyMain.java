package me.playgamesgo.playdeltaupdater.core;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.stream.Stream;

public final class ApplyMain {
    public static final String PLAN_FILE = "plan.txt";
    private static final long LOCK_RETRY_MS = 60_000;

    public static void main(String[] args) throws Exception {
        Path gameDir = Paths.get(args[0]).toAbsolutePath().normalize();
        Path staging = Paths.get(args[1]).toAbsolutePath().normalize();
        long pid = Long.parseLong(args[2]);
        Path stateDir = staging.getParent();
        Files.createDirectories(stateDir);

        try (PrintStream log = new PrintStream(Files.newOutputStream(stateDir.resolve("apply.log")), true, StandardCharsets.UTF_8)) {
            log.println(Instant.now() + " waiting for game process " + pid + " to exit");
            Optional<ProcessHandle> game = ProcessHandle.of(pid);
            game.ifPresent(processHandle -> processHandle.onExit().join());
            Thread.sleep(1000);

            try {
                int version = apply(gameDir, staging, log);
                writeState(stateDir, version);
                deleteRecursively(staging);
                Files.writeString(stateDir.resolve("apply-result.txt"), "OK " + version + "\n");
                log.println(Instant.now() + " update to version " + version + " applied");
            } catch (Exception e) {
                e.printStackTrace(log);
                Files.writeString(stateDir.resolve("apply-result.txt"), "FAILED " + e + "\n");
            }
        }
    }

    private static int apply(Path gameDir, Path staging, PrintStream log) throws IOException, InterruptedException {
        List<String> lines = Files.readAllLines(staging.resolve(PLAN_FILE), StandardCharsets.UTF_8);
        int version = -1;
        for (String line : lines) {
            if (line.isBlank()) continue;
            String[] parts = line.split("\t");
            switch (parts[0]) {
                case "V" -> version = Integer.parseInt(parts[1]);
                case "W" -> {
                    Path src = inside(staging, parts[1]);
                    Path dst = inside(gameDir, parts[2]);
                    Files.createDirectories(dst.getParent());
                    retry(() -> Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING), dst, log);
                    log.println("wrote " + parts[2]);
                }
                case "D" -> {
                    Path dst = inside(gameDir, parts[1]);
                    retry(() -> Files.deleteIfExists(dst), dst, log);
                    log.println("deleted " + parts[1]);
                }
                default -> log.println("ignored plan line: " + line);
            }
        }
        if (version < 0) throw new IOException("plan has no version line");
        return version;
    }

    private static Path inside(Path root, String relative) throws IOException {
        Path resolved = root.resolve(relative).normalize();
        if (!resolved.startsWith(root)) throw new IOException("path escapes root: " + relative);
        return resolved;
    }

    private static void retry(Callable<?> action, Path path, PrintStream log) throws IOException, InterruptedException {
        long deadline = System.currentTimeMillis() + LOCK_RETRY_MS;
        while (true) {
            try {
                action.call();
                return;
            } catch (InterruptedException e) {
                throw e;
            } catch (Exception e) {
                if (System.currentTimeMillis() > deadline) throw new IOException("giving up on " + path, e);
                log.println("retrying " + path + ": " + e);
                Thread.sleep(500);
            }
        }
    }

    private static void writeState(Path stateDir, int version) throws IOException {
        Path tmp = stateDir.resolve("state.json.tmp");
        Files.writeString(tmp, "{\n  \"version\": " + version + "\n}\n", StandardCharsets.UTF_8);
        Files.move(tmp, stateDir.resolve("state.json"), StandardCopyOption.REPLACE_EXISTING);
    }

    private static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
        }
    }
}
