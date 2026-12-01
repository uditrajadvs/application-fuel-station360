ALTER TABLE bank_accounts RENAME TO business_bank_account;
ALTER TABLE business_bank_account RENAME COLUMN display_name TO bank_name;
ALTER TABLE business_bank_account RENAME COLUMN last_four TO account_number_last4;
ALTER TABLE business_bank_account ADD COLUMN status varchar(8);
UPDATE business_bank_account SET status = CASE WHEN active THEN 'ACTIVE' ELSE 'INACTIVE' END;
ALTER TABLE business_bank_account
    DROP COLUMN active,
    ADD COLUMN account_holder_name varchar(150),
    ADD COLUMN account_number_encrypted text,
    ADD COLUMN account_number_fingerprint varchar(64),
    ADD COLUMN ifsc_code varchar(11),
    ADD COLUMN branch_name varchar(150),
    ADD COLUMN created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN created_by bigint REFERENCES users(id),
    ADD COLUMN updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN updated_by bigint REFERENCES users(id),
    ALTER COLUMN status SET NOT NULL,
    ADD CONSTRAINT bank_account_status_check CHECK (status IN ('ACTIVE', 'INACTIVE')),
    ADD CONSTRAINT bank_account_protected_fields_check CHECK (
        (account_number_encrypted IS NULL AND account_number_fingerprint IS NULL)
        OR (account_number_encrypted IS NOT NULL AND account_number_fingerprint IS NOT NULL
            AND account_holder_name IS NOT NULL AND account_number_last4 IS NOT NULL
            AND ifsc_code IS NOT NULL AND account_type IS NOT NULL AND account_type IN ('CURRENT', 'SAVINGS'))
    ),
    ADD CONSTRAINT bank_account_fingerprint_key UNIQUE (business_id, account_number_fingerprint);

CREATE TABLE opening_bank_balance (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    opening_balance_id bigint NOT NULL REFERENCES opening_balances(business_id),
    bank_account_id bigint NOT NULL REFERENCES business_bank_account(id),
    opening_amount numeric(14, 2) NOT NULL CHECK (opening_amount >= 0),
    effective_date date NOT NULL,
    bank_name_snapshot varchar(150) NOT NULL,
    account_holder_snapshot varchar(150),
    account_last4_snapshot varchar(4),
    ifsc_snapshot varchar(11),
    UNIQUE (opening_balance_id, bank_account_id)
);

INSERT INTO opening_bank_balance (opening_balance_id, bank_account_id, opening_amount, effective_date,
    bank_name_snapshot, account_holder_snapshot, account_last4_snapshot, ifsc_snapshot)
SELECT ob.business_id, (bank->>'id')::bigint, (entry->>'amount')::numeric, (ob.draft->>'effectiveDate')::date,
    bank->>'name', bank->>'accountHolderName', bank->>'lastFour', bank->>'ifsc'
FROM opening_balances ob
CROSS JOIN LATERAL jsonb_array_elements(ob.reference_snapshot->'banks') AS refs(bank)
JOIN LATERAL jsonb_array_elements(ob.draft->'cash'->'banks') AS amounts(entry)
    ON entry->>'id' = bank->>'id'
WHERE ob.status = 'APPROVED';

CREATE FUNCTION protect_opening_bank_balance() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Approved opening bank balances are immutable';
END;
$$;

CREATE TRIGGER protect_opening_bank_balance
BEFORE UPDATE OR DELETE ON opening_bank_balance
FOR EACH ROW EXECUTE FUNCTION protect_opening_bank_balance();
