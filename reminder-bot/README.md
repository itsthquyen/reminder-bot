# 🤖 Bot Nhắc Việc (reminder-bot)

## Đăng nhập web và sổ thu chi

- **Đã có dữ liệu** — Mở `/app/#/settings` trên trình duyệt cũ. Chọn **Đặt mật khẩu bằng PIN** khi đang khóa, hoặc **Đặt tên đăng nhập và mật khẩu** trong Cài đặt. Chọn tên 3–40 ký tự và mật khẩu 12–256 ký tự. Thay đổi thông tin đăng nhập sẽ thu hồi các phiên khác. Không chia sẻ mật khẩu hay PIN.
- **Đăng nhập trực tiếp** — Mở `/app/login`. Nếu bật PIN, nhập PIN sau khi đăng nhập. Chọn ghi nhớ trên thiết bị riêng để giữ trạng thái mở khóa đến cuối phiên 30 ngày. Khóa ngay hoặc đổi PIN sẽ tắt ghi nhớ. Telegram chỉ khóa khi nhắn `/khoa` hoặc bấm **Khóa ngay**. Mở lại bằng **Cài đặt → Mở chat TELEGRAM**. Chưa có tính năng tự khôi phục mật khẩu.
- **Đăng ký mới** — Tạo tài khoản web độc lập. Không tự gộp vào tài khoản bot hay cấp quyền quản trị. Chưa liên kết kênh thì không nhận tin nhắc qua chat.
- **Thu chi** — Mở `/app/#/finance` để xem cùng sổ giao dịch với bot. Mặc định từ đầu tháng tới hôm nay, tất cả chuyến và cá nhân. Có thể chọn ngày, phạm vi, thêm, sửa và xóa. Tìm kiếm và lọc loại áp dụng cho danh sách. Các ô tổng tính toàn phạm vi và khoảng ngày. Danh mục được suy ra từ nội dung.

**Trước khi mở cho nhiều người dùng**, xem [hướng dẫn triển khai và khôi phục](DEPLOY.md). Trang quản trị mặc định tắt. Nhắn `/id`, cấu hình `APP_ADMIN_TELEGRAM_IDS` và đặt PIN trong Cài đặt. Trang chính sách đặt ở `/privacy.html`.

Trong chat riêng, hãy yêu cầu rõ khi muốn đặt lịch, ví dụ *“nhắc tôi mai 8h nộp bài”*. Chỉ nêu ngày hoặc giờ sẽ không tạo lịch.
Chạy trên **Telegram** (chat riêng + nhóm) và **Zalo OA**; kiến trúc sẵn sàng thêm Messenger (xem `../01-KE-HOACH-CHI-TIET.md`).

**Công nghệ:** Java 25 · Spring Boot 4.2 · Spring Data JPA · Flyway · PostgreSQL (server) / H2 (máy cá nhân) · Docker

---

## 1. Chạy trên máy (5 phút)

### Bước 1: Tạo bot Telegram
1. Mở Telegram, chat với **@BotFather** → gửi `/newbot` → đặt tên → đặt username (kết thúc bằng `bot`).
2. BotFather trả về **token** dạng `123456:ABC...`. **Không gửi token cho ai.**

### Bước 2: Tạo file `.env`
Trong thư mục `reminder-bot`, sao chép `.env.example` thành `.env`, rồi điền:
```dotenv
TELEGRAM_BOT_TOKEN=token_vừa_lấy
TELEGRAM_BOT_USERNAME=ten_bot_cua_ban
TELEGRAM_MODE=polling
```

### Bước 3: Chạy
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25"; mvn spring-boot:run
```
Mở Telegram khi bot đã kết nối, nhắn `/start` rồi thử *“nhắc tôi 30 phút nữa uống nước”*.

> - Profile mặc định là `dev`: dữ liệu lưu bằng H2 trong thư mục `data/`, không cần cài PostgreSQL.
> - Xem database: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:file:./data/devdb`, user `sa`).
> - **Chỉ một nơi được chạy bot** với cùng token. Nếu log báo "xung đột (409)", hãy tắt bản đang chạy ở nơi khác.

---

## 2. Cách dùng bot

### Nhắn tự nhiên trong chat riêng

Bot dùng quy tắc tiếng Việt ngay trên máy, dùng được cả khi tắt AI. Các lệnh cũ vẫn hoạt động.

| Nhắn để lưu | Nhắn để tìm lại |
|---|---|
| `sđt Lan là 0900000000` | `so dien thoai Lan la j` |
| `xe mình để tầng B2` | `xe mình để đâu` |
| `sn mẹ 20/3` | `sinh nhật mẹ ngày nào?` |
| `lưu lại màu yêu thích của An là xanh` | `tìm màu yêu thích của An` |

- Đặt lịch bằng `nhắc tôi ngmai 9h họp nhóm`, `nhắc tôi 30p nx nộp bt`, `nhắc t 8hr gọi mẹ`. Hỏi lại bằng `mai có việc gì?`, `mai mấy giờ họp` hoặc `xem lịch`.
- Các cách viết tương đương khi tìm gồm `mk / pass / mật khẩu`, `sđt / số điện thoại`, `stk / số tài khoản`, `bsx / biển số xe`, `sn / sinh nhật`, `wf / wifi`. Bot giữ nguyên nội dung ghi chú.
- Khi một câu có thể hiểu theo hai cách, dùng “lưu lại …” để lưu hoặc “nhắc …” kèm giờ để đặt lịch. Kiểm tra phản hồi của bot sau khi gửi. Việc hỏi lịch theo ngày trong chat hỗ trợ hôm nay, mai và ngày kia, tối đa 20 lời nhắc.
- Danh sách ghi chú trong bot ẩn nội dung được nhận diện là mật khẩu. Truy vấn cụ thể có thể hiển thị lại nội dung ngay trong chat. Tránh dùng bot để lưu mật khẩu quan trọng.

| Nhắn | Kết quả |
|---|---|
| `nhắc tôi mai 8h nộp bài` | Nhắc 08:00 ngày mai |
| `nhắc tôi chiều nay 3h họp nhóm` | 15:00 hôm nay |
| `nhắc tôi thứ 6 tuần sau 14h30 thi` | Thứ Sáu tuần sau 14:30 |
| `nhắc tôi 30 phút nữa gọi mẹ` | Sau 30 phút |
| `nhắc tôi 20/12 8h thi, nhắc trước 1 ngày` | Nhắc lúc 08:00 ngày 19/12 |
| `nhắc tôi mỗi sáng 7h uống thuốc` | Lặp mỗi ngày 07:00 |
| `nhắc tôi thứ 2, 4, 6 lúc 18h học tiếng Anh` | Lặp hằng tuần |
| `nhắc tôi ngày 5 hàng tháng đóng tiền nhà` | Lặp hằng tháng |
| `/list` | Danh sách việc sắp tới |
| `/xoa 2` · `/xoa 1 3` | Xóa việc số 2 · xóa việc 1 và 3 |
| `/sua 2 9h` · `/sua 2 thứ 6 14h nộp báo cáo` | Đổi giờ (và nội dung) |
| `/tomtat 06:30` · `/tomtat tat` | Giờ tóm tắt buổi sáng (mặc định 07:00) |
| `/yenlang 23:00-06:00` · `/yenlang tat` | Giờ không làm phiền |
| `/caidat` | Xem cài đặt |

| `/cuatoi` · `/xong 12` | Việc nhóm được giao cho bạn · đánh dấu xong việc #12 |
| `/lienket` | Lấy mã 6 số để dùng chung tài khoản giữa Telegram và Zalo |

Khi đến giờ, tin nhắc có nút **✔️ Xong · ⏰ +10 phút · ⏰ +1 giờ · 📅 Mai**. Gõ có dấu hay không dấu đều được.
Trên Zalo (không có nút), bot ghi *"Trả lời bằng số: 1 = Xong · 2 = +10 phút…"*, bạn chỉ cần nhắn số.

### 🖥️ Web dashboard (giao diện đầy đủ)
Nhắn **`/dangnhap`** cho bot → bấm link (dùng 1 lần, hết hạn sau 10 phút) → mở dashboard, phiên đăng nhập giữ 30 ngày.
Chạy trên máy: http://localhost:8080/app/

| Trang | Làm được gì |
|---|---|
| 🏠 Tổng quan | Việc hôm nay, sắp tới, việc nhóm của bạn, ghi chú gần đây, ô thêm nhắc nhanh |
| ⏰ Nhắc việc | Thêm bằng câu tiếng Việt, sửa giờ, đánh dấu xong, xóa, lọc một lần / lặp lại |
| 📅 Lịch | Lịch tháng: nhắc (kể cả từng lần của nhắc lặp) + hạn việc nhóm |
| 🗂️ Ghi chú & ảnh | Thêm ghi chú, tìm kiếm, xem ảnh phóng to, xóa vĩnh viễn |
| 🧠 Hỏi trợ lý | Khung chat hỏi đáp, hiện ảnh kèm câu trả lời |
| 👥 Nhóm | Tiến độ từng nhóm, giao việc cho thành viên (bot báo vào nhóm Telegram), đánh dấu xong / hủy |
| ⚙️ Cài đặt | Giờ tóm tắt buổi sáng, giờ yên lặng, tài khoản đã liên kết, đăng xuất |

- Dùng được trên **điện thoại** (thanh tab dưới cùng) và máy tính, có **giao diện sáng/tối**.
- **Telegram Mini App:** khi `APP_BASE_URL` là `https://…`, bot tự gắn nút menu **"📱 Mở app"** — mở dashboard ngay trong Telegram, tự đăng nhập (kiểm tra chữ ký `initData` của Telegram).
- Bảo mật: token đăng nhập nằm sau dấu `#` (không bị ghi vào log server), DB chỉ lưu **mã băm** của token; mọi API kiểm tra quyền theo người dùng (không xem/sửa được dữ liệu người khác, nhóm mình không ở).
- Code giao diện: `frontend/` (React 19 + Vite + TypeScript). `mvn package` / `mvn spring-boot:run` tự build (tự tải Node riêng cho project). Sửa giao diện cho nhanh: chạy bot, rồi `cd frontend; npm run dev` → http://localhost:5173/app/ (tự nạp lại khi sửa code).

### Tự nhận diện thu nhập, chi tiêu và lịch nhắc

Trong chat riêng, bạn có thể nhắn ngay cả khi không đi chơi. Bot dùng VND và múi giờ của tài khoản, mã hóa tên chuyến cùng mô tả giao dịch. Số tiền, loại thu hoặc chi và ngày được lưu để tổng hợp. Chức năng này không cần AI. Nhắn `/chitieu` để xem ví dụ.

**Sổ nợ cá nhân** lưu số tiền bạn còn nợ từng người, tách riêng khỏi thu chi và chuyến đi. Tên người cho vay được mã hóa. Gửi mỗi người một tin, dùng cùng cách viết tên và dấu tiếng Việt khi cập nhật.

- `Tôi đang nợ anh Nam 2tr` lưu số dư 2.000.000 đ.
- `Tôi còn nợ anh Nam 500k` đề nghị thay số dư cũ bằng 500.000 đ. Nhắn `đồng ý` trong 5 phút để lưu.
- `Tôi nợ ai?` xem danh sách và tổng nợ. `Tôi nợ anh Nam bao nhiêu?` xem riêng một người.
- `Đã trả anh Nam 500k` trừ 500.000 đ khỏi số dư. `Vừa trả thêm 200k` tiếp tục với người vừa nhắc đến. `Vay thêm anh Nam 200k` tăng nợ.
- `Đã trả hết nợ anh Nam` yêu cầu xác nhận, sau đó đóng khoản nợ và giữ lịch sử. `Lịch sử nợ anh Nam` xem lại thay đổi. `Hoàn tác` có thể đảo lần trả cuối nếu chưa có thay đổi tiếp theo.
- `Tổng tiền ra hôm nay` gồm chi ròng sau hoàn tiền và phần trả gốc. Không ghi lại lần trả thành khoản chi khác. Các lệnh này chỉ ghi sổ, không chuyển tiền thật.
- Trên web, vào **Thu chi → Sổ nợ cá nhân** để thêm, trả một phần, trả hết, xem lịch sử hoặc hoàn tác. Danh sách nợ không phụ thuộc bộ lọc chuyến.

**Nối câu trong 15 phút**

- `Tôi nợ Nam 2tr` và `Nam nợ tôi 700k` tạo hai số dư riêng. `Nam trả tôi 300k` chỉ giảm khoản phải thu. `Công nợ` xem hai tổng. `Lịch sử phải thu Nam` xem các lần nhận lại.
- `Quay lại khoản nợ`, `quay lại phải thu`, `quay lại báo cáo` mở lại chủ đề còn hạn. Lệnh chờ ghi cũ không được khôi phục khi đổi chủ đề.
- `Nay đổ xăng 50` → `k` ghi 50.000 đ. Với “lít” hay “xị”, gửi lại đầy đủ số tiền khi được hỏi. `1tr rưỡi` tương ứng 1.500.000 đ. `2 chai nước` là số lượng.
- `Đặt ngân sách ăn uống 3tr tháng này` → `đồng ý` → `ngân sách ăn uống còn bao nhiêu?` → `nếu chi thêm 300k?`. Mô phỏng không ghi chi. `Bỏ hạn mức ăn uống` yêu cầu xác nhận.
- `Lần nào Grab cũng xếp Đi lại` → `đồng ý`. Xem bằng `quy tắc chi tiêu`, bỏ bằng `bỏ quy tắc #1`. Không đổi các giao dịch cũ.
- `/hieusai` thống kê những lý do bot cần hỏi lại trong 7 ngày, theo tài khoản. Bảng thống kê chỉ lưu loại, ngày và số lần.
- `Gắn khoản này vào chuyến Đà Nẵng`, `khoản này là hôm qua`, `khoản này là đi lại` sửa từng trường sau khi xác nhận.

- `50k` → `chi ăn sáng` xác định loại giao dịch khi chưa mở chuyến.
- `Đi Đà Nẵng hết 2tr` → `trong đó 800k khách sạn, 600k vé xe` → `đồng ý` → `còn lại là ăn uống` → `đồng ý`. Tổng vẫn là 2 triệu.
- `Tổng 200k gồm bánh 80k và sữa 120k` → `đồng ý` → `sửa sữa thành 100k` → `đổi tổng` → `đồng ý`. Tổng mới 180.000 đ.
- `Mua áo 500k` → `được hoàn 100k tiền áo` → `đồng ý`. Phần hoàn giảm chi vào ngày nhận lại. Chưa hỗ trợ hoàn từng phần của hóa đơn đã tách.
- `Tiền đi lại hôm nay hết bao nhiêu?` → `thế ăn uống?` → `còn hôm qua?`. Hỏi `tổng chi tháng này` rồi `so với tháng trước?` để đối chiếu cùng kỳ.
- Sửa danh sách chưa lưu bằng `sửa dòng 2 thành 30k`. Nút xác nhận trên bản nháp cũ sẽ hết hiệu lực.
- `Quên ngữ cảnh` bỏ lựa chọn và nháp riêng, không xóa lịch sử. Trong nhóm, `/doi_han mai 15h` đổi hạn việc bạn vừa giao trong 15 phút.
- Dùng `APP_FINANCE_READ_ONLY=true` để dừng ghi sổ tài chính hoặc `APP_FINANCE_WRITERS=12,34` để giới hạn người ghi theo ID nội bộ. Mặc định không giới hạn thêm ngoài phân quyền tài khoản.

Một khoản rõ ràng được ghi ngay. Để gửi nhiều khoản, xuống dòng hoặc dùng “và” giữa các khoản có số tiền riêng. Ví dụ

```text
trưa 15/12 tôi ăn hết 65k
tối 15/12 ăn hết 50k và mua tương ớt hết 18k
trưa 16/12 ăn hết 20k
```

Mỗi khoản không có ngày riêng dùng ngày ghi gần nhất trong tin, mặc định hôm nay. Bot cho xem trước tối đa 20 khoản rồi chờ xác nhận trong 5 phút. Nếu sổ đã có khoản cùng ngày, số tiền, loại thu/chi và phạm vi chuyến, bot đánh dấu có thể trùng. Chọn **Chỉ lưu khoản mới** nếu đó là khoản cũ, hoặc **Lưu cả** nếu là giao dịch khác. Hỏi `hôm nay ăn bao nhiêu rồi` để xem tổng tiền ăn uống hoặc `hôm nay tiêu bao nhiêu` để xem tất cả chi phí.

| Tin nhắn | Bot xử lý |
|---|---|
| `Trưa nay mình ăn mì Indo 20k nhé` | Ghi chi 20.000 đ nếu đã đến buổi trưa |
| `ăn trưa ngày 16/12 50k` | Ghi 50.000 đ ngày 16/12 theo năm hiện tại, không tạo lịch |
| `ăn trưa ngày 16/12 hết bao nhiêu?` | Chỉ cộng các khoản có mô tả ăn trưa, bữa trưa hoặc cơm trưa trong ngày đó |
| `Hôm qua đổ xăng 50k` | Ghi chi 50.000 đ cho hôm qua |
| `Vừa được mẹ cho 500k`, `Lương về 12tr` | Ghi khoản thu, tách khỏi các khoản chi |
| `Mai 8h nhắc mua đồ 100k` | Đặt lịch, chưa ghi tiền |
| `Tổng thu tháng này`, `tổng chi tháng này` | Xem riêng từng loại |
| `Thu chi hôm nay`, `còn bao nhiêu tiền?` | Xem tổng thu, tổng chi và chênh lệch trong phạm vi báo cáo. Không gồm số dư ban đầu |

Nếu chỉ có số tiền, nhắn `+50k` để ghi thu hoặc `-50k` để ghi chi. Khi đang mở chuyến, số tiền không có dấu vẫn được tính là chi. Các khoản thu trong chuyến được gắn với chuyến nhưng không làm giảm tổng chi. Muốn xem cả khoản thu, nhắn `thu chi chuyến này`. Các khoản đã ghi trước bản cập nhật vẫn là khoản chi.

### Theo dõi chuyến đi và xem lại giao dịch

| Nhắn cho bot | Kết quả |
|---|---|
| `Bắt đầu chuyến Đà Lạt` | Tạo hoặc mở lại chuyến cùng tên. Mỗi người có một chuyến đang mở |
| `ăn sáng 35k`, `120.000đ taxi`, `1,2tr khách sạn` | Gửi thành ba tin, tổng cộng 1.355.000 đ |
| `50k` | Ghi 50.000 đ vào chuyến đang mở, mô tả “Chi khác” |
| `hôm qua 25k cà phê` | Ghi khoản chi vào ngày hôm qua |
| `hôm nay tôi tiêu bao nhiêu?`, `tổng chi 15/12/2026` | Xem tổng và các khoản trong ngày |
| `tổng chi tháng này`, `tổng chi tháng 12/2026` | Xem tổng tháng và số tiền từng ngày |
| `từ 15/12/2026 đến 16/12/2026 tôi đã thu chi` | Cộng cả ngày đầu và ngày cuối, hiển thị thu và chi theo ngày có giao dịch |
| `chi tiết thu chi 15/12 - 16/12` | Xem từng khoản trong khoảng ngày của năm hiện tại |
| `thu chi từ hôm qua đến hôm nay` | Xem hai ngày gần nhất theo múi giờ tài khoản |
| `tổng hợp theo ngày`, `tổng hợp theo tháng` | Xem các kỳ có khoản chi |
| `sửa khoản #12 45k`, `xóa khoản #12` | Đổi số tiền hoặc yêu cầu xóa có xác nhận. Mã khoản nằm trong tin xác nhận ghi tiền |
| `kết thúc chuyến` | Xem tổng chuyến và dừng ghi vào chuyến đó |
| `danh sách chuyến`, `tổng chi chuyến #1`, `mở chuyến #1` | Tìm, xem hoặc mở lại chuyến cũ |
| `ăn sáng 30k` | Khi không mở chuyến, ghi vào chi tiêu cá nhân |
| `tổng chi tất cả tháng này` | Cộng chi tiêu cá nhân và mọi chuyến |

Nếu khoảng ngày đi qua năm mới, ghi đủ năm ở cả hai mốc, ví dụ `thu chi từ 31/12/2026 đến 01/01/2027`.

Khi có chuyến đang mở, báo cáo mặc định chỉ tính chuyến đó. Khi không có chuyến đang mở, báo cáo mặc định tính tất cả. Sau khi xem báo cáo, có thể hỏi nối tiếp `còn hôm qua?` hoặc `tháng này thì sao?` trong 15 phút để giữ phạm vi vừa xem. Việc xem chuyến cũ không đổi chuyến đang ghi. Ngữ cảnh hỏi tiếp là tạm thời, còn chuyến đang mở và lịch sử vẫn lưu khi tắt máy.

Bot chỉ ghi những khoản bạn gửi. Gửi lại cùng một khoản hai lần sẽ ghi hai lần. Số không kèm đơn vị được hiểu là đồng, nên gửi `50k` nếu muốn ghi 50.000 đồng. Dùng tên khác nếu muốn tách hai lần đi cùng địa điểm.

### Dạy bot cách nói riêng

Trong chat riêng, nhắn `/hoc` để xem hướng dẫn hoặc gửi một ví dụ rồi bấm **Học cách này** trong 5 phút. Bot chỉ lưu mẫu. Lần tiếp theo bạn nhắn câu đã dạy, bot mới áp dụng nghĩa mới. Nếu có nút **Dạy câu này** bên dưới câu bot chưa hiểu, bấm nút rồi gửi cách diễn đạt đúng. Nhắn `hủy` để dừng.

| Ví dụ dạy bot | Dùng thử | Kết quả dự kiến |
|---|---|---|
| `học: đi gym = nhắc tôi mỗi tối 7h tập gym` | `/thu di gym` | Xem trước lịch lặp lúc 19h |
| `học: đỗ xe {x} = ghi: xe mình để ở {x}` | `đỗ xe B2` | Lưu “xe mình để ở B2” |
| `học: xe đâu = tìm xe` | `xe đâu` | Tìm ghi chú về xe |

- Dùng `/thu` kèm câu để thử mà không tạo dữ liệu. Xem `/dahoc`, `/dahoc 2` để sang trang. Dạy lại cùng câu để cập nhật. Gửi `/quen 12` rồi xác nhận để bỏ mẫu #12 và giữ nguyên dữ liệu đã tạo.
- Bot so khớp không phân biệt dấu và hoa thường. Ưu tiên câu trùng hoàn toàn, sau đó đến mẫu có phần đầu dài nhất. Đặt một `{x}` cuối câu đầu và một `{x}` trong câu đích để chèn phần còn lại. Mỗi lần chỉ áp dụng một mẫu. Thời gian tương đối tính khi dùng.
- Đây là quy tắc cá nhân, hoạt động khi tắt AI. Mẫu được mã hóa trong bảng `chat_lesson`, dùng chung với các kênh đã liên kết cùng người dùng. Tối đa 100 mẫu mỗi người. Tránh nhập mật khẩu, mã xác thực hay thông tin nhạy cảm làm ví dụ.

Trong Telegram, nhắn `/dangnhap` hoặc `/login`. Khi chạy trên localhost, bấm **Sao chép liên kết** rồi dán vào thanh địa chỉ trình duyệt trên chính máy chạy bot. Với tên miền HTTPS, bấm **Mở dashboard**. Mỗi liên kết chỉ dùng một lần trong 10 phút. Xin liên kết mới sẽ thu hồi liên kết cũ chưa dùng.

### Nút thao tác trong Telegram

Trong chat riêng, mỗi tin xác nhận lưu và mỗi kết quả tra cứu ghi chú hoặc lịch nhắc đều có **✏️ Sửa** và **🗑️ Xóa**. Bấm Sửa rồi gửi nội dung mới, giờ mới hoặc chú thích ảnh mới. Bấm Xóa để xem yêu cầu xác nhận. Các nút gắn với chính mục đó, kể cả khi thứ tự danh sách đã thay đổi.

Danh sách `/ghichu` và `/list` hiển thị 5 mục mỗi lượt. Bấm **Xem thêm** dưới mục cuối để tiếp tục. Nếu tin cũ chưa có nút, mở lại danh sách hoặc tìm bằng `/tim`.

### Sửa theo tin nhắn trước

Trong chat riêng, bot nhớ mã mục vừa lưu, vừa tìm theo từ khóa hoặc lời nhắc vừa tạo trong tối đa 30 phút. Chuyển chủ đề có thể xóa ngữ cảnh tạm. Tham chiếu ghi chú, lịch, việc nhóm, báo cáo và nháp tài chính còn hạn được lưu trong cơ sở dữ liệu qua lần khởi động lại. Dữ liệu đã lưu vẫn còn.

| Vừa nhắn | Nhắn tiếp | Kết quả |
|---|---|---|
| `xe mình để tầng B2` | `sửa lại thành B3` | Cập nhật cùng ghi chú thành “xe mình để tầng B3” |
| `sđt Lan là 0900000000` | `sửa lại` rồi gửi `0900000001` | Giữ tên Lan, thay số điện thoại |
| Gửi ảnh | `sửa lại thành vé tàu` | Đổi chú thích, giữ ảnh |
| `nhắc tôi mai 8h họp nhóm` | `đổi sang 14h` | Giữ ngày mai và nội dung họp nhóm |

Khi bot hỏi giá trị mới, trả lời trong 5 phút hoặc nhắn `hủy`. Nếu có nhiều ghi chú, nhắn `sửa lại`, chọn mã như `#12` trong danh sách rồi gửi nội dung mới. Có thể nhắn thẳng `sửa #12 thành …` khi vừa xem danh sách. Để thay toàn bộ câu thay vì chỉ đổi giá trị, dùng `sửa lại toàn bộ …`.

### Xóa theo tin nhắn trước

Trong chat riêng, nhắn `xóa đi`, `xóa cái vừa lưu` hoặc `xoa di` sau khi lưu, tìm hoặc sửa ghi chú, ảnh hay vừa đặt lịch. Bot hỏi lại kèm mã mục. Nếu có nhiều ghi chú, chọn một mã như `#12` rồi chờ câu hỏi xác nhận.

- Bấm **🗑️ Xác nhận xóa** hoặc **❌ Hủy** trong 5 phút. Bạn cũng có thể nhắn `xác nhận xóa` hoặc `hủy`. Chuyển chủ đề sẽ hủy yêu cầu đang chờ.
- Xóa ảnh sẽ xóa cả chú thích và bản sao lưu trong bot. Với lịch lặp, xác nhận sẽ hủy cả lịch lặp.
- `/xoa 2`, `/xoa 1 3` và `/xoaghichu 5` cũng hiện hai nút này. Mỗi yêu cầu chỉ dùng được một lần. Nếu có lịch đã thay đổi trong lúc chờ, bot sẽ giữ nguyên toàn bộ nhóm lịch đã chọn.

### 🧠 Trợ lý cá nhân (ghi chú + ảnh)

Trong chat riêng Telegram, bạn có thể gửi ảnh trực tiếp hoặc đính kèm tệp PNG, JPG, WebP, GIF. Thêm chú thích để dễ tìm bằng `/tim`. Nhắn `ảnh đó` hoặc `gửi lại ảnh gần nhất` để nhận lại ảnh đã lưu gần nhất của bạn, kể cả khi AI đang tắt.
| Nhắn | Kết quả |
|---|---|
| `ghi: mật khẩu wifi nhà Nam là 12345678` (hoặc `lưu: …`, `/ghi …`) | Lưu ghi chú chữ |
| Gửi **ảnh** (kèm chú thích càng tốt, vd "cccd của mình") | Lưu ảnh; có AI thì bot đọc luôn chữ trong ảnh |
| `pass wifi nhà Nam là gì?` · `gửi lại ảnh cccd` · `tiền điện tháng 11 bao nhiêu?` | Bot trả lời **chỉ dựa trên những gì bạn đã lưu**, gửi kèm ảnh khi cần |
| `/ghichu` · `/tim wifi` · `/hoi …` · `/xoaghichu 5` | Xem · tìm từ khóa · hỏi · xóa vĩnh viễn |

- **Không có AI:** vẫn lưu chữ/ảnh, tìm theo từ khóa (không phân biệt dấu), gửi lại ảnh.
- **Có AI (Claude):** đọc chữ trong ảnh, hiểu câu hỏi tự nhiên, nhớ 3 lượt hỏi gần nhất, biết cả lịch nhắc và việc nhóm của bạn.
- Câu kết thúc bằng `?` hoặc có cụm hỏi ("mấy giờ", "ở đâu", "là gì", "gửi lại"…) được coi là **câu hỏi**, không tạo nhắc. Câu bắt đầu bằng "nhắc…" luôn là tạo nhắc.
- 🔐 Nội dung ghi chú và ảnh sao lưu được **mã hóa AES-256-GCM**. Khi hỏi AI, nội dung liên quan được gửi tới Anthropic để xử lý — **đừng lưu mật khẩu ngân hàng, mã OTP, mã PIN**.

**Bật AI:** trong `.env` đặt `AI_ENABLED=true` và `ANTHROPIC_API_KEY=…` (tạo tại console.anthropic.com), hoặc trên máy cá nhân chạy `ant auth login` rồi để trống key. Khởi động lại bot.
Model mặc định `claude-opus-5-5`; muốn rẻ hơn nhiều thì đặt `AI_MODEL=claude-haiku-5-5`. Bot bật sẵn *fallbacks* phía server (model chính từ chối thì API tự chuyển model phù hợp) với các model hỗ trợ.

### Chế độ nhóm (Telegram)
Thêm bot vào nhóm Telegram, rồi trong nhóm:

| Lệnh | Kết quả |
|---|---|
| `/giao @nam làm slide thứ 5 20h` | Giao việc cho Nam, hạn 20:00 thứ Năm. Nam được nhắc trước 1 ngày và 2 giờ |
| `/giao viết báo cáo mai 9h` | Tự nhận việc |
| `/tiendo` | Tiến độ nhóm: ✅ xong / ⏳ đang làm / 🔴 trễ |
| `/xong 12` · `/huyviec 12` | Xong / hủy việc #12 (người được giao, người giao, trưởng nhóm) |
| `/web` | Link trang web xem tiến độ (hết hạn sau 7 ngày) |

- Ai **chưa nhắn riêng** với bot thì được nhắc **ngay trong nhóm** (gọi `@tên`). Nhắn `/start` riêng với bot để nhận nhắc riêng.
- Việc quá hạn → bot báo vào nhóm và nhắn riêng người được giao (1 lần).
- **Tối Chủ nhật 20:00** → bot gửi tổng kết tuần: số việc xong, còn lại, ai đóng góp nhiều.
- Để giao bằng `@username`, người đó cần gõ một lệnh bất kỳ trong nhóm trước (để bot biết họ). Người không có username: gõ `@` rồi chọn tên trong danh sách gợi ý của Telegram.

---

## 3. Chạy test

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25"; mvn test
```
- `VietnameseTimeParserTest`: hơn 120 câu tiếng Việt. **Gặp câu bot hiểu sai? Thêm 1 dòng vào bảng trong file này.**
- `BotFlowTest`: cả luồng từ lúc nhắn tin → gửi nhắc → bấm nút → giờ yên lặng → lỗi mạng → server tắt đột ngột.

Chạy `BotFlowTest` với **PostgreSQL thật** (cần Docker):
```powershell
docker run -d --name bnv-pg-test -e POSTGRES_PASSWORD=testpass -e POSTGRES_USER=botuser -e POSTGRES_DB=botnhacviec -p 55432:5432 postgres:17
```
```powershell
$env:TEST_DB_URL="jdbc:postgresql://localhost:55432/botnhacviec"; $env:TEST_DB_USER="botuser"; $env:TEST_DB_PASSWORD="testpass"; mvn test -Dtest=BotFlowTest
```

---

## 4. Đưa lên server (VPS + domain)

Cần: VPS Ubuntu (2GB RAM), domain trỏ về IP VPS (vd `bot.tenmien.com`), Docker. Chi tiết: `../02-HUONG-DAN-CAU-HINH.md` mục 4–5.

1. Copy thư mục `reminder-bot` lên VPS, tạo `.env`:
   ```dotenv
   APP_BASE_URL=https://bot.tenmien.com
   BOT_DOMAIN=bot.tenmien.com
   DB_USER=botuser
   DB_PASSWORD=mat_khau_that_manh
   NOTES_ENCRYPTION_KEY=thay_bang_khoa_32_byte_base64
   APP_ADMIN_TELEGRAM_IDS=
   APP_MESSAGES_PER_MINUTE=30
   APP_PHOTO_QUOTA_BYTES=52428800
   TELEGRAM_BOT_TOKEN=...
   TELEGRAM_BOT_USERNAME=...
   TELEGRAM_MODE=webhook
   TELEGRAM_WEBHOOK_SECRET=chuoi_ngau_nhien_toi_thieu_16_ky_tu
   ```
2. Thay hết giá trị minh họa, dùng khóa đã lưu khi phục hồi hoặc tạo khóa cho kho mới bằng `openssl rand -base64 32`. Dừng bot đang dùng chung token trên máy cá nhân trước khi bật webhook. Chạy trên VPS:
   ```bash
   docker compose up -d --build
   docker compose logs -f app
   ```
   App **tự đăng ký webhook** với Telegram (`https://bot.tenmien.com/webhook/telegram`). Caddy tự lấy chứng chỉ HTTPS.
3. Kiểm tra `docker compose logs --tail=60 backup` và thực hiện bước thử khôi phục trong [DEPLOY.md](DEPLOY.md).

Không có domain? Dùng `TELEGRAM_MODE=polling` và chỉ chạy `docker compose up -d --build db app`.

### Bật Zalo OA (cần domain HTTPS)
1. Làm theo `../02-HUONG-DAN-CAU-HINH.md` mục 3.B: tạo OA, tạo App, liên kết OA, xác minh domain.
2. Trong cấu hình App Zalo:
   - Callback URL (OAuth): `https://bot.tenmien.com/zalo/oauth/callback`
   - Webhook URL: `https://bot.tenmien.com/webhook/zalo`, bật sự kiện *người dùng gửi tin nhắn văn bản* và *quan tâm OA*
3. Thêm vào `.env`: `ZALO_ENABLED=true`, `ZALO_APP_ID`, `ZALO_APP_SECRET`, `ZALO_OA_SECRET_KEY`, `APP_ADMIN_KEY` (≥ 16 ký tự ngẫu nhiên). Khởi động lại app.
4. **Kết nối OA một lần:** mở trình duyệt vào `https://bot.tenmien.com/zalo/oauth/start?key=<APP_ADMIN_KEY>` → đăng nhập Zalo → chọn OA → đồng ý. Trang báo "✅ Đã kết nối Zalo OA" là xong.
5. App tự làm mới token mỗi 30 phút. Nếu log báo "làm mới token thất bại" kéo dài thì làm lại bước 4.

> ⚠️ Zalo chỉ cho OA nhắn tư vấn trong một khoảng thời gian sau lần cuối người dùng tương tác (`ZALO_MESSAGING_WINDOW`, mặc định 7 ngày; **kiểm tra lại chính sách Zalo hiện hành**). Ngoài khoảng đó bot sẽ thử nhắc qua kênh khác đã liên kết (`/lienket`).

---

## 5. Cấu trúc code

```
src/main/java/vn/botnhacviec
├── parser/        Đọc câu tiếng Việt → thời gian (VietnameseTimeParser, Recurrence)
├── reminder/      Nhắc việc: entity, repository, ReminderService (tạo/xóa/sửa/hoãn)
├── scheduler/     ReminderScheduler (quét 30s, SKIP LOCKED), DeliveryService, DailyDigestJob
├── conversation/  ConversationService (xử lý lệnh, tin nhắn, nút bấm), Replies (câu chữ của bot)
├── channel/       Lớp chung cho mọi nền tảng (ChannelAdapter, IncomingMessage, OutgoingMessage)
│   ├── telegram/  Gọi Telegram Bot API, long polling, webhook, nhóm
│   └── zalo/      Zalo OA: gửi tin, webhook (kiểm tra chữ ký), OAuth v4 + PKCE, tự làm mới token
├── team/          Chế độ nhóm: TeamService (giao việc, tiến độ), link chia sẻ, trang /p/{token}
├── assistant/     Trợ lý cá nhân: NoteService (lưu/tìm, mã hóa), AssistantService, AnthropicClaudeClient (SDK Claude)
├── web/           Dashboard: đăng nhập (link từ bot / Telegram Mini App), AppApiController (/api/app/**), DashboardService
frontend/          Giao diện React (Vite + TypeScript) → build vào static/app
├── user/          Người dùng, workspace, tài khoản theo nền tảng
├── config/        AppProperties (đọc cấu hình), lịch chạy định kỳ
└── common/        Thời gian (TimeProvider), định dạng ngày giờ tiếng Việt
src/main/resources/db/migration   Flyway: V1__init.sql (không sửa file đã chạy; thêm V2, V3…)
```

**Thêm nền tảng mới (Zalo, Messenger):** viết một lớp cài đặt `ChannelAdapter` + controller nhận webhook,
chuyển tin về `IncomingMessage` rồi gọi `ConversationService.handle(...)`. Không phải sửa phần lõi.

### Một số quyết định thiết kế
- **Mọi giờ lưu dạng UTC** trong DB; chỉ đổi sang giờ người dùng khi đọc câu và hiển thị.
- **Không giữ lịch trong RAM**: scheduler đọc DB mỗi 30 giây → khởi động lại server không mất nhắc; nhắc bị kẹt quá 5 phút được tự trả về hàng đợi.
- **Không gửi trùng** khi chạy nhiều server: `SELECT … FOR UPDATE SKIP LOCKED`.
- Gọi Telegram API trực tiếp bằng `RestClient` (không dùng thư viện ngoài) và **che token** trong mọi log lỗi.
- Webhook kiểm tra `secret_token`, sai trả 403.

---

## 6. Biến môi trường

| Biến | Mặc định | Ý nghĩa |
|---|---|---|
| `TELEGRAM_BOT_TOKEN` | (trống) | Token từ BotFather. Trống → bot Telegram không chạy |
| `TELEGRAM_MODE` | `polling` (dev) / `webhook` (prod) | Cách nhận tin |
| `TELEGRAM_WEBHOOK_SECRET` | | Bắt buộc khi webhook, 16–256 ký tự `A-Z a-z 0-9 _ -` |
| `APP_BASE_URL` | `http://localhost:8080` | URL công khai, phải `https://` khi webhook |
| `BOT_DOMAIN` | | Domain cho Caddy (docker compose) |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | H2 khi dev | Kết nối PostgreSQL (prod) |
| `BILLING_ENFORCE_LIMITS` | `false` | `true` = áp giới hạn gói Free (5 nhắc chờ, 1 nhắc lặp) |
| `APP_ADMIN_KEY` | | Khóa mở trang kết nối Zalo OA (≥ 16 ký tự) |
| `ZALO_ENABLED`, `ZALO_APP_ID`, `ZALO_APP_SECRET`, `ZALO_OA_SECRET_KEY` | tắt | Bật Zalo OA |
| `ZALO_MESSAGING_WINDOW` | `7d` | Khung được nhắn tư vấn sau lần cuối người dùng nhắn |
| `NOTES_ENCRYPTION_KEY` | tự tạo `data/notes.key` (máy cá nhân) | Khóa mã hóa ghi chú, base64 32 byte (`openssl rand -base64 32`). **Bắt buộc trên server. Mất khóa = mất ghi chú** |
| `AI_ENABLED` | `false` | Bật trợ lý AI |
| `ANTHROPIC_API_KEY` | | Key Claude API (để trống nếu dùng `ant auth login`) |
| `AI_MODEL` · `AI_EFFORT` | `claude-opus-5-5` · `medium` | Model và mức suy nghĩ (`low`/`medium`/`high`) |
| `APP_DATA_DIR` | `./data` | Nơi lưu ảnh sao lưu (đã mã hóa) và file khóa |
| `SPRING_PROFILES_ACTIVE` | `dev` | `prod` trên server |
