CREATE TABLE users (
                       id UUID PRIMARY KEY ,
                       email VARCHAR(255) NOT NULL UNIQUE ,
                       password_hash VARCHAR(100) NOT NULL,
                       role VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER',
                       created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'CUSTOMER'))
);

ALTER TABLE bank_accounts
    ADD COLUMN user_id UUID REFERENCES users (id);