ALTER TABLE finance_receipt ADD COLUMN next_attempt BIGINT;
ALTER TABLE finance_receipt ADD COLUMN attempts INT NOT NULL DEFAULT 0;
CREATE INDEX finance_retry ON finance_receipt(next_attempt);
CREATE INDEX receipt_expiry ON finance_receipt(expires_at);
