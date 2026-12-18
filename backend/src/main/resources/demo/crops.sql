-- Assign comparison varieties only to the original fictional records.
UPDATE products p SET crop=d.crop,variety=d.variety FROM (VALUES
 ('Farm Tomatoes','tomato','Arka Rakshak'),('Organic Tomatoes','tomato','Arka Rakshak'),
 ('Fresh Carrots','carrot','Nantes'),('Organic Carrots','carrot','Nantes'),
 ('Yelakki Bananas','banana','Yelakki'),('Organic Bananas','banana','Yelakki'),('Robusta Bananas','banana','Robusta'),
 ('Sona Masoori Rice','rice','Sona Masoori'),('Finger Millet','ragi','GPU 28'),('Organic Ragi','ragi','GPU 28'),
 ('Pearl Millet','bajra',NULL),('Whole Wheat','wheat',NULL),('Pomegranates','pomegranate',NULL),
 ('Pink Guava','guava','Pink'),('Alphonso Mangoes','mango','Alphonso')
) AS d(name,crop,variety)
WHERE p.name=d.name AND p.description LIKE 'Demo harvest. %' AND p.crop IS NULL AND p.id<=36;
UPDATE farmer_profiles SET state='Karnataka' WHERE state='' AND slug IN
 ('kolar-valley-farm','cauvery-orchard','malnad-hills-farm','tungabhadra-fields','dharwad-grains','chamundi-greens');
