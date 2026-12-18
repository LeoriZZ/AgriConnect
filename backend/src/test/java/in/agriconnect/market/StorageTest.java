package in.agriconnect.market;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class StorageTest {
    final String id = UUID.randomUUID().toString();
    final String endpoint = "https://api.cloudinary.com/v1_1/test/image/";
    final RestClient.Builder builder = RestClient.builder();
    final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    final CloudImages cloud = new CloudImages("test",id,id,builder.build());

    @Test void diskIsExclusiveAndDeleteIsRetryable(@TempDir Path root) throws IOException {
        var disk = new DiskImages(root);
        var bytes = new byte[]{1,2,3};
        disk.write(id,bytes);
        assertThrows(IOException.class,()->disk.write(id,new byte[0]));
        assertThrows(IllegalArgumentException.class,()->disk.delete("../image"));
        assertArrayEquals(bytes,disk.read(id));
        disk.delete(id);
        disk.delete(id);
        assertThrows(IOException.class,()->disk.read(id));
    }

    @Test void cloudConfigurationRequiresExplicitCredentials() {
        assertThrows(IllegalStateException.class,()->new CloudImages("bad/name",id,id));
        assertThrows(IllegalStateException.class,()->new CloudImages("test",id," "));
    }

    @Test void cloudUploadReadAndInvalidation() throws IOException {
        server.expect(requestTo(endpoint+"upload")).andExpect(header("Authorization","Basic "+
                java.util.Base64.getEncoder().encodeToString((id+":"+id).getBytes())))
                .andRespond(withSuccess("{\"public_id\":\"agriconnect/"+id+"\"}",MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://res.cloudinary.com/test/image/upload/agriconnect/"+id+".jpg"))
                .andRespond(withSuccess(new byte[]{1,2},MediaType.IMAGE_JPEG));
        for (String result : new String[]{"ok","not found"}) {
            server.expect(requestTo(endpoint+"destroy"))
                .andExpect(content().string("public_id=agriconnect%2F"+id+"&invalidate=true"))
                .andRespond(withSuccess("{\"result\":\""+result+"\"}",MediaType.APPLICATION_JSON));
        }
        cloud.write(id,new byte[]{1,2});
        assertArrayEquals(new byte[]{1,2},cloud.read(id));
        cloud.delete(id);
        cloud.delete(id);
        server.verify();
    }

    @Test void interruptionsAndMissingAcknowledgementsFailClosed() {
        server.expect(requestTo(endpoint+"upload")).andRespond(withServerError());
        server.expect(requestTo(endpoint+"upload")).andRespond(withSuccess("{}",MediaType.APPLICATION_JSON));
        server.expect(requestTo(endpoint+"destroy")).andRespond(withSuccess("{}",MediaType.APPLICATION_JSON));
        assertThrows(org.springframework.web.client.RestClientException.class,()->cloud.write(id,new byte[]{1}));
        assertThrows(IOException.class,()->cloud.write(id,new byte[]{1}));
        assertThrows(IOException.class,()->cloud.delete(id));
        server.verify();
    }
}
