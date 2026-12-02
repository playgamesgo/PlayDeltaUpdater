package me.playgamesgo.playdeltaupdater.tool.target;

import java.io.IOException;
import java.nio.file.Path;

public interface Target extends AutoCloseable {
    byte[] get(String path) throws IOException;
    boolean exists(String path) throws IOException;
    void put(String path, byte[] data, String contentType, boolean mutable) throws IOException;
    void put(String path, Path file, String contentType) throws IOException;
    String describe();
    @Override
    default void close() {
    }
    static Target parse(String spec) {
        if (spec.startsWith("s3://")) return S3Target.parse(spec);
        if (spec.startsWith("http://") || spec.startsWith("https://")) return new HttpTarget(spec);
        if (spec.startsWith("file:")) return new FileTarget(Path.of(java.net.URI.create(spec)));
        return new FileTarget(Path.of(spec));
    }
}
