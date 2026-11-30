ALTER TABLE permissions ADD COLUMN display_name varchar(100);

INSERT INTO permissions (permission_code, module_name, display_name)
VALUES ('VIEW_SALES', 'Operations', 'View Sales'),
       ('MANAGE_NOZZLE_READINGS', 'Operations', 'Manage Nozzle Readings'),
       ('OPEN_CLOSE_BUSINESS_DAY', 'Operations', 'Open / Close Business Day'),
       ('VIEW_FINANCE', 'Finance', 'View Finance'),
       ('MANAGE_EXPENSES', 'Finance', 'Manage Expenses'),
       ('VIEW_REPORTS', 'Finance', 'View Reports')
ON CONFLICT (permission_code) DO UPDATE SET
    module_name = EXCLUDED.module_name,
    display_name = EXCLUDED.display_name;

CREATE TABLE business_role_permissions (
    business_id bigint NOT NULL REFERENCES businesses(id),
    role_id bigint NOT NULL REFERENCES roles(id),
    permission_id bigint NOT NULL REFERENCES permissions(id),
    granted_by bigint NOT NULL REFERENCES users(id),
    granted_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (business_id, role_id, permission_id)
);
