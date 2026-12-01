ALTER TABLE businesses
    ADD COLUMN primary_supplier_code varchar(20),
    ADD COLUMN primary_supplier_contact_person varchar(150),
    ADD COLUMN primary_supplier_gstin varchar(15),
    ADD COLUMN primary_supplier_address varchar(350),
    ADD COLUMN primary_supplier_active boolean NOT NULL DEFAULT true;

CREATE TABLE business_suppliers (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    business_id bigint NOT NULL REFERENCES businesses(id),
    name varchar(150) NOT NULL,
    category varchar(80) NOT NULL,
    contact_person varchar(150),
    phone varchar(30),
    email varchar(254),
    gstin varchar(15),
    address varchar(350),
    active boolean NOT NULL DEFAULT true
);
CREATE INDEX business_suppliers_business_idx ON business_suppliers (business_id);
