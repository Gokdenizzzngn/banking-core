CREATE TABLE bank_accounts (
                               account_number VARCHAR(20) PRIMARY KEY,
                               owner_name VARCHAR(100) NOT NULL,
                               balance NUMERIC(19,2) NOT NULL DEFAULT 0,
                               CONSTRAINT bank_accounts_balance_check CHECK (balance >= 0)
);

CREATE TABLE transactions (
                              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                              account_number VARCHAR(20) NOT NULL,
                              type VARCHAR(20) NOT NULL,
                              amount NUMERIC(19,2) NOT NULL,
                              transfer_id UUID,
                              created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                              CONSTRAINT fk_transaction_account
                                  FOREIGN KEY (account_number) REFERENCES bank_accounts (account_number),

                              CONSTRAINT transactions_amount_check CHECK (amount > 0),

                              CONSTRAINT transactions_type_check
                                  CHECK (type IN ('DEPOSIT', 'WITHDRAW', 'TRANSFER_IN', 'TRANSFER_OUT')),

                              CONSTRAINT chk_transfer_id CHECK (
                                  (type IN ('TRANSFER_IN', 'TRANSFER_OUT') AND transfer_id IS NOT NULL)
                                      OR
                                  (type IN ('DEPOSIT', 'WITHDRAW') AND transfer_id IS NULL)
                                  )
);

CREATE TABLE transfer_requests
(
    idempotency_key UUID PRIMARY KEY,
    sender_account_number VARCHAR(20) NOT NULL,
    receiver_account_number VARCHAR(20) NOT NULL,
    amount numeric(19,2) NOT NULL,
    transfer_id UUID UNIQUE,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_request_receiver FOREIGN KEY (receiver_account_number)
    REFERENCES bank_accounts (account_number),

    CONSTRAINT fk_request_sender FOREIGN KEY (sender_account_number)
    REFERENCES bank_accounts (account_number),

    CONSTRAINT chk_different_accounts CHECK (sender_account_number<> receiver_account_number),
    CONSTRAINT transfer_requests_amount_check CHECK (amount > 0),
    CONSTRAINT transfer_requests_status_check CHECK (status IN ('PENDING', 'COMPLETED'))
    );

