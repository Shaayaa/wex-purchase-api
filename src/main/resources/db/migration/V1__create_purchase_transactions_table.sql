-- =============================================================
-- V1__create_purchase_transactions_table.sql
-- Initial schema for purchase transactions
--
-- Compatible with PostgreSQL (production) and H2 in PostgreSQL
-- mode (development/test). UUID generation is handled by JPA at
-- the application layer via @GeneratedValue(UUID), so the column
-- has no database-level DEFAULT to keep cross-DB compatibility.
-- =============================================================

CREATE TABLE IF NOT EXISTS purchase_transactions (
    id               UUID            NOT NULL,
    description      VARCHAR(50)     NOT NULL,
    transaction_date DATE            NOT NULL,
    purchase_amount  NUMERIC(19, 2)  NOT NULL,
    created_at       TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_purchase_transactions PRIMARY KEY (id),
    CONSTRAINT chk_description_not_blank   CHECK (TRIM(description) <> ''),
    CONSTRAINT chk_purchase_amount_positive CHECK (purchase_amount > 0)
);

-- Index for potential date-based queries
CREATE INDEX IF NOT EXISTS idx_purchase_transactions_date
    ON purchase_transactions (transaction_date);

COMMENT ON TABLE purchase_transactions IS 'Stores purchase transactions in USD';
COMMENT ON COLUMN purchase_transactions.id IS 'UUID assigned by the application layer';
COMMENT ON COLUMN purchase_transactions.description IS 'Transaction description, max 50 chars';
COMMENT ON COLUMN purchase_transactions.transaction_date IS 'Date of the purchase';
COMMENT ON COLUMN purchase_transactions.purchase_amount IS 'Purchase amount in USD, rounded to cent';
COMMENT ON COLUMN purchase_transactions.created_at IS 'Timestamp when the record was inserted';
