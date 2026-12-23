# ✅ DANH SÁCH VIỆC CẦN LÀM — BOT NHẮC VIỆC

> Xong việc nào thì đánh dấu `[x]` việc đó. Ký hiệu: 🤖 = Claude code · 👤 = **bạn tự làm** (cần tài khoản/giấy tờ của bạn)
> Chi tiết từng mục: [01 kế hoạch](01-KE-HOACH-CHI-TIET.md) · [02 cấu hình](02-HUONG-DAN-CAU-HINH.md) · [03 mở rộng](03-HUONG-MO-RONG.md)
> Cập nhật lần cuối: 15/12/2026

**Tiến độ:** Giai đoạn 1 — code ✅ · Giai đoạn 2 — code ✅ (chờ bạn chạy với token Telegram / tài khoản Zalo thật) · Giai đoạn 3 ⬜ (chờ phỏng vấn)
**Kiểm thử:** 207/207 test đạt trên cả H2 và PostgreSQL 17 thật · đã chạy thử app với cấu hình Zalo giả (webhook, chữ ký, OAuth)
**Mới:** 🧠 Trợ lý cá nhân (ghi chú chữ + ảnh, hỏi đáp AI) — code ✅ · 🖥️ Web dashboard đầy đủ — code ✅ (217/217 test)

> 📝 Khác với kế hoạch: dùng **Java 25** (bản LTS máy bạn có sẵn) thay cho Java 21; gọi Telegram API trực tiếp
> bằng `RestClient` thay cho thư viện TelegramBots (không lo vỡ khi nâng Spring Boot). Bảng `reminder` dùng
> `event_at` + `fire_at` + `remind_before_minutes` — file `V1__init.sql` là bản chuẩn.

---

## GIAI ĐOẠN 0 — Chuẩn bị

- [x] 🤖 Kiểm tra môi trường máy (JDK 25, Maven 3.9, Docker 29, Git)
- [x] 🤖 Tạo project Spring Boot 4.2 tại `reminder-bot/`
- [x] 🤖 Tạo `.gitignore`, `.env.example`, khởi tạo Git (chưa commit)
- [ ] 👤 Tạo bot Telegram qua **@BotFather**, lấy token (file 02, mục 1.1)
- [ ] 👤 Tạo file `reminder-bot/.env` từ `.env.example`, dán token vào (KHÔNG gửi token vào chat)
- [ ] 👤 Bắt đầu đăng ký **Zalo OA** ngay (thủ tục lâu, cần cho tháng 2)

---

## GIAI ĐOẠN 1 — Bot nhắc việc cá nhân (tháng 1)

### 1.1 Nền tảng code
- [x] 🤖 `pom.xml` (Spring Boot 4.2, Java 25, JPA, Flyway, H2, PostgreSQL, RestClient, Actuator)
- [x] 🤖 `application.yml` + profile `dev` (H2) / `prod` (PostgreSQL), tự đọc file `.env`
- [x] 🤖 `AppProperties`: đọc toàn bộ cấu hình từ biến môi trường
- [x] 🤖 `TimeProvider`: lấy giờ hiện tại qua `Clock` để test được
- [x] 🤖 Server luôn chạy giờ UTC (sửa lỗi Windows báo "Asia/Saigon" làm PostgreSQL từ chối kết nối)

### 1.2 Database
- [x] 🤖 Flyway `V1__init.sql`: `app_user`, `workspace`, `workspace_member`, `channel_account`, `reminder`, `delivery_log`, `platform_token`, `payment`, `link_code`
- [x] 🤖 Entity + Repository cho từng bảng cần dùng ở giai đoạn 1
- [x] 🤖 `/start` (hoặc tin nhắn đầu tiên) tự tạo người dùng + workspace PERSONAL + vai trò OWNER

### 1.3 Bộ đọc thời gian tiếng Việt (Parser)
- [x] 🤖 Chuẩn hóa câu (có dấu / không dấu, chữ hoa/thường, Unicode tổ hợp)
- [x] 🤖 Ngày tương đối: hôm nay, mai, ngày kia, mốt, sáng/chiều/tối nay/mai
- [x] 🤖 Giờ phút: 8h, 8h30, 8:30, 8 giờ 30, 8 giờ rưỡi, 8h kém 15
- [x] 🤖 Buổi: sáng / trưa / chiều / tối / đêm (tự đổi 3h chiều → 15:00)
- [x] 🤖 Thứ trong tuần: thứ 2…CN, t2…t7, thứ hai…thứ bảy, tuần sau, tuần sau nữa, tuần này
- [x] 🤖 Ngày cụ thể: 20/12, 20/12/2027, ngày 20, ngày 20 tháng 12, cuối tuần
- [x] 🤖 Khoảng thời gian: 30 phút nữa, 2 tiếng nữa, 1 tiếng rưỡi nữa, nửa tiếng nữa, sau 3 ngày
- [x] 🤖 Nhắc lặp: mỗi ngày, mỗi sáng, thứ 2 hàng tuần, thứ 2-4-6, ngày 5 hàng tháng
- [x] 🤖 Nhắc trước: "nhắc trước 1 ngày / 2 tiếng / 30 phút"
- [x] 🤖 Tách nội dung việc, bỏ từ thừa ("nhắc tôi", "lúc", "vào", "nhé")
- [x] 🤖 Phân biệt từ dễ nhầm khi gõ có dấu: tối/tôi, mốt/một, thứ/thử, mỗi/mới
- [x] 🤖 Quy tắc mơ hồ: không có giờ → 08:00; giờ đã qua → ngày mai; ngày đã qua → năm sau
- [x] 🤖 Unit test ≥ 100 câu (126 câu + 5 test quy tắc lặp)

### 1.4 Nhắc việc
- [x] 🤖 Tạo nhắc từ câu chat + tin xác nhận có nút ❌ Hủy
- [x] 🤖 `/list` — danh sách việc sắp tới, đánh số
- [x] 🤖 `/xoa N` — xóa nhắc (xóa nhiều: `/xoa 1 3`)
- [x] 🤖 `/sua N <thời gian mới>` — đổi giờ/nội dung (nhắc lặp giữ kiểu lặp, chỉ đổi giờ)
- [x] 🤖 `/help` — hướng dẫn kèm ví dụ
- [x] 🤖 `/caidat`, `/tomtat 07:00|tat`, `/yenlang 23:00-06:00|tat`
- [x] 🤖 Giới hạn gói Free (5 nhắc chờ, 1 nhắc lặp), có công tắc `BILLING_ENFORCE_LIMITS` (đang tắt)
- [x] 🤖 Người khác không bấm được nút của bạn

### 1.5 Gửi nhắc (Scheduler)
- [x] 🤖 Quét mỗi 30 giây, nhận việc theo kiểu "claim" (`SKIP LOCKED`, không gửi trùng) — đã kiểm tra câu SQL trên PostgreSQL
- [x] 🤖 Gửi nhắc + nút ✔️ Xong / ⏰ +10 phút / ⏰ +1 giờ / 📅 Mai
- [x] 🤖 Nhắc lặp: tự tính lần kế tiếp (bỏ qua các lần đã lỡ nếu server tắt lâu)
- [x] 🤖 Giờ yên lặng: dời nhắc tới hết giờ yên lặng
- [x] 🤖 Thử lại khi lỗi (tối đa 3 lần, giãn dần), đánh dấu bị chặn khi người dùng chặn bot
- [x] 🤖 Khôi phục nhắc bị kẹt khi server tắt đột ngột
- [x] 🤖 Tóm tắt buổi sáng theo giờ từng người (mỗi ngày tối đa 1 lần)
- [x] 🤖 Ghi `delivery_log`

### 1.6 Telegram
- [x] 🤖 `TelegramApiClient` (gọi Bot API bằng RestClient, che token trong mọi log lỗi)
- [x] 🤖 Long polling (dev) — tự xóa webhook cũ khi khởi động, tự giãn thời gian thử lại khi lỗi mạng
- [x] 🤖 Webhook `/webhook/telegram` + kiểm tra `secret_token` (prod), tự đăng ký webhook khi khởi động
- [x] 🤖 Nút bấm (inline keyboard), trả lời callback, gỡ nút sau khi bấm
- [x] 🤖 Tự đăng ký menu lệnh (`setMyCommands`) khi khởi động
- [x] 🤖 Chỉ xử lý chat riêng (chat nhóm để giai đoạn 2)

### 1.7 Đóng gói & chạy
- [x] 🤖 `Dockerfile` + `docker-compose.yml` (app + PostgreSQL + Caddy) + `Caddyfile`
- [x] 🤖 `README.md` hướng dẫn chạy trên máy và trên server
- [x] 🤖 Build xanh, toàn bộ test xanh (151/151)
- [x] 🤖 Chạy thử với PostgreSQL thật (Docker) — Flyway + Hibernate + toàn bộ luồng, health `UP`
- [x] 🤖 Build Docker image (588MB) + chạy thử container, health `UP`
- [ ] 👤 Chạy bot với token thật, nhắn thử "mai 8h nộp bài"
- [ ] 👤 Thuê VPS + mua domain (file 02, mục 4)
- [ ] 👤 Deploy lên VPS bằng `docker compose up -d`

### 1.8 AI dự phòng (tùy chọn, cuối giai đoạn 1)
- [ ] 🤖 `AiTimeParser`: câu khó → gọi AI trả JSON, kiểm tra lại kết quả
- [ ] 👤 Tạo API key AI, điền vào `.env`

### ✔️ Điều kiện qua giai đoạn 2
- [ ] 👤 Dùng bot liên tục ≥ 14 ngày
- [ ] 👤 Parser đúng ≥ 95% câu bạn nhắn (gửi câu sai cho Claude để thêm test)
- [ ] 👤 Không mất nhắc nào sau khi restart server

---

## GIAI ĐOẠN 2 — Nhóm + Zalo (tháng 2)

### 2.1 Chế độ nhóm (Telegram)
- [x] 🤖 Flyway V2: `workspace_chat`, `task`, `share_link`, `pending_choice` + cột `username`, `dm_open`
- [x] 🤖 Thêm bot vào nhóm → tự tạo workspace GROUP, chào nhóm; bị xóa khỏi nhóm → ngừng gửi
- [x] 🤖 Giao việc: `/giao @nam làm slide thứ 5 20h` (cả @username và người không có username), tự nhận việc
- [x] 🤖 Nhắc người được giao trước 1 ngày và 2 giờ; chưa nhắn riêng với bot → nhắc trong nhóm gọi tên
- [x] 🤖 Bấm Xong (riêng hoặc trong nhóm) → việc xong + báo nhóm
- [x] 🤖 `/tiendo`, `/xong`, `/huyviec` (phân quyền: người được giao / người giao / trưởng nhóm), `/cuatoi`
- [x] 🤖 Báo trễ hạn (1 lần, vào nhóm + nhắn riêng), tổng kết tuần tối Chủ nhật 20:00

### 2.2 Zalo
- [ ] 👤 Tạo Zalo OA + App, lấy App ID / Secret / OA Secret Key (file 02, mục 3.B; README mục "Bật Zalo OA")
- [x] 🤖 `ZaloAdapter` + webhook `/webhook/zalo` + kiểm tra chữ ký `X-ZEvent-Signature`
- [x] 🤖 OAuth v4 + PKCE (`/zalo/oauth/start?key=…`), lưu token DB, tự làm mới mỗi 30 phút (khóa dòng, giữ refresh token mới)
- [x] 🤖 Khung tương tác: `canSendNow` theo `ZALO_MESSAGING_WINDOW`, thử kênh khác đã liên kết
- [x] 🤖 Zalo không có nút → bot gửi "1 = Xong · 2 = +10 phút…", người dùng trả lời số
- [x] 🤖 `/lienket` gộp tài khoản Telegram + Zalo (gộp cả nhắc việc, việc nhóm)
- [ ] 👤 Chạy thật với OA của bạn, nhắn thử

### 2.3 Web tiến độ nhóm
- [x] 🤖 REST API `/api/share/{token}` (hết hạn sau 7 ngày)
- [x] 🤖 Trang `/p/{token}` xem tiến độ, tự cập nhật mỗi phút — 📝 làm bằng HTML + JS thuần đi kèm app (không cần build React); dashboard React để giai đoạn 3

### 2.4 Người dùng
- [ ] 👤 Dùng cho nhóm bài tập lớn của bạn
- [ ] 👤 Đăng lên nhóm lớp/khoa/CLB, video demo 15 giây
- [ ] 👤 Đạt ≥ 50 người dùng, ≥ 10 nhóm, ≥ 30% còn dùng sau 2 tuần

---

## TRỢ LÝ CÁ NHÂN (thêm ngoài kế hoạch, 16/12/2026)

- [x] 🤖 Flyway V3: bảng `note` (nội dung + ảnh, đã mã hóa)
- [x] 🤖 Mã hóa AES-256-GCM cho ghi chú và ảnh sao lưu (`NOTES_ENCRYPTION_KEY`; máy cá nhân tự tạo file khóa)
- [x] 🤖 Lưu ghi chú chữ: `ghi: …`, `lưu: …`, `/ghi`
- [x] 🤖 Lưu ảnh từ Telegram (kèm chú thích), sao lưu bản mã hóa, gửi lại ảnh (file_id hoặc tải lên từ bản sao lưu)
- [x] 🤖 `/ghichu`, `/tim`, `/hoi`, `/xoaghichu` (xóa vĩnh viễn cả ảnh)
- [x] 🤖 Tìm theo từ khóa không cần AI (không phân biệt dấu, bỏ từ thừa)
- [x] 🤖 AI (Claude, SDK Java chính thức): đọc chữ trong ảnh, trả lời câu hỏi chỉ dựa trên dữ liệu người dùng, gửi kèm ảnh, nhớ 3 lượt gần nhất, biết lịch nhắc + việc nhóm
- [x] 🤖 Cache prompt + fallbacks phía server; AI lỗi → tự chuyển sang tìm từ khóa
- [x] 🤖 Phân biệt câu hỏi và nhắc việc ("mai mấy giờ họp?" không tạo nhắc)
- [x] 🤖 Test: 207/207 đạt (H2 + PostgreSQL), kiểm tra định dạng request Claude bằng server giả
- [ ] 👤 Tạo API key Claude (hoặc `ant auth login`), bật `AI_ENABLED=true` để dùng AI
- [ ] 🤖 Để sau: ảnh từ Zalo, tin nhắn thoại, file PDF, tìm kiếm ngữ nghĩa khi có hàng nghìn ghi chú

---

## WEB DASHBOARD (thêm ngoài kế hoạch, 16/12/2026)

- [x] 🤖 Flyway V4: `web_login`, `web_session` (chỉ lưu mã băm token)
- [x] 🤖 Đăng nhập không mật khẩu: `/dangnhap` trong bot → link dùng 1 lần (10 phút) → phiên 30 ngày; đăng xuất
- [x] 🤖 Telegram Mini App: kiểm tra chữ ký `initData`, nút menu "📱 Mở app" (khi có https)
- [x] 🤖 REST API `/api/app/**`: tổng quan, nhắc việc (thêm/sửa/xong/xóa), lịch (mở rộng nhắc lặp), ghi chú (thêm/tìm/xóa/ảnh), hỏi trợ lý, nhóm (tiến độ, giao việc, xong/hủy), cài đặt
- [x] 🤖 Phân quyền: không truy cập dữ liệu người khác / nhóm mình không ở
- [x] 🤖 Frontend React 19 + Vite: 7 trang, sáng/tối, giao diện điện thoại, build tự động qua Maven
- [x] 🤖 Test: 217/217 đạt; đã chạy thử giao diện thật trong trình duyệt (đăng nhập, thêm/sửa nhắc, lịch, điện thoại)
- [x] 🤖 Sửa lỗi phát hiện khi chạy thử: trang trắng khi rời trang Trợ lý (scrollIntoView trả Promise); H2 console 404 trên Boot 4
- [ ] 👤 Mở thử: nhắn `/dangnhap` cho bot
- [ ] 🤖 Để sau: hộp xác nhận xóa đẹp hơn (thay `confirm()`), tải ảnh lên từ web, thông báo đẩy trên trình duyệt

---

## GIAI ĐOẠN 3 — Trung tâm / gia sư (tháng 3–6)

### 3.1 Phỏng vấn (tháng 3) — KHÔNG code trước bước này
- [ ] 👤 Phỏng vấn 3–5 gia sư tự do
- [ ] 👤 Phỏng vấn 3–5 trung tâm nhỏ
- [ ] 👤 Phỏng vấn 2–3 phụ huynh
- [ ] 👤 Tổng hợp bảng kết quả → quyết định đi tiếp / điều chỉnh (file 03, mục 5.1)

### 3.2 Bản trung tâm (tháng 4–5)
- [ ] 🤖 Flyway V3: `contact`, `student`, `class_group`, `class_member`, `class_session`, `attendance`, `tuition_invoice`, `message_template`, `outbox_message`
- [ ] 🤖 Đăng nhập web (email OTP + JWT), phân quyền OWNER/ADMIN/TEACHER
- [ ] 🤖 Học sinh, phụ huynh, nhập Excel
- [ ] 🤖 Lớp, lịch lặp, tự sinh buổi học
- [ ] 🤖 Liên kết phụ huynh qua mã + QR
- [ ] 🤖 Nhắc lịch học, báo nghỉ/đổi lịch hàng loạt
- [ ] 🤖 Điểm danh (bot + web), báo vắng cho phụ huynh
- [ ] 🤖 Học phí: tính phiếu, VietQR, đánh dấu đã đóng, nhắc nợ
- [ ] 🤖 Dashboard tổng quan, mẫu tin nhắn
- [ ] 👤 Viết chính sách quyền riêng tư, điều khoản

### 3.3 Bán (tháng 5–6)
- [ ] 👤 3–5 trung tâm dùng thử, cài đặt giúp
- [ ] 🤖 ZNS cho tin quan trọng, gói dịch vụ, thanh toán SePay
- [ ] 👤 Khách trả tiền đầu tiên 🎉
