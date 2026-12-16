-- Fictional, local-only fixtures. The runner executes this file once inside a transaction.
INSERT INTO categories(slug, name, display_order) VALUES
 ('herbs-spices','Herbs and spices',50), ('organic','Organic produce',60)
 ON CONFLICT (slug) DO NOTHING;

INSERT INTO users(email,demo,enabled,role,full_name) VALUES
 ('buyer-a@demo.invalid',true,true,'CUSTOMER','Demo buyer-a'),
 ('buyer-b@demo.invalid',true,true,'CUSTOMER','Demo buyer-b'),
 ('grower-a@demo.invalid',true,true,'FARMER','Demo grower-a'),
 ('grower-b@demo.invalid',true,true,'FARMER','Demo grower-b'),
 ('grower-c@demo.invalid',true,true,'FARMER','Demo grower-c'),
 ('grower-d@demo.invalid',true,true,'FARMER','Demo grower-d'),
 ('grower-e@demo.invalid',true,true,'FARMER','Demo grower-e'),
 ('grower-f@demo.invalid',true,true,'FARMER','Demo grower-f');

INSERT INTO farmer_profiles(user_id,slug,farm_name,district,verified,verification_status)
 SELECT u.id, d.slug, d.farm, d.district, true, 'APPROVED' FROM (VALUES
 ('grower-a','kolar-valley-farm','Kolar Valley Farm','Kolar'),
 ('grower-b','cauvery-orchard','Cauvery Orchard','Mandya'),
 ('grower-c','malnad-hills-farm','Malnad Hills Farm','Hassan'),
 ('grower-d','tungabhadra-fields','Tungabhadra Fields','Ballari'),
 ('grower-e','dharwad-grains','Dharwad Grains','Dharwad'),
 ('grower-f','chamundi-greens','Chamundi Greens','Mysuru')
 ) AS d(actor,slug,farm,district) JOIN users u ON u.email = d.actor || '@demo.invalid';

INSERT INTO customer_profiles(user_id,display_name)
 SELECT id, 'Demo ' || split_part(email,'@',1) FROM users WHERE demo AND email LIKE 'buyer-%';
INSERT INTO addresses(user_id,recipient,line1,city,state,pin,is_default)
 SELECT user_id, display_name,'Demo Road 1','Bengaluru','Karnataka','560001',true
 FROM customer_profiles c JOIN users u ON c.user_id = u.id WHERE u.demo;

CREATE TEMP TABLE demo_list ON COMMIT DROP AS SELECT * FROM (VALUES
 ('grower-a','vegetables','Farm Tomatoes',32.50,45,'KG',1,1,'Winter picking, firm and ripe for sambar'),
 ('grower-b','fruits','Alphonso Mangoes',120,0,'KG',170,2,'Summer crop, sweet golden flesh'),
 ('grower-c','vegetables','Green Capsicum',55,30,'KG',2,3,'Cool season peppers with thick crisp walls'),
 ('grower-d','grains','Sona Masoori Rice',68,100,'KG',45,4,'Kharif harvest, light medium grain rice'),
 ('grower-e','vegetables','Red Onions',36,60,'KG',8,5,'Late kharif, cured bulbs with purple skins'),
 ('grower-f','fruits','Watermelon',24,42,'KG',2,6,'Warm season melons with crisp red flesh'),
 ('grower-e','pulses','Toor Dal',145,35,'KG',65,7,'Dry season split pigeon peas for dal'),
 ('grower-a','vegetables','Fresh Carrots',48,4,'KG',2,8,'Winter roots with a sweet crunch'),
 ('grower-f','fruits','Yelakki Bananas',75,24,'KG',3,9,'Year-round small fragrant bananas'),
 ('grower-e','grains','Whole Wheat',44,90,'KG',120,10,'Rabi grain for freshly milled atta'),
 ('grower-d','pulses','Green Moong',110,25,'KG',38,11,'Kharif mung beans for sprouting'),
 ('grower-b','vegetables','Baby Spinach',18,14,'BUNCH',1,12,'Cool season tender leaves'),
 ('grower-c','pulses','Kabuli Chana',105,50,'KG',83,13,'Winter chickpeas for slow cooking'),
 ('grower-b','fruits','Pomegranates',140,3,'KG',3,14,'Post-monsoon crop with ruby arils'),
 ('grower-d','grains','Finger Millet',52,70,'KG',75,15,'Kharif ragi for porridge and mudde'),
 ('grower-a','vegetables','Purple Brinjal',38,32,'KG',1,16,'Year-round tender garden eggplants'),
 ('grower-f','herbs-spices','Coriander Leaves',12,18,'BUNCH',0,0,'Cool season fragrant garnish'),
 ('grower-c','herbs-spices','Black Pepper',640,5,'KG',63,0,'Dry season sun-dried whole peppercorns'),
 ('grower-c','herbs-spices','Green Cardamom',2100,2.5,'KG',27,0,'Monsoon harvest, aromatic whole pods'),
 ('grower-e','herbs-spices','Byadgi Chilli',320,12,'KG',48,0,'Winter dried chillies with a deep red colour'),
 ('grower-a','herbs-spices','Mint Leaves',10,0,'BUNCH',1,0,'Year-round fresh sprigs for chutney'),
 ('grower-b','herbs-spices','Turmeric Root',86,17,'KG',5,0,'Winter roots with deep yellow flesh'),
 ('grower-a','organic','Organic Tomatoes',56,7.5,'KG',1,1,'Winter vine-ripened salad tomatoes'),
 ('grower-f','organic','Organic Spinach',22,4,'BUNCH',0,12,'Cool season greens for quick cooking'),
 ('grower-d','organic','Organic Ragi',78,44,'KG',36,15,'Kharif whole finger millet'),
 ('grower-e','organic','Organic Moong',152,8,'KG',32,11,'Short season whole mung beans'),
 ('grower-b','organic','Organic Bananas',96,11,'KG',2,9,'Year-round tree-ripened fruit'),
 ('grower-c','organic','Organic Carrots',68,21,'KG',1,8,'Winter roots for salads and soups'),
 ('grower-a','fruits','Pink Guava',65,17,'KG',2,0,'Winter fruit with soft pink flesh'),
 ('grower-b','fruits','Tender Coconut',42,28,'PIECE',1,0,'Year-round young coconuts with sweet water'),
 ('grower-d','grains','Little Millet',95,15,'KG',85,0,'Rain-fed monsoon small grains'),
 ('grower-e','pulses','Urad Dal',155,20,'KG',90,0,'Kharif split black gram for dosa batter'),
 ('grower-f','vegetables','Bottle Gourd',29,3,'PIECE',1,0,'Warm season young gourds with tender skins'),
 ('grower-d','grains','Pearl Millet',46,55,'KG',55,0,'Monsoon bajra for flatbreads'),
 ('grower-e','pulses','Horse Gram',82,41,'KG',67,0,'Dry season whole hurali for rasam'),
 ('grower-c','fruits','Robusta Bananas',48,13,'KG',3,9,'Year-round large sweet bananas')
 ) AS d(actor,slug,title,price,qty,unit,age,tile,description);

INSERT INTO products(farmer_id,category_id,name,description,price,unit,harvest_date,published)
 SELECT u.id,c.id,d.title,'Demo harvest. ' || d.description,d.price,d.unit,current_date - d.age,true
 FROM demo_list d JOIN users u ON u.email = d.actor || '@demo.invalid'
 JOIN categories c ON c.slug = d.slug ORDER BY d.title;
INSERT INTO inventory(product_id,available_qty,low_stock_threshold)
 SELECT p.id,d.qty,5 FROM products p JOIN demo_list d ON p.name = d.title
 JOIN users u ON p.farmer_id = u.id AND u.email = d.actor || '@demo.invalid';
INSERT INTO product_images(product_id,storage_key,alt_text,position)
 SELECT p.id,'produce/tile-' || d.tile,d.title,0 FROM products p JOIN demo_list d ON p.name = d.title
 JOIN users u ON p.farmer_id = u.id AND u.email = d.actor || '@demo.invalid' WHERE d.tile > 0;
