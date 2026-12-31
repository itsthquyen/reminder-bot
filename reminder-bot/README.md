# Bot Nhắc Việc

Trợ lý cá nhân tiếng Việt trên **Telegram** và **Zalo OA**, kèm trang web. Bạn nhắn như nói chuyện, bot tự hiểu là đặt lịch, ghi chi tiêu, ghi nợ hay lưu ghi chú.

```
Bạn:  nhắc tôi mai 8h nộp bài
Bot:  đặt lời nhắc 08:00 ngày mai

Bạn:  ăn sáng 35k, nhắc mình 5h đón con
Bot:  ghi khoản chi 35.000 đ, rồi đặt lời nhắc 17:00

Bạn:  cái đó để thứ 6 nhé
Bot:  hiểu “cái đó” là lời nhắc vừa đặt và dời sang thứ Sáu
```

Bot đọc tiếng Việt bằng bộ luật và mô hình nhỏ chạy ngay trong Java. **Không bật AI thì các tính năng chính vẫn chạy.**

**Mục lục:** [Tính năng](#tính-năng) · [Chạy thử trên máy](#chạy-thử-trên-máy) · [Bot hiểu một câu thế nào](#bot-hiểu-một-câu-thế-nào) · [Cấu trúc mã](#cấu-trúc-mã) · [Kiểm thử](#kiểm-thử) · [Đưa lên máy chủ](#đưa-lên-máy-chủ) · [Biến môi trường](#biến-môi-trường) · [Tài liệu](#tài-liệu)

## Tính năng

| Nhóm | Làm được gì | Thử nhắn |
|---|---|---|
| Nhắc việc | Nhắc một lần, lặp lại, nhắc trước, nhắc dai tới khi xong, âm lịch | `mỗi sáng 7h nhắc tôi uống thuốc` |
| Thu chi | Ghi khoản, bấm nút ghi lại khoản quen, nhiều ví, ngân sách, báo cáo, chuyến đi, đọc sao kê | `cà phê 35k`, `ghi như hôm qua` |
| Nợ | Ai nợ mình, mình nợ ai, trả từng phần, hoàn tác | `Nam nợ tôi 200k` |
| Ghi chú | Lưu và tìm lại chữ, ảnh, tệp | `xe mình để tầng B2` |
| Kế hoạch | Lịch hẹn có thời lượng, giờ trống, dự án, ca trực, dòng tiền | `/plan` |
| Cuộc sống | Thuốc, sức khỏe, phòng trọ, xe, thời khóa biểu, đi chợ, thời tiết, giá vàng | `mai có mưa không` |
| Nhóm chat | Giao việc, bình chọn, quỹ, tổng kết tuần | `/giao @nam làm slide thứ 5 20h` |
| Tự động | Tự ghi giao dịch ngân hàng, tự ghi tiền nhà hằng tháng, tổng kết tuần và tháng, bật tắt bằng một câu | `bật tự động` |
| Tin nóng | Chính trị và AI: báo ngay tin lớn, gom tin còn lại ba lần mỗi ngày | `bật tin hot` |
| Góp ý | Chuyển lời nhắn tới người làm bot, che tên và số trước khi gửi | `góp ý: nút Hoàn tác khó thấy quá` |
| Trang web | Lịch, thu chi, ghi chú, việc nhóm, nối điện thoại, cài đặt | `/dangnhap` |

Mỗi tính năng là một gói riêng và phần lớn tắt được bằng `FEATURES_DISABLED`. Xem đủ cách nói ở [hướng dẫn sử dụng](../Documents/31-HUONG-DAN-SU-DUNG-BOT.md).

## Công nghệ

| Phần | Dùng |
|---|---|
| Máy chủ | Java 25, Spring Boot 4.2, Spring Data JPA, Flyway |
| Dữ liệu | PostgreSQL 17 trên máy chủ, H2 trên máy cá nhân |
| Giao diện | React 19, TypeScript, Vite |
| Triển khai | Docker Compose, Caddy (HTTPS tự động), sao lưu hằng ngày |
| AI, không bắt buộc | Claude qua Anthropic Java SDK |

## Chạy thử trên máy

**Cần có:** JDK 25 và Maven 3.9 trở lên. Không cần cài PostgreSQL hay Node, Maven tự tải Node cho dự án.

**1. Tạo bot.** Trên Telegram, chat với [@BotFather](https://t.me/BotFather), gửi `/newbot` và làm theo hướng dẫn. Bạn sẽ nhận được một token.

**2. Tạo tệp cấu hình.** Trong thư mục `reminder-bot`:

```powershell
Copy-Item .env.example .env
```

Mở `.env` và điền ba dòng. Đừng gửi token cho ai và đừng đưa tệp này lên git.

```dotenv
TELEGRAM_BOT_TOKEN=token_vừa_nhận
TELEGRAM_BOT_USERNAME=tên_bot_của_bạn
TELEGRAM_MODE=polling
```

**3. Chạy.**

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25"; mvn spring-boot:run
```

**4. Thử.** Nhắn `/start` cho bot, rồi `nhắc tôi 2 phút nữa uống nước`. Trang web ở <http://localhost:8080/app/>, nhắn `/dangnhap` để lấy đường dẫn đăng nhập.

| Gặp lỗi | Cách xử lý |
|---|---|
| Log báo `409` hoặc “xung đột” | Bot đang chạy ở nơi khác với cùng token. Tắt bớt một nơi. |
| Bot không trả lời | Kiểm tra `TELEGRAM_BOT_TOKEN` và dòng “đã kết nối bot” trong log. |
| Cổng 8080 đã bị dùng | Đặt `PORT=8081` trong `.env`. |
| Muốn làm lại từ đầu | Tắt bot rồi xóa thư mục `data/`. **Mọi dữ liệu và khóa mã hóa trên máy sẽ mất.** |

Sửa giao diện web cho nhanh: để bot chạy, mở cửa sổ khác, vào `frontend`, chạy `npm install` lần đầu rồi `npm run dev`.

## Bot hiểu một câu thế nào

```mermaid
flowchart TD
    A[Telegram / Zalo] --> B[ChannelAdapter<br/>đổi về IncomingMessage]
    B --> C[ConversationService<br/>chặn spam, khóa PIN, tách nhiều việc, chuyển nút bấm]
    C --> D[UnderstandingService<br/>thử lần lượt từng phần]
    D --> E[Các tính năng riêng<br/>thuốc, phòng trọ, giá vàng…]
    D --> F[FirstStepService<br/>bản nháp chờ xác nhận, mục cá nhân]
    D --> G[Nhắc việc, thu chi, ghi chú]
    D -->|chưa hiểu| H[Mô hình đoán theo ngữ cảnh<br/>viết lại câu rồi thử thêm một lần]
    H -->|vẫn chưa rõ| I[Hỏi lại, không tự ghi]
```

- **Bộ luật đọc trước**, mô hình chỉ giúp khi luật chưa chắc. Mô hình là các tệp trong `src/main/resources/model`, được train bằng Node và chạy bằng Java.
- **Câu mơ hồ thì hỏi lại.** Xóa mục, sửa số nợ và các thay đổi từ `/plan` đều chờ xác nhận. Riêng câu sửa rõ ràng như `sửa thành 75k` được làm ngay.
- **Lịch nằm trong cơ sở dữ liệu**, không nằm trong bộ nhớ, nên khởi động lại không mất lời nhắc.
- **Giờ được lưu theo UTC** và đổi sang múi giờ của người dùng khi hiển thị.
- **Nội dung riêng tư được mã hóa** trước khi lưu, bằng `NOTES_ENCRYPTION_KEY`.

## Cấu trúc mã

```
reminder-bot/
├── src/main/java/vn/botnhacviec/   mã Java, mỗi thư mục con là một tính năng
├── src/main/resources/
│   ├── db/migration/               các bước nâng cấp cơ sở dữ liệu (Flyway)
│   └── model/                      mô hình hiểu câu nói
├── src/test/                       kiểm thử và bộ câu mẫu
├── frontend/                       giao diện web React
├── scripts/                        tạo bộ câu và train mô hình (Node)
├── media-runtime/                  đọc ảnh và nhận giọng nói
└── ops/                            sao lưu, đưa lên máy chủ, phần máy chủ tự lo
```

Các gói chính:

| Gói | Việc |
|---|---|
| `channel` | Nói chuyện với Telegram và Zalo |
| `conversation` | Nhận tin, hiểu câu, nhớ ngữ cảnh |
| `language` | Đọc ngày giờ, số tiền, tiếng Việt không dấu |
| `phraseguess` | Chạy mô hình đoán ý |
| `messaging` | Gửi tin và dựng câu trả lời |
| `ledger` | Sổ thu chi: các gói khác muốn ghi khoản tiền thì đi qua đây |
| `guard` | Chặn spam và khóa PIN |
| `feature` | Khung chung để thêm một tính năng |
| `bankfeed`, `autoledger`, `autopilot` | Nhận tin ngân hàng, tự ghi sổ, bảng bật tắt và lời mời dùng những việc bot tự làm |
| `usualentry` | Khoản quen: nút bấm là ghi, ghi lại như hôm qua |
| `newswatch`, `briefing` | Theo dõi tin nóng, tin buổi sáng |
| `aihelp`, `feedback` | Đoán câu lạ, đếm câu chưa hiểu, góp ý gửi chủ bot |
| `reminder`, `expense`, `debt`, `wallet`, `budget`, `note`, `planner`, `team` | Các tính năng lớn |
| `account`, `dashboard`, `config` | Đăng nhập, trang web, cấu hình |

### Bên trong mỗi gói

```
budget/
├── constants/      câu chữ, mẫu nhận dạng, giới hạn, mã trạng thái
├── domain/  dto/   dữ liệu
├── job/            việc chạy theo giờ, chỉ gọi service
├── repository/     interface đọc ghi dữ liệu
│   └── impl/       SQL chỉ nằm ở đây
├── rest/           API, chỉ gọi service
├── service/        interface: đọc để biết gói làm được gì
│   └── impl/       ...Impl: toàn bộ xử lý nằm ở đây
└── utils/          hàm thuần, không đụng tới dữ liệu
```

### Quy tắc khi viết mã

1. **`service/` chỉ có interface.** Xử lý viết ở `service/impl/...Impl`. Nơi khác chỉ gọi interface.
2. **Không viết cứng.** Mỗi loại có một chỗ:

| Loại | Đặt ở | Ví dụ |
|---|---|---|
| Câu trả lời | `...Messages`, `...Text` | `BudgetMessages.DA_DUNG` |
| Mẫu nhận dạng câu | `...Patterns` | `VehiclePatterns.ABOUT_NOW` |
| Từ khóa so khớp | `...Words` | `PlannerWords.XONG` |
| Mã việc, trạng thái | `...Codes` hoặc enum | `DebtCodes.PAY` |
| Giới hạn, thời hạn | `...Limits`, `...Constants` | `NoteLimits.MAX_IMAGE_BYTES` |
| Mã HTTP, đơn vị thời gian | `common/constants` | `HttpCodes.CONFLICT` |

3. **Mỗi hàm một việc**, tối đa 60 dòng và 20 nhánh rẽ. Mỗi lớp tối đa 400 dòng và cần tối đa 10 thành phần khác. Dòng mã tối đa 160 ký tự.
4. **Các gói không gọi vòng nhau** và không chạm vào `impl` của nhau. Cần báo cho nhiều gói thì phát sự kiện, như `AccountsMerged`.
5. **Nhiều luật nối tiếp** thì viết thành dãy bước có tên với `Decision`, theo đúng thứ tự ưu tiên. Ví dụ các `TimeRule` trong `language/time`.
6. **Không sửa tệp Flyway đã chạy.** Cần đổi thì thêm tệp số mới.

`CodeRulesTest` và `ModuleBoundaryTest` kiểm tra tự động phần lớn các quy tắc này. Chỗ cũ chưa sửa kịp nằm trong `src/test/resources/code-debt.txt`, và con số ở đó chỉ được giảm.

### Thêm một tính năng

1. Tạo gói mới theo cấu trúc trên và thêm tên vào `FeatureKind`.
2. Viết `...HandlerImpl` cài đặt `FeatureHandler`. Bot tự gọi khi có tin nhắn.
3. Cần chạy theo giờ thì thêm lớp trong `job/` cài đặt `FeatureJob`.
4. Thêm bộ câu mẫu và kiểm thử.

Thêm nền tảng chat mới thì viết một `ChannelAdapter` và đổi tin nhận được về `IncomingMessage`. Phần hiểu câu không phải sửa.

## Kiểm thử

```powershell
mvn test
```

Hơn 12.900 ca, chạy vài phút và không cần cài thêm gì. Chạy riêng một lớp:

```powershell
mvn test "-Dtest=VietnameseTimeParserTest"
```

| Lớp | Kiểm tra gì |
|---|---|
| `VietnameseTimeParserTest` | Câu có ngày giờ. Gặp câu bot hiểu sai thì thêm một dòng vào đây |
| `BotFlowTest`, `AssistantFlowTest` | Cả luồng từ tin nhắn tới câu trả lời |
| `WrongWriteTest` | Những câu từng làm bot ghi sai dữ liệu |
| `AutoLedgerFlowTest` | Từ lúc điện thoại chuyển tin ngân hàng tới bảng buổi tối |
| `UsualEntryFlowTest` | Khoản quen, và câu “ghi như hôm qua” không làm sai sổ |
| `CodeRulesTest` | Quy tắc cấu trúc mã |
| `ModuleBoundaryTest` | Các gói không gọi vòng và không chạm `impl` của nhau |

**Sửa mã mà không muốn bot trả lời khác đi** thì chụp lại câu trả lời trước và sau, rồi so (chạy trong Git Bash):

```bash
mvn -o test-compile
scripts/reply-snapshot.sh chup /tmp/truoc
# sửa mã, biên dịch lại
scripts/reply-snapshot.sh chup /tmp/sau
scripts/reply-snapshot.sh so /tmp/truoc /tmp/sau
```

Các tệp chạy trên máy chủ có phép thử riêng, dùng Docker giả nên chạy được ở đâu cũng được: `bash ops/test/server-test.sh`.

Để chạy với PostgreSQL thật, đặt `TEST_DB_URL`, `TEST_DB_USER` và `TEST_DB_PASSWORD` trỏ tới một cơ sở dữ liệu **trống**, vì kiểm thử có tạo và xóa dữ liệu.

## Đưa lên máy chủ

**Cần có:** VPS Linux có Docker và một tên miền trỏ về máy đó.

1. Chép thư mục `reminder-bot` lên máy chủ, tạo `.env` từ `.env.example`.
2. Điền các biến có dấu ● ở bảng dưới, đặt `TELEGRAM_MODE=webhook`.
3. Tắt bot trên máy cá nhân nếu dùng chung token, rồi chạy:

```bash
docker compose up -d --build
```

4. Kiểm tra:

```bash
docker compose ps
docker compose logs --tail=50 app backup
```

Bot tự đăng ký webhook, Caddy tự lấy chứng chỉ HTTPS, dữ liệu được sao lưu mỗi ngày vào `./backups`. Không có tên miền thì để `TELEGRAM_MODE=polling` và chạy `docker compose up -d --build db app`.

> **Giữ `NOTES_ENCRYPTION_KEY` ở một nơi an toàn ngoài máy chủ.** Mất khóa là không đọc lại được ghi chú và các nội dung đã mã hóa.

Lần sau đưa bản mới lên bằng một lệnh, chạy từ máy phát triển. Lệnh này thử trên bản sao dữ liệu trước, đạt mới thay, lỗi thì quay lại bản cũ:

```bash
DEPLOY_HOST=user@may-chu ops/deploy.sh
```

Muốn máy chủ **tự lên bản mới**, tự bật lại khi bot treo: chạy một lần `DEPLOY_HOST=user@may-chu ops/deploy.sh tu-lo`. Từ đó mỗi khi nhánh `main` có mã mới và đạt kiểm thử, GitHub tạo bản phát hành, 3 giờ sáng máy chủ tự lấy về thay. Chi tiết ở [tài liệu 38](../Documents/38-HUONG-DAN-TU-DONG.md).

Trước khi mở cho nhiều người dùng, xem [DEPLOY.md](DEPLOY.md): phân quyền, sao lưu, diễn tập khôi phục.

## Biến môi trường

● là bắt buộc trên máy chủ.

| Biến | Mặc định | Ý nghĩa |
|---|---|---|
| `TELEGRAM_BOT_TOKEN` ● | trống | Token từ BotFather |
| `TELEGRAM_BOT_USERNAME` ● | trống | Tên bot, không có `@` |
| `TELEGRAM_MODE` | `polling` | `webhook` khi có tên miền HTTPS |
| `TELEGRAM_WEBHOOK_SECRET` ● | trống | Chuỗi ngẫu nhiên 16–256 ký tự, cần khi dùng webhook |
| `APP_BASE_URL` ● | `http://localhost:8080` | Địa chỉ công khai của bot |
| `BOT_DOMAIN` ● | `localhost` | Tên miền cho Caddy |
| `DB_USER`, `DB_PASSWORD` ● | | Tài khoản PostgreSQL |
| `NOTES_ENCRYPTION_KEY` ● | tự tạo trên máy cá nhân | Tạo bằng `openssl rand -base64 32` |
| `APP_ADMIN_TELEGRAM_IDS` | trống | ID Telegram được vào trang quản trị |
| `APP_MESSAGES_PER_MINUTE` | `30` | Số tin mỗi người gửi được trong một phút |
| `FEATURES_DISABLED` | trống | Tắt tính năng theo tên trong `FeatureKind` |
| `CONTEXT_GUESS_ENABLED` | `true` | Đoán câu nói tiếp theo ngữ cảnh |
| `AI_ENABLED`, `ANTHROPIC_API_KEY` | tắt | Bật AI. Riêng phần này chỉ mới cho phép đoán câu lạ, và từng người phải tự đồng ý |
| `AI_MODEL`, `AI_MONTHLY_LIMIT` | `claude-opus-5-6`, `200` | Model đoán câu lạ và số câu tối đa mỗi tháng của cả bot |
| `AI_NOTES` | `false` | Cho AI đọc ghi chú và ảnh khi người dùng hỏi. Gửi cả sổ ghi chú đi và tốn hơn nhiều |
| `ZALO_ENABLED` và các biến `ZALO_...` | tắt | Zalo OA |
| `ZALO_BOT_ENABLED`, `ZALO_BOT_TOKEN`, `ZALO_BOT_WEBHOOK_SECRET` | tắt | Zalo Bot, đường dự phòng, khác Zalo OA |
| `AI_MONTHLY_LIMIT` | `1000` | Trần số câu khó cả bot hỏi AI mỗi tháng |
| `NEWS_WATCH_ENABLED` | `true` | Theo dõi tin nóng chính trị và AI. Chỉ gọi các trang khi có người đã nhắn “bật tin hot” |
| `NEWS_SUMMARY`, `NEWS_SUMMARY_MODEL`, `NEWS_SUMMARY_MONTHLY_LIMIT` | `false`, `claude-haiku-5-5`, `1000` | Tiêu đề và tóm tắt tiếng Việt cho tin chỉ có báo nước ngoài đưa, cần `AI_ENABLED` và tốn tiền API |
| `AUTOPILOT_INVITE` | `true` | Mời mỗi người bật phần tự động một lần, sau việc đầu tiên họ làm được |
| `HEARTBEAT_URL`, `HEARTBEAT_BACKUP_URL` | trống | Báo nhịp cho dịch vụ giám sát, xem [DEPLOY.md](DEPLOY.md) |
| `GOLD_PRICE_KEY` | trống | Khóa lấy giá vàng |
| `BANK_FEED_ENABLED` | `false` | Nhận giao dịch ngân hàng qua SePay |
| `PHONE_FEED_ENABLED` | `true` | Nhận tin ngân hàng do điện thoại của người dùng tự chuyển tới |
| `VOICE_REPLY_ENABLED` | `false` | Trả lời bằng giọng nói |

Danh sách đầy đủ kèm chú thích nằm trong [.env.example](.env.example). Cách lấy khóa Telegram, Zalo và tên miền ở [hướng dẫn cấu hình](../Documents/02-HUONG-DAN-CAU-HINH.md).

## Tài liệu

| Muốn | Đọc |
|---|---|
| Biết hết cách nói với bot | [31 · Hướng dẫn sử dụng](../Documents/31-HUONG-DAN-SU-DUNG-BOT.md) |
| Nối ngân hàng, để bot tự ghi, tự báo | [38 · Hướng dẫn phần tự động](../Documents/38-HUONG-DAN-TU-DONG.md) |
| Dùng `/plan` | [24 · Hướng dẫn /plan](../Documents/24-HUONG-DAN-PLAN.md) |
| Hiểu quy tắc mã | [16 · Kế hoạch refactor](../Documents/16-KE-HOACH-REFACTOR.md) |
| Train lại phần hiểu ngữ cảnh | [30 · Train ngữ cảnh](../Documents/30-TRAIN-NGU-CANH-100000-DOAN.md) |
| Xem hướng phát triển | [39 · Hướng cập nhật tiếp theo](../Documents/39-HUONG-CAP-NHAT-TIEP-THEO.md) |
| Vận hành và khôi phục | [DEPLOY.md](DEPLOY.md) |
