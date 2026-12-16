ALTER TABLE categories
    ADD COLUMN created_at timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN updated_at timestamptz NOT NULL DEFAULT now();

CREATE TABLE users (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email varchar(254) NOT NULL CHECK (email = btrim(email) AND position('@' in email) > 1),
    demo boolean NOT NULL DEFAULT false,
    enabled boolean NOT NULL DEFAULT false
);
CREATE UNIQUE INDEX users_email ON users(lower(email));

CREATE TABLE customer_profiles (
    user_id bigint PRIMARY KEY REFERENCES users,
    display_name varchar(100) NOT NULL CHECK (btrim(display_name) <> '')
);
CREATE TABLE farmer_profiles (
    user_id bigint PRIMARY KEY REFERENCES users,
    slug varchar(64) UNIQUE NOT NULL CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    farm_name varchar(100) NOT NULL CHECK (btrim(farm_name) <> ''),
    district varchar(80) NOT NULL CHECK (btrim(district) <> ''),
    verified boolean NOT NULL DEFAULT false
);
CREATE INDEX farmers_district ON farmer_profiles(district, verified);

CREATE TABLE addresses (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL REFERENCES users,
    recipient varchar(100) NOT NULL CHECK (btrim(recipient) <> ''),
    line1 varchar(180) NOT NULL CHECK (btrim(line1) <> ''),
    city varchar(80) NOT NULL CHECK (btrim(city) <> ''),
    state varchar(80) NOT NULL CHECK (btrim(state) <> ''),
    pin varchar(6) NOT NULL CHECK (pin ~ '^[1-9][0-9]{5}$'),
    is_default boolean NOT NULL DEFAULT false,
    UNIQUE(id, user_id)
);
CREATE INDEX addresses_owner ON addresses(user_id);
CREATE UNIQUE INDEX addresses_default ON addresses(user_id) WHERE is_default;

CREATE TABLE products (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    farmer_id bigint NOT NULL REFERENCES farmer_profiles,
    category_id bigint NOT NULL REFERENCES categories,
    name varchar(120) NOT NULL CHECK (btrim(name) <> ''),
    description varchar(1500) NOT NULL CHECK (btrim(description) <> ''),
    price numeric(14,2) NOT NULL CHECK (price > 0 AND price <> 'NaN'),
    unit varchar(10) NOT NULL CHECK (unit IN ('KG','PIECE','BUNCH')),
    harvest_date date NOT NULL CHECK (harvest_date <= CURRENT_DATE),
    archived boolean NOT NULL DEFAULT false,
    UNIQUE(id, farmer_id)
);
CREATE INDEX products_category ON products(category_id, archived, price);
CREATE INDEX products_farmer ON products(farmer_id, archived);
CREATE INDEX products_price ON products(price, id) WHERE NOT archived;
CREATE INDEX products_name ON products(lower(name)) WHERE NOT archived;

CREATE TABLE product_images (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id bigint NOT NULL REFERENCES products ON DELETE CASCADE,
    storage_key varchar(160) NOT NULL CHECK (btrim(storage_key) <> ''),
    alt_text varchar(160) NOT NULL CHECK (btrim(alt_text) <> ''),
    position integer NOT NULL CHECK (position BETWEEN 0 AND 7),
    UNIQUE(product_id, position), UNIQUE(product_id, storage_key)
);
CREATE TABLE inventory (
    product_id bigint PRIMARY KEY REFERENCES products,
    available_qty numeric(12,3) NOT NULL CHECK (available_qty >= 0 AND available_qty <> 'NaN'),
    low_stock_threshold numeric(12,3) NOT NULL CHECK (low_stock_threshold >= 0 AND low_stock_threshold <> 'NaN')
);
CREATE INDEX inventory_low ON inventory(product_id) WHERE available_qty <= low_stock_threshold;

CREATE TABLE cart_items (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id bigint NOT NULL REFERENCES customer_profiles,
    product_id bigint NOT NULL REFERENCES products,
    quantity numeric(12,3) NOT NULL CHECK (quantity > 0 AND quantity <> 'NaN'),
    UNIQUE(customer_id, product_id)
);
CREATE INDEX cart_product ON cart_items(product_id);
CREATE TABLE wishlist_items (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id bigint NOT NULL REFERENCES customer_profiles,
    product_id bigint NOT NULL REFERENCES products,
    UNIQUE(customer_id, product_id)
);
CREATE INDEX wishlist_product ON wishlist_items(product_id);

CREATE TABLE orders (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id uuid NOT NULL UNIQUE,
    customer_id bigint NOT NULL REFERENCES customer_profiles,
    idempotency_key uuid NOT NULL,
    address_id bigint NOT NULL,
    FOREIGN KEY(address_id, customer_id) REFERENCES addresses(id, user_id),
    UNIQUE(customer_id, idempotency_key),
    total numeric(14,2) NOT NULL CHECK (total >= 0 AND total <> 'NaN')
);
CREATE INDEX orders_address ON orders(address_id);
CREATE TABLE order_addresses (
    order_id bigint PRIMARY KEY REFERENCES orders,
    recipient varchar(100) NOT NULL,
    line1 varchar(180) NOT NULL,
    city varchar(80) NOT NULL,
    state varchar(80) NOT NULL,
    pin varchar(6) NOT NULL CHECK (pin ~ '^[1-9][0-9]{5}$')
);
CREATE TABLE order_items (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id bigint NOT NULL REFERENCES orders,
    product_id bigint NOT NULL,
    farmer_id bigint NOT NULL REFERENCES farmer_profiles,
    FOREIGN KEY(product_id, farmer_id) REFERENCES products(id, farmer_id),
    name varchar(120) NOT NULL,
    unit varchar(10) NOT NULL CHECK (unit IN ('KG','PIECE','BUNCH')),
    quantity numeric(12,3) NOT NULL CHECK (quantity > 0 AND quantity <> 'NaN'),
    price numeric(14,2) NOT NULL CHECK (price > 0 AND price <> 'NaN'),
    subtotal numeric(14,2) NOT NULL CHECK (subtotal = round(price * quantity, 2)),
    status varchar(16) NOT NULL CHECK (status IN
        ('PENDING','CONFIRMED','PREPARING','SHIPPED','DELIVERED','CANCELLED')),
    UNIQUE(order_id, product_id)
);
CREATE INDEX items_farmer ON order_items(farmer_id, status, order_id);
CREATE INDEX items_product ON order_items(product_id);

-- Central timestamps also apply to SQL updates made outside Hibernate.
CREATE FUNCTION stamp_update() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.updated_at = clock_timestamp();
    RETURN NEW;
END $$;

DO $$
DECLARE t text;
BEGIN
    FOREACH t IN ARRAY ARRAY['users','farmer_profiles','customer_profiles','addresses',
        'products','product_images','inventory','cart_items','wishlist_items',
        'orders','order_items','order_addresses','categories']
    LOOP
        IF t <> 'categories' THEN
            EXECUTE format('ALTER TABLE %I ADD COLUMN created_at timestamptz NOT NULL DEFAULT now(),
                ADD COLUMN updated_at timestamptz NOT NULL DEFAULT now()', t);
        END IF;
        EXECUTE format('CREATE TRIGGER stamp BEFORE UPDATE ON %I FOR EACH ROW EXECUTE FUNCTION stamp_update()', t);
    END LOOP;
END $$;
CREATE INDEX products_newest ON products(created_at DESC, id DESC) WHERE NOT archived;
CREATE INDEX orders_customer ON orders(customer_id, created_at DESC);
