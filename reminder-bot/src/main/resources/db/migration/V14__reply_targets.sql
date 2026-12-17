ALTER TABLE finance_receipt ADD COLUMN native_id BIGINT;
ALTER TABLE finance_receipt ADD COLUMN entry_id BIGINT;
ALTER TABLE finance_receipt ADD COLUMN entry_revision BIGINT;
CREATE INDEX finance_reply ON finance_receipt(account_id,native_id);
