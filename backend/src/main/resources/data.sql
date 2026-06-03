-- Pre-load sample digital banking accounts for testing and verification
INSERT INTO ACCOUNTS (id, account_number, owner_name, balance, created_at, updated_at)
VALUES ('acc-111111', '111111', 'John Doe', 1500.0000, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO ACCOUNTS (id, account_number, owner_name, balance, created_at, updated_at)
VALUES ('acc-222222', '222222', 'Jane Smith', 500.5000, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO ACCOUNTS (id, account_number, owner_name, balance, created_at, updated_at)
VALUES ('acc-333333', '333333', 'Bob Johnson', 10.0000, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO ACCOUNTS (id, account_number, owner_name, balance, created_at, updated_at)
VALUES ('acc-444444', '444444', 'Alice Williams', 0.0000, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
