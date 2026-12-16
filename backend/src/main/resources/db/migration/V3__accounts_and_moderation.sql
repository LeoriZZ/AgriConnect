-- Keep all existing rows and historical foreign keys. Legacy identities have no credentials.
ALTER TABLE users
    ADD COLUMN full_name varchar(100),
    ADD COLUMN phone varchar(16) CHECK (phone ~ '^\+?[0-9]{10,15}$'),
    ADD COLUMN role varchar(12) CHECK (role IN ('CUSTOMER','FARMER','ADMIN')),
    ADD COLUMN password_hash varchar(255),
    ADD COLUMN auth_version bigint NOT NULL DEFAULT 0 CHECK (auth_version >= 0),
    ADD COLUMN password_changed_at timestamptz;

UPDATE users u SET role = CASE WHEN f.user_id IS NULL THEN 'CUSTOMER' ELSE 'FARMER' END,
    full_name = coalesce(c.display_name, f.farm_name, left(u.email, 100))
    FROM users old LEFT JOIN customer_profiles c ON c.user_id=old.id
                   LEFT JOIN farmer_profiles f ON f.user_id=old.id
    WHERE u.id=old.id;
ALTER TABLE users ALTER COLUMN role SET NOT NULL, ALTER COLUMN full_name SET NOT NULL,
    ADD CHECK (btrim(full_name) <> ''),
    ADD CHECK (NOT demo OR password_hash IS NULL),
    ADD CHECK (password_hash IS NULL OR length(password_hash) >= 64);
CREATE INDEX user_admin_search ON users(role, enabled, id);

ALTER TABLE farmer_profiles
    ADD COLUMN description varchar(1200) NOT NULL DEFAULT '',
    ADD COLUMN location varchar(160) NOT NULL DEFAULT '',
    ADD COLUMN city varchar(80) NOT NULL DEFAULT '',
    ADD COLUMN state varchar(80) NOT NULL DEFAULT '',
    ADD COLUMN specialties varchar(300) NOT NULL DEFAULT '',
    ADD COLUMN contact_preference varchar(12) NOT NULL DEFAULT 'NONE'
        CHECK (contact_preference IN ('NONE','EMAIL','PHONE')),
    ADD COLUMN verification_status varchar(12) NOT NULL DEFAULT 'PENDING'
        CHECK (verification_status IN ('PENDING','APPROVED','REJECTED')),
    ADD COLUMN verification_reason varchar(500),
    ADD COLUMN reviewed_by bigint REFERENCES users,
    ADD COLUMN reviewed_at timestamptz;
UPDATE farmer_profiles SET verification_status='APPROVED' WHERE verified;
ALTER TABLE farmer_profiles ADD CHECK (verified = (verification_status = 'APPROVED'));
CREATE INDEX farmer_applications ON farmer_profiles(verification_status, user_id);

ALTER TABLE products ADD COLUMN published boolean NOT NULL DEFAULT true,
    ADD COLUMN moderated boolean NOT NULL DEFAULT false;
ALTER TABLE products ALTER COLUMN published SET DEFAULT false;
CREATE INDEX public_listings ON products(category_id, price) WHERE published AND NOT moderated AND NOT archived;

-- Soft deletion keeps the order/address ownership FK and the independent delivery snapshot.
ALTER TABLE addresses ADD COLUMN deleted boolean NOT NULL DEFAULT false,
    ADD CHECK (NOT (deleted AND is_default));

CREATE TABLE admin_audit (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor_id bigint NOT NULL REFERENCES users,
    action varchar(40) NOT NULL CHECK (btrim(action) <> ''),
    target_type varchar(16) NOT NULL CHECK (target_type IN ('USER','PRODUCT','FARMER')),
    target_id bigint NOT NULL,
    reason varchar(500) NOT NULL CHECK (btrim(reason) <> ''),
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX audit_actor ON admin_audit(actor_id, created_at DESC);
CREATE INDEX audit_target ON admin_audit(target_type,target_id,created_at DESC);
