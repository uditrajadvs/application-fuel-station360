CREATE TABLE opening_balance_returns (
    business_id bigint NOT NULL REFERENCES opening_balances(business_id),
    submitted_revision integer NOT NULL,
    draft jsonb NOT NULL,
    reference_snapshot jsonb NOT NULL,
    submitted_by bigint NOT NULL REFERENCES users(id),
    submitted_at timestamptz NOT NULL,
    returned_by bigint NOT NULL REFERENCES users(id),
    returned_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reason varchar(500) NOT NULL CHECK (length(btrim(reason)) > 0),
    PRIMARY KEY (business_id, submitted_revision)
);

CREATE OR REPLACE FUNCTION protect_opening_balance_snapshot() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.status = 'APPROVED' THEN
        RAISE EXCEPTION 'Approved opening balances are immutable';
    END IF;
    IF TG_OP = 'DELETE' THEN
        IF OLD.status = 'SUBMITTED' THEN
            RAISE EXCEPTION 'Submitted opening balances cannot be deleted';
        END IF;
        RETURN OLD;
    END IF;
    IF OLD.status = 'SUBMITTED' THEN
        IF NEW.draft IS DISTINCT FROM OLD.draft OR NEW.business_id <> OLD.business_id THEN
            RAISE EXCEPTION 'Submitted opening figures cannot be changed';
        END IF;
        IF NEW.status = 'DRAFT' THEN
            IF NEW.revision <> OLD.revision + 1 OR NOT EXISTS (
                SELECT 1 FROM opening_balance_returns audit
                WHERE audit.business_id = OLD.business_id AND audit.submitted_revision = OLD.revision
                    AND audit.draft = OLD.draft AND audit.reference_snapshot = OLD.reference_snapshot
                    AND audit.submitted_by = OLD.submitted_by AND audit.submitted_at = OLD.submitted_at
                    AND audit.returned_by = NEW.updated_by
            ) THEN
                RAISE EXCEPTION 'Returning opening balances requires an audit record';
            END IF;
        ELSIF NEW.status <> 'APPROVED' OR NEW.reference_snapshot IS DISTINCT FROM OLD.reference_snapshot
            OR NEW.submitted_by IS DISTINCT FROM OLD.submitted_by OR NEW.submitted_at IS DISTINCT FROM OLD.submitted_at THEN
            RAISE EXCEPTION 'Submitted opening figures cannot be changed';
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE FUNCTION protect_opening_balance_returns() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Opening balance return history is immutable';
END;
$$;

CREATE TRIGGER protect_opening_balance_returns
BEFORE UPDATE OR DELETE ON opening_balance_returns
FOR EACH ROW EXECUTE FUNCTION protect_opening_balance_returns();
