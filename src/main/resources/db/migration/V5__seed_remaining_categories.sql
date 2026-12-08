-- Add demo providers and listings so every starter category has discoverable results.
-- Demo password for these accounts is DevPass123 (BCrypt).
INSERT INTO app_users(name, username, email, password_hash, role) VALUES
  ('Ethan Mwangi','provider5','provider5@local.test','$2a$10$pabnV/J1GgOBl/VhicY2Iuv7qnARfxVNWoCaDap2P7YS6dRAQp3rC','PROVIDER'),
  ('Faith Wambui','provider6','provider6@local.test','$2a$10$pabnV/J1GgOBl/VhicY2Iuv7qnARfxVNWoCaDap2P7YS6dRAQp3rC','PROVIDER')
ON CONFLICT DO NOTHING;

INSERT INTO provider_profiles(user_id, display_name, category_id, description, hourly_rate, availability, contact, city, availability_status)
SELECT u.id, v.display_name, c.id, v.description, v.hourly_rate, 'Weekdays 9:00–17:00', 'Contact in app', 'Nairobi', 'AVAILABLE'
FROM (VALUES
  ('provider5','Ethan Mwangi','Experienced interior and exterior painter.',1900.00,'Painting'),
  ('provider6','Faith Wambui','Custom furniture repair and careful carpentry.',2100.00,'Carpentry')
) AS v(username,display_name,description,hourly_rate,category)
JOIN app_users u ON u.username=v.username
JOIN categories c ON c.name=v.category
ON CONFLICT(user_id) DO NOTHING;

INSERT INTO services(provider_id, category_id, title, description, price)
SELECT u.id, c.id, v.title, v.description, v.price
FROM (VALUES
  ('provider5','Painting','Interior painting visit','Neat preparation and interior wall painting for homes.',1900.00),
  ('provider6','Carpentry','Furniture repair visit','Practical repairs for doors, shelves, and household furniture.',2100.00)
) AS v(username,category,title,description,price)
JOIN app_users u ON u.username=v.username
JOIN categories c ON c.name=v.category
WHERE NOT EXISTS (
  SELECT 1 FROM services s WHERE s.provider_id=u.id AND s.title=v.title
);
