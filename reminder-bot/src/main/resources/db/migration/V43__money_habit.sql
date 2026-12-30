-- Nhắc cuối ngày khi hôm đó chưa ghi khoản nào. Mặc định tắt, chỉ mời bật một lần.
CREATE TABLE money_habit (
    user_id         BIGINT PRIMARY KEY REFERENCES app_user(id),
    evening_on      BOOLEAN NOT NULL,
    evening_at      TIME NOT NULL,
    last_evening_on DATE,                      -- ngày gần nhất đã xét, để không gửi hai lần
    ignored         INT NOT NULL,              -- số lần nhắc liền nhau mà không ghi gì
    invited_on      DATE                       -- ngày đã mời bật, null là chưa mời
);
CREATE INDEX idx_money_habit_on ON money_habit(evening_on);
