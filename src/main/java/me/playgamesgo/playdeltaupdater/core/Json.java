package me.playgamesgo.playdeltaupdater.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class Json {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();

    public static <T> T read(Path path, Class<T> type) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return GSON.fromJson(reader, type);
        }
    }

    public static <T> T readOrNull(Path path, Class<T> type) {
        if (!Files.isRegularFile(path)) return null;
        try {
            return read(path, type);
        } catch (Exception e) {
            return null;
        }
    }

    public static void write(Path path, Object value) throws IOException {
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
        try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            GSON.toJson(value, writer);
        }
        Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
    }

    public static <T> T fromBytes(byte[] bytes, Class<T> type) {
        return GSON.fromJson(new String(bytes, StandardCharsets.UTF_8), type);
    }

    @SuppressWarnings("unused")
    public static byte[] toBytes(Object value) {
        return GSON.toJson(value).getBytes(StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unused")
    public static byte[] toGzip(Object value) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Writer writer = new OutputStreamWriter(new GZIPOutputStream(out), StandardCharsets.UTF_8)) {
            COMPACT.toJson(value, writer);
        }
        return out.toByteArray();
    }

    public static <T> T fromGzip(byte[] bytes, Class<T> type) throws IOException {
        try (Reader reader = new InputStreamReader(new GZIPInputStream(new ByteArrayInputStream(bytes)), StandardCharsets.UTF_8)) {
            return COMPACT.fromJson(reader, type);
        }
    }
}
