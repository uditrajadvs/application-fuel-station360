CREATE TABLE bank_accounts (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    business_id bigint NOT NULL REFERENCES businesses(id),
    account_code varchar(50) NOT NULL,
    display_name varchar(150) NOT NULL,
    active boolean NOT NULL DEFAULT true,
    UNIQUE (business_id, account_code)
);

CREATE TABLE opening_balances (
    business_id bigint PRIMARY KEY REFERENCES businesses(id),
    status varchar(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED')),
    revision integer NOT NULL DEFAULT 1 CHECK (revision > 0),
    draft jsonb NOT NULL CHECK (jsonb_typeof(draft) = 'object'),
    reference_snapshot jsonb,
    updated_by bigint NOT NULL REFERENCES users(id),
    updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    submitted_by bigint REFERENCES users(id),
    submitted_at timestamptz,
    approved_by bigint REFERENCES users(id),
    approved_at timestamptz,
    CHECK ((status = 'DRAFT' AND submitted_by IS NULL AND submitted_at IS NULL AND reference_snapshot IS NULL)
        OR (status IN ('SUBMITTED', 'APPROVED') AND submitted_by IS NOT NULL
            AND submitted_at IS NOT NULL AND reference_snapshot IS NOT NULL)),
    CHECK ((status = 'APPROVED' AND approved_by IS NOT NULL AND approved_at IS NOT NULL)
        OR (status <> 'APPROVED' AND approved_by IS NULL AND approved_at IS NULL))
);

CREATE FUNCTION protect_opening_balance_snapshot() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.status = 'APPROVED' THEN
        RAISE EXCEPTION 'Approved opening balances are immutable';
    END IF;
    IF OLD.status = 'SUBMITTED' THEN
        IF TG_OP = 'DELETE' THEN
            RAISE EXCEPTION 'Submitted opening balances cannot be deleted';
        END IF;
        IF NEW.status <> 'APPROVED' OR NEW.draft <> OLD.draft
            OR NEW.reference_snapshot <> OLD.reference_snapshot
            OR NEW.business_id <> OLD.business_id OR NEW.submitted_by <> OLD.submitted_by
            OR NEW.submitted_at <> OLD.submitted_at THEN
            RAISE EXCEPTION 'Submitted opening figures cannot be changed';
        END IF;
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER protect_opening_balance_snapshot
BEFORE UPDATE OR DELETE ON opening_balances
FOR EACH ROW EXECUTE FUNCTION protect_opening_balance_snapshot();
