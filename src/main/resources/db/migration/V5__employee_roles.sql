INSERT INTO roles (role_code, role_name, description)
VALUES ('MANAGER', 'Manager', 'Pump management role for daily operations.'),
       ('CASHIER', 'Cashier', 'Cashier role for payment collections.'),
       ('ATTENDANT', 'Attendant', 'Forecourt role for dispensing and nozzle readings.'),
       ('OTHER', 'Other', 'Staff role for other pump responsibilities.')
ON CONFLICT (role_code) DO NOTHING;
