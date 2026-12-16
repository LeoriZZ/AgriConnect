CREATE TABLE categories (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    slug varchar(64) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    name varchar(80) NOT NULL CHECK (name = btrim(name) AND name <> ''),
    display_order smallint NOT NULL UNIQUE CHECK (display_order > 0)
);

CREATE UNIQUE INDEX categories_name_lower_uq ON categories (lower(name));

INSERT INTO categories (slug, name, display_order) VALUES
    ('vegetables', 'Vegetables', 10),
    ('fruits', 'Fruits', 20),
    ('grains', 'Grains', 30),
    ('pulses', 'Pulses', 40);
