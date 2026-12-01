ALTER TABLE bank_accounts
    ADD COLUMN account_type varchar(20) CHECK (account_type IN ('CURRENT', 'SAVINGS', 'OTHER')),
    ADD COLUMN last_four varchar(4) CHECK (last_four ~ '^[0-9]{4}$');
