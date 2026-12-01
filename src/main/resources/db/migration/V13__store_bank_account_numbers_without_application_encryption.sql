ALTER TABLE business_bank_account
    ADD COLUMN account_number varchar(34),
    ADD CONSTRAINT bank_account_number_check CHECK (
        account_number IS NULL OR (
            account_number ~ '^[0-9]{6,34}$'
            AND account_number_last4 IS NOT NULL
            AND account_number_last4 = right(account_number, 4)
        )
    ),
    ADD CONSTRAINT bank_account_number_key UNIQUE (business_id, account_number);
