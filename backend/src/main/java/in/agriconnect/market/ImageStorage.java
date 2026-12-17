package in.agriconnect.market;

import java.io.IOException;
import java.nio.file.*;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

/** Only generated UUID basenames reach these adapters. */
interface ImageStorage {
    void write(String id, byte[] jpeg) throws IOException;
    byte[] read(String id) throws IOException;
}

record DiskImages(Path root) implements ImageStorage {
    public void write(String id, byte[] jpeg) throws IOException {
        Files.createDirectories(root);
        Files.write(root.resolve(id+".jpg"),jpeg,StandardOpenOption.CREATE_NEW);
    }
    public byte[] read(String id) throws IOException {
        return Files.readAllBytes(root.resolve(id+".jpg"));
    }
}

final class CloudImages implements ImageStorage {
    private final RestClient client = RestClient.create();
    private final String cloud;
    private final String key;
    private final String secret;

    CloudImages(String cloud, String key, String secret) {
        if (!cloud.matches("[A-Za-z0-9_-]+") || key.isBlank() || secret.isBlank())
            throw new IllegalStateException("Check Cloudinary configuration");
        this.cloud=cloud;
        this.key=key;
        this.secret=secret;
    }

    public void write(String id, byte[] jpeg) {
        var fields = new LinkedMultiValueMap<String,Object>();
        fields.add("file",new ByteArrayResource(jpeg) {
            public String getFilename() { return id+".jpg"; }
        });
        fields.add("public_id","agriconnect/"+id);
        fields.add("overwrite","false");
        client.post().uri("https://api.cloudinary.com/v1_1/"+cloud+"/image/upload")
            .headers(h -> h.setBasicAuth(key,secret)).contentType(MediaType.MULTIPART_FORM_DATA)
            .body(fields).retrieve().toBodilessEntity();
    }

    public byte[] read(String id) {
        return client.get().uri("https://res.cloudinary.com/"+cloud+"/image/upload/agriconnect/"+id+".jpg")
            .retrieve().body(byte[].class);
    }
}
