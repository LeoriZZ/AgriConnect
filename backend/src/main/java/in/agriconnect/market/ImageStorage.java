package in.agriconnect.market;

import java.io.IOException;
import java.nio.file.*;
import java.time.Duration;
import java.net.http.HttpClient;
import java.util.UUID;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import tools.jackson.databind.JsonNode;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

/** Only generated UUID basenames reach these adapters. */
interface ImageStorage {
    void write(String id, byte[] jpeg) throws IOException;
    byte[] read(String id) throws IOException;
    void delete(String id) throws IOException;

    static String basename(String id) {
        if (!UUID.fromString(id).toString().equals(id)) throw new IllegalArgumentException("Invalid photo ID");
        return id;
    }
}

record DiskImages(Path root) implements ImageStorage {
    private Path file(String id) throws IOException {
        if (Files.isSymbolicLink(root)) throw new IOException("Invalid image directory");
        return root.resolve(ImageStorage.basename(id)+".jpg");
    }
    public void write(String id, byte[] jpeg) throws IOException {
        var target = file(id);
        Files.createDirectories(root);
        // CREATE_NEW prevents replacement. Partial files stay invisible and eligible for cleanup.
        Files.write(target,jpeg,StandardOpenOption.CREATE_NEW);
    }
    public byte[] read(String id) throws IOException {
        try (var input = Files.newInputStream(file(id), LinkOption.NOFOLLOW_LINKS)) {
            return input.readAllBytes();
        }
    }
    public void delete(String id) throws IOException {
        Files.deleteIfExists(file(id));
    }
}

final class CloudImages implements ImageStorage {
    private final RestClient client;
    private final String cloud;
    private final String key;
    private final String secret;

    CloudImages(String cloud, String key, String secret) {
        this(cloud,key,secret,configuredClient());
    }

    private static RestClient configuredClient() {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(12));
        return RestClient.builder().requestFactory(factory).build();
    }

    CloudImages(String cloud, String key, String secret, RestClient client) {
        this.client=client;
        if (!cloud.matches("[A-Za-z0-9_-]+") || key.isBlank() || secret.isBlank())
            throw new IllegalStateException("Check Cloudinary configuration");
        this.cloud=cloud;
        this.key=key;
        this.secret=secret;
    }

    public void write(String id, byte[] jpeg) throws IOException {
        var fields = new LinkedMultiValueMap<String,Object>();
        fields.add("file",new ByteArrayResource(jpeg) {
            public String getFilename() { return id+".jpg"; }
        });
        String publicId="agriconnect/"+ImageStorage.basename(id);
        fields.add("public_id",publicId);
        fields.add("overwrite","false");
        var result = client.post().uri("https://api.cloudinary.com/v1_1/"+cloud+"/image/upload")
            .headers(h -> h.setBasicAuth(key,secret)).contentType(MediaType.MULTIPART_FORM_DATA)
            .body(fields).retrieve().body(JsonNode.class);
        if (result==null || !publicId.equals(result.path("public_id").asString("")))
            throw new IOException("Upload not acknowledged");
    }

    public void delete(String id) throws IOException {
        var fields = new LinkedMultiValueMap<String,String>();
        fields.add("public_id","agriconnect/"+ImageStorage.basename(id));
        fields.add("invalidate","true");
        var response = client.post().uri("https://api.cloudinary.com/v1_1/"+cloud+"/image/destroy")
            .headers(h -> h.setBasicAuth(key,secret)).contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(fields).retrieve().body(JsonNode.class);
        String status = response==null ? "" : response.path("result").asString("");
        if (!"ok".equals(status) && !"not found".equals(status)) throw new IOException("Delete not acknowledged");
    }

    public byte[] read(String id) throws IOException {
        var data = client.get().uri("https://res.cloudinary.com/"+cloud+"/image/upload/agriconnect/"+ImageStorage.basename(id)+".jpg")
            .retrieve().body(byte[].class);
        if (data==null || data.length==0) throw new IOException("Empty photo");
        return data;
    }
}
