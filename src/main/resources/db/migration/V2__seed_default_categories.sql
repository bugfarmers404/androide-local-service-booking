INSERT INTO categories(name, description) VALUES
  ('Plumbing', 'Repairs and installations'),
  ('Electrical', 'Wiring and appliance repairs'),
  ('Cleaning', 'Home and office cleaning'),
  ('Tutoring', 'One-to-one lessons')
ON CONFLICT (name) DO NOTHING;
