-- Báo hạn mức, tổng kết tuần, chi bất thường: các lựa chọn thêm và trạng thái đã báo

ALTER TABLE budget_alert_setting ADD COLUMN once_only BOOLEAN DEFAULT FALSE NOT NULL;       -- mỗi mức chỉ báo một lần
ALTER TABLE budget_alert_setting ADD COLUMN weekly_short BOOLEAN DEFAULT FALSE NOT NULL;    -- tổng kết tuần chỉ gồm tổng thu chi
ALTER TABLE budget_alert_setting ADD COLUMN unusual_months INT DEFAULT 3 NOT NULL;          -- so với mấy tháng trước
ALTER TABLE budget_alert_setting ADD COLUMN unusual_now BOOLEAN DEFAULT FALSE NOT NULL;     -- báo ngay, không đợi tổng kết tuần
ALTER TABLE budget_alert_setting ADD COLUMN only_categories VARCHAR(400);                   -- chỉ theo dõi các nhóm này
ALTER TABLE budget_alert_setting ADD COLUMN excluded_enc VARCHAR(1000);                     -- khoản không tính khi so sánh

CREATE TABLE budget_alert_state (
    user_id       BIGINT NOT NULL REFERENCES app_user(id),
    month_start   DATE NOT NULL,
    category      VARCHAR(40) NOT NULL,
    muted         BOOLEAN NOT NULL,
    shown_percent INT NOT NULL,                           -- mức cao nhất đã báo
    shown_at      BIGINT,                                 -- giây UTC của lần báo gần nhất
    PRIMARY KEY (user_id, month_start, category)
);

-- Khoản người dùng bảo đừng tính vào hạn mức
CREATE TABLE budget_excluded_entry (
    entry_id BIGINT PRIMARY KEY REFERENCES spending_entry(id) ON DELETE CASCADE,
    user_id  BIGINT NOT NULL REFERENCES app_user(id)
);
CREATE INDEX idx_budget_excluded_user ON budget_excluded_entry(user_id);
