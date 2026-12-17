ALTER TABLE shared_bill ADD COLUMN reversed_at BIGINT;
CREATE INDEX advance_lookup ON debt_event(user_id,bill_id);
CREATE OR REPLACE VIEW wallet_flow AS
    SELECT user_id,wallet_id,spent_on AS booked_on,
        CASE WHEN is_income OR refund_of IS NOT NULL THEN amount ELSE -amount END AS delta FROM spending_entry
    UNION ALL SELECT e.user_id,e.wallet_id,e.occurred_on,CASE WHEN d.receivable THEN e.paid ELSE -e.paid END
        FROM debt_event e JOIN personal_debt d ON d.id=e.debt_id AND d.user_id=e.user_id WHERE e.paid<>0
    UNION ALL SELECT user_id,wallet_id,booked_on,own_share-total FROM shared_bill WHERE reversed_at IS NULL
    UNION ALL SELECT user_id,source_id,booked_on,-amount FROM wallet_transfer
    UNION ALL SELECT user_id,destination_id,booked_on,amount FROM wallet_transfer;
