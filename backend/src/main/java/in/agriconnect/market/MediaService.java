package in.agriconnect.market;

import in.agriconnect.security.Identity;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import static in.agriconnect.market.MarketException.*;

@Service
class MediaService {
    private final JdbcClient db;
    private final ImageStorage storage;

    MediaService(JdbcClient db, Environment env) {
        this.db = db;
        storage = env.getProperty("IMAGE_STORAGE","local").equals("cloudinary")
            ? new CloudImages(env.getRequiredProperty("CLOUDINARY_CLOUD_NAME"),
                env.getRequiredProperty("CLOUDINARY_API_KEY"),env.getRequiredProperty("CLOUDINARY_API_SECRET"))
            : new DiskImages(Path.of(env.getProperty("IMAGE_DIR","../.local/uploads")));
    }

    // Never trust the original name or MIME header. Limit pixels before allocating the raster.
    static byte[] normalize(InputStream data) {
        try (var stream = new MemoryCacheImageInputStream(data)) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw invalid("Choose a JPEG, PNG or WebP photo.");
            var reader = readers.next();
            try {
                if (!Set.of("jpeg","png","webp").contains(reader.getFormatName().toLowerCase(Locale.ROOT)))
                    throw invalid("Unsupported photo format.");
                reader.setInput(stream);
                int w=reader.getWidth(0), h=reader.getHeight(0);
                if (w<1 || h<1 || w>8000 || h>8000 || (long)w*h>16000000)
                    throw invalid("Choose a photo up to 16 megapixels and 8000 pixels per side.");
                double scale = Math.min(1,1600.0/Math.max(w,h));
                int width=Math.max(1,(int)(w*scale)), height=Math.max(1,(int)(h*scale));
                var photo = new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
                var graphics = photo.createGraphics();
                try {
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    graphics.drawImage(reader.read(0),0,0,width,height,Color.WHITE,null);
                } finally { graphics.dispose(); }
                var out = new ByteArrayOutputStream();
                ImageIO.write(photo,"jpeg",out);
                return out.toByteArray();
            } finally { reader.dispose(); }
        } catch (MarketException ex) { throw ex; }
        catch (IOException | RuntimeException ex) { throw invalid("The photo could not be decoded."); }
    }

    String save(long farmer, MultipartFile file) {
        if (file.isEmpty() || file.getSize()>5242880) throw invalid("Choose a photo up to 5 MB.");
        String id = UUID.randomUUID().toString();
        try (var input=file.getInputStream()) {
            storage.write(id,normalize(input));
        } catch (IOException | org.springframework.web.client.RestClientException e) {
            throw conflict("Unable to store this photo. Please retry.");
        }
        db.sql("insert into uploaded_images(storage_key,farmer_id) values(?,?)")
            .params("uploads/"+id,farmer).update();
        return "uploads/"+id;
    }

    void checkOwner(String key, long farmer) {
        if (key.startsWith("uploads/") && !db.sql("select exists(select 1 from uploaded_images where storage_key=? and farmer_id=?)")
                .params(key,farmer).query(Boolean.class).single()) throw forbidden();
    }

    byte[] read(UUID id) {
        var user = Identity.current();
        boolean visible = db.sql("""
            select exists(select 1 from uploaded_images m where m.storage_key=?
            and (m.farmer_id=? or exists(
              select 1 from product_images i join products p on p.id=i.product_id
              join farmer_profiles f on f.user_id=p.farmer_id join users u on u.id=f.user_id
              where i.storage_key=m.storage_key and p.farmer_id=m.farmer_id
              and not p.archived and ((p.published and not p.moderated and f.verified and u.enabled)
                   or (p.moderated and ?)))))
            """).params("uploads/"+id,user==null ? -1L : user.id(),user!=null && "ADMIN".equals(user.role())).query(Boolean.class).single();
        if (!visible) throw missing("Photo");
        try { return storage.read(id.toString()); }
        catch (IOException | org.springframework.web.client.RestClientException e) { throw missing("Photo"); }
    }
}
