-- Chăm sóc từng lời nhắc: lặp tính từ lúc làm xong, luân phiên người làm, đếm số lần bị bỏ qua.
CREATE TABLE reminder_care (
    reminder_id BIGINT PRIMARY KEY REFERENCES reminder(id) ON DELETE CASCADE,
    user_id     BIGINT NOT NULL REFERENCES app_user(id),
    after_done  VARCHAR(20),                   -- khoảng cách tới lần sau, tính từ lúc bấm Xong, dạng P3M, P10D
    turns_enc   VARCHAR(2000),                 -- tên những người luân phiên, mỗi dòng một tên
    turn_index  INT NOT NULL,
    ignored     INT NOT NULL                   -- số lần liền nhau không ai bấm gì; âm là đã bảo đừng hỏi
);
CREATE INDEX idx_reminder_care_user ON reminder_care(user_id);
-- Người này hay hoãn kiểu nào, để đưa nút đó lên trước
CREATE TABLE snooze_use (
    user_id BIGINT NOT NULL REFERENCES app_user(id),
    choice  VARCHAR(20) NOT NULL,
    used    INT NOT NULL,
    PRIMARY KEY (user_id, choice)
);
