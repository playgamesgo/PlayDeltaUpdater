package me.playgamesgo.playdeltaupdater.core;

import java.nio.file.Path;

public final class RepoPaths {
    public static final String INDEX = "repo.json";

    @SuppressWarnings("unused")
    public static String patch(int version) {
        return String.format("patches/%06d.json.gz", version);
    }

    public static String object(String hash) {
        return "objects/" + hash.substring(0, 2) + "/" + hash;
    }

    public static Path resolveSafe(Path root, String relative) {
        if (relative == null || relative.isEmpty() || relative.startsWith("/") || relative.contains("\\")
                || relative.contains(":") || relative.contains("\0")) {
            throw new IllegalArgumentException("Unsafe path in patch: " + relative);
        }
        for (String part : relative.split("/")) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) {
                throw new IllegalArgumentException("Unsafe path in patch: " + relative);
            }
        }
        Path normalizedRoot = root.toAbsolutePath().normalize();
        Path resolved = normalizedRoot.resolve(relative).normalize();
        if (!resolved.startsWith(normalizedRoot)) throw new IllegalArgumentException("Unsafe path in patch: " + relative);
        return resolved;
    }
}
