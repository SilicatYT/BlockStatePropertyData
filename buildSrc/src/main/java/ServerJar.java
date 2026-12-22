import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.OffsetDateTime;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class ServerJar {
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final String VERSION_MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
    private static final OffsetDateTime FIRST_SUPPORTED = OffsetDateTime.parse("2026-03-24T12:11:04+00:00"); // 26.1

    public static Path download(String version, Path destFolder) throws IOException, InterruptedException {
        Path dest = destFolder.resolve(version + ".jar");
        if (Files.exists(dest)) return dest;

        try (DirectoryStream<Path> jars = Files.newDirectoryStream(destFolder, "*.jar")) {
            jars.forEach(jar -> jar.toFile().delete());
        }

        JsonObject metadata = fetchServerMetadata(version);
        String serverUrl = metadata.getAsJsonObject("downloads").getAsJsonObject("server").get("url").getAsString();

        Files.createDirectories(destFolder);
        System.out.println("Downloading server jar...");
        fetchServerJar(serverUrl, dest);
        System.out.println("Downloaded server jar");
        return dest;
    }


    private static JsonObject fetchJson(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMinutes(1))
                .GET()
                .build();

        HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException(String.format("HTTP error code (%s): %s", url, response.statusCode()));
        }

        return JsonParser.parseString(response.body()).getAsJsonObject();
    }


    private static JsonObject fetchServerMetadata(String version) throws IOException, InterruptedException {
        System.out.printf("Downloading version manifest... (%s)%n", VERSION_MANIFEST_URL);
        JsonObject manifest = fetchJson(VERSION_MANIFEST_URL);
        System.out.println("Downloaded version manifest");

        System.out.printf("Searching for version... (%s)%n", version);
        JsonArray versions = manifest.getAsJsonArray("versions");

        for (JsonElement v : versions) {
            JsonObject obj = v.getAsJsonObject();
            if (obj.get("id").getAsString().equals(version)) {
                OffsetDateTime released = OffsetDateTime.parse(obj.get("releaseTime").getAsString());
                if (released.isBefore(FIRST_SUPPORTED)) {
                    throw new IllegalArgumentException(String.format("Unsupported version '%s' (Too old)", version));
                }

                System.out.println("Found version. Downloading manifest...");
                JsonObject metadata = fetchJson(obj.get("url").getAsString());
                System.out.println("Downloaded manifest");
                return metadata;
            }
        }

        throw new IllegalArgumentException(String.format("Invalid version '%s'", version));
    }


    private static void fetchServerJar(String url, Path dest) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMinutes(5))
                .GET()
                .build();

        Path tmpFile = dest.resolveSibling(dest.getFileName() + ".tmp");
        HttpResponse<Path> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofFile(tmpFile));

        if (response.statusCode() != 200) {
            throw new IOException(String.format("HTTP error code (%s): %s", url, response.statusCode()));
        }

        Files.move(tmpFile, dest);
    }

}