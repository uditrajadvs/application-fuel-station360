CREATE TABLE businesses (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    business_code varchar(50) NOT NULL UNIQUE,
    business_name varchar(150) NOT NULL,
    dealer_name varchar(150),
    dealer_code varchar(50),
    address text,
    city varchar(150),
    state varchar(150),
    pin_code varchar(10),
    contact_number varchar(20),
    email varchar(150),
    status varchar(30) NOT NULL DEFAULT 'DRAFT',
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by bigint,
    CONSTRAINT businesses_status_check CHECK (status IN ('DRAFT', 'CONFIGURED', 'ACTIVE'))
);

CREATE TABLE users (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    business_id bigint REFERENCES businesses (id),
    username varchar(100) NOT NULL UNIQUE,
    password_hash varchar(255) NOT NULL,
    email varchar(150),
    mobile_number varchar(20),
    user_type varchar(30) NOT NULL,
    status varchar(30) NOT NULL,
    last_login_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT users_id_type_key UNIQUE (id, user_type),
    CONSTRAINT users_business_scope_check CHECK (
        (user_type = 'BUSINESS_USER' AND business_id IS NOT NULL)
        OR (user_type = 'CENTRAL_ADMIN' AND business_id IS NULL)
    )
);

ALTER TABLE businesses
    ADD CONSTRAINT businesses_created_by_fk FOREIGN KEY (created_by) REFERENCES users (id);

CREATE TABLE roles (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    role_code varchar(50) NOT NULL UNIQUE,
    role_name varchar(100) NOT NULL,
    description text,
    is_active boolean NOT NULL DEFAULT true
);

CREATE TABLE permissions (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    permission_code varchar(100) NOT NULL UNIQUE,
    module_name varchar(50) NOT NULL,
    description text
);

CREATE TABLE user_roles (
    user_id bigint NOT NULL REFERENCES users (id),
    role_id bigint NOT NULL REFERENCES roles (id),
    assigned_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    assigned_by bigint REFERENCES users (id),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE role_permissions (
    role_id bigint NOT NULL REFERENCES roles (id),
    permission_id bigint NOT NULL REFERENCES permissions (id),
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE admin_business_access (
    user_id bigint NOT NULL,
    user_type varchar(30) NOT NULL DEFAULT 'CENTRAL_ADMIN',
    business_id bigint NOT NULL REFERENCES businesses (id),
    granted_by bigint NOT NULL REFERENCES users (id),
    granted_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, business_id),
    CONSTRAINT admin_business_access_type_check CHECK (user_type = 'CENTRAL_ADMIN'),
    CONSTRAINT admin_business_access_admin_fk FOREIGN KEY (user_id, user_type)
        REFERENCES users (id, user_type)
);
