package me.playgamesgo.playdeltaupdater.tool;

import com.google.gson.reflect.TypeToken;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.playgamesgo.playdeltaupdater.core.Json;
import me.playgamesgo.playdeltaupdater.core.model.PatchOp.FileType;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class Workspace {
    public static final String DIR = ".pdu";

    @Getter private final Path packDir;
    @Getter private final Settings settings;
    @Getter private Map<String, IndexEntry> index;

    private Workspace(Path packDir, Settings settings, Map<String, IndexEntry> index) {
        this.packDir = packDir;
        this.settings = settings;
        this.index = index;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Settings {
        private String target;
        private String publicUrl;
        private String repoId;
        private String name;
        @Builder.Default private List<String> include = new ArrayList<>(Scanner.DEFAULT_INCLUDE);
        @Builder.Default private List<String> exclude = new ArrayList<>(Scanner.DEFAULT_EXCLUDE);
        private int lastVersion;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IndexEntry {
        private String hash;
        private FileType type;
        private long size;
    }

    private static Path dir(Path packDir) {
        return packDir.resolve(DIR);
    }

    public static boolean exists(Path packDir) {
        return Files.isRegularFile(dir(packDir).resolve("workspace.json"));
    }

    public static Workspace create(Path packDir, Settings settings) throws IOException {
        Files.createDirectories(dir(packDir).resolve("text"));
        Workspace ws = new Workspace(packDir, settings, new TreeMap<>());
        ws.saveSettings();
        return ws;
    }

    public static Workspace load(Path packDir) throws IOException {
        if (!exists(packDir)) throw new IOException("No workspace in " + packDir.toAbsolutePath() + " — run 'pdu init' first");
        Settings settings = Json.read(dir(packDir).resolve("workspace.json"), Settings.class);
        Map<String, IndexEntry> index = new TreeMap<>();
        Path indexFile = dir(packDir).resolve("index.json");
        if (Files.isRegularFile(indexFile)) {
            try (Reader reader = Files.newBufferedReader(indexFile, StandardCharsets.UTF_8)) {
                Map<String, IndexEntry> loaded = Json.GSON.fromJson(reader, new TypeToken<TreeMap<String, IndexEntry>>() {
                }.getType());
                if (loaded != null) index.putAll(loaded);
            }
        }
        return new Workspace(packDir, settings, index);
    }

    public void saveSettings() throws IOException {
        Json.write(dir(packDir).resolve("workspace.json"), settings);
    }

    public void commit(Map<String, Scanner.ScannedFile> scan) throws IOException {
        Map<String, IndexEntry> next = new TreeMap<>();
        for (Scanner.ScannedFile file : scan.values()) {
            next.put(file.path(), new IndexEntry(file.hash(), file.type(), file.size()));
            if (file.type() == FileType.TEXT) {
                Path stored = textPath(file.hash());
                if (!Files.exists(stored)) {
                    Files.createDirectories(stored.getParent());
                    Files.copy(packDir.resolve(file.path()), stored);
                }
            }
        }
        index = next;
        Json.write(dir(packDir).resolve("index.json"), index);
    }

    public String storedText(String hash) throws IOException {
        Path path = textPath(hash);
        return Files.isRegularFile(path) ? Files.readString(path, StandardCharsets.UTF_8) : null;
    }

    private Path textPath(String hash) {
        return dir(packDir).resolve("text").resolve(hash);
    }
}
