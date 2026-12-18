-- Regional reference months are independent of inventory and individual harvest dates.
CREATE TABLE produce_groups (
    crop varchar(40) PRIMARY KEY,
    label varchar(70) UNIQUE NOT NULL,
    family varchar(40) NOT NULL,
    months integer[] NOT NULL DEFAULT '{}',
    source varchar(180) NOT NULL DEFAULT '',
    CHECK (months <@ ARRAY[1,2,3,4,5,6,7,8,9,10,11,12])
);
INSERT INTO produce_groups VALUES
 ('mango','Mango','Fruits','{4,5,6}','APEDA · Karnataka peak'),
 ('guava','Guava','Fruits','{7,8,9}','APEDA · Karnataka peak'),
 ('grape','Grapes','Fruits','{3,4,11}','APEDA · Karnataka peak'),
 ('sapota','Sapota','Fruits','{4,5,6,9,10,11}','APEDA · Karnataka peak'),
 ('pomegranate','Pomegranate','Fruits','{1,3,4,7,8,12}','NHB · Karnataka harvest cycles'),
 ('cauliflower','Cauliflower','Vegetables','{1,2,3,4,5,6,7,8,9,10,11,12}','APEDA · Karnataka'),
 ('peas','Green peas','Vegetables','{1,2,3,4,5,6,7,8,9,10,11,12}','APEDA · Karnataka'),
 ('rice','Rice','Grains','{1,2,5,6,9,10}','DES · Karnataka paddy'),
 ('ragi','Finger millet','Grains','{1,5,9,10,11,12}','DES · Karnataka ragi'),
 ('bajra','Pearl millet','Grains','{4,5,9,10}','DES · Karnataka bajra'),
 ('wheat','Wheat','Grains','{2,3}','DES · Karnataka rabi');
INSERT INTO produce_groups(crop,label,family) VALUES
 ('tomato','Tomato','Vegetables'),('carrot','Carrot','Vegetables'),('banana','Banana','Fruits'),
 ('onion','Onion','Vegetables'),('spinach','Spinach','Vegetables'),('chilli','Chilli','Spices'),
 ('pepper','Black pepper','Spices'),('moong','Green gram','Pulses'),('toor','Pigeon pea','Pulses'),
 ('brinjal','Brinjal','Vegetables'),('coconut','Coconut','Fruits'),('chana','Chickpea','Pulses');
ALTER TABLE products ADD COLUMN crop varchar(40) REFERENCES produce_groups,
 ADD COLUMN variety varchar(80), ADD COLUMN growing varchar(250), ADD COLUMN storage varchar(250),
 ADD COLUMN expected varchar(120), ADD COLUMN batch varchar(60);
CREATE INDEX comparable ON products(crop,lower(variety),unit) WHERE published AND NOT archived AND NOT moderated;

ALTER TABLE farmer_profiles ADD COLUMN public_name varchar(80),
 ADD COLUMN latitude numeric(4,1), ADD COLUMN longitude numeric(4,1),
 ADD CHECK (latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180),
 ADD CHECK ((latitude IS NULL) = (longitude IS NULL));
ALTER TABLE lab_marker ADD COLUMN tagged boolean NOT NULL DEFAULT false;
CREATE TABLE favourite_farms (
 customer_id bigint REFERENCES customer_profiles, farmer_id bigint REFERENCES farmer_profiles,
 PRIMARY KEY(customer_id,farmer_id)
);

CREATE TABLE notifications (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, recipient bigint NOT NULL REFERENCES users,
 message varchar(400) NOT NULL, route varchar(160) NOT NULL,
 created_at timestamptz NOT NULL DEFAULT now(), seen boolean NOT NULL DEFAULT false
);
CREATE INDEX inbox ON notifications(recipient,id DESC);
CREATE INDEX unread ON notifications(recipient) WHERE NOT seen;

CREATE TABLE bulk_requests (
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, customer_id bigint NOT NULL REFERENCES customer_profiles,
 product_id bigint NOT NULL REFERENCES products, name varchar(120) NOT NULL, unit varchar(10) NOT NULL,
 quantity numeric(12,3) NOT NULL CHECK(quantity>1), needed date NOT NULL, requirements varchar(500),
 status varchar(12) NOT NULL DEFAULT 'REQUESTED' CHECK(status IN ('REQUESTED','QUOTED','ACCEPTED','REJECTED','CANCELLED')),
 request_key uuid NOT NULL, UNIQUE(customer_id,request_key)
);
CREATE INDEX bulk_buyer ON bulk_requests(customer_id,id DESC);
CREATE INDEX bulk_product ON bulk_requests(product_id);
CREATE TABLE quotations (
 request_id bigint PRIMARY KEY REFERENCES bulk_requests, offered numeric(12,3) NOT NULL CHECK(offered>0),
 price numeric(14,2) NOT NULL CHECK(price>0), available_on date NOT NULL, valid_until date NOT NULL,
 notes varchar(500), CHECK(valid_until<=available_on)
);
CREATE TABLE promotions (
 code varchar(24) PRIMARY KEY, farmer_id bigint REFERENCES farmer_profiles,
 kind varchar(10) NOT NULL CHECK(kind IN ('FIXED','PERCENT')), amount numeric(14,2) NOT NULL CHECK(amount>0),
 minimum numeric(14,2) NOT NULL CHECK(minimum>=0), cap numeric(14,2) CHECK(cap>0),
 starts date NOT NULL, ends date NOT NULL, quota integer NOT NULL CHECK(quota>0), active boolean NOT NULL DEFAULT true,
 CHECK(ends>=starts AND (kind='FIXED' OR amount<=100))
);
CREATE INDEX promo_owner ON promotions(farmer_id,ends);
ALTER TABLE orders ADD COLUMN coupon varchar(24) REFERENCES promotions, ADD COLUMN discount numeric(14,2) NOT NULL DEFAULT 0 CHECK(discount>=0);
CREATE INDEX redemptions ON orders(coupon) WHERE coupon IS NOT NULL;
ALTER TABLE order_items ADD COLUMN discount numeric(14,2) NOT NULL DEFAULT 0 CHECK(discount BETWEEN 0 AND subtotal);
