package me.playgamesgo.playdeltaupdater.tool.target;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class S3Target implements Target {
    private final S3Client s3;
    private final String bucket;
    private final String prefix;
    private final String spec;

    private S3Target(S3Client s3, String bucket, String prefix, String spec) {
        this.s3 = s3;
        this.bucket = bucket;
        this.prefix = prefix;
        this.spec = spec;
    }

    public static S3Target parse(String spec) {
        URI uri = URI.create(spec);
        String bucket = uri.getHost();
        String prefix = uri.getPath() == null ? "" : uri.getPath().replaceAll("^/+", "").replaceAll("/+$", "");
        if (!prefix.isEmpty()) prefix += "/";
        Map<String, String> query = query(uri.getRawQuery());

        String endpoint = query.get("endpoint");
        S3ClientBuilder builder = S3Client.builder()
                .httpClientBuilder(UrlConnectionHttpClient.builder())
                .credentialsProvider(credentials())
                .region(Region.of(query.getOrDefault("region", endpoint != null ? "auto" : "us-east-1")))
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED);
        if (endpoint != null) builder.endpointOverride(URI.create(endpoint));
        builder.forcePathStyle(Boolean.parseBoolean(query.getOrDefault("pathStyle", String.valueOf(endpoint != null))));
        return new S3Target(builder.build(), bucket, prefix, spec);
    }

    private static AwsCredentialsProvider credentials() {
        String access = System.getenv("PDU_S3_ACCESS_KEY");
        String secret = System.getenv("PDU_S3_SECRET_KEY");
        if (access != null && secret != null) {
            return StaticCredentialsProvider.create(AwsBasicCredentials.create(access, secret));
        }
        return DefaultCredentialsProvider.builder().build();
    }

    private static Map<String, String> query(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null) return map;
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            if (eq < 0) continue;
            map.put(URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8),
                    URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8));
        }
        return map;
    }

    @Override
    public byte[] get(String path) throws IOException {
        try {
            ResponseBytes<GetObjectResponse> bytes = s3.getObjectAsBytes(b -> b.bucket(bucket).key(prefix + path));
            return bytes.asByteArray();
        } catch (NoSuchKeyException e) {
            return null;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) return null;
            throw new IOException("S3 GET " + path + ": " + e.getMessage(), e);
        }
    }

    @Override
    public boolean exists(String path) throws IOException {
        try {
            s3.headObject(HeadObjectRequest.builder().bucket(bucket).key(prefix + path).build());
            return true;
        } catch (NoSuchKeyException e) {
            return false;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) return false;
            throw new IOException("S3 HEAD " + path + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void put(String path, byte[] data, String contentType, boolean mutable) throws IOException {
        try {
            s3.putObject(request(path, contentType, mutable), RequestBody.fromBytes(data));
        } catch (S3Exception e) {
            throw new IOException("S3 PUT " + path + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void put(String path, Path file, String contentType) throws IOException {
        try {
            s3.putObject(request(path, contentType, false), RequestBody.fromFile(file));
        } catch (S3Exception e) {
            throw new IOException("S3 PUT " + path + ": " + e.getMessage(), e);
        }
    }

    private PutObjectRequest request(String path, String contentType, boolean mutable) {
        return PutObjectRequest.builder()
                .bucket(bucket)
                .key(prefix + path)
                .contentType(contentType)
                .cacheControl(mutable ? "no-cache" : "public, max-age=31536000, immutable")
                .build();
    }

    @Override
    public String describe() {
        return spec;
    }

    @Override
    public void close() {
        s3.close();
    }
}
