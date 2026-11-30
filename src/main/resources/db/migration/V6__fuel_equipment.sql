CREATE TABLE fuel_products (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code varchar(30) NOT NULL UNIQUE,
    name varchar(100) NOT NULL
);

INSERT INTO fuel_products (code, name)
VALUES ('PETROL', 'Petrol'), ('DIESEL', 'Diesel'), ('PREMIUM_PETROL', 'Premium Petrol');

CREATE TABLE storage_tanks (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    business_id bigint NOT NULL REFERENCES businesses(id),
    code varchar(50) NOT NULL,
    product_id bigint NOT NULL REFERENCES fuel_products(id),
    capacity_litres numeric(12, 3) NOT NULL CHECK (capacity_litres > 0 AND capacity_litres <> 'NaN'::numeric),
    active boolean NOT NULL DEFAULT true,
    UNIQUE (business_id, code),
    UNIQUE (business_id, id, product_id)
);

CREATE TABLE dispensers (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    business_id bigint NOT NULL REFERENCES businesses(id),
    code varchar(50) NOT NULL,
    UNIQUE (business_id, code),
    UNIQUE (business_id, id)
);

CREATE TABLE nozzles (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    business_id bigint NOT NULL REFERENCES businesses(id),
    code varchar(50) NOT NULL,
    dispenser_id bigint NOT NULL,
    product_id bigint NOT NULL REFERENCES fuel_products(id),
    tank_id bigint NOT NULL,
    UNIQUE (business_id, code),
    UNIQUE (business_id, id),
    FOREIGN KEY (business_id, dispenser_id) REFERENCES dispensers(business_id, id),
    FOREIGN KEY (business_id, tank_id, product_id) REFERENCES storage_tanks(business_id, id, product_id)
);

CREATE INDEX nozzles_dispenser_idx ON nozzles (business_id, dispenser_id);
CREATE INDEX nozzles_tank_idx ON nozzles (business_id, tank_id, product_id);

CREATE TABLE nozzle_tank_assignments (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    business_id bigint NOT NULL,
    nozzle_id bigint NOT NULL,
    tank_id bigint NOT NULL,
    product_id bigint NOT NULL,
    assigned_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    FOREIGN KEY (business_id, nozzle_id) REFERENCES nozzles(business_id, id),
    FOREIGN KEY (business_id, tank_id, product_id) REFERENCES storage_tanks(business_id, id, product_id)
);

CREATE INDEX nozzle_tank_assignments_nozzle_idx ON nozzle_tank_assignments (business_id, nozzle_id, id);
CREATE INDEX nozzle_tank_assignments_tank_idx ON nozzle_tank_assignments (business_id, tank_id, product_id);

CREATE FUNCTION validate_nozzle_source() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'UPDATE' THEN
        IF (OLD.business_id, OLD.tank_id, OLD.product_id) = (NEW.business_id, NEW.tank_id, NEW.product_id) THEN
            RETURN NEW;
        END IF;
    END IF;
    PERFORM 1 FROM storage_tanks
    WHERE business_id = NEW.business_id AND id = NEW.tank_id AND product_id = NEW.product_id AND active
    FOR SHARE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Nozzle requires an active source tank for the same business and fuel'
            USING ERRCODE = '23514', CONSTRAINT = 'nozzles_active_source_check';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER validate_nozzle_source
BEFORE INSERT OR UPDATE OF business_id, tank_id, product_id ON nozzles
FOR EACH ROW EXECUTE FUNCTION validate_nozzle_source();

CREATE FUNCTION record_nozzle_source() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'UPDATE' THEN
        IF (OLD.business_id, OLD.tank_id, OLD.product_id) = (NEW.business_id, NEW.tank_id, NEW.product_id) THEN
            RETURN NEW;
        END IF;
    END IF;
    INSERT INTO nozzle_tank_assignments (business_id, nozzle_id, tank_id, product_id)
    VALUES (NEW.business_id, NEW.id, NEW.tank_id, NEW.product_id);
    RETURN NEW;
END;
$$;

CREATE TRIGGER record_nozzle_source
AFTER INSERT OR UPDATE OF business_id, tank_id, product_id ON nozzles
FOR EACH ROW EXECUTE FUNCTION record_nozzle_source();
