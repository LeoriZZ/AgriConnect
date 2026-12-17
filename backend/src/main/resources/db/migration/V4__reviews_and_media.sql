CREATE TABLE lab_marker (initialized boolean PRIMARY KEY CHECK (initialized));

CREATE TABLE uploaded_images (
    storage_key varchar(160) PRIMARY KEY,
    farmer_id bigint NOT NULL REFERENCES farmer_profiles,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE product_reviews (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id bigint NOT NULL REFERENCES customer_profiles,
    product_id bigint NOT NULL REFERENCES products,
    rating smallint NOT NULL CHECK (rating BETWEEN 1 AND 5),
    message varchar(1200) NOT NULL CHECK (length(btrim(message)) > 0),
    hidden boolean NOT NULL DEFAULT false,
    updated_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (customer_id, product_id)
);
CREATE INDEX published_reviews ON product_reviews(product_id, id DESC) INCLUDE (rating) WHERE NOT hidden;
CREATE INDEX delivered_purchases ON order_items(product_id,order_id) WHERE status='DELIVERED';
ALTER TABLE admin_audit DROP CONSTRAINT admin_audit_target_type_check;
ALTER TABLE admin_audit ADD CHECK (target_type IN ('USER','PRODUCT','FARMER','REVIEW'));
