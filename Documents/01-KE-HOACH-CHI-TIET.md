# 🤖 BOT NHẮC VIỆC ĐA NỀN TẢNG — KẾ HOẠCH CHI TIẾT

> Telegram · Zalo · Facebook Messenger — Backend **Spring Boot 4 / Java 21**
> Phiên bản kế hoạch: 1.1, 15/12/2026
> File đi kèm: [`02-HUONG-DAN-CAU-HINH.md`](02-HUONG-DAN-CAU-HINH.md) (cấu hình từng nền tảng, server, file mẫu) · [`03-HUONG-MO-RONG.md`](03-HUONG-MO-RONG.md) (lộ trình 6 tháng: cá nhân → nhóm → trung tâm/gia sư)
>
> 🆕 **Thay đổi ở v1.1:**
> - Thứ tự nền tảng: **Telegram → Zalo → Messenger** (Messenger để sau tháng 6).
> - Database có **workspace** từ V1 (mục 6).
> - Lộ trình tổng thể và bảng giá cho trung tâm xem **file 03**. File này giữ phần **lõi kỹ thuật**.

---

## Mục lục
1. [Mục tiêu & định vị sản phẩm](#1-mục-tiêu--định-vị-sản-phẩm)
2. [Tính năng theo giai đoạn](#2-tính-năng-theo-giai-đoạn)
3. [So sánh 3 nền tảng & thứ tự làm](#3-so-sánh-3-nền-tảng--thứ-tự-làm)
4. [Kiến trúc hệ thống](#4-kiến-trúc-hệ-thống)
5. [Cấu trúc project Spring Boot](#5-cấu-trúc-project-spring-boot)
6. [Thiết kế cơ sở dữ liệu](#6-thiết-kế-cơ-sở-dữ-liệu)
7. [Bộ đọc thời gian tiếng Việt (Parser)](#7-bộ-đọc-thời-gian-tiếng-việt-parser)
8. [Bộ hẹn giờ gửi nhắc (Scheduler)](#8-bộ-hẹn-giờ-gửi-nhắc-scheduler)
9. [Xử lý "khung thời gian được nhắn" của từng nền tảng](#9-xử-lý-khung-thời-gian-được-nhắn)
10. [Lộ trình chi tiết theo tuần](#10-lộ-trình-chi-tiết-theo-tuần)
11. [Kiểm thử](#11-kiểm-thử)
12. [Kiếm tiền & thanh toán](#12-kiếm-tiền--thanh-toán)
13. [Chi phí dự kiến](#13-chi-phí-dự-kiến)
14. [Rủi ro & cách xử lý](#14-rủi-ro--cách-xử-lý)
15. [Ra mắt & tìm người dùng](#15-ra-mắt--tìm-người-dùng)
16. [Checklist tổng](#16-checklist-tổng)

---

## 1. Mục tiêu & định vị sản phẩm

**Một câu mô tả:** Nhắn cho bot một câu tiếng Việt bình thường như *"mai 8h nộp bài"*, bot tự hiểu và nhắc bạn đúng giờ, trên ứng dụng chat bạn đang dùng hằng ngày.

| Hạng mục | Nội dung |
|---|---|
| Người dùng chính | Sinh viên, nhóm làm bài tập lớn, người đi làm bận rộn |
| Khác biệt | Hiểu **tiếng Việt tự nhiên**, không cần cài app mới, chạy trên **Zalo / Telegram / Messenger** |
| Mục tiêu 2 tháng | 50–100 người dùng thật (cá nhân + nhóm sinh viên) |
| Mục tiêu 6 tháng | 3–5 trung tâm/gia sư trả phí (xem file 03) |
| Mục tiêu kỹ thuật | Không mất nhắc khi restart server, nhắc lệch tối đa 1 phút |

---

## 2. Tính năng theo giai đoạn

### 🟢 Giai đoạn 1 — MVP (bản bạn tự dùng)
| # | Tính năng | Mô tả |
|---|---|---|
| F1 | Đăng ký | `/start` → lưu người dùng, múi giờ mặc định `Asia/Ho_Chi_Minh` |
| F2 | Tạo nhắc bằng câu tự nhiên | "mai 8h nộp bài", "20/12 14h30 thi giữa kỳ", "30 phút nữa gọi mẹ" |
| F3 | Xác nhận | Bot trả lời: *"⏰ 08:00 thứ Ba 16/12 — nộp bài"* + nút **✅ Đúng / ✏️ Sửa / ❌ Hủy** |
| F4 | Gửi nhắc | Đúng giờ bot nhắn + nút **✔️ Xong / ⏰ +10p / ⏰ +1h / 📅 Mai** |
| F5 | Danh sách | `/list` — các nhắc sắp tới, đánh số |
| F6 | Xóa | `/xoa 2` hoặc bấm nút xóa trong danh sách |
| F7 | Tóm tắt sáng | 07:00 hằng ngày gửi việc trong ngày (tắt/bật được) |
| F8 | Trợ giúp | `/help` — ví dụ cách nhắn |

### 🟡 Giai đoạn 2 — Dùng sướng
| # | Tính năng | Mô tả |
|---|---|---|
| F9 | Nhắc lặp lại | "mỗi sáng 7h uống thuốc", "thứ 2 hàng tuần 9h họp" |
| F10 | Nhắc trước | "thi 20/12 8h, nhắc trước 1 ngày" |
| F11 | Sửa nhắc | `/sua 2 9h` |
| F12 | AI dự phòng | Câu parser không hiểu → gọi AI trả về JSON thời gian |
| F13 | Cài đặt | `/caidat`: giờ tóm tắt sáng, giờ yên lặng (không nhắc 23h–6h) |

### 🔵 Giai đoạn 3 — Bản Pro (để bán)
| # | Tính năng | Mô tả |
|---|---|---|
| F14 | Chế độ nhóm | Thêm bot vào nhóm: "@Nam làm slide deadline thứ 5" → nhắc riêng Nam + báo nhóm |
| F15 | Tin nhắn thoại | Gửi voice → chuyển thành chữ → tạo nhắc |
| F16 | Liên kết tài khoản | Một người dùng cả Telegram + Zalo + Messenger, nhắc qua kênh ưu tiên |
| F17 | Đồng bộ Google Calendar | 2 chiều |
| F18 | Thống kê | Tuần này hoàn thành bao nhiêu việc, trễ bao nhiêu |
| F19 | Web quản trị | Trang admin: người dùng, doanh thu, lỗi gửi |

---

## 3. So sánh 3 nền tảng & thứ tự làm

| Tiêu chí | Telegram | Facebook Messenger | Zalo |
|---|---|---|---|
| Độ khó tạo bot | ⭐ Rất dễ (BotFather, 2 phút) | ⭐⭐⭐ Trung bình (Page + App Meta) | ⭐⭐⭐⭐ Khó nhất (OA/App, xác thực) |
| Cần domain HTTPS | Không (dùng long polling) | **Bắt buộc** (webhook) | **Bắt buộc** với OA (webhook) |
| Gửi nhắc chủ động | ✅ Thoải mái | ⚠️ Chỉ trong **24h** sau tin nhắn cuối của người dùng (ngoài 24h cần message tag / cơ chế đăng ký nhận thông báo) | ⚠️ Tin tư vấn chỉ trong khung thời gian sau tương tác; ngoài khung phải dùng tin có phí / ZNS |
| Nút bấm | Inline keyboard, không giới hạn nhiều | Quick replies (≤13), Button template (≤3 nút) | Có nút trong tin template (OA); Zalo Bot có thể hạn chế hơn |
| Duyệt / review | Không | **App Review + Business Verification** để mở cho người ngoài | Xác thực OA, xác minh domain |
| Người dùng Việt Nam | Ít hơn (dân IT, crypto) | Nhiều | **Nhiều nhất** |
| Thanh toán trong app | Telegram Stars (bắt buộc với hàng số) | Không có sẵn → chuyển khoản | Không có sẵn → chuyển khoản |

### ✅ Thứ tự làm (cập nhật v1.1)
1. **Telegram** (tháng 1): làm lõi hệ thống, tự dùng, test parser. Không cần domain. Có chế độ nhóm tốt nhất.
2. **Zalo** (tháng 2): làm sớm vì hướng trung tâm/gia sư cần Zalo để liên lạc với phụ huynh. Thủ tục nhiều nên bắt đầu đăng ký OA ngay từ tháng 1.
3. **Messenger** (sau tháng 6): chỉ làm khi khách yêu cầu. Nếu làm thì nộp App Review sớm vì chờ lâu.

> 💡 Nguyên tắc vàng: **viết lõi một lần, mỗi nền tảng chỉ là một "adapter"** (xem mục 4). Thêm nền tảng mới = viết thêm 1 class, không đụng logic nhắc việc.

---

## 4. Kiến trúc hệ thống

```
                ┌──────────────┐   ┌───────────────────┐   ┌──────────────┐
  Người dùng →  │   Telegram   │   │ Facebook Messenger│   │     Zalo     │
                └──────┬───────┘   └─────────┬─────────┘   └──────┬───────┘
          long polling │          webhook    │ HTTPS     webhook  │ HTTPS
                       ▼                     ▼                    ▼
              ┌───────────────────────────────────────────────────────────┐
              │                CHANNEL ADAPTERS (lớp kênh)                │
              │  TelegramAdapter   MessengerAdapter   ZaloAdapter         │
              │  - chuyển tin nhắn riêng của nền tảng → IncomingMessage    │
              │  - chuyển OutgoingMessage → API riêng của nền tảng         │
              └───────────────────────────┬───────────────────────────────┘
                                          ▼
              ┌───────────────────────────────────────────────────────────┐
              │                CORE (không biết nền tảng nào)             │
              │  ConversationService → CommandRouter → ReminderService    │
              │  VietnameseTimeParser (+ AiTimeParser dự phòng)            │
              │  ReminderScheduler (@Scheduled 30s) → DeliveryService      │
              │  SubscriptionService (Free/Pro)                            │
              └───────────────────────────┬───────────────────────────────┘
                                          ▼
                              ┌────────────────────────┐
                              │ PostgreSQL (Flyway)     │
                              └────────────────────────┘
       Ngoài ra:  /webhook/payment/sepay  ← ngân hàng báo đã nhận chuyển khoản
                  Caddy (HTTPS tự động) đứng trước Spring Boot
```

### Hai interface quan trọng nhất

```java
// Mọi nền tảng đều quy về 2 kiểu dữ liệu chung này
public record IncomingMessage(
    Channel channel,          // TELEGRAM, MESSENGER, ZALO
    String externalUserId,    // id người dùng phía nền tảng
    String externalChatId,    // id cuộc trò chuyện (nhóm hoặc riêng)
    String text,              // nội dung chữ (null nếu là bấm nút)
    String callbackData,      // dữ liệu nút bấm, vd "DONE:123"
    String displayName,
    Instant receivedAt
) {}

public record OutgoingMessage(
    String text,
    List<Button> buttons      // adapter tự chuyển sang kiểu nút của nền tảng
) {}

public interface ChannelAdapter {
    Channel channel();
    void send(String externalChatId, OutgoingMessage message);
    boolean canSendNow(ChannelAccount account);   // còn trong khung được nhắn không?
}
```

**Quy tắc chuyển nút bấm (adapter tự xử lý):**
| Nút chung | Telegram | Messenger | Zalo |
|---|---|---|---|
| ≤ 3 nút | Inline keyboard | Button template / Quick reply | Nút template |
| 4–13 nút | Inline keyboard nhiều hàng | Quick replies | Chia 2 tin |
| Nền tảng không có nút | — | — | Gửi chữ: *"Trả lời 1 = Xong, 2 = +10 phút…"* |

---

## 5. Cấu trúc project Spring Boot

```
D:\BotNhacViec\reminder-bot\
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── .env.example                 ← mẫu biến môi trường (KHÔNG commit .env thật)
├── .gitignore
└── src
    ├── main
    │   ├── java/vn/botnhacviec
    │   │   ├── BotApplication.java
    │   │   ├── config/          AppProperties, SchedulingConfig, HttpClientConfig
    │   │   ├── channel/
    │   │   │   ├── ChannelAdapter.java, IncomingMessage.java, OutgoingMessage.java
    │   │   │   ├── telegram/    TelegramAdapter, TelegramPollingBot, TelegramWebhookController
    │   │   │   ├── messenger/   MessengerAdapter, MessengerWebhookController, MessengerSignatureVerifier
    │   │   │   └── zalo/        ZaloAdapter, ZaloWebhookController, ZaloTokenService, ZaloSignatureVerifier
    │   │   ├── conversation/    ConversationService, CommandRouter, commands/ (Start, List, Delete, Help, Settings…)
    │   │   ├── parser/          VietnameseTimeParser, ParseResult, AiTimeParser, Recurrence
    │   │   ├── reminder/        Reminder (entity), ReminderRepository, ReminderService
    │   │   ├── scheduler/       ReminderScheduler, DeliveryService, DailyDigestJob
    │   │   ├── user/            AppUser, ChannelAccount, repositories, AccountLinkService
    │   │   ├── billing/         Subscription, Payment, SepayWebhookController, PlanLimits
    │   │   └── common/          TimeProvider (để test), exceptions
    │   └── resources
    │       ├── application.yml
    │       ├── application-dev.yml
    │       ├── application-prod.yml
    │       ├── messages_vi.properties    ← toàn bộ câu chữ bot nói
    │       └── db/migration/V1__init.sql …
    └── test
        └── java/vn/botnhacviec
            ├── parser/VietnameseTimeParserTest.java   ← quan trọng nhất
            ├── reminder/ReminderServiceTest.java
            └── it/ (Testcontainers PostgreSQL)
```

### Dependencies (Maven) cần có
| Mục đích | Artifact |
|---|---|
| Web + webhook | `spring-boot-starter-web` |
| JPA | `spring-boot-starter-data-jpa` |
| Validation | `spring-boot-starter-validation` |
| Flyway (Boot 4 tách starter riêng) | `spring-boot-starter-flyway` + `flyway-database-postgresql` |
| Database | `postgresql` (prod), `h2` (dev) |
| Telegram (thư viện lõi, **không** dùng starter) | `org.telegram:telegrambots-longpolling`, `org.telegram:telegrambots-client` |
| Gọi API Zalo / Messenger / AI | `RestClient` có sẵn trong Spring, không cần thêm |
| Theo dõi | `spring-boot-starter-actuator` |
| Test | `spring-boot-starter-test`, `testcontainers-postgresql` |

> Messenger và Zalo **không cần SDK** — chỉ là REST API, dùng `RestClient` của Spring cho nhẹ và dễ kiểm soát.

---

## 6. Thiết kế cơ sở dữ liệu

> 🆕 **Cập nhật v1.1:** thêm **workspace** ngay từ V1 để sau này mở rộng sang nhóm và trung tâm mà không phải đập đi làm lại. Gói dịch vụ (FREE/PRO) chuyển từ người dùng sang workspace. Các bảng cho nhóm và trung tâm (V2, V3) nằm trong [`03-HUONG-MO-RONG.md`](03-HUONG-MO-RONG.md), mục 7.

```sql
-- V1__init.sql
CREATE TABLE app_user (
    id              BIGSERIAL PRIMARY KEY,
    display_name    VARCHAR(200),
    email           VARCHAR(200) UNIQUE,                        -- dùng khi đăng nhập web (giai đoạn 3)
    timezone        VARCHAR(50)  NOT NULL DEFAULT 'Asia/Ho_Chi_Minh',
    digest_time     TIME         DEFAULT '07:00',               -- null = tắt tóm tắt sáng
    quiet_from      TIME,                                       -- giờ yên lặng
    quiet_to        TIME,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Workspace: không gian làm việc. /start tự tạo 1 workspace PERSONAL cho mỗi người
CREATE TABLE workspace (
    id              BIGSERIAL PRIMARY KEY,
    type            VARCHAR(20)  NOT NULL,                      -- PERSONAL | GROUP | CENTER
    name            VARCHAR(200) NOT NULL,
    owner_id        BIGINT NOT NULL REFERENCES app_user(id),
    timezone        VARCHAR(50)  NOT NULL DEFAULT 'Asia/Ho_Chi_Minh',
    plan            VARCHAR(30)  NOT NULL DEFAULT 'FREE',       -- FREE | PRO | TUTOR | CENTER_S | CENTER_M
    plan_expires_at TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE workspace_member (
    workspace_id BIGINT NOT NULL REFERENCES workspace(id),
    user_id      BIGINT NOT NULL REFERENCES app_user(id),
    role         VARCHAR(20) NOT NULL,                          -- OWNER | ADMIN | TEACHER | MEMBER
    joined_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (workspace_id, user_id)
);

-- Một người có thể có nhiều tài khoản trên nhiều nền tảng
CREATE TABLE channel_account (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT NOT NULL REFERENCES app_user(id),
    channel          VARCHAR(20)  NOT NULL,                     -- TELEGRAM | MESSENGER | ZALO
    external_user_id VARCHAR(100) NOT NULL,
    external_chat_id VARCHAR(100) NOT NULL,
    last_inbound_at  TIMESTAMPTZ,                               -- lần cuối NGƯỜI DÙNG nhắn → tính khung 24h
    is_primary       BOOLEAN NOT NULL DEFAULT false,            -- kênh ưu tiên nhận nhắc
    blocked          BOOLEAN NOT NULL DEFAULT false,            -- người dùng chặn bot
    UNIQUE (channel, external_user_id)
);

CREATE TABLE reminder (
    id             BIGSERIAL PRIMARY KEY,
    workspace_id   BIGINT NOT NULL REFERENCES workspace(id),
    user_id        BIGINT NOT NULL REFERENCES app_user(id),      -- người nhận nhắc
    target_account BIGINT REFERENCES channel_account(id),       -- nhắc về kênh nào
    content        VARCHAR(500) NOT NULL,
    source_text    VARCHAR(1000),                               -- câu gốc người dùng nhắn
    due_at         TIMESTAMPTZ NOT NULL,
    recurrence     VARCHAR(100),                                -- null | RRULE, vd 'FREQ=DAILY'
    remind_before  INTERVAL,                                    -- nhắc trước
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING',      -- DRAFT|PENDING|SENT|DONE|CANCELLED|FAILED
    snooze_count   INT NOT NULL DEFAULT 0,
    attempts       INT NOT NULL DEFAULT 0,
    group_task_id  BIGINT,                                      -- giai đoạn 3
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_reminder_due ON reminder (status, due_at);
CREATE INDEX idx_reminder_ws ON reminder (workspace_id);

CREATE TABLE delivery_log (
    id           BIGSERIAL PRIMARY KEY,
    reminder_id  BIGINT NOT NULL REFERENCES reminder(id),
    account_id   BIGINT NOT NULL REFERENCES channel_account(id),
    sent_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    success      BOOLEAN NOT NULL,
    error        TEXT
);

-- Token của Zalo OA phải lưu DB vì refresh token đổi mỗi lần làm mới
CREATE TABLE platform_token (
    name         VARCHAR(50) PRIMARY KEY,                       -- 'ZALO_OA'
    access_token TEXT NOT NULL,
    refresh_token TEXT,
    expires_at   TIMESTAMPTZ NOT NULL,
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Giai đoạn 3: thanh toán
CREATE TABLE payment (
    id            BIGSERIAL PRIMARY KEY,
    workspace_id  BIGINT NOT NULL REFERENCES workspace(id),      -- gói được gắn vào workspace
    user_id       BIGINT NOT NULL REFERENCES app_user(id),      -- người trả tiền
    code          VARCHAR(20) UNIQUE NOT NULL,                  -- nội dung CK, vd 'NV8K2Q'
    amount        BIGINT NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'PENDING',       -- PENDING|PAID|EXPIRED
    provider_ref  VARCHAR(100),                                 -- mã giao dịch ngân hàng (chống cộng 2 lần)
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    paid_at       TIMESTAMPTZ
);

-- Liên kết tài khoản giữa các nền tảng
CREATE TABLE link_code (
    code       VARCHAR(10) PRIMARY KEY,
    user_id    BIGINT NOT NULL REFERENCES app_user(id),
    expires_at TIMESTAMPTZ NOT NULL
);
```

**Liên kết tài khoản (F16):** người dùng gõ `/lienket` trên Telegram → bot đưa mã `483920` (hết hạn 10 phút) → nhắn mã đó trên Zalo → 2 `channel_account` gộp về cùng một `app_user`.

---

## 7. Bộ đọc thời gian tiếng Việt (Parser)

Đây là **trái tim** của sản phẩm — làm kỹ và viết test nhiều nhất.

### 7.1 Quy trình
```
Câu gốc → chuẩn hóa (chữ thường, bỏ khoảng trắng thừa, "h"="giờ", "p"="phút")
        → tách phần THỜI GIAN và phần NỘI DUNG
        → tính ngày + giờ theo múi giờ người dùng
        → nếu không chắc chắn → gọi AI (giai đoạn 2) → nếu vẫn không được → hỏi lại người dùng
```

### 7.2 Các mẫu câu phải hiểu
| Nhóm | Ví dụ | Kết quả (giả sử hôm nay T2 15/12, 10:00) |
|---|---|---|
| Ngày tương đối | `mai 8h`, `ngày mai 8 giờ` | T3 16/12 08:00 |
| | `ngày kia 9h`, `mốt 9h` | T4 17/12 09:00 |
| | `hôm nay 15h`, `chiều nay 3h` | T2 15/12 15:00 |
| | `tối nay 8h` | T2 15/12 20:00 |
| Buổi trong ngày | `sáng mai 7h` → 07:00, `chiều mai 3h` → 15:00, `tối mai 9h` → 21:00, `trưa mai` → 12:00 (mặc định) |
| Giờ phút | `8h30`, `8:30`, `8 giờ 30`, `8 giờ rưỡi`, `8h kém 15` → 07:45 |
| Thứ trong tuần | `thứ 6 14h`, `t6 14h`, `chủ nhật 9h`, `cn 9h` | T6 19/12 14:00 |
| | `thứ 6 tuần sau 14h` | T6 26/12 14:00 |
| Ngày cụ thể | `20/12 8h`, `ngày 20 8h`, `20/12/2026 8h` | 20/12 08:00 |
| Sau khoảng | `30 phút nữa`, `2 tiếng nữa`, `3 ngày nữa 9h` | 10:30 / 12:00 / T5 18/12 09:00 |
| Lặp lại | `mỗi ngày 7h`, `hằng ngày 7h`, `mỗi sáng 7h` | DAILY 07:00 |
| | `thứ 2 hàng tuần 9h`, `mỗi thứ 2 9h` | WEEKLY MO 09:00 |
| | `ngày 5 hàng tháng` | MONTHLY 5 |
| Nhắc trước | `thi 20/12 8h nhắc trước 1 ngày` | due 20/12 08:00, nhắc 19/12 08:00 |

### 7.3 Quy tắc khi mơ hồ
- `8h` không có buổi + giờ đã qua hôm nay → hiểu là **8h sáng mai**; còn tới thì là hôm nay.
- `3h` không có buổi: 1h–6h → ưu tiên **chiều** (15:00) trừ khi có "sáng"/"đêm".
- Không có giờ (`mai nộp bài`) → mặc định **08:00** và ghi rõ trong tin xác nhận để người dùng sửa.
- Ngày đã qua (`10/12` khi hôm nay 15/12) → hỏi lại: *"10/12 đã qua, ý bạn là 10/12 năm sau?"*
- Luôn **hiển thị lại** kết quả kèm thứ, ngày đầy đủ → người dùng phát hiện sai ngay.

### 7.4 AI dự phòng (giai đoạn 2)
- Chỉ gọi khi regex không ra kết quả → tiết kiệm chi phí.
- Gửi cho AI: câu gốc + thời điểm hiện tại + múi giờ; yêu cầu trả **JSON** `{ "due_at": "...", "content": "...", "recurrence": null }`.
- **Luôn kiểm tra lại** JSON (định dạng ngày hợp lệ, không ở quá khứ) trước khi lưu.
- Giới hạn số lần gọi AI/người/ngày (Free: 5, Pro: 100).
- Dùng model nhỏ, nhanh (ví dụ dòng Haiku của Claude); đặt API key trong biến môi trường.

---

## 8. Bộ hẹn giờ gửi nhắc (Scheduler)

```
Mỗi 30 giây (@Scheduled(fixedDelay = 30s)):
  1. Lấy tối đa 100 nhắc: status = 'PENDING' AND due_at <= now()
     SELECT ... FOR UPDATE SKIP LOCKED        ← chạy nhiều instance cũng không gửi trùng
  2. Với mỗi nhắc:
     a. Kiểm tra giờ yên lặng → nếu đang trong giờ yên lặng thì dời đến quiet_to
     b. Chọn kênh: target_account → nếu không gửi được (ngoài khung 24h, bị chặn)
        → thử kênh is_primary khác của cùng người dùng (xem mục 9)
     c. Gửi qua ChannelAdapter, ghi delivery_log
     d. Thành công: status = SENT; nếu có recurrence → tạo lần kế tiếp (PENDING)
        Thất bại: attempts++ ; nếu attempts < 3 → due_at += 1 phút ; ngược lại FAILED
  3. Commit transaction
```

- **Không dùng** `TaskScheduler.schedule()` lưu trong RAM cho từng nhắc → restart là mất. Mọi thứ nằm trong DB.
- Bật virtual threads để gửi song song mà không nghẽn.
- Job tóm tắt sáng (`DailyDigestJob`): chạy mỗi phút, chọn người dùng có `digest_time` = giờ hiện tại (theo múi giờ của họ).
- Job làm mới token Zalo (`ZaloTokenRefreshJob`): mỗi 30 phút, nếu token sắp hết hạn trong 1 giờ → làm mới.

---

## 9. Xử lý "khung thời gian được nhắn"

Đây là **khó khăn lớn nhất** khi làm bot nhắc việc trên Messenger và Zalo, vì 2 nền tảng này chống spam: bot chỉ được nhắn tự do trong một khoảng thời gian sau khi người dùng nhắn cho bot.

| Nền tảng | Quy tắc (tóm tắt — **luôn đọc lại chính sách hiện hành**) |
|---|---|
| Telegram | Gửi bất cứ lúc nào, miễn người dùng đã `/start` và không chặn bot |
| Messenger | Nhắn tự do trong **24 giờ** kể từ tin nhắn cuối của người dùng. Ngoài 24h chỉ được gửi nếu dùng **message tag** phù hợp hoặc người dùng đã **đăng ký nhận thông báo** (tính năng thông báo định kỳ/marketing message của Meta) |
| Zalo OA | Tin **tư vấn** chỉ gửi được trong khung thời gian/số lượng giới hạn sau khi người dùng tương tác. Ngoài khung phải dùng tin **giao dịch / ZNS** (có phí, cần duyệt mẫu) |

### Chiến lược thiết kế để vượt qua
1. **Lưu `last_inbound_at`** mỗi khi người dùng nhắn/bấm nút → biết còn trong khung không.
2. **Mọi tin bot gửi đều có nút bấm** (Xong / Hoãn) → người dùng bấm = tương tác mới = mở lại khung.
3. **Tóm tắt sáng** có nút "📋 Xem việc hôm nay" → kéo người dùng tương tác mỗi ngày.
4. **Khi tạo nhắc xa hơn khung** (ví dụ Messenger, nhắc sau 3 ngày): cảnh báo ngay *"Messenger chỉ cho phép bot nhắn trong 24h. Bạn nên liên kết Telegram/Zalo để chắc chắn nhận nhắc"* → khuyến khích liên kết đa kênh.
5. **Kênh dự phòng:** nếu kênh chính ngoài khung → gửi qua kênh khác đã liên kết.
6. Nếu không còn kênh nào gửi được → đánh dấu `FAILED` + lần sau người dùng nhắn thì báo *"Bạn có 1 nhắc bị lỡ lúc..."*.

> ⚠️ Không lạm dụng message tag sai mục đích — Meta có thể khóa trang/ứng dụng.

---

## 10. Lộ trình chi tiết theo tuần

> 🆕 **v1.1:** Lịch tổng 6 tháng nằm ở **file 03, mục 8**. Lịch dưới đây vẫn đúng cho **tuần 0–3** (lõi + Telegram + deploy), cộng thêm: khi `/start` thì tạo workspace PERSONAL. Từ tuần 4: làm **Zalo trước**, Messenger dời sau tháng 6.

### Tuần 0 — Chuẩn bị (1–2 ngày)
- [ ] Cài JDK 21, Maven, IntelliJ IDEA / VS Code, Git, Docker Desktop
- [ ] Tạo repo Git, file `.gitignore` (loại `.env`, `target/`)
- [ ] Tạo project tại start.spring.io (Spring Boot 4.x mới nhất, Java 21, Maven)
- [ ] Tạo bot Telegram bằng BotFather (xem file hướng dẫn, mục 1)
- [ ] Tạo `.env` từ `.env.example`

### Tuần 1 — Lõi + Telegram (F1–F6)
| Ngày | Việc | Xong khi |
|---|---|---|
| 1 | Entity + Flyway V1 + repository; chạy H2 | App khởi động, bảng được tạo |
| 2 | `TelegramAdapter` long polling, echo tin nhắn | Nhắn bot → bot nhắn lại |
| 3 | `IncomingMessage`/`OutgoingMessage`, `CommandRouter`, `/start`, `/help` | Lưu được người dùng |
| 4 | `VietnameseTimeParser` bản 1: mai/hôm nay/ngày kia + giờ phút + buổi | 30 test xanh |
| 5 | Tạo nhắc + tin xác nhận có nút ✅/✏️/❌ | Tạo nhắc từ chat |
| 6 | `ReminderScheduler` + `DeliveryService` | Nhắc đến đúng giờ |
| 7 | `/list`, `/xoa`, nút Xong/Hoãn | **Bạn tự dùng được hằng ngày** |

### Tuần 2 — Parser đầy đủ + lặp lại (F7–F11)
- [ ] Parser: thứ trong tuần, tuần sau, ngày cụ thể, "x phút/tiếng nữa", "kém", "rưỡi"
- [ ] Nhắc lặp lại (RRULE đơn giản: DAILY / WEEKLY / MONTHLY)
- [ ] Nhắc trước, `/sua`, tóm tắt sáng, giờ yên lặng
- [ ] ≥ 100 test case cho parser

### Tuần 3 — Lên server
- [ ] Mua domain + VPS (xem file hướng dẫn, mục 4–5)
- [ ] Docker + docker-compose (app + PostgreSQL + Caddy)
- [ ] Chuyển Telegram sang webhook (tùy chọn), backup DB hằng ngày
- [ ] Mời 10–20 bạn bè dùng thử, thu góp ý

### Tuần 4–5 — Facebook Messenger
- [ ] Tạo Page + Meta App, cấu hình webhook (file hướng dẫn, mục 2)
- [ ] `MessengerWebhookController` (GET verify + POST nhận tin, kiểm tra chữ ký)
- [ ] `MessengerAdapter`: gửi text, quick replies, button template
- [ ] Logic khung 24h (`canSendNow`) + cảnh báo khi tạo nhắc xa
- [ ] Viết trang Chính sách quyền riêng tư + hướng dẫn xóa dữ liệu
- [ ] **Nộp App Review** (pages_messaging) + Business Verification — nộp sớm vì chờ lâu

### Tuần 5–6 — Zalo
- [ ] Chọn hướng: **Zalo Bot** (nếu đang mở cho cá nhân, dễ hơn) hoặc **Zalo OA** (file hướng dẫn, mục 3)
- [ ] OA: OAuth v4 + PKCE, lưu token vào `platform_token`, job làm mới token
- [ ] `ZaloWebhookController` + kiểm tra chữ ký; `ZaloAdapter` gửi tin tư vấn
- [ ] Logic khung tương tác cho Zalo

### Tuần 7–8 — Pro + thanh toán (F14–F18)
- [ ] Liên kết tài khoản đa nền tảng `/lienket`
- [ ] Gói Free / Pro, giới hạn theo gói
- [ ] Thanh toán: VietQR + webhook SePay (Zalo, Messenger) / Telegram Stars (Telegram)
- [ ] Chế độ nhóm (bắt đầu với Telegram)
- [ ] Trang giới thiệu (landing page) đơn giản

### Tuần 9+ — Ra mắt & tối ưu
- [ ] Tin nhắn thoại, Google Calendar, thống kê, web admin
- [ ] Đo lường: số người dùng hoạt động/ngày, tỷ lệ nhắc được bấm "Xong", tỷ lệ chuyển Pro

---

## 11. Kiểm thử

| Loại | Công cụ | Nội dung |
|---|---|---|
| Unit test parser | JUnit 5 `@ParameterizedTest` + `@CsvSource` | ≥ 100 câu: câu nhập, "bây giờ" giả lập, kết quả mong đợi |
| Unit test service | Mockito | Tạo/xóa/hoãn nhắc, giới hạn gói Free |
| Thời gian | `TimeProvider` (bọc `Clock`) | Test không phụ thuộc giờ thật |
| Integration | Testcontainers PostgreSQL | Scheduler với `SKIP LOCKED`, Flyway migration |
| Webhook | MockMvc | Chữ ký sai → 403; verify token Messenger |
| Thủ công | Tài khoản test trên cả 3 nền tảng | Checklist trước mỗi lần deploy |

```java
@ParameterizedTest
@CsvSource({
  // câu nhập                 , thời điểm hiện tại     , kết quả mong đợi
  "'mai 8h nộp bài'           , 2026-12-15T10:00      , 2026-12-16T08:00",
  "'chiều nay 3h họp'         , 2026-12-15T10:00      , 2026-12-15T15:00",
  "'thứ 6 tuần sau 14h30 thi' , 2026-12-15T10:00      , 2026-12-26T14:30",
  "'30 phút nữa gọi mẹ'       , 2026-12-15T10:00      , 2026-12-15T10:30",
  "'8h kém 15 đi học'         , 2026-12-15T10:00      , 2026-12-16T07:45",
})
void parse(String input, LocalDateTime now, LocalDateTime expected) { ... }
```

---

## 12. Kiếm tiền & thanh toán

> 🆕 **v1.1:** Nguồn thu chính là **gói cho trung tâm/gia sư** (99k–599k/tháng, xem file 03, mục 5.6). Bảng dưới là gói cho **người dùng cá nhân và nhóm**. Các gói này chủ yếu để quảng bá.

### Bảng giá cá nhân / nhóm
| Gói | Giá | Quyền lợi |
|---|---|---|
| **Free** | 0đ | 5 nhắc đang chờ, nhắc lặp tối đa 1, 1 nền tảng, AI 5 lần/ngày |
| **Pro tháng** | 29.000đ | Không giới hạn nhắc, đa nền tảng, AI 100 lần/ngày, tin nhắn thoại |
| **Pro năm** | 249.000đ | Như Pro tháng, tiết kiệm ~30% |
| **Nhóm** | 99.000đ/tháng | Chế độ nhóm tối đa 20 thành viên, thống kê tiến độ nhóm |

### Luồng thanh toán chuyển khoản (Zalo, Messenger)
```
Người dùng /nangcap → bot tạo payment(code='NV8K2Q', amount=29000)
 → gửi ảnh VietQR (đã điền sẵn STK, số tiền, nội dung 'NV8K2Q')
 → người dùng chuyển khoản
 → SePay/Casso nhận biến động số dư → gọi POST /webhook/payment/sepay
 → kiểm tra API key + số tiền + mã code + provider_ref chưa dùng
 → payment = PAID, workspace.plan = PRO, workspace.plan_expires_at += 30 ngày
 → bot nhắn "🎉 Đã nâng cấp Pro đến ngày ..."
```
### Telegram
- Theo chính sách Telegram, **hàng hóa/dịch vụ số bán trong bot phải thanh toán bằng Telegram Stars** → dùng `sendInvoice` với currency `XTR`. Kiểm tra lại chính sách khi làm.

> 📌 Khi có doanh thu đều đặn, tìm hiểu đăng ký hộ kinh doanh và nghĩa vụ thuế cho kinh doanh online.

---

## 13. Chi phí dự kiến

| Khoản | Chi phí ước tính | Ghi chú |
|---|---|---|
| Telegram Bot | 0đ | |
| Meta App / Messenger | 0đ | Cần Business Verification (miễn phí, cần giấy tờ) |
| Zalo OA | 0đ – có phí | Tùy loại OA / gói; ZNS tính phí theo tin |
| VPS (1–2 vCPU, 2GB RAM) | ~100.000–200.000đ/tháng | Spring Boot + PostgreSQL chạy thoải mái |
| Tên miền `.com` | ~300.000đ/năm | `.vn` đắt hơn |
| HTTPS | 0đ | Caddy / Let's Encrypt tự động |
| AI dự phòng | Vài chục nghìn đồng/tháng lúc đầu | Chỉ gọi khi regex thất bại |
| SePay/Casso | Có gói miễn phí / giá rẻ | Xem bảng giá hiện hành |
| **Tổng giai đoạn đầu** | **~150.000–300.000đ/tháng** | |

---

## 14. Rủi ro & cách xử lý

| Rủi ro | Mức | Cách xử lý |
|---|---|---|
| Messenger/Zalo không cho nhắn ngoài khung → nhắc không tới | 🔴 Cao | Mục 9: nút tương tác, kênh dự phòng, cảnh báo, khuyến khích liên kết Telegram |
| App Review Meta bị từ chối | 🟠 Trung bình | Quay video demo rõ ràng, chính sách quyền riêng tư đầy đủ, mô tả đúng mục đích |
| Parser hiểu sai giờ → người dùng mất niềm tin | 🟠 Trung bình | Luôn hiển thị lại thứ/ngày/giờ để xác nhận, test nhiều |
| Lộ token / secret | 🔴 Cao | Chỉ để trong `.env` / biến môi trường, không commit, xoay vòng token khi nghi lộ |
| Token Zalo hết hạn → bot im lặng | 🟠 Trung bình | Job làm mới tự động + cảnh báo admin qua Telegram khi làm mới thất bại |
| Server sập → lỡ nhắc | 🟠 Trung bình | Docker `restart: always`, health check, nhắc lỡ được gửi bù khi chạy lại |
| Chính sách nền tảng thay đổi | 🟡 Thấp–TB | Kiến trúc adapter: đổi 1 class; không phụ thuộc 1 nền tảng duy nhất |

---

## 15. Ra mắt & tìm người dùng

1. **Tự dùng 2 tuần** — sửa hết những chỗ khó chịu.
2. **Bạn bè cùng lớp** — 20 người đầu, xin góp ý trực tiếp.
3. **Nhóm Facebook sinh viên / confession trường** — bài viết kèm GIF demo *"nhắn 'mai 8h nộp bài' là bot tự nhắc"*.
4. **TikTok** — video 15 giây quay màn hình demo.
5. **Chương trình giới thiệu** — mời 3 bạn = 1 tháng Pro miễn phí.
6. **Bán cho nhóm/lớp** — gói Nhóm cho các nhóm làm đồ án.

---

## 16. Checklist tổng

### Tài khoản & hạ tầng
- [ ] Bot Telegram + token
- [ ] Facebook Page + Meta Developer App + Page Access Token
- [ ] Zalo OA hoặc Zalo Bot + App ID/Secret/token
- [ ] Domain + VPS + DNS trỏ về VPS
- [ ] Tài khoản SePay/Casso liên kết ngân hàng
- [ ] API key AI (giai đoạn 2)

### Kỹ thuật
- [ ] Lõi + Telegram hoạt động
- [ ] Parser ≥ 100 test xanh
- [ ] Scheduler không mất nhắc khi restart
- [ ] Docker deploy + backup DB
- [ ] Messenger webhook + chữ ký + khung 24h
- [ ] Zalo webhook + chữ ký + làm mới token
- [ ] Thanh toán tự động

### Pháp lý & chính sách
- [ ] Trang Chính sách quyền riêng tư (bắt buộc cho Meta, nên có cho Zalo)
- [ ] Trang hướng dẫn xóa dữ liệu (Meta yêu cầu)
- [ ] Điều khoản sử dụng
- [ ] App Review Meta được duyệt
- [ ] Xác thực OA Zalo (nếu dùng OA)
