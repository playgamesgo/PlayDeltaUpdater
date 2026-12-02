package me.playgamesgo.playdeltaupdater.client;

import lombok.Getter;
import me.playgamesgo.playdeltaupdater.PlayDeltaUpdater;
import me.playgamesgo.playdeltaupdater.core.ApplyMain;
import me.playgamesgo.playdeltaupdater.core.Hashing;
import me.playgamesgo.playdeltaupdater.core.RemoteSource;
import me.playgamesgo.playdeltaupdater.core.RepoPaths;
import me.playgamesgo.playdeltaupdater.core.model.Patch;
import me.playgamesgo.playdeltaupdater.core.model.RepoIndex;
import me.playgamesgo.playdeltaupdater.core.model.VersionEntry;
import me.playgamesgo.playdeltaupdater.core.plan.ChangeResolver;
import me.playgamesgo.playdeltaupdater.core.plan.PatchPlanner;
import me.playgamesgo.playdeltaupdater.core.plan.PlannedChange;
import me.playgamesgo.playdeltaupdater.core.plan.Resolution;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class UpdateSession {
    public enum Phase {PATCHES, RESOLVING, OBJECTS, DONE}

    public enum Choice {REMOTE, LOCAL}

    private static final int RETRIES = 3;

    private final RemoteSource remote;
    private final RepoIndex index;
    private final int fromVersion;
    private final Path gameDir;
    private final Path stagingDir;

    @Getter private volatile Phase phase = Phase.PATCHES;
    @Getter private volatile long doneBytes;
    @Getter private volatile long totalBytes;
    @Getter private volatile int doneFiles;
    @Getter private volatile int totalFiles;
    @Getter private List<Resolution> resolutions = List.of();

    public UpdateSession(RemoteSource remote, RepoIndex index, int fromVersion, Path gameDir, Path stagingDir) {
        this.remote = remote;
        this.index = index;
        this.fromVersion = fromVersion;
        this.gameDir = gameDir;
        this.stagingDir = stagingDir;
    }

    public int targetVersion() {
        return index.getLatest();
    }

    public void run() throws IOException {
        Files.deleteIfExists(stagingDir.resolve(ApplyMain.PLAN_FILE));

        List<VersionEntry> entries = index.newerThan(fromVersion);
        totalFiles = entries.size();
        List<Patch> patches = new ArrayList<>();
        for (VersionEntry entry : entries) {
            checkCancelled();
            patches.add(withRetry(() -> remote.fetchPatch(entry)));
            doneFiles++;
        }

        phase = Phase.RESOLVING;
        List<PlannedChange> plan = PatchPlanner.plan(patches);
        resolutions = new ChangeResolver(gameDir).resolveAll(plan);

        phase = Phase.OBJECTS;
        Map<String, Long> objects = new LinkedHashMap<>();
        for (Resolution r : resolutions) {
            if (r.needsObject()) objects.put(r.getChange().getFinalHash(), r.getChange().getFinalSize());
        }
        doneFiles = 0;
        totalFiles = objects.size();
        doneBytes = 0;
        totalBytes = objects.values().stream().mapToLong(Long::longValue).sum();
        for (Map.Entry<String, Long> object : objects.entrySet()) {
            checkCancelled();
            Path target = objectPath(object.getKey());
            if (!(Files.isRegularFile(target) && Hashing.sha256(target).equals(object.getKey()))) {
                long before = doneBytes;
                withRetry(() -> {
                    doneBytes = before;
                    remote.downloadObject(object.getKey(), target, n -> doneBytes += n);
                    return null;
                });
            }
            doneBytes = sumUpTo(objects, doneFiles + 1);
            doneFiles++;
        }
        phase = Phase.DONE;
    }

    public List<Resolution> conflicts() {
        List<Resolution> result = new ArrayList<>();
        for (Resolution r : resolutions) if (r.getKind() == Resolution.Kind.CONFLICT) result.add(r);
        return result;
    }

    public void writeStaging(Map<Resolution, Choice> choices) throws IOException {
        Path mergedDir = stagingDir.resolve("merged");
        Files.createDirectories(mergedDir);
        List<String> lines = new ArrayList<>();
        lines.add("V\t" + targetVersion());
        int merged = 0;
        for (Resolution r : resolutions) {
            String path = r.getChange().getPath();
            RepoPaths.resolveSafe(gameDir, path);
            switch (r.getKind()) {
                case NOOP -> {}
                case APPLY_REMOTE -> lines.add(write(r));
                case DELETE -> lines.add("D\t" + path);
                case APPLY_MERGED -> {
                    String name = "merged/" + (merged++) + ".txt";
                    Files.writeString(stagingDir.resolve(name), r.getMergedText(), StandardCharsets.UTF_8);
                    lines.add("W\t" + name + "\t" + path);
                }
                case CONFLICT -> {
                    if (choices.getOrDefault(r, Choice.REMOTE) == Choice.REMOTE) {
                        lines.add(r.getChange().isDeletion() ? "D\t" + path : write(r));
                    }
                }
            }
        }
        Path tmp = stagingDir.resolve(ApplyMain.PLAN_FILE + ".tmp");
        Files.write(tmp, lines, StandardCharsets.UTF_8);
        Files.move(tmp, stagingDir.resolve(ApplyMain.PLAN_FILE), StandardCopyOption.REPLACE_EXISTING);
        PlayDeltaUpdater.LOGGER.info("Staged update to v{} ({} operations)", targetVersion(), lines.size() - 1);
    }

    public static Map<Resolution, Choice> defaultChoices(List<Resolution> conflicts) {
        Map<Resolution, Choice> map = new IdentityHashMap<>();
        for (Resolution r : conflicts) map.put(r, Choice.REMOTE);
        return map;
    }

    private String write(Resolution r) {
        return "W\t" + stagingDir.relativize(objectPath(r.getChange().getFinalHash())).toString().replace('\\', '/')
                + "\t" + r.getChange().getPath();
    }

    private Path objectPath(String hash) {
        return stagingDir.resolve("objects").resolve(hash);
    }

    private static long sumUpTo(Map<String, Long> objects, int count) {
        long sum = 0;
        int i = 0;
        for (long size : objects.values()) {
            if (i++ >= count) break;
            sum += size;
        }
        return sum;
    }

    private static void checkCancelled() throws IOException {
        if (Thread.currentThread().isInterrupted()) throw new IOException("Cancelled");
    }

    private interface IoSupplier<T> {
        T get() throws IOException;
    }

    private static <T> T withRetry(IoSupplier<T> action) throws IOException {
        IOException last = null;
        for (int attempt = 1; attempt <= RETRIES; attempt++) {
            checkCancelled();
            try {
                return action.get();
            } catch (IOException e) {
                last = e;
                PlayDeltaUpdater.LOGGER.warn("Attempt {}/{} failed: {}", attempt, RETRIES, e.toString());
            }
        }
        throw last;
    }
}
