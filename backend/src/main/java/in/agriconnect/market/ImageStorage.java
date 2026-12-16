package in.agriconnect.market;

import java.io.InputStream;

/** Future upload adapters will return a storage key suitable for Image metadata. */
public interface ImageStorage {
    String store(InputStream content, String mediaType, long size);
    void delete(String storageKey);
}
