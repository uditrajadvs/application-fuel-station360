ALTER TABLE users DROP CONSTRAINT users_business_scope_check;

ALTER TABLE users ADD CONSTRAINT users_business_scope_check CHECK (
    (user_type = 'BUSINESS_USER' AND business_id IS NOT NULL)
    OR (user_type IN ('CENTRAL_ADMIN', 'APPLICATION_ADMIN') AND business_id IS NULL)
);

ALTER TABLE businesses ADD COLUMN primary_omc_name varchar(150);

INSERT INTO roles (role_code, role_name, description)
VALUES ('OWNER', 'Dealer owner', 'Own-business profile and configuration')
ON CONFLICT (role_code) DO NOTHING;
