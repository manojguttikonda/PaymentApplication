-- Oracle-compatible DDL for Digital Banking application (H2 in Oracle Mode)

-- Drop tables if they exist to ensure clean initialization
DROP TABLE PAYMENTS IF EXISTS;
DROP TABLE ACCOUNTS IF EXISTS;

-- Create ACCOUNTS table
CREATE TABLE ACCOUNTS (
    id VARCHAR2(36) NOT NULL,
    account_number VARCHAR2(50) NOT NULL,
    owner_name VARCHAR2(100) NOT NULL,
    balance NUMBER(19, 4) DEFAULT 0.0000 NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT pk_accounts PRIMARY KEY (id),
    CONSTRAINT uq_account_number UNIQUE (account_number)
);

-- Create PAYMENTS table
CREATE TABLE PAYMENTS (
    id VARCHAR2(36) NOT NULL,
    source_account_number VARCHAR2(50) NOT NULL,
    destination_account_number VARCHAR2(50) NOT NULL,
    amount NUMBER(19, 4) NOT NULL,
    status VARCHAR2(20) NOT NULL,
    idempotency_key VARCHAR2(100) NOT NULL,
    payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    failure_reason VARCHAR2(255),
    CONSTRAINT pk_payments PRIMARY KEY (id),
    CONSTRAINT uq_idempotency_key UNIQUE (idempotency_key)
);

-- Create indexes for performance optimization (production practice)
CREATE INDEX idx_accounts_number ON ACCOUNTS (account_number);
CREATE INDEX idx_payments_source ON PAYMENTS (source_account_number);
CREATE INDEX idx_payments_dest ON PAYMENTS (destination_account_number);
CREATE INDEX idx_payments_idem ON PAYMENTS (idempotency_key);
