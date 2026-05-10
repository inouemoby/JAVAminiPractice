CREATE TABLE IF NOT EXISTS deliveries (
    delivery_id   VARCHAR(12)    NOT NULL,
    status        VARCHAR(20)    NOT NULL,
    updated_at    TIMESTAMP      NOT NULL,
    location_lat  DECIMAL(10, 6) NULL,
    location_lng  DECIMAL(10, 6) NULL,
    note          VARCHAR(200)   NULL,
    PRIMARY KEY (delivery_id)
);

CREATE TABLE IF NOT EXISTS TXN_DAILY (
    txn_id     VARCHAR(20)    NOT NULL,
    account_id VARCHAR(15)    NOT NULL,
    txn_type   VARCHAR(10)    NOT NULL,
    amount     DECIMAL(15, 2) NOT NULL,
    txn_date   DATE           NOT NULL,
    created_at TIMESTAMP      NOT NULL,
    PRIMARY KEY (txn_id)
);

CREATE INDEX IF NOT EXISTS idx_txn_daily_date_account
    ON TXN_DAILY (txn_date, account_id);

CREATE TABLE IF NOT EXISTS ACCT_MST (
    account_id  VARCHAR(15) NOT NULL,
    customer_id VARCHAR(15) NOT NULL,
    open_date   DATE        NOT NULL,
    close_date  DATE        NULL,
    PRIMARY KEY (account_id)
);

CREATE TABLE IF NOT EXISTS BAL_HIST (
    account_id   VARCHAR(15)    NOT NULL,
    balance_date DATE           NOT NULL,
    balance      DECIMAL(15, 2) NOT NULL,
    processed_at TIMESTAMP      NOT NULL,
    PRIMARY KEY (account_id, balance_date)
);
