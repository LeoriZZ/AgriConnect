package in.agriconnect.market;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MediaTest {
    @Test void jpegAndPngAreReencodedAndBounded() throws Exception {
        for (String format : new String[]{"png","jpeg"}) {
            var bytes = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(1800,900,BufferedImage.TYPE_INT_RGB),format,bytes);
            bytes.write("discard trailing content".getBytes());
            var clean = MediaService.normalize(new ByteArrayInputStream(bytes.toByteArray()));
            var photo = ImageIO.read(new ByteArrayInputStream(clean));
            assertEquals(1600,photo.getWidth());
            assertEquals(800,photo.getHeight());
            assertEquals(0xff, Byte.toUnsignedInt(clean[0]));
            assertEquals(0xd9, Byte.toUnsignedInt(clean[clean.length-1]));
        }
    }

    @Test void invalidAndTruncatedImagesAreRejected() {
        for (byte[] invalid : new byte[][]{"fake image".getBytes(),{(byte)255,(byte)216,(byte)255}}) {
            assertThrows(MarketException.class,()->MediaService.normalize(new ByteArrayInputStream(invalid)));
        }
    }
}
