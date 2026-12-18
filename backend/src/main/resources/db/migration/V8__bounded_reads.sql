ALTER TABLE order_items ADD COLUMN delivered_at timestamptz;
ALTER TABLE uploaded_images ADD COLUMN size_bytes bigint CHECK (size_bytes>0);
CREATE INDEX wishes_recent ON wishlist_items(customer_id,id DESC);
CREATE INDEX customer_history ON orders(customer_id,id DESC);
CREATE INDEX seller_history ON order_items(farmer_id,order_id DESC) INCLUDE(status,delivered_at);
CREATE INDEX public_samples ON products(farmer_id,created_at DESC,id DESC)
    WHERE published AND NOT archived AND NOT moderated;
