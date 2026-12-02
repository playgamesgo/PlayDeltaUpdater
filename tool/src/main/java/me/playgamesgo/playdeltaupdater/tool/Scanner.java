package me.playgamesgo.playdeltaupdater.tool;

import lombok.NonNull;
import me.playgamesgo.playdeltaupdater.core.FileClassifier;
import me.playgamesgo.playdeltaupdater.core.Hashing;
import me.playgamesgo.playdeltaupdater.core.model.PatchOp.FileType;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class Scanner {
    public static final List<String> DEFAULT_INCLUDE = List.of(
            "mods/**", "config/**", "defaultconfigs/**", "kubejs/**", "resourcepacks/**", "shaderpacks/**",
            "scripts/**", "global_packs/**", "datapacks/**"
    );
    public static final List<String> DEFAULT_EXCLUDE = List.of(
            "**/.DS_Store", "**/Thumbs.db", "**/*.log", "kubejs/exported/**", "kubejs/probe/**",
            "mods/.index/**", ".pdu/**", ".playdeltaupdater/**"
    );
    private static final Set<String> SKIP_DIRS = Set.of(".pdu", ".playdeltaupdater", ".git");

    public record ScannedFile(String path, String hash, FileType type, long size) {
    }

    private final Path root;
    private final List<PathMatcher> include;
    private final List<PathMatcher> exclude;

    public Scanner(Path root, List<String> include, List<String> exclude) {
        this.root = root.toAbsolutePath().normalize();
        this.include = include.stream().map(g -> FileSystems.getDefault().getPathMatcher("glob:" + g)).toList();
        this.exclude = exclude.stream().map(g -> FileSystems.getDefault().getPathMatcher("glob:" + g)).toList();
    }

    public boolean tracked(Path relative) {
        return include.stream().anyMatch(m -> m.matches(relative)) && exclude.stream().noneMatch(m -> m.matches(relative));
    }

    public Map<String, ScannedFile> scan() throws IOException {
        Map<String, ScannedFile> result = new TreeMap<>();
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public @NonNull FileVisitResult preVisitDirectory(@NonNull Path dir, @NonNull BasicFileAttributes attrs) {
                return !dir.equals(root) && SKIP_DIRS.contains(dir.getFileName().toString())
                        ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
            }

            @Override
            public @NonNull FileVisitResult visitFile(@NonNull Path file, @NonNull BasicFileAttributes attrs) throws IOException {
                if (!attrs.isRegularFile()) return FileVisitResult.CONTINUE;
                Path relative = root.relativize(file);
                if (!tracked(relative)) return FileVisitResult.CONTINUE;
                String path = relative.toString().replace('\\', '/');
                result.put(path, scanFile(path, file, attrs.size()));
                return FileVisitResult.CONTINUE;
            }
        });
        return result;
    }

    public ScannedFile scanFile(String path, Path file, long size) throws IOException {
        FileType type;
        String hash;
        if (size <= FileClassifier.MAX_TEXT_SIZE) {
            byte[] bytes = Files.readAllBytes(file);
            type = FileClassifier.classify(path, bytes);
            hash = Hashing.sha256(bytes);
        } else {
            type = FileType.BLOB;
            hash = Hashing.sha256(file);
        }
        return new ScannedFile(path, hash, type, size);
    }
}
