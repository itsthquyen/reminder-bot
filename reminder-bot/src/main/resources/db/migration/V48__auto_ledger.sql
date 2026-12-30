-- Bot tự ghi sổ: tin báo ngân hàng do điện thoại chuyển tới, khoản cố định hằng tháng, tổng kết tháng, và việc bot tự bớt nhắn.

-- Điện thoại chuyển thẳng tới bot, không qua bên thứ ba. Một điện thoại báo được nhiều ngân hàng nên tên ngân hàng nằm ở từng tin.
ALTER TABLE bank_feed_connection ADD COLUMN channel VARCHAR(10) DEFAULT 'SEPAY' NOT NULL;  -- SEPAY, PHONE
ALTER TABLE bank_feed_connection ADD COLUMN unread_on DATE;                                 -- ngày gần nhất đã báo có tin không đọc được
ALTER TABLE bank_feed_event ADD COLUMN bank VARCHAR(40);
ALTER TABLE bank_feed_event ADD COLUMN trace_enc VARCHAR(600);                              -- đuôi tài khoản, giờ, số dư: chỉ để nhận ra tin trùng
ALTER TABLE bank_feed_event ADD COLUMN received_at BIGINT;

CREATE TABLE auto_ledger_setting (
    user_id       BIGINT PRIMARY KEY REFERENCES app_user(id),
    bank_on       BOOLEAN NOT NULL,              -- tự ghi giao dịch ngân hàng, không hỏi từng khoản. Ai bật mới có
    last_table_on DATE                           -- ngày gần nhất đã xét gửi bảng buổi tối
);
CREATE TABLE auto_entry (                        -- khoản trong sổ mà bot ghi, hoặc bot nhận ra là cùng một việc
    entry_id BIGINT PRIMARY KEY REFERENCES spending_entry(id) ON DELETE CASCADE,
    user_id  BIGINT NOT NULL REFERENCES app_user(id),
    source   VARCHAR(10) NOT NULL,               -- BANK, FIXED
    bank     VARCHAR(40),
    by_bot   BOOLEAN NOT NULL,                   -- false: người dùng tự gõ, bot chỉ gắn vào
    on_bank  BOOLEAN NOT NULL,                   -- đã có tin ngân hàng ứng với khoản này
    twin_id  BIGINT REFERENCES spending_entry(id) ON DELETE SET NULL,  -- khoản có thể trùng, để hỏi
    told_on  DATE                                -- bảng buổi tối nào đã nhắc tới
);
CREATE INDEX idx_auto_entry_user ON auto_entry(user_id, told_on);

CREATE TABLE fixed_cost (                        -- hóa đơn hằng tháng tới ngày thì tự ghi
    item_id     BIGINT PRIMARY KEY REFERENCES personal_item(id) ON DELETE CASCADE,
    user_id     BIGINT NOT NULL REFERENCES app_user(id),
    from_period DATE NOT NULL,                   -- tháng đầu tiên tự ghi
    told_period DATE,                            -- tháng gần nhất đã báo trước
    done_period DATE,                            -- tháng gần nhất đã xong: đã ghi, đã có sẵn, hoặc bỏ qua
    once_period DATE,                            -- tháng có số tiền khác thường lệ
    once_amount BIGINT
);
CREATE INDEX idx_fixed_cost_user ON fixed_cost(user_id);

ALTER TABLE budget_alert_setting ADD COLUMN monthly_on BOOLEAN DEFAULT FALSE NOT NULL;
ALTER TABLE budget_alert_setting ADD COLUMN last_monthly_on DATE;

CREATE TABLE auto_notice (                       -- mấy lần liền bot tự gửi một loại tin mà người dùng không bấm gì
    user_id    BIGINT NOT NULL REFERENCES app_user(id),
    topic      VARCHAR(20) NOT NULL,             -- xem NoticeTopic
    unanswered INT NOT NULL,
    counted_on DATE NOT NULL,                    -- mỗi ngày chỉ đếm một lần
    asked      BOOLEAN NOT NULL,                 -- đã hỏi có muốn tắt không, chỉ hỏi một lần
    PRIMARY KEY (user_id, topic)
);
