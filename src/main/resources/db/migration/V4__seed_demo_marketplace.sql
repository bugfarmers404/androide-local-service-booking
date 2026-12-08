-- Development-only demo accounts. Their shared password is DevPass123.
INSERT INTO app_users(name, username, email, password_hash, role) VALUES
  ('Demo Admin','admin','admin@local.test','$2a$10$pabnV/J1GgOBl/VhicY2Iuv7qnARfxVNWoCaDap2P7YS6dRAQp3rC','ADMIN'),
  ('Amina Njeri','provider1','provider1@local.test','$2a$10$pabnV/J1GgOBl/VhicY2Iuv7qnARfxVNWoCaDap2P7YS6dRAQp3rC','PROVIDER'),
  ('Brian Otieno','provider2','provider2@local.test','$2a$10$pabnV/J1GgOBl/VhicY2Iuv7qnARfxVNWoCaDap2P7YS6dRAQp3rC','PROVIDER'),
  ('Carol Wanjiku','provider3','provider3@local.test','$2a$10$pabnV/J1GgOBl/VhicY2Iuv7qnARfxVNWoCaDap2P7YS6dRAQp3rC','PROVIDER'),
  ('David Kiptoo','provider4','provider4@local.test','$2a$10$pabnV/J1GgOBl/VhicY2Iuv7qnARfxVNWoCaDap2P7YS6dRAQp3rC','PROVIDER'),
  ('Demo Customer One','customer1','customer1@local.test','$2a$10$pabnV/J1GgOBl/VhicY2Iuv7qnARfxVNWoCaDap2P7YS6dRAQp3rC','CUSTOMER'),
  ('Demo Customer Two','customer2','customer2@local.test','$2a$10$pabnV/J1GgOBl/VhicY2Iuv7qnARfxVNWoCaDap2P7YS6dRAQp3rC','CUSTOMER'),
  ('Demo Customer Three','customer3','customer3@local.test','$2a$10$pabnV/J1GgOBl/VhicY2Iuv7qnARfxVNWoCaDap2P7YS6dRAQp3rC','CUSTOMER')
ON CONFLICT DO NOTHING;

INSERT INTO provider_profiles(user_id, description, hourly_rate, availability, contact, display_name, category_id, city, availability_status)
SELECT u.id, v.description, v.rate, 'Weekdays 9:00–17:00', 'Contact in app', u.name, c.id, 'Nairobi', 'AVAILABLE'
FROM (VALUES
  ('provider1','Repairs and installations with careful, tidy work.',1800.00,'Plumbing'),
  ('provider2','Safe electrical repairs and fixture installation.',2200.00,'Electrical'),
  ('provider3','Reliable home and office cleaning.',1500.00,'Cleaning'),
  ('provider4','Friendly one-to-one tutoring for school learners.',2000.00,'Tutoring')
) AS v(username,description,rate,category)
JOIN app_users u ON u.username=v.username JOIN categories c ON c.name=v.category
ON CONFLICT(user_id) DO NOTHING;

INSERT INTO services(provider_id,category_id,title,description,price)
SELECT u.id,c.id,v.title,v.description,v.price
FROM (VALUES
  ('provider1','Home repair visit','Reliable help with common household repairs.',1800.00,'Plumbing'),
  ('provider1','Tap and pipe repair','Repair leaks, taps, and household pipework.',1200.00,'Plumbing'),
  ('provider2','Electrical safety check','Troubleshoot outlets, lighting, and common wiring issues.',2200.00,'Electrical'),
  ('provider3','Home cleaning visit','Detailed cleaning for kitchens, bathrooms, and living spaces.',1500.00,'Cleaning'),
  ('provider4','Mathematics tutoring','One-to-one mathematics support for school learners.',2000.00,'Tutoring')
) AS v(username,title,description,price,category)
JOIN app_users u ON u.username=v.username JOIN categories c ON c.name=v.category;

INSERT INTO bookings(service_id,customer_id,scheduled_at,address,notes,status,provider_profile_id,duration_hours,total_price)
SELECT s.id,c.id,now()+v.day_offset*interval '1 day','Nairobi',v.notes,v.status,s.provider_id,v.hours,s.price*v.hours
FROM (VALUES
  ('Home repair visit','customer1',-10,'COMPLETED',2.0,'Completed successfully'),
  ('Tap and pipe repair','customer2',-9,'COMPLETED',1.0,'Tap replacement'),
  ('Electrical safety check','customer3',-8,'COMPLETED',2.0,'Safety inspection'),
  ('Home cleaning visit','customer1',-7,'COMPLETED',3.0,'Regular home cleaning'),
  ('Mathematics tutoring','customer2',-6,'COMPLETED',1.0,'Algebra lesson'),
  ('Home repair visit','customer3',3,'PENDING',1.0,''),
  ('Electrical safety check','customer1',4,'ACCEPTED',1.0,''),
  ('Home cleaning visit','customer2',5,'REJECTED',2.0,'')
) AS v(title,customer_username,day_offset,status,hours,notes)
JOIN services s ON s.title=v.title JOIN app_users c ON c.username=v.customer_username;

INSERT INTO booking_status_history(booking_id,changed_by,status)
SELECT b.id,b.customer_id,b.status FROM bookings b
JOIN app_users c ON c.id=b.customer_id
WHERE c.username IN ('customer1','customer2','customer3')
  AND b.created_at >= now()-interval '1 minute';

INSERT INTO reviews(booking_id,customer_id,provider_id,rating,comment)
SELECT b.id,b.customer_id,s.provider_id,v.rating,v.comment
FROM (VALUES
  ('Home repair visit','customer1',5,'Quick, careful, and friendly.'),
  ('Tap and pipe repair','customer2',4,'The leak was fixed properly.'),
  ('Electrical safety check','customer3',5,'Explained the work clearly.'),
  ('Home cleaning visit','customer1',5,'The house looks great.'),
  ('Mathematics tutoring','customer2',4,'Helpful and patient tutor.')
) AS v(title,customer_username,rating,comment)
JOIN app_users c ON c.username=v.customer_username
JOIN bookings b ON b.customer_id=c.id AND b.status='COMPLETED'
JOIN services s ON s.id=b.service_id AND s.title=v.title
ON CONFLICT(booking_id) DO NOTHING;
