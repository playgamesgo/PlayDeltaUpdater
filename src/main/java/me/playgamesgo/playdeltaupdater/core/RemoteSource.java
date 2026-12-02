package me.playgamesgo.playdeltaupdater.core;

import me.playgamesgo.playdeltaupdater.core.model.Patch;
import me.playgamesgo.playdeltaupdater.core.model.RepoIndex;
import me.playgamesgo.playdeltaupdater.core.model.VersionEntry;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.function.LongConsumer;

public final class RemoteSource {
    private final String baseUrl;
    private final HttpClient http;

    public RemoteSource(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public RepoIndex fetchIndex() throws IOException {
        byte[] bytes = get(RepoPaths.INDEX + "?t=" + System.currentTimeMillis(), true);
        RepoIndex index = Json.fromBytes(bytes, RepoIndex.class);
        if (index == null) throw new IOException("Empty repo.json");
        if (index.getFormatVersion() > RepoIndex.FORMAT_VERSION) {
            throw new IOException("Repository format " + index.getFormatVersion() + " is newer than this mod supports");
        }
        return index;
    }

    public Patch fetchPatch(VersionEntry entry) throws IOException {
        byte[] bytes = get(entry.getPatch(), false);
        if (entry.getPatchSha256() != null && !Hashing.sha256(bytes).equals(entry.getPatchSha256())) {
            throw new IOException("Checksum mismatch for patch " + entry.getVersion());
        }
        return Json.fromGzip(bytes, Patch.class);
    }

    public void downloadObject(String hash, Path target, LongConsumer progress) throws IOException {
        HttpResponse<InputStream> response = send(RepoPaths.object(hash), false, HttpResponse.BodyHandlers.ofInputStream());
        Files.createDirectories(target.getParent());
        Path tmp = target.resolveSibling(target.getFileName() + ".part");
        MessageDigest digest = Hashing.newDigest();
        try (InputStream in = response.body(); OutputStream out = Files.newOutputStream(tmp)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                if (Thread.currentThread().isInterrupted()) throw new IOException("Download cancelled");
                out.write(buffer, 0, read);
                digest.update(buffer, 0, read);
                progress.accept(read);
            }
        }
        String actual = Hashing.hex(digest.digest());
        if (!actual.equals(hash)) {
            Files.deleteIfExists(tmp);
            throw new IOException("Hash mismatch for object " + hash + " (got " + actual + ")");
        }
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
    }

    private byte[] get(String path, boolean noCache) throws IOException {
        return send(path, noCache, HttpResponse.BodyHandlers.ofByteArray()).body();
    }

    private <T> HttpResponse<T> send(String path, boolean noCache, HttpResponse.BodyHandler<T> handler) throws IOException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", "PlayDeltaUpdater")
                .GET();
        if (noCache) request.header("Cache-Control", "no-cache");
        try {
            HttpResponse<T> response = http.send(request.build(), handler);
            if (response.statusCode() / 100 != 2) {
                if (response.body() instanceof InputStream stream) stream.close();
                throw new IOException("HTTP " + response.statusCode() + " for " + path);
            }
            return response;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        }
    }
}
