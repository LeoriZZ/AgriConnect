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
    private final int maxFiles;
    private final long maxBytes;
    private final java.util.concurrent.Semaphore decoders = new java.util.concurrent.Semaphore(2);
    private final ImageStorage storage;
    private final org.springframework.transaction.support.TransactionTemplate transactions;

    MediaService(JdbcClient db, Environment env, org.springframework.transaction.PlatformTransactionManager tx) {
        transactions = new org.springframework.transaction.support.TransactionTemplate(tx);
        this.db = db;
        maxFiles=env.getProperty("PHOTO_LIMIT",Integer.class,200);
        maxBytes=env.getProperty("PHOTO_BYTES",Long.class,104857600L);
        if(maxFiles<1 || maxBytes<1) throw new IllegalStateException("Invalid photo quota");
        storage = switch (env.getProperty("IMAGE_STORAGE","local")) {
            case "cloudinary" -> new CloudImages(env.getRequiredProperty("CLOUDINARY_CLOUD_NAME"),
                env.getRequiredProperty("CLOUDINARY_API_KEY"),env.getRequiredProperty("CLOUDINARY_API_SECRET"));
            case "local" -> new DiskImages(Path.of(env.getProperty("IMAGE_DIR","../.local/uploads")).toAbsolutePath().normalize());
            default -> throw new IllegalStateException("Unknown image storage provider");
        };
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
            if(!decoders.tryAcquire()) throw conflict("Photo processing is busy. Try again shortly.");
            byte[] jpeg;
            try { jpeg=normalize(input); }
            finally { decoders.release(); }
            transactions.executeWithoutResult(tx -> {
                db.sql("select user_id from farmer_profiles where user_id=? for update").param(farmer).query(Long.class).single();
                boolean full=db.sql("""
                    select count(*)>=? or coalesce(sum(coalesce(size_bytes,5242880)),0)+?>?
                    from uploaded_images where farmer_id=?
                    """).params(maxFiles,jpeg.length,maxBytes,farmer).query(Boolean.class).single();
                if(full) throw conflict("Photo quota reached. Clean up unused uploads or contact support.");
                db.sql("insert into uploaded_images(storage_key,farmer_id,pending,size_bytes) values(?,?,true,?)")
                    .params("uploads/"+id,farmer,jpeg.length).update();
            });
            storage.write(id,jpeg);
        } catch (IOException | org.springframework.web.client.RestClientException e) {
            throw conflict("Unable to store this photo. Please retry.");
        }
        if (db.sql("update uploaded_images set pending=false where storage_key=? and farmer_id=?")
                .params("uploads/"+id,farmer).update()!=1) throw conflict("Upload expired. Please retry.");
        return "uploads/"+id;
    }

    void checkOwner(String key, long farmer) {
        // Listing transactions keep this shared lock until their gallery changes commit.
        if (key.startsWith("uploads/") && db.sql("""
                select 1 from uploaded_images where storage_key=? and farmer_id=? and not pending for share
                """).params(key,farmer).query(Integer.class).optional().isEmpty()) throw forbidden();
    }

    private static final String ORPHANS = """
        select storage_key from uploaded_images m where farmer_id=?
          and created_at < now()-interval '24 hours'
          and not exists(select 1 from product_images i where i.storage_key=m.storage_key)
        order by created_at,storage_key limit 5
        """;

    int clean(long farmer, boolean preview) {
        var keys = db.sql(ORPHANS).param(farmer).query(String.class).list();
        if (preview) return keys.size();
        int removed = 0;
        for (String key : keys) {
            String id = ImageStorage.basename(key.substring("uploads/".length()));
            if (!key.equals("uploads/"+id)) throw conflict("Invalid stored photo identifier.");
            // Commit the tombstone before external I/O. A failed delete can safely be retried.
            boolean claimed = Boolean.TRUE.equals(transactions.execute(status -> {
                if (db.sql("select 1 from uploaded_images where storage_key=? and farmer_id=? for update skip locked")
                        .params(key,farmer).query(Integer.class).optional().isEmpty()) return false;
                // A fresh READ COMMITTED statement sees any gallery committed before we got the lock.
                return db.sql("""
                    update uploaded_images set pending=true where storage_key=? and farmer_id=?
                      and not exists(select 1 from product_images where storage_key=?)
                    """).params(key,farmer,key).update()==1;
            }));
            if (!claimed) continue;
            try { storage.delete(id); }
            catch (IOException | org.springframework.web.client.RestClientException ex) {
                throw conflict("Photo cleanup paused. Retry to finish removing unused photos.");
            }
            removed += db.sql("delete from uploaded_images where storage_key=? and farmer_id=? and pending")
                .params(key,farmer).update();
        }
        return removed;
    }

    byte[] read(UUID id) {
        var user = Identity.current();
        boolean visible = db.sql("""
            select exists(select 1 from uploaded_images m where m.storage_key=? and not m.pending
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
