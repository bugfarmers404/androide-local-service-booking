ALTER TABLE app_users ADD COLUMN username VARCHAR(60);
WITH source_names AS (
  SELECT id,
         left(COALESCE(NULLIF(regexp_replace(lower(split_part(email, '@', 1)), '[^a-z0-9_.-]', '', 'g'), ''), 'user'),48) AS base
  FROM app_users
), ranked AS (
  SELECT id, base, count(*) OVER (PARTITION BY base) AS duplicates
  FROM source_names
)
UPDATE app_users u
SET username = CASE WHEN r.duplicates > 1 THEN r.base || '_' || u.id ELSE r.base END
FROM ranked r WHERE r.id = u.id;
ALTER TABLE app_users ALTER COLUMN username SET NOT NULL;
CREATE UNIQUE INDEX app_users_username_uq ON app_users(lower(username));

ALTER TABLE categories ADD COLUMN icon_key VARCHAR(40) NOT NULL DEFAULT 'handyman';
UPDATE categories SET icon_key = CASE lower(name)
  WHEN 'plumbing' THEN 'plumbing' WHEN 'electrical' THEN 'electrical_services'
  WHEN 'cleaning' THEN 'cleaning_services' WHEN 'tutoring' THEN 'school'
  WHEN 'painting' THEN 'format_paint' WHEN 'carpentry' THEN 'carpenter'
  ELSE 'handyman' END;
INSERT INTO categories(name, description, icon_key) VALUES
  ('Painting','Interior and exterior painting','format_paint'),
  ('Carpentry','Furniture and woodwork','carpenter')
ON CONFLICT(name) DO NOTHING;

ALTER TABLE provider_profiles ADD COLUMN display_name VARCHAR(120);
ALTER TABLE provider_profiles ADD COLUMN category_id BIGINT REFERENCES categories(id);
ALTER TABLE provider_profiles ADD COLUMN city VARCHAR(80) NOT NULL DEFAULT '';
ALTER TABLE provider_profiles ADD COLUMN photo_url VARCHAR(255);
ALTER TABLE provider_profiles ADD COLUMN availability_status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE'
  CHECK (availability_status IN ('AVAILABLE','BUSY','OFFLINE'));
UPDATE provider_profiles p SET display_name = u.name FROM app_users u WHERE u.id = p.user_id;
UPDATE provider_profiles p SET category_id = (
  SELECT s.category_id FROM services s WHERE s.provider_id = p.user_id AND s.active ORDER BY s.created_at LIMIT 1
) WHERE p.category_id IS NULL;
INSERT INTO provider_profiles(user_id,display_name,category_id)
SELECT u.id,u.name,(SELECT s.category_id FROM services s WHERE s.provider_id=u.id AND s.active ORDER BY s.created_at LIMIT 1)
FROM app_users u WHERE u.role='PROVIDER' AND EXISTS(SELECT 1 FROM services s WHERE s.provider_id=u.id)
ON CONFLICT(user_id) DO NOTHING;
CREATE INDEX provider_profiles_category_idx ON provider_profiles(category_id);

ALTER TABLE bookings ADD COLUMN provider_profile_id BIGINT REFERENCES provider_profiles(user_id);
ALTER TABLE bookings ADD COLUMN duration_hours NUMERIC(4,1) NOT NULL DEFAULT 1 CHECK (duration_hours BETWEEN 1 AND 8);
ALTER TABLE bookings ADD COLUMN total_price NUMERIC(10,2);
ALTER TABLE bookings ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT now();
UPDATE bookings b SET provider_profile_id = s.provider_id, total_price = s.price
FROM services s WHERE s.id = b.service_id;
CREATE INDEX bookings_provider_status_idx ON bookings(provider_profile_id, status);

CREATE INDEX reviews_provider_idx ON reviews(provider_id);
ALTER TABLE sessions ALTER COLUMN token TYPE VARCHAR(512);
