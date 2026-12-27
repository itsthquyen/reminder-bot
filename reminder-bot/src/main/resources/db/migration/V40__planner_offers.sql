ALTER TABLE team_fund ADD COLUMN approval_limit BIGINT;
ALTER TABLE planner_board ADD COLUMN next_offer BIGINT;
CREATE INDEX planner_offer_due ON planner_board(next_offer);
CREATE INDEX planner_expiry ON planner_draft(expires);
