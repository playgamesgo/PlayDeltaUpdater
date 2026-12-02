package me.playgamesgo.playdeltaupdater.tool.target;

import lombok.RequiredArgsConstructor;
import me.playgamesgo.playdeltaupdater.core.RepoPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@RequiredArgsConstructor
public final class FileTarget implements Target {
    private final Path root;

    private Path resolve(String path) {
        return RepoPaths.resolveSafe(root, path);
    }

    @Override
    public byte[] get(String path) throws IOException {
        Path file = resolve(path);
        return Files.isRegularFile(file) ? Files.readAllBytes(file) : null;
    }

    @Override
    public boolean exists(String path) {
        return Files.isRegularFile(resolve(path));
    }

    @Override
    public void put(String path, byte[] data, String contentType, boolean mutable) throws IOException {
        Path file = resolve(path);
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(tmp, data);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    @Override
    public void put(String path, Path source, String contentType) throws IOException {
        Path file = resolve(path);
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.copy(source, tmp, StandardCopyOption.REPLACE_EXISTING);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    @Override
    public String describe() {
        return "directory " + root.toAbsolutePath();
    }
}
