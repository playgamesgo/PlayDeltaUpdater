package me.playgamesgo.playdeltaupdater.tool;

import me.playgamesgo.playdeltaupdater.core.Hashing;
import me.playgamesgo.playdeltaupdater.core.Json;
import me.playgamesgo.playdeltaupdater.core.RepoPaths;
import me.playgamesgo.playdeltaupdater.core.model.ClientConfig;
import me.playgamesgo.playdeltaupdater.core.model.Patch;
import me.playgamesgo.playdeltaupdater.core.model.PatchOp;
import me.playgamesgo.playdeltaupdater.core.model.PatchOp.OpKind;
import me.playgamesgo.playdeltaupdater.core.model.RepoIndex;
import me.playgamesgo.playdeltaupdater.core.model.VersionEntry;
import me.playgamesgo.playdeltaupdater.tool.target.Target;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;

@Command(name = "pdu", mixinStandardHelpOptions = true, version = "PlayDeltaUpdater publisher",
        description = "Publishes modpack updates as deltas for the PlayDeltaUpdater mod.",
        subcommands = {PduCli.Init.class, PduCli.Status.class, PduCli.Publish.class, PduCli.Log.class})
public final class PduCli {
    static final String CONFIG_PATH = "config/" + ClientConfig.FILE_NAME;

    public static void main(String[] args) {
        System.exit(new CommandLine(new PduCli()).execute(args));
    }

    abstract static class PackCommand implements Callable<Integer> {
        @Option(names = {"-p", "--pack"}, description = "Modpack instance directory (default: current directory)", defaultValue = ".")
        Path pack;

        Path packDir() {
            return pack.toAbsolutePath().normalize();
        }
    }

    @Command(name = "init", description = "Create a new repository from the current pack state (version 0).")
    static class Init extends PackCommand {
        @Option(names = {"-t", "--target"}, required = true,
                description = "Upload target: a directory, s3://bucket/prefix?endpoint=...&region=..., or an http(s) URL accepting PUT")
        String target;

        @Option(names = {"-u", "--public-url"},
                description = "URL clients download from (defaults to the target if it is an http(s) URL)")
        String publicUrl;

        @Option(names = {"-n", "--name"}, description = "Display name of the modpack")
        String name;

        @Option(names = "--force", description = "Overwrite an existing remote repository / local workspace")
        boolean force;

        @Override
        public Integer call() throws Exception {
            Path packDir = packDir();
            if (Workspace.exists(packDir) && !force) {
                System.err.println("A workspace already exists in " + packDir + " (use --force to recreate)");
                return 1;
            }
            String url = publicUrl != null ? publicUrl : (target.startsWith("http") ? target : null);
            if (url == null) {
                System.err.println("--public-url is required for this target (the URL players download from)");
                return 1;
            }
            try (Target remote = Target.parse(target)) {
                if (remote.exists(RepoPaths.INDEX) && !force) {
                    System.err.println("A repository already exists at " + remote.describe() + " (use --force to overwrite)");
                    return 1;
                }
                Workspace ws = Workspace.create(packDir, Workspace.Settings.builder()
                        .target(target)
                        .publicUrl(url)
                        .repoId(UUID.randomUUID().toString())
                        .name(name != null ? name : packDir.getFileName().toString())
                        .lastVersion(0)
                        .build());
                writeClientConfig(packDir, url, 0);

                Scanner scanner = scanner(ws);
                Map<String, Scanner.ScannedFile> scan = scanner.scan();
                ws.commit(scan);

                RepoIndex index = RepoIndex.builder()
                        .id(ws.getSettings().getRepoId())
                        .name(ws.getSettings().getName())
                        .latest(0)
                        .build();
                remote.put(RepoPaths.INDEX, Json.toBytes(index), "application/json", true);
                System.out.printf("Initialized repository '%s' at %s with %d tracked files (version 0).%n",
                        index.getName(), remote.describe(), scan.size());
                System.out.println("Ship the pack with " + CONFIG_PATH + " — it tells clients where to look for updates.");
            }
            return 0;
        }
    }

    @Command(name = "status", description = "Show changes since the last published version.")
    static class Status extends PackCommand {
        @Override
        public Integer call() throws Exception {
            Workspace ws = Workspace.load(packDir());
            List<PatchOp> ops = new Differ(ws).diff(scanner(ws).scan());
            System.out.println("Last published version: " + ws.getSettings().getLastVersion());
            printOps(ops);
            return 0;
        }
    }

    @Command(name = "publish", description = "Upload changes since the last version as a new version.")
    static class Publish extends PackCommand {
        @Option(names = {"-m", "--message"}, description = "Changelog shown to players")
        String changelog;

        @Option(names = {"-n", "--name"}, description = "Version name, e.g. 1.2.0")
        String name;

        @Option(names = "--dry-run", description = "Only show what would be published")
        boolean dryRun;

        @Option(names = "--force", description = "Publish even if the remote latest version differs from the workspace")
        boolean force;

        @Override
        public Integer call() throws Exception {
            Path packDir = packDir();
            Workspace ws = Workspace.load(packDir);
            Workspace.Settings settings = ws.getSettings();
            Scanner scanner = scanner(ws);

            List<PatchOp> preview = new Differ(ws).diff(scanner.scan());
            preview.removeIf(op -> op.getPath().equals(CONFIG_PATH));
            if (preview.isEmpty()) {
                System.out.println("Nothing to publish.");
                return 0;
            }
            if (dryRun) {
                printOps(preview);
                return 0;
            }

            try (Target remote = Target.parse(settings.getTarget())) {
                byte[] indexBytes = remote.get(RepoPaths.INDEX);
                if (indexBytes == null) {
                    System.err.println("No repo.json at " + remote.describe() + " — run 'pdu init' first");
                    return 1;
                }
                RepoIndex index = Json.fromBytes(indexBytes, RepoIndex.class);
                if (index.getLatest() != settings.getLastVersion() && !force) {
                    System.err.printf("Remote is at version %d but this workspace last published %d. "
                            + "Someone else published meanwhile; use --force to publish on top anyway.%n",
                            index.getLatest(), settings.getLastVersion());
                    return 1;
                }
                int version = index.getLatest() + 1;

                writeClientConfig(packDir, settings.getPublicUrl(), version);
                Map<String, Scanner.ScannedFile> scan = scanner.scan();
                List<PatchOp> ops = new Differ(ws).diff(scan);
                printOps(ops);


                Map<String, PatchOp> uploads = new LinkedHashMap<>();
                for (PatchOp op : ops) if (op.getKind() != OpKind.DELETE) uploads.putIfAbsent(op.getNewHash(), op);
                long objectsSize = 0;
                int i = 0;
                for (Map.Entry<String, PatchOp> upload : uploads.entrySet()) {
                    i++;
                    String key = RepoPaths.object(upload.getKey());
                    PatchOp op = upload.getValue();
                    objectsSize += op.getSize();
                    if (remote.exists(key)) {
                        System.out.printf("[%d/%d] exists   %s%n", i, uploads.size(), op.getPath());
                        continue;
                    }
                    Path file = packDir.resolve(op.getPath());
                    if (!Hashing.sha256(file).equals(upload.getKey())) {
                        throw new IOException(op.getPath() + " changed while publishing, aborting");
                    }
                    System.out.printf("[%d/%d] upload   %s (%s)%n", i, uploads.size(), op.getPath(), size(op.getSize()));
                    remote.put(key, file, "application/octet-stream");
                }


                Patch patch = Patch.builder().version(version).parent(index.getLatest()).ops(ops).build();
                byte[] patchBytes = Json.toGzip(patch);
                remote.put(RepoPaths.patch(version), patchBytes, "application/octet-stream", false);


                index.getVersions().add(VersionEntry.builder()
                        .version(version)
                        .name(name)
                        .changelog(changelog)
                        .date(Instant.now().toString())
                        .patch(RepoPaths.patch(version))
                        .patchSha256(Hashing.sha256(patchBytes))
                        .patchSize(patchBytes.length)
                        .objectsSize(objectsSize)
                        .build());
                index.setLatest(version);
                remote.put(RepoPaths.INDEX, Json.toBytes(index), "application/json", true);

                ws.commit(scan);
                settings.setLastVersion(version);
                ws.saveSettings();
                System.out.printf("Published version %d (%d changes, patch %s, %s of new files).%n",
                        version, ops.size(), size(patchBytes.length), size(objectsSize));
            }
            return 0;
        }
    }

    @Command(name = "log", description = "List published versions.")
    static class Log extends PackCommand {
        @Override
        public Integer call() throws Exception {
            Workspace ws = Workspace.load(packDir());
            try (Target remote = Target.parse(ws.getSettings().getTarget())) {
                byte[] bytes = remote.get(RepoPaths.INDEX);
                if (bytes == null) {
                    System.err.println("No repo.json at " + remote.describe());
                    return 1;
                }
                RepoIndex index = Json.fromBytes(bytes, RepoIndex.class);
                System.out.printf("%s (%s) — latest v%d%n", index.getName(), index.getId(), index.getLatest());
                for (int i = index.getVersions().size() - 1; i >= 0; i--) {
                    VersionEntry v = index.getVersions().get(i);
                    System.out.printf("v%-4d %s  %s%s  [patch %s, files %s]%n", v.getVersion(), v.getDate(),
                            v.getName() == null ? "" : v.getName(),
                            v.getChangelog() == null ? "" : " — " + v.getChangelog().replace('\n', ' '),
                            size(v.getPatchSize()), size(v.getObjectsSize()));
                }
            }
            return 0;
        }
    }

    static Scanner scanner(Workspace ws) {
        return new Scanner(ws.getPackDir(), ws.getSettings().getInclude(), ws.getSettings().getExclude());
    }

    static void writeClientConfig(Path packDir, String url, int version) throws IOException {
        Path file = packDir.resolve(CONFIG_PATH);
        ClientConfig existing = Json.readOrNull(file, ClientConfig.class);
        ClientConfig config = existing != null ? existing : new ClientConfig();
        if (existing == null) config.setCheckTimeoutSeconds(5);
        config.setUrl(url);
        config.setBaselineVersion(version);
        Files.createDirectories(file.getParent());
        Json.write(file, config);
    }

    static void printOps(List<PatchOp> ops) {
        if (ops.isEmpty()) {
            System.out.println("No changes.");
            return;
        }
        for (PatchOp op : ops) {
            String tag = switch (op.getKind()) {
                case ADD -> "A";
                case DELETE -> "D";
                case MODIFY_TEXT -> "M";
                case REPLACE_BLOB -> "R";
            };
            String extra = op.getKind() == OpKind.MODIFY_TEXT ? "  (" + op.getHunks().size() + " hunk(s))"
                    : op.getKind() == OpKind.DELETE ? "" : "  (" + size(op.getSize()) + ")";
            System.out.println(tag + " " + op.getPath() + extra);
        }
        System.out.println(ops.size() + " change(s)");
    }

    static String size(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.ROOT, "%.1f MB", bytes / 1024.0 / 1024.0);
    }
}
