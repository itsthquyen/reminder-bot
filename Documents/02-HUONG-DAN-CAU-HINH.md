# ⚙️ HƯỚNG DẪN CẤU HÌNH — Telegram · Facebook Messenger · Zalo · Server

> Đi kèm [`01-KE-HOACH-CHI-TIET.md`](01-KE-HOACH-CHI-TIET.md).
> ⚠️ Giao diện và chính sách của Meta và Zalo **thay đổi thường xuyên**. Tên menu hoặc giới hạn trong file này có thể lệch so với thời điểm bạn làm. Luôn đối chiếu với tài liệu chính thức (link ở cuối mỗi mục).
> 🔐 **Không bao giờ** dán token/secret vào code, chat, hay commit lên Git. Chỉ lưu trong file `.env` trên máy/server.

## Mục lục
0. [Chuẩn bị máy](#0-chuẩn-bị-máy)
1. [Telegram](#1-telegram)
2. [Facebook Messenger](#2-facebook-messenger)
3. [Zalo](#3-zalo)
4. [Domain, VPS & HTTPS](#4-domain-vps--https)
5. [Docker & triển khai](#5-docker--triển-khai)
6. [Thanh toán (SePay / VietQR / Telegram Stars)](#6-thanh-toán)
7. [AI dự phòng cho parser](#7-ai-dự-phòng-cho-parser)
8. [File cấu hình mẫu đầy đủ](#8-file-cấu-hình-mẫu-đầy-đủ)
9. [Test webhook khi đang dev trên máy](#9-test-webhook-khi-đang-dev-trên-máy)
10. [Xử lý lỗi thường gặp](#10-xử-lý-lỗi-thường-gặp)

---

## 0. Chuẩn bị máy

| Công cụ | Phiên bản | Kiểm tra |
|---|---|---|
| JDK | 21 (Temurin hoặc Oracle) | `java -version` |
| Maven | 3.9+ (hoặc dùng `mvnw` đi kèm project) | `mvn -v` |
| Git | mới nhất | `git --version` |
| Docker Desktop | mới nhất | `docker --version` |
| IDE | IntelliJ IDEA Community / VS Code + Extension Pack for Java | |
| Công cụ tunnel (dev) | `cloudflared` hoặc `ngrok` | mục 9 |

**Tạo project:** vào https://start.spring.io
- Project: **Maven** · Language: **Java** · Spring Boot: **4.x (bản ổn định mới nhất, không chọn SNAPSHOT/M)**
- Group: `vn.botnhacviec` · Artifact: `reminder-bot` · Java: **21** · Packaging: Jar
- Dependencies: Spring Web, Spring Data JPA, Validation, Flyway Migration, PostgreSQL Driver, H2 Database, Spring Boot Actuator
- Giải nén vào `D:\BotNhacViec\reminder-bot`

Thêm thư viện Telegram vào `pom.xml` (lấy version mới nhất trên Maven Central, group `org.telegram`):
```xml
<properties>
    <telegrambots.version>LẤY_BẢN_MỚI_NHẤT</telegrambots.version>
</properties>

<dependency>
    <groupId>org.telegram</groupId>
    <artifactId>telegrambots-longpolling</artifactId>
    <version>${telegrambots.version}</version>
</dependency>
<dependency>
    <groupId>org.telegram</groupId>
    <artifactId>telegrambots-client</artifactId>
    <version>${telegrambots.version}</version>
</dependency>
<!-- Flyway cho PostgreSQL -->
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-database-postgresql</artifactId>
</dependency>
```
> Không dùng `telegrambots-springboot-...-starter` vì starter có thể chưa hỗ trợ Spring Boot 4. Ta tự tạo bean (mục 1.4).

---

## 1. Telegram

### 1.1 Tạo bot
1. Mở Telegram, tìm **@BotFather** (có dấu tick xanh).
2. Gửi `/newbot`.
3. Nhập **tên hiển thị**: `Bot Nhắc Việc`.
4. Nhập **username** (phải kết thúc bằng `bot`, duy nhất): ví dụ `nhacviec_vn_bot`.
5. BotFather trả về **token** dạng `123456789:AA...` → lưu vào `.env` ở biến `TELEGRAM_BOT_TOKEN`.

### 1.2 Cấu hình bot trong BotFather
| Lệnh | Giá trị gợi ý | Tác dụng |
|---|---|---|
| `/setdescription` | "Nhắn 'mai 8h nộp bài' — mình sẽ nhắc bạn đúng giờ ⏰" | Hiện khi người dùng mở bot lần đầu |
| `/setabouttext` | "Bot nhắc việc bằng tiếng Việt" | Hiện ở trang thông tin bot |
| `/setuserpic` | Ảnh vuông 512×512 | Ảnh đại diện |
| `/setcommands` | (xem bên dưới) | Menu lệnh gợi ý |
| `/setjoingroups` | Enable | Cho phép thêm bot vào nhóm (giai đoạn 3) |
| `/setprivacy` | **Enable** (mặc định) | Trong nhóm bot chỉ nhận lệnh `/` và tin nhắc tên bot → an toàn, ít tin rác. Chỉ Disable nếu thật sự cần đọc mọi tin |

Nội dung cho `/setcommands`:
```
start - Bắt đầu sử dụng
list - Xem việc sắp tới
xoa - Xóa một nhắc (vd: /xoa 2)
sua - Sửa một nhắc (vd: /sua 2 9h)
caidat - Cài đặt tóm tắt sáng, giờ yên lặng
lienket - Liên kết với Zalo / Messenger
nangcap - Nâng cấp Pro
help - Hướng dẫn cách nhắn
```

### 1.3 Chọn kiểu nhận tin
| Kiểu | Khi nào dùng | Cần gì |
|---|---|---|
| **Long polling** | Dev trên máy, server chưa có domain | Không cần gì thêm |
| **Webhook** | Production đã có domain HTTPS | HTTPS trên cổng 443, 80, 88 hoặc 8443; đặt `secret_token` |

> Một bot **không thể** vừa polling vừa webhook. Khi chuyển về polling phải xóa webhook: gọi `deleteWebhook`.

Đăng ký webhook (chạy 1 lần, thay giá trị thật; chạy trên máy bạn, không dán token vào chat):
```powershell
$token = $env:TELEGRAM_BOT_TOKEN
Invoke-RestMethod -Method Post -Uri "https://api.telegram.org/bot$token/setWebhook" -Body @{ url = "https://bot.tenmien.com/webhook/telegram"; secret_token = $env:TELEGRAM_WEBHOOK_SECRET; allowed_updates = '["message","callback_query","my_chat_member"]' }
```
Telegram sẽ gửi header `X-Telegram-Bot-Api-Secret-Token` đúng bằng `secret_token` → controller **phải so sánh** header này, sai thì trả 403.

Kiểm tra: `https://api.telegram.org/bot<TOKEN>/getWebhookInfo` (mở trên máy bạn).

### 1.4 Khởi tạo bot trong Spring Boot (polling)
```java
@Configuration
@ConditionalOnProperty(name = "app.telegram.enabled", havingValue = "true")
class TelegramConfig {

    @Bean
    TelegramClient telegramClient(AppProperties props) {
        return new OkHttpTelegramClient(props.telegram().token());
    }

    // Chỉ bật polling khi mode = polling
    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(name = "app.telegram.mode", havingValue = "polling", matchIfMissing = true)
    TelegramBotsLongPollingApplication telegramPolling(AppProperties props,
                                                       TelegramUpdateHandler handler) throws Exception {
        var app = new TelegramBotsLongPollingApplication();
        app.registerBot(props.telegram().token(), handler);   // handler implements LongPollingSingleThreadUpdateConsumer
        return app;
    }
}
```

### 1.5 Giới hạn cần nhớ
- Khoảng **30 tin/giây** toàn bot, **1 tin/giây** mỗi chat, **20 tin/phút** mỗi nhóm → scheduler gửi theo lô, có rate limiter.
- Người dùng chặn bot → API trả lỗi 403 → đặt `channel_account.blocked = true`, ngừng gửi.

📚 Tài liệu: https://core.telegram.org/bots/api · https://core.telegram.org/bots/faq

---

## 2. Facebook Messenger

### 2.1 Những thứ cần có
- Tài khoản Facebook cá nhân (thật, đã bật xác thực 2 lớp)
- Một **Facebook Page** (Trang) cho bot, ví dụ "Bot Nhắc Việc"
- Tài khoản **Meta for Developers**: https://developers.facebook.com
- **Domain HTTPS** (mục 4) hoặc tunnel khi dev (mục 9)
- Trang web có **Chính sách quyền riêng tư** và **Hướng dẫn xóa dữ liệu** (bắt buộc khi chuyển app sang Live)

### 2.2 Tạo Page
1. Facebook → Trang → Tạo Trang mới → tên "Bot Nhắc Việc", hạng mục "Ứng dụng/Phần mềm".
2. Thêm ảnh đại diện, ảnh bìa, mô tả.
3. Phần **Messenger** của Trang: bật nút "Gửi tin nhắn", đặt **lời chào** và **câu hỏi thường gặp** (Ice breakers) như "Hướng dẫn", "Tạo nhắc mẫu".

### 2.3 Tạo Meta App
1. developers.facebook.com → **My Apps → Create App**.
2. Chọn use case liên quan **Messenger / tương tác với khách hàng trên Messenger** (tên có thể khác theo thời điểm), loại app **Business**.
3. Đặt tên app, email liên hệ, gắn với **Business Portfolio** (tạo mới nếu chưa có).
4. Vào **App settings → Basic**: ghi lại **App ID** và **App Secret** → `.env`: `FB_APP_ID`, `FB_APP_SECRET`.
5. Điền: Privacy Policy URL, Terms of Service URL, User data deletion (URL hướng dẫn hoặc callback), App icon 1024×1024, Category.

### 2.4 Kết nối Page & lấy Page Access Token
1. Trong app → **Messenger → Messenger API Settings** (hoặc "Cài đặt API Messenger").
2. Mục **Access Tokens** → **Add/Connect Page** → chọn Page vừa tạo → cấp quyền.
3. **Generate token** → đây là **Page Access Token** → `.env`: `FB_PAGE_ACCESS_TOKEN`.
4. Để token **không hết hạn**: tạo **System User** trong Business Settings (Meta Business Suite → Cài đặt doanh nghiệp → Người dùng hệ thống), gán Page + App cho system user, rồi tạo token với quyền `pages_messaging`, `pages_manage_metadata`.

### 2.5 Cấu hình Webhook
1. Tự đặt một chuỗi ngẫu nhiên làm **Verify Token** → `.env`: `FB_VERIFY_TOKEN` (ví dụ tạo bằng lệnh PowerShell bên dưới).
2. Trong **Messenger API Settings → Webhooks**:
   - Callback URL: `https://bot.tenmien.com/webhook/messenger`
   - Verify token: giá trị `FB_VERIFY_TOKEN`
   - Bấm **Verify and Save** → Meta gửi `GET` → server phải trả lại `hub.challenge`.
3. **Subscribe** Page với các field: `messages`, `messaging_postbacks` (thêm `message_reads`, `messaging_optins` nếu cần).

Tạo chuỗi ngẫu nhiên:
```powershell
-join ((48..57)+(65..90)+(97..122) | Get-Random -Count 40 | ForEach-Object {[char]$_})
```

### 2.6 Code webhook (rút gọn)
```java
@RestController
@RequestMapping("/webhook/messenger")
class MessengerWebhookController {

    // 1) Meta xác minh webhook
    @GetMapping
    ResponseEntity<String> verify(@RequestParam("hub.mode") String mode,
                                  @RequestParam("hub.verify_token") String token,
                                  @RequestParam("hub.challenge") String challenge) {
        if ("subscribe".equals(mode) && props.messenger().verifyToken().equals(token)) {
            return ResponseEntity.ok(challenge);
        }
        return ResponseEntity.status(403).build();
    }

    // 2) Nhận tin nhắn — PHẢI kiểm tra chữ ký trước khi xử lý
    @PostMapping
    ResponseEntity<Void> receive(@RequestHeader("X-Hub-Signature-256") String signature,
                                 @RequestBody byte[] rawBody) {
        // signature = "sha256=" + HMAC_SHA256(App Secret, rawBody) dạng hex
        if (!verifier.isValid(rawBody, signature)) return ResponseEntity.status(403).build();
        service.handleAsync(rawBody);          // xử lý bất đồng bộ
        return ResponseEntity.ok().build();    // trả 200 NGAY (Meta yêu cầu phản hồi nhanh, nếu không sẽ gửi lại)
    }
}
```
> ⚠️ Phải tính HMAC trên **byte gốc** của body, không phải JSON đã parse lại.

### 2.7 Gửi tin
```
POST https://graph.facebook.com/{GRAPH_VERSION}/me/messages?access_token={PAGE_ACCESS_TOKEN}
Content-Type: application/json

{
  "recipient": { "id": "<PSID người dùng>" },
  "messaging_type": "RESPONSE",
  "message": {
    "text": "⏰ 08:00 thứ Ba 16/12 — nộp bài",
    "quick_replies": [
      { "content_type": "text", "title": "✅ Đúng", "payload": "CONFIRM:123" },
      { "content_type": "text", "title": "✏️ Sửa",  "payload": "EDIT:123" },
      { "content_type": "text", "title": "❌ Hủy",  "payload": "CANCEL:123" }
    ]
  }
}
```
- `GRAPH_VERSION`: lấy phiên bản Graph API mới nhất đang hỗ trợ (ví dụ `v2X.0`), đặt trong `.env`.
- `messaging_type`: `RESPONSE` (trả lời trong 24h), `UPDATE` (bot chủ động trong 24h), `MESSAGE_TAG` (ngoài 24h, kèm `tag`, chỉ dùng đúng mục đích).
- Giới hạn: quick reply ≤ 13 nút, tiêu đề nút ≤ 20 ký tự; button template ≤ 3 nút.
- **PSID** (id người dùng) là riêng theo từng Page.

### 2.8 Chế độ Development vs Live & App Review
| Trạng thái | Ai nhắn được với bot |
|---|---|
| Development | Chỉ người có vai trò trong app (Admin, Developer, Tester), thêm ở **App roles** |
| Live + Advanced Access `pages_messaging` | Mọi người |

Quy trình mở cho mọi người:
1. Hoàn thành **Business Verification** (xác minh doanh nghiệp; cá nhân có thể cần giấy tờ hộ kinh doanh, tùy thời điểm).
2. **App Review** → xin **Advanced Access** cho `pages_messaging`:
   - Mô tả rõ: *"Bot nhắc việc, người dùng chủ động nhắn để tạo lời nhắc"*.
   - **Quay video màn hình**: người dùng nhắn → bot trả lời → nhắc tới đúng giờ.
   - Cung cấp tài khoản test nếu được yêu cầu.
3. Chuyển app sang **Live**.

### 2.9 Quy tắc 24 giờ (quan trọng nhất)
- Người dùng nhắn/bấm nút → mở khung **24h** cho bot nhắn tự do.
- Ngoài 24h: chỉ gửi được với **message tag** hợp lệ hoặc khi người dùng **đã đăng ký nhận thông báo** (tính năng thông báo của Meta; tên và điều kiện thay đổi theo thời gian — đọc tài liệu "Messenger Platform policy" hiện hành).
- Áp dụng chiến lược ở **mục 9 file kế hoạch** (nút tương tác, kênh dự phòng, cảnh báo).

📚 Tài liệu: https://developers.facebook.com/docs/messenger-platform · Messenger Platform Policy · Webhooks · Send API

---

## 3. Zalo

Zalo có **2 hướng**. Kiểm tra trên trang chính thức xem hướng nào đang mở cho bạn:

| | **A. Zalo Bot** (nền tảng bot mới) | **B. Zalo Official Account (OA) + Open API** |
|---|---|---|
| Cách làm | Giống Telegram: tạo bot → có **token** → nhận tin qua webhook/getUpdates → `sendMessage` | Tạo OA → tạo App trên Zalo for Developers → OAuth lấy token → webhook |
| Độ khó | Dễ | Khó (OAuth, làm mới token, xác minh domain, xác thực OA) |
| Phù hợp | Cá nhân, làm nhanh | Doanh nghiệp/hộ kinh doanh, cần ZNS, tin giao dịch |
| Lưu ý | **Cần xác minh lại** nền tảng còn mở, giới hạn tin, cú pháp API | Có giới hạn tin tư vấn theo khung tương tác |

> ✅ **Khuyến nghị:** thử **A** trước. Nếu không dùng được hoặc thiếu tính năng (nút bấm, gửi chủ động), chuyển sang **B**. Nhờ kiến trúc adapter, đổi hướng chỉ cần thay `ZaloAdapter`.

### 3.A — Zalo Bot (nếu đang mở)
1. Tìm trang chính thức của nền tảng Zalo Bot (từ https://developers.zalo.me hoặc tìm "Zalo Bot Platform" trên Zalo).
2. Tạo bot theo hướng dẫn trong Zalo → nhận **Bot Token** → `.env`: `ZALO_BOT_TOKEN`.
3. Cấu hình webhook URL `https://bot.tenmien.com/webhook/zalo` + secret (nếu có).
4. Đọc kỹ: định dạng update, có hỗ trợ nút bấm không, giới hạn gửi chủ động.
5. Viết `ZaloBotAdapter` theo đúng tài liệu (cấu trúc tương tự `TelegramAdapter`).

### 3.B — Zalo OA + Open API

#### Bước 1: Tạo Official Account
1. Vào https://oa.zalo.me → đăng nhập Zalo → **Tạo Official Account**.
2. Chọn loại OA phù hợp, điền tên "Bot Nhắc Việc", ảnh đại diện, ảnh bìa, mô tả.
3. **Xác thực OA** (nộp giấy tờ theo yêu cầu) → OA đã xác thực có nhiều quyền API hơn.

#### Bước 2: Tạo App trên Zalo for Developers
1. https://developers.zalo.me → **Thêm ứng dụng mới** → nhập tên, mô tả, danh mục.
2. Ghi lại **App ID** và **Khóa bí mật của ứng dụng (App Secret Key)** → `.env`: `ZALO_APP_ID`, `ZALO_APP_SECRET`.
3. Trong app → **Official Account → Liên kết OA** → chọn OA vừa tạo.
4. Mục **Official Account → Thiết lập chung**: đặt **Callback URL** cho OAuth: `https://bot.tenmien.com/zalo/oauth/callback`.
5. **Xác minh domain**: thêm domain `bot.tenmien.com`, xác minh bằng file HTML hoặc thẻ meta theo hướng dẫn.

#### Bước 3: Lấy Access Token OA (OAuth v4 + PKCE)
Luồng (chạy 1 lần bởi bạn, là admin OA):
```
1. Server tạo code_verifier (chuỗi ngẫu nhiên 43 ký tự)
   code_challenge = BASE64URL( SHA256(code_verifier) )   (không có dấu '=')
2. Bạn mở trình duyệt:
   https://oauth.zaloapp.com/v4/oa/permission?app_id={APP_ID}
        &redirect_uri={CALLBACK_URL}&code_challenge={code_challenge}&state={random}
3. Đăng nhập, chọn OA, đồng ý → Zalo chuyển về CALLBACK_URL?code=...&oa_id=...&state=...
4. Server đổi code lấy token:
   POST https://oauth.zaloapp.com/v4/oa/access_token
   Header: secret_key: {APP_SECRET}
   Body (form): app_id, code, grant_type=authorization_code, code_verifier
   → { access_token, refresh_token, expires_in }
5. Lưu vào bảng platform_token (name='ZALO_OA')
```
Làm mới token (job tự động, mục 8 file kế hoạch):
```
POST https://oauth.zaloapp.com/v4/oa/access_token
Header: secret_key: {APP_SECRET}
Body (form): app_id, refresh_token, grant_type=refresh_token
```
> ⚠️ **Refresh token chỉ dùng được 1 lần**: mỗi lần làm mới sẽ nhận refresh token **mới** → phải lưu lại ngay trong cùng transaction. Mất refresh token = phải làm lại bước 2–3 bằng tay.
> Access token sống khoảng **1 ngày**, refresh token khoảng **3 tháng** (kiểm tra lại tài liệu).

#### Bước 4: Cấu hình Webhook
1. Trong app → **Webhook** → URL: `https://bot.tenmien.com/webhook/zalo`.
2. Bật các sự kiện: **người dùng gửi tin nhắn văn bản** (`user_send_text`), **người dùng quan tâm OA** (`follow`), **bỏ quan tâm** (`unfollow`), và các sự kiện bấm nút nếu dùng.
3. Lấy **OA Secret Key** (khóa bí mật OA dùng cho webhook) → `.env`: `ZALO_OA_SECRET_KEY`.
4. **Kiểm tra chữ ký**: Zalo gửi header `X-ZEvent-Signature`. Theo tài liệu, chữ ký là
   `mac = sha256(appId + rawBody + timeStamp + OASecretKey)`. So sánh, sai → bỏ qua. (Đối chiếu công thức trong tài liệu webhook hiện hành.)
5. Trả `200` ngay, xử lý bất đồng bộ.

#### Bước 5: Gửi tin tư vấn
```
POST https://openapi.zalo.me/v3.0/oa/message/cs
Header: access_token: {OA_ACCESS_TOKEN}
Content-Type: application/json

{
  "recipient": { "user_id": "<user_id theo OA>" },
  "message":   { "text": "⏰ Đến giờ: nộp bài" }
}
```
- Tin có nút: dùng `attachment` loại `template` (danh sách hoặc nút); xem mục "Gửi tin Tư vấn" trong tài liệu.
- Ngoài khung tương tác cho phép → API trả lỗi → `canSendNow()` phải chặn trước, dùng kênh dự phòng.
- **ZNS** (Zalo Notification Service): gửi thông báo theo **số điện thoại** bằng **mẫu đã duyệt**, **có phí theo tin**. Chỉ dùng khi đã có doanh thu, cho người dùng Pro cần nhắc chắc chắn.

📚 Tài liệu: https://developers.zalo.me/docs (Official Account API, Webhook, Social/OA OAuth v4, ZNS)

---

## 4. Domain, VPS & HTTPS

### 4.1 Domain
- Mua tên miền (ví dụ `botnhacviec.com`) tại nhà cung cấp trong nước hoặc quốc tế.
- Tạo bản ghi DNS:
  | Loại | Tên | Giá trị |
  |---|---|---|
  | A | `bot` | IP của VPS |
  | A | `@` | IP của VPS (cho landing page) |

### 4.2 VPS
- Cấu hình tối thiểu: **2 vCPU, 2GB RAM, 40GB SSD, Ubuntu 24.04 LTS**.
- Ưu tiên server đặt ở **Việt Nam hoặc Singapore** (gần người dùng, gần server Zalo).
- Bảo mật cơ bản ngay khi nhận VPS:
```bash
# Tạo user thường, tắt đăng nhập root bằng mật khẩu, dùng SSH key
adduser deploy && usermod -aG sudo deploy
# Tường lửa: chỉ mở SSH, HTTP, HTTPS
sudo ufw allow OpenSSH && sudo ufw allow 80 && sudo ufw allow 443 && sudo ufw enable
# Cài Docker
curl -fsSL https://get.docker.com | sh && sudo usermod -aG docker deploy
```
> Không mở cổng PostgreSQL (5432) ra Internet.

### 4.3 HTTPS
Dùng **Caddy** (đã có trong docker-compose ở mục 5): tự xin và gia hạn chứng chỉ Let's Encrypt, không cần cấu hình gì thêm ngoài tên miền.

---

## 5. Docker & triển khai

### 5.1 `Dockerfile`
```dockerfile
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY . .
RUN ./mvnw -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd -r app && mkdir -p /app && chown app /app
USER app
COPY --from=build /app/target/*.jar app.jar
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -Duser.timezone=UTC"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```
> Server chạy giờ **UTC**, DB lưu `TIMESTAMPTZ`; chỉ khi hiển thị mới đổi sang múi giờ của người dùng.

### 5.2 `docker-compose.yml`
```yaml
services:
  db:
    image: postgres:17
    restart: always
    environment:
      POSTGRES_DB: botnhacviec
      POSTGRES_USER: ${DB_USER}
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    volumes:
      - pgdata:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${DB_USER} -d botnhacviec"]
      interval: 10s
      retries: 5

  app:
    build: .
    restart: always
    env_file: .env
    environment:
      SPRING_PROFILES_ACTIVE: prod
      DB_URL: jdbc:postgresql://db:5432/botnhacviec
    depends_on:
      db:
        condition: service_healthy

  caddy:
    image: caddy:2
    restart: always
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - ./Caddyfile:/etc/caddy/Caddyfile:ro
      - caddy_data:/data
    depends_on:
      - app

volumes:
  pgdata:
  caddy_data:
```

### 5.3 `Caddyfile`
```
bot.botnhacviec.com {
    # Chỉ mở các đường dẫn webhook ra ngoài
    @public path /webhook/* /zalo/oauth/* /actuator/health
    handle @public {
        reverse_proxy app:8080
    }
    handle {
        respond 404
    }
}
```

### 5.4 Triển khai & cập nhật
```bash
# Lần đầu (trên VPS)
git clone <repo> reminder-bot && cd reminder-bot
cp .env.example .env && nano .env        # điền giá trị thật
docker compose up -d --build

# Cập nhật phiên bản mới
git pull && docker compose up -d --build app

# Xem log
docker compose logs -f app
```

### 5.5 Backup database hằng ngày
```bash
# crontab -e  → chạy 2h sáng, giữ 14 bản gần nhất
0 2 * * * docker compose -f /home/deploy/reminder-bot/docker-compose.yml exec -T db pg_dump -U botuser botnhacviec | gzip > /home/deploy/backup/db-$(date +\%F).sql.gz && ls -t /home/deploy/backup/*.gz | tail -n +15 | xargs -r rm
```
> Nên tải bản backup về máy khác hoặc lưu trữ đám mây mỗi tuần.

---

## 6. Thanh toán

### 6.1 Chuyển khoản tự động qua SePay (hoặc Casso)
1. Đăng ký tài khoản SePay/Casso, **liên kết tài khoản ngân hàng** nhận tiền (làm trên trang của họ).
2. Tạo **Webhook** trỏ về `https://bot.tenmien.com/webhook/payment/sepay`, chọn kiểu xác thực **API Key** → `.env`: `SEPAY_WEBHOOK_API_KEY`.
3. Server khi nhận webhook:
   - Kiểm tra header xác thực đúng API key.
   - Tìm mã `NVxxxxxx` trong nội dung chuyển khoản.
   - So số tiền ≥ giá gói, mã giao dịch ngân hàng chưa xử lý (chống cộng 2 lần).
   - Cập nhật `payment` + `app_user.plan`, nhắn người dùng.
4. Ảnh **VietQR** gửi cho người dùng: tạo bằng dịch vụ tạo ảnh VietQR (điền sẵn ngân hàng, STK, số tiền, nội dung).

> Đường dẫn `/webhook/payment/sepay` **phải** kiểm tra xác thực, nếu không ai cũng có thể giả lập "đã thanh toán".

### 6.2 Telegram Stars (cho người dùng Telegram)
- Gửi hóa đơn bằng `sendInvoice` với `currency = "XTR"`, `provider_token` để trống.
- Xử lý `pre_checkout_query` → trả `answerPreCheckoutQuery(ok=true)` trong 10 giây.
- Nhận `successful_payment` → kích hoạt Pro.
- Tài liệu: https://core.telegram.org/bots/payments-stars

---

## 7. AI dự phòng cho parser

- Tạo API key ở nhà cung cấp AI bạn chọn (ví dụ Claude của Anthropic tại console.anthropic.com) → `.env`: `AI_API_KEY`, `AI_MODEL`.
- Dùng model nhỏ, nhanh, rẻ (dòng Haiku).
- Prompt mẫu (system):
```
Bạn là bộ trích xuất thời gian. Thời điểm hiện tại: {now} (múi giờ {tz}).
Từ câu tiếng Việt của người dùng, trả về DUY NHẤT JSON:
{"due_at":"yyyy-MM-ddTHH:mm","content":"...","recurrence":null|"FREQ=DAILY"|"FREQ=WEEKLY;BYDAY=MO"|...,"confidence":0..1}
Nếu không xác định được thời gian, trả {"due_at":null}.
```
- Luôn **kiểm tra lại** kết quả trong code; `confidence < 0.7` → hỏi lại người dùng.
- Đặt timeout 5 giây; AI lỗi → trả lời "Mình chưa hiểu, bạn thử nhắn kiểu: *mai 8h nộp bài*".

---

## 8. File cấu hình mẫu đầy đủ

### 8.1 `.env.example` (commit file này; file `.env` thật thì KHÔNG)
```dotenv
# ===== Chung =====
APP_BASE_URL=https://bot.botnhacviec.com
APP_ADMIN_TELEGRAM_CHAT_ID=          # nhận cảnh báo lỗi

# ===== Database =====
DB_URL=jdbc:postgresql://localhost:5432/botnhacviec
DB_USER=botuser
DB_PASSWORD=doi_mat_khau_manh

# ===== Telegram =====
TELEGRAM_ENABLED=true
TELEGRAM_BOT_TOKEN=
TELEGRAM_BOT_USERNAME=nhacviec_vn_bot
TELEGRAM_MODE=polling                # polling | webhook
TELEGRAM_WEBHOOK_SECRET=

# ===== Facebook Messenger =====
MESSENGER_ENABLED=false
FB_APP_ID=
FB_APP_SECRET=
FB_PAGE_ACCESS_TOKEN=
FB_VERIFY_TOKEN=
FB_GRAPH_VERSION=v2X.0               # điền phiên bản Graph API mới nhất

# ===== Zalo =====
ZALO_ENABLED=false
ZALO_MODE=oa                         # oa | bot
ZALO_APP_ID=
ZALO_APP_SECRET=
ZALO_OA_SECRET_KEY=
ZALO_BOT_TOKEN=                      # chỉ dùng khi ZALO_MODE=bot

# ===== AI =====
AI_ENABLED=false
AI_API_KEY=
AI_MODEL=claude-haiku-5-5

# ===== Thanh toán =====
SEPAY_WEBHOOK_API_KEY=
BANK_CODE=                           # mã ngân hàng cho VietQR
BANK_ACCOUNT_NO=
BANK_ACCOUNT_NAME=
```

### 8.2 `application.yml`
```yaml
spring:
  application:
    name: reminder-bot
  threads:
    virtual:
      enabled: true
  datasource:
    url: ${DB_URL}
    username: ${DB_USER}
    password: ${DB_PASSWORD}
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate          # bảng do Flyway tạo, Hibernate chỉ kiểm tra
    properties:
      hibernate.jdbc.time_zone: UTC
  flyway:
    enabled: true

server:
  port: 8080
  shutdown: graceful

management:
  endpoints:
    web:
      exposure:
        include: health,info

app:
  base-url: ${APP_BASE_URL:http://localhost:8080}
  default-timezone: Asia/Ho_Chi_Minh
  admin-telegram-chat-id: ${APP_ADMIN_TELEGRAM_CHAT_ID:}

  scheduler:
    poll-interval: 30s
    batch-size: 100
    max-attempts: 3

  telegram:
    enabled: ${TELEGRAM_ENABLED:true}
    token: ${TELEGRAM_BOT_TOKEN:}
    username: ${TELEGRAM_BOT_USERNAME:}
    mode: ${TELEGRAM_MODE:polling}
    webhook-secret: ${TELEGRAM_WEBHOOK_SECRET:}

  messenger:
    enabled: ${MESSENGER_ENABLED:false}
    app-secret: ${FB_APP_SECRET:}
    page-access-token: ${FB_PAGE_ACCESS_TOKEN:}
    verify-token: ${FB_VERIFY_TOKEN:}
    graph-version: ${FB_GRAPH_VERSION:}
    messaging-window: 24h

  zalo:
    enabled: ${ZALO_ENABLED:false}
    mode: ${ZALO_MODE:oa}
    app-id: ${ZALO_APP_ID:}
    app-secret: ${ZALO_APP_SECRET:}
    oa-secret-key: ${ZALO_OA_SECRET_KEY:}
    bot-token: ${ZALO_BOT_TOKEN:}
    oauth-callback: ${APP_BASE_URL:}/zalo/oauth/callback

  ai:
    enabled: ${AI_ENABLED:false}
    api-key: ${AI_API_KEY:}
    model: ${AI_MODEL:}
    timeout: 5s
    daily-limit-free: 5
    daily-limit-pro: 100

  billing:
    sepay-api-key: ${SEPAY_WEBHOOK_API_KEY:}
    bank-code: ${BANK_CODE:}
    bank-account-no: ${BANK_ACCOUNT_NO:}
    bank-account-name: ${BANK_ACCOUNT_NAME:}
    plans:
      pro-month: 29000
      pro-year: 249000
      group-month: 99000
    free-limits:
      pending-reminders: 5
      recurring-reminders: 1
```

### 8.3 `application-dev.yml` (chạy trên máy, không cần PostgreSQL)
```yaml
spring:
  datasource:
    url: jdbc:h2:file:./data/devdb;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE
    username: sa
    password:
  h2:
    console:
      enabled: true
logging:
  level:
    vn.botnhacviec: DEBUG
app:
  scheduler:
    poll-interval: 10s
```
> Chạy: `mvnw spring-boot:run -Dspring-boot.run.profiles=dev`. Nhớ nạp biến từ `.env` (IntelliJ: plugin EnvFile, hoặc khai báo trong Run Configuration).

### 8.4 `application-prod.yml`
```yaml
logging:
  level:
    root: INFO
app:
  telegram:
    mode: webhook
```

### 8.5 Bind cấu hình vào Java
```java
@ConfigurationProperties(prefix = "app")
public record AppProperties(
    String baseUrl, String defaultTimezone, String adminTelegramChatId,
    Scheduler scheduler, Telegram telegram, Messenger messenger,
    Zalo zalo, Ai ai, Billing billing) {

    public record Scheduler(Duration pollInterval, int batchSize, int maxAttempts) {}
    public record Telegram(boolean enabled, String token, String username, String mode, String webhookSecret) {}
    public record Messenger(boolean enabled, String appSecret, String pageAccessToken,
                            String verifyToken, String graphVersion, Duration messagingWindow) {}
    public record Zalo(boolean enabled, String mode, String appId, String appSecret,
                       String oaSecretKey, String botToken, String oauthCallback) {}
    public record Ai(boolean enabled, String apiKey, String model, Duration timeout,
                     int dailyLimitFree, int dailyLimitPro) {}
    public record Billing(String sepayApiKey, String bankCode, String bankAccountNo,
                          String bankAccountName, Map<String, Long> plans, Map<String, Integer> freeLimits) {}
}
// Thêm @ConfigurationPropertiesScan vào BotApplication
```

### 8.6 `.gitignore` (bổ sung)
```
.env
data/
target/
*.log
```

---

## 9. Test webhook khi đang dev trên máy

Messenger và Zalo cần URL HTTPS công khai. Khi dev, dùng tunnel để đưa `localhost:8080` ra Internet tạm thời:

**Cloudflare Tunnel (miễn phí):**
```powershell
cloudflared tunnel --url http://localhost:8080
```
→ nhận URL dạng `https://xxxx.trycloudflare.com` → dán vào cấu hình webhook Messenger/Zalo (URL đổi mỗi lần chạy).

**ngrok:**
```powershell
ngrok http 8080
```

> Telegram khi dev dùng **long polling**, không cần tunnel.
> Zalo yêu cầu xác minh domain nên tunnel có thể không dùng được cho mọi bước → có thể phải test Zalo trực tiếp trên VPS với domain thật.

---

## 10. Xử lý lỗi thường gặp

| Hiện tượng | Nguyên nhân thường gặp | Cách sửa |
|---|---|---|
| Telegram: bot không nhận tin | Đang còn webhook cũ khi chạy polling | Gọi `deleteWebhook` |
| Telegram: `409 Conflict` | 2 nơi cùng chạy polling một bot (máy bạn + server) | Tắt một nơi |
| Messenger: Verify and Save thất bại | Sai verify token / server không trả đúng `hub.challenge` / không HTTPS | Kiểm tra log GET, trả về chuỗi challenge thuần |
| Messenger: người khác nhắn bot không trả lời | App còn ở chế độ Development | Thêm họ làm Tester hoặc hoàn tất App Review |
| Messenger: lỗi gửi ngoài 24h | Vi phạm quy tắc 24h | Dùng kênh dự phòng, nút tương tác |
| Messenger: chữ ký luôn sai | Tính HMAC trên JSON đã parse lại | Tính trên `byte[]` body gốc với App Secret |
| Zalo: `access token invalid` | Token hết hạn, job làm mới lỗi | Kiểm tra `platform_token`, log job làm mới |
| Zalo: làm mới token thất bại vĩnh viễn | Refresh token đã dùng nhưng không lưu token mới | Làm lại OAuth (mục 3.B bước 3), sửa code lưu trong transaction |
| Nhắc đến sai giờ 7 tiếng | Lẫn lộn UTC và giờ Việt Nam | DB/server dùng UTC, chỉ đổi múi giờ khi parse và hiển thị |
| Nhắc gửi 2 lần | Chạy 2 instance không khóa | `FOR UPDATE SKIP LOCKED` (mục 8 file kế hoạch) |
| Flyway lỗi checksum | Sửa file migration đã chạy | Không sửa file cũ, tạo `V2__...sql` mới |
