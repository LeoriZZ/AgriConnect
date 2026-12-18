-- Uploads become attachable only after storage acknowledges a normalized JPEG.
-- A committed pending flag also prevents reattachment during a cleanup retry.
ALTER TABLE uploaded_images ADD COLUMN pending boolean NOT NULL DEFAULT false;
CREATE INDEX image_owner_age ON uploaded_images(farmer_id, created_at);
CREATE INDEX gallery_storage_reference ON product_images(storage_key);
