package me.playgamesgo.playdeltaupdater.tool.target;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;

public final class HttpTarget implements Target {
    private final String base;
    private final String auth = System.getenv("PDU_HTTP_AUTH");
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public HttpTarget(String base) {
        this.base = base.endsWith("/") ? base : base + "/";
    }

    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofMinutes(10));
        if (auth != null && !auth.isBlank()) builder.header("Authorization", auth);
        return builder;
    }

    @Override
    public byte[] get(String path) throws IOException {
        HttpResponse<byte[]> response = send(request(path).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() == 404) return null;
        check(response, path);
        return response.body();
    }

    @Override
    public boolean exists(String path) throws IOException {
        HttpResponse<Void> response = send(request(path).method("HEAD", HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.discarding());
        return response.statusCode() / 100 == 2;
    }

    @Override
    public void put(String path, byte[] data, String contentType, boolean mutable) throws IOException {
        HttpRequest.Builder builder = request(path).header("Content-Type", contentType)
                .PUT(HttpRequest.BodyPublishers.ofByteArray(data));
        check(send(builder.build(), HttpResponse.BodyHandlers.ofString()), path);
    }

    @Override
    public void put(String path, Path file, String contentType) throws IOException {
        HttpRequest.Builder builder = request(path).header("Content-Type", contentType)
                .PUT(HttpRequest.BodyPublishers.ofFile(file));
        check(send(builder.build(), HttpResponse.BodyHandlers.ofString()), path);
    }

    private <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) throws IOException {
        try {
            return http.send(request, handler);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        }
    }

    private static void check(HttpResponse<?> response, String path) throws IOException {
        if (response.statusCode() / 100 != 2) throw new IOException("HTTP " + response.statusCode() + " for " + path);
    }

    @Override
    public String describe() {
        return "HTTP PUT " + base;
    }
}
