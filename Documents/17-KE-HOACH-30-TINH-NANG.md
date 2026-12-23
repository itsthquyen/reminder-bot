# 17 · Kế hoạch 30 tính năng

> Lập ngày 23/12/2026. Làm sau khi xong [kế hoạch refactor](16-KE-HOACH-REFACTOR.md), để tính năng mới nằm đúng cấu trúc `service` + `impl` + `constants` ngay từ đầu.
> Cột "Hiện có" là kết quả hỏi thử bot thật và đọc code ngày 23/12/2026.

## 0. Tiến độ, 23/12/2026

Cả 30 tính năng đã có code và test. **Đã lên GitHub (nhánh `develop`) và đang chạy trên VPS từ 14:01 ngày 23/12/2026.** Điểm hiểu câu của từng món ở [file 18, mục 0](18-KE-HOACH-TRAIN-30-TINH-NANG.md).

**Đang tắt, chờ bạn quyết**

| Món | Đang chạy được gì | Cần gì để bật đủ |
|---|---|---|
| 14 Ngân hàng | Nhận tin SePay giả lập, kiểm chữ ký, hỏi rồi mới ghi | Bạn đăng ký SePay, đặt `BANK_FEED_ENABLED=true` |
| 22 Giá vàng | Tỷ giá Vietcombank | Khóa miễn phí của VNAppMob ở `GOLD_PRICE_KEY` |
| 24, 25, 30 AI | Trích câu chính, soạn tin theo mẫu, đoán câu vòng vo rồi hỏi lại | Quyết định dùng AI trả phí và mức chi mỗi tháng |
| 29 Giọng nói | Toàn bộ phần đọc số, cài đặt, chọn lúc nào thì nói | Tải giọng đọc khoảng 63 MB, đặt `VOICE_REPLY_ENABLED=true` |

**Làm khác kế hoạch**

- **Bình chọn dùng nút bấm**, không dùng bình chọn sẵn có của Telegram, để Zalo cũng chạy được.
- **Ví chung dùng bảng riêng**, tách hẳn khỏi thu chi cá nhân, để không lộ khoản riêng. Chưa xuất Excel được cho ví chung.
- **Sao kê duyệt trong khung chat**, chưa có trang duyệt trên web.
- **Giá xăng chưa có**, vì chưa tìm được nguồn cho phép lấy tự động.
- **Lịch điện thoại chỉ một chiều:** điện thoại đọc lịch từ bot.

**Chưa kiểm được trên máy này**

- Telegram, Zalo và điện thoại thật; ứng dụng ngân hàng quét mã QR; file sao kê thật; SePay, AI và giọng đọc thật.
- Cơ sở dữ liệu PostgreSQL, vì máy này chỉ có H2. Các file V28 đến V36 đã chạy xong trên PostgreSQL ở VPS ngày 23/12/2026. **Lần sau có file mới thì chạy thử trên một bản sao trước khi đưa lên.**

**Dữ liệu cá nhân:** mọi bảng mới đều tải về được, xóa sạch khi xóa tài khoản và đi theo khi gộp Telegram với Zalo. `PersonalDataCoverageTest` báo lỗi nếu sau này có bảng mới bị quên. Trong ví chung và quỹ nhóm, số tiền được giữ cho người còn lại, tên người đã xóa được thay đi.

## 1. Thứ tự làm

| Đợt | Tính năng | Vì sao xếp ở đây |
|---|---|---|
| **A · Dùng hằng ngày** | 1 Nhắc dai · 18 Đi chợ · 7 Báo tiền · 10 Tiêu được bao nhiêu · 11 Chi bất thường · 15 Thuốc · 8 Mã QR | Miễn phí, tự làm được trọn vẹn |
| **B · Lịch và thời tiết** | 2 Thời khóa biểu · 3 Nhắc theo thời tiết · 23 Sắp mưa · 5 Xe cộ · 6 Đếm giờ tập trung | Dùng lại bộ nhắc của đợt A |
| **C · Tiện tay** | 4 Lịch điện thoại · 28 Cài web như ứng dụng · 22 Giá vàng, tỷ giá · 20 Chỗ để đồ | Phần lớn chỉ đọc dữ liệu có sẵn |
| **D · Sổ tiền sâu** | 9 Nhập sao kê · 13 Tiền trọ | Cần file mẫu của bạn |
| **E · Sức khỏe, học** | 16 Chỉ số · 17 Nhật ký · 21 Thẻ ôn bài | Độc lập, đổi thứ tự được |
| **F · Dùng chung** | 26 Bình chọn · 27 Quỹ nhóm · 19 Danh sách chung · 12 Ví chung | Ví chung đụng tới quyền xem tiền, rủi ro cao nhất |
| **G · Cần phí hoặc bên ngoài** | 29 Giọng nói · 25 Soạn tin · 24 Tóm tắt link · 30 AI · 14 Ngân hàng | Chờ bạn quyết ở mục 5 |

**Cỡ việc:** 🟢 nhỏ, 🟡 vừa, 🔴 lớn.

## 2. Quy tắc chung cho cả 30 món

Một tính năng chỉ được coi là xong khi đủ các mục sau:

1. **Đúng cấu trúc:** interface ở `service`, code ở `service/impl`, SQL ở `repository/impl`, chữ và số ở `constants`. `CodeRulesTest` không báo lỗi mới.
2. **Nối vào chuỗi xử lý** bằng một `MessageHandler`, không sửa bộ xử lý khác.
3. **Không ghi khi chưa chắc.** Thiếu thông tin thì đưa lựa chọn để bấm.
4. **Đạt điểm trên bộ 1.100 đoạn hội thoại** của tính năng đó, theo [kế hoạch train 18](18-KE-HOACH-TRAIN-30-TINH-NANG.md). Số lần ghi sai phải bằng 0.
5. **Chạy được trên Telegram và Zalo.** Zalo không có nút thì trả lời bằng số.
6. **Xem, sửa, xóa được**, có trong file xuất dữ liệu và bị xóa khi xóa tài khoản.
7. **Nội dung riêng được mã hóa**, trang quyền riêng tư cập nhật cùng lúc.
8. **Bảng mới chạy trên cả H2 và PostgreSQL.**
9. **Có công tắc** trong `app.features.*`, để tắt riêng một món khi gặp lỗi.

## 3. Chi tiết

### Đợt A · Dùng hằng ngày

#### 1. Nhắc dai 🟡

- **Hiện có:** gửi một lần, có nút Xong, 10 phút, 1 tiếng, Mai.
- **Bạn nhắn:** "nhắc dai uống thuốc 8h tối", "việc này quan trọng, nhắc tới khi xong", "thôi đừng nhắc dai nữa".
- **Hướng làm:**
  - `ReminderNagService` và `ReminderNagServiceImpl` trong module `reminder`, chạy bằng `job/ReminderNagJob`.
  - Lời nhắc lặp lại chuyển sang buổi kế tiếp ngay khi gửi, nên phải lưu lần nhắc dai ở bảng riêng.
  - Sau khi gửi lời nhắc, tạo một dòng nhắc dai. Bấm "Xong", "Hủy" hoặc trả lời "xong rồi" thì dừng.
  - Thêm nút "🔔 Nhắc tới khi xong" dưới tin xác nhận đặt lịch.
- **Bảng:** `reminder_nag(reminder_id, occurrence_at, next_at, sent_count, status)`.
- **Hằng số:** `NAG_INTERVAL` 10 phút, `NAG_MAX_TIMES` 6 lần, chỉnh được trong cấu hình.
- **Lưu ý:** tôn trọng giờ yên lặng. Hết 6 lần thì báo một câu rồi dừng. Không áp dụng cho việc giao trong nhóm.
- **Xong khi:** tắt bot giữa chừng rồi bật lại vẫn nhắc đúng, không gửi trùng; bấm Xong là im; lịch ngày mai không bị ảnh hưởng.

#### 18. Danh sách đi chợ 🟡

- **Hiện có:** chưa có. "Thêm trứng, sữa vào danh sách đi chợ" bot chưa hiểu.
- **Bạn nhắn:** "cần mua trứng, sữa", "thêm 2kg gạo", "mua trứng rồi", "còn thiếu gì", "xóa danh sách".
- **Hướng làm:**
  - Module `shopping` với `ShoppingListService`.
  - Tin danh sách có mỗi món một nút, bấm là gạch và cập nhật ngay trên tin đó. Danh sách tích sẵn của Telegram bắt buộc có kết nối tài khoản Business, nên bot dùng nút thường.
  - Gạch hết thì hỏi "Hết bao nhiêu tiền?" để ghi một khoản chi.
- **Bảng:** `shopping_list`, `shopping_item(title_enc, quantity_text, checked_at, added_by)`.
- **Dễ nhầm:** "mua trứng 30k" là khoản chi; "mua trứng rồi" là gạch món; "nhắc mua trứng 5h" là lời nhắc.
- **Xong khi:** ba câu trên đi đúng ba hướng, hai người bấm cùng lúc không mất món.

#### 7. Tự báo hạn mức và tổng kết tuần 🟢

- **Hiện có:** đã báo từ mức 80% ngay khi bạn ghi khoản chi, và báo lại trong bản tin tối. **Lần trước mình nói phải tự hỏi mới biết là sai.**
- **Còn thiếu:** tổng kết tuần, lời cảnh báo nổi bật hơn, và không lặp lại cùng một cảnh báo.
- **Hướng làm:**
  - `WeeklyMoneyReportService` và `job/WeeklyMoneyReportJob`, gửi 20:00 Chủ nhật.
  - Nội dung: tổng chi, so với tuần trước, 3 nhóm chi nhiều nhất, khoản lớn nhất, hóa đơn sắp tới, nợ chưa thu.
  - Bảng ghi mốc đã báo, để mỗi hạn mức chỉ báo một lần ở 80% và một lần khi vượt.
- **Bảng:** `budget_alert_log(user_id, month_start, category, level)`; cột `weekly_report_at` ở `app_user`.
- **Xong khi:** một mốc không báo hai lần, tắt được bằng "tắt tổng kết tuần", số liệu khớp báo cáo trên web.

#### 10. "Hôm nay tiêu được bao nhiêu?" 🟢

- **Hiện có:** hạn mức đã tính sẵn "còn bao nhiêu mỗi ngày", nhưng hỏi câu này bot lại trả lời tổng đã chi.
- **Hướng làm:** thêm hàm `calculateDailyAllowance` vào `BudgetService`: hạn mức còn lại, trừ hóa đơn chưa đóng, chia số ngày còn lại.
- **Lưu ý:** chưa đặt hạn mức thì đưa nút 3 triệu, 5 triệu, tự nhập. Đã vượt thì nói thẳng là vượt, không báo số âm.
- **Xong khi:** đúng vào ngày cuối tháng, tháng 2 và khi đã vượt hạn mức.

#### 11. Báo chi bất thường 🟢

- **Hiện có:** so được tổng chi với cùng kỳ tháng trước, chưa so theo từng nhóm.
- **Hướng làm:** so chi từ đầu tháng của mỗi nhóm với trung bình cùng kỳ 3 tháng trước, đưa vào tổng kết tuần.
- **Hằng số:** `UNUSUAL_RATIO` 1,5 lần, `UNUSUAL_MIN_DIFFERENCE` 200.000 đ, `MIN_HISTORY_MONTHS` 2.
- **Lưu ý:** người mới dùng chưa đủ 2 tháng thì im lặng. Mỗi nhóm báo tối đa một lần mỗi tháng.
- **Xong khi:** một khoản lớn bình thường như tiền nhà hằng tháng không bị báo nhầm.

#### 15. Theo dõi thuốc 🟡

- **Hiện có:** "nhắc uống thuốc 8h sáng và 8h tối mỗi ngày" đã chạy đúng cả hai giờ. "Ngày 2 lần 8h và 20h" thì chưa hiểu.
- **Bạn nhắn:** "thuốc huyết áp ngày 2 viên, 8h và 20h, còn 30 viên", "uống rồi", "bỏ liều này", "còn bao nhiêu viên", "tuần này quên mấy liều".
- **Hướng làm:**
  - Module `medicine`, dùng lại lời nhắc nhiều giờ và bật sẵn nhắc dai.
  - Nút: Đã uống, Bỏ liều, 10 phút nữa. Bấm "Đã uống" thì trừ số viên.
  - Báo mua thêm khi số viên còn dưới 3 ngày dùng.
- **Bảng:** `medicine(name_enc, dose_enc, stock, per_dose, end_on, reminder_id)`, `medicine_dose_log(due_at, status, recorded_at)`.
- **Lưu ý:** bot không khuyên liều. Quên liều thì chỉ ghi nhận và nhắc hỏi bác sĩ hoặc dược sĩ.
- **Riêng tư:** tình trạng sức khỏe là [dữ liệu cá nhân nhạy cảm](https://thuvienphapluat.vn/hoi-dap-phap-luat/tinh-trang-suc-khoe-la-du-lieu-ca-nhan-nhay-cam-tu-nam-2026-dung-khong-138076906.html) từ năm 2026, nên hỏi đồng ý trước lần ghi đầu tiên.
- **Xong khi:** bấm "Đã uống" hai lần chỉ trừ một liều; hết đợt thuốc thì tự dừng.

#### 8. Mã QR chuyển khoản 🟡

- **Hiện có:** chưa có. Sổ nợ đã biết ai nợ bao nhiêu.
- **Bạn nhắn:** "tạo mã QR đòi Nam", "QR 200k tiền ăn", "lưu số tài khoản của mình".
- **Hướng làm:**
  - Module `bankqr`: `BankProfileService`, `TransferQrService`, `utils/VietQrPayloadBuilder`.
  - Tự tạo chuỗi mã theo chuẩn VietQR, tự vẽ ảnh bằng thư viện ZXing. Không gọi dịch vụ ngoài.
  - Danh sách ngân hàng và mã BIN để trong `resources/reference/banks.csv`.
- **Bảng:** `bank_profile(bank_bin, account_number_enc, account_name_enc)`.
- **Lưu ý:**
  - Bot chỉ tạo mã, không chuyển tiền và không biết Nam đã trả chưa.
  - Đổi số tài khoản phải xác nhận lại; trong chat chỉ hiện 4 số cuối.
  - Hai thư viện mình đọc [ghi khác nhau](https://packagist.org/packages/chinh/vietqr) về ô "mã dùng một lần" ([nguồn thứ hai](https://app.unpkg.com/napas-qr@1.0.4/files/README.md)), nên phải quét thử thật.
  - Bộ nối Zalo hiện chưa gửi được ảnh, nên trên Zalo bot gửi đường dẫn ảnh có hạn dùng.
- **Cần bạn:** quét thử bằng ít nhất 3 ứng dụng ngân hàng, xem đúng tên, số tiền, nội dung. Chưa cần bấm chuyển.

### Đợt B · Lịch và thời tiết

#### 2. Thời khóa biểu, ca làm 🟡

- **Hiện có:** "thứ 2-4-6 học Toán 7h phòng A2" bot đã hỏi đặt lặp hằng tuần. Chưa có ngày kết thúc, phòng học, xem theo tuần.
- **Bạn nhắn:** dán cả bảng nhiều dòng, "mai học gì", "nghỉ buổi Toán thứ 4 này", "học kỳ kết thúc 30/5".
- **Hướng làm:** module `timetable`, mỗi buổi gắn với một lời nhắc lặp có sẵn. Nghỉ một buổi dùng lại phần "đổi một lần" của lịch lặp. Dán nhiều dòng thì xem trước cả bảng rồi mới lưu.
- **Bảng:** `timetable_slot(title_enc, place_enc, day_of_week, start_time, end_time, valid_from, valid_to, reminder_id)`; thêm cột `repeat_until` ở `reminder`.
- **Hằng số:** nhắc trước 30 phút, đổi được theo từng người.
- **Xong khi:** hết học kỳ tự ngừng nhắc; ca xoay theo tuần chẵn lẻ chạy đúng qua năm mới.
- **Bước sau:** đọc thời khóa biểu từ ảnh, luôn cho xem trước.

#### 3. Nhắc theo thời tiết 🟡

- **Hiện có:** bot đang hiểu sai, đặt nhắc 8h dù trời có mưa hay không. Lỗi này sửa ở bước R0.
- **Bạn nhắn:** "mai mưa thì nhắc mang áo mưa", "ngày nào trên 37 độ thì nhắc uống nước".
- **Hướng làm:** `WeatherRuleService` trong module `daily`. Đến giờ kiểm tra thì xem dự báo, đúng điều kiện mới nhắc.
- **Bảng:** `weather_rule(condition, threshold, content_enc, on_date, repeat_daily, check_at)`.
- **Hằng số:** kiểm tra lúc 06:30, coi là mưa khi khả năng mưa từ 60%.
- **Lưu ý:** với câu chỉ dùng cho một ngày, trời không mưa thì vẫn báo "mai không mưa, mình không nhắc nhé". Không lấy được dự báo thì nói rõ.
- **Xong khi:** có test cho mưa, không mưa, nguồn lỗi và chưa đặt nơi ở.

#### 23. Cảnh báo sắp mưa 🟡

- **Bạn nhắn:** "mình đi làm 7h30, về 17h30, sắp mưa thì báo".
- **Hướng làm:** `RainAlertService` xem dự báo theo giờ trước mỗi lần bạn ra khỏi nhà. Gộp người dùng ở gần nhau để gọi nguồn ít hơn.
- **Hằng số:** báo trước 45 phút, tối đa 2 lần mỗi ngày.
- **Giới hạn nguồn:** Open-Meteo miễn phí cho mục đích [phi thương mại, dưới 10.000 lượt mỗi ngày](https://open-meteo.com/en/terms). Nếu bán bot thì phải mua gói hoặc đổi nguồn.
- **Xong khi:** không gọi nguồn khi không ai bật; cuối tuần không báo nếu bạn chỉ chọn ngày đi làm.

#### 5. Xe cộ 🟡

- **Hiện có:** "xe thay nhớt lúc 12000 km" bị ghi thành **khoản chi 12.000 đ**. Lỗi này sửa ở bước R0.
- **Bạn nhắn:** "thay nhớt ở 12.000 km, 2.000 km nữa thay tiếp", "xe đang 13.500 km", "đăng kiểm hết hạn 20/3/2027".
- **Hướng làm:** module `vehicle`. Việc theo ngày thì nhắc trước. Việc theo km thì bot hỏi số km mỗi tháng và ước ngày tới hạn. Khi bạn ghi "thay nhớt 120k", bot hỏi có đặt lại mốc không.
- **Bảng:** `vehicle`, `vehicle_service_plan(kind, due_on, due_km, every_months, every_km)`, `vehicle_odometer_log`.
- **Hằng số:** nhắc trước 14 ngày và 3 ngày. Chu kỳ do bạn nhập theo sổ xe, bot không tự đoán.
- **Xong khi:** nhà có hai xe thì bot hỏi xe nào; số km nhỏ hơn lần trước thì hỏi lại.

#### 6. Đếm giờ tập trung 🟢

- **Bạn nhắn:** "tập trung 25 phút học Anh", "4 hiệp", "dừng", "hôm nay tập trung được bao lâu".
- **Hướng làm:** module `pomodoro`, tránh từ `focus` vì code đang dùng từ đó cho ngữ cảnh. Dùng chung vòng quét của lời nhắc.
- **Bảng:** `pomodoro_session(title_enc, started_at, work_minutes, break_minutes, rounds, next_at, status)`.
- **Lưu ý:** vòng quét chạy 30 giây một lần, nên chuông có thể trễ tới 30 giây.
- **Xong khi:** mỗi người chỉ có một phiên đang chạy; bot khởi động lại không mất phiên.

### Đợt C · Tiện tay

#### 4. Nối lịch điện thoại 🟡

- **Hướng làm:**
  - **Bước 1:** nút "📅 Thêm vào lịch" gửi file `.ics` cho từng lời nhắc.
  - **Bước 2:** đường dẫn lịch riêng cho mỗi người, thêm một lần vào iPhone hoặc Google là tự cập nhật.
  - Module `calendarfeed`: `CalendarFeedService`, `utils/IcsWriter`. Lịch âm được đổi sẵn thành ngày dương trong 12 tháng tới.
- **Bảng:** `calendar_feed(token_hash, show_titles, revoked_at)`.
- **Lưu ý:**
  - Chỉ xem một chiều: sửa trên điện thoại không đổi trong bot.
  - iPhone chỉnh được chu kỳ cập nhật. Google không công bố chu kỳ, có [bài viết ước tính](https://usecarly.com/blog/google-calendar-ics-refresh-rate/) khoảng 8 đến 24 giờ. Vì vậy vẫn phải dựa vào bot để nhắc đúng giờ.
  - Ai có đường dẫn đều xem được, nên có nút đổi đường dẫn và lựa chọn chỉ hiện "Bận".
- **Xong khi:** lặp hằng tuần, hằng tháng, lịch âm và buổi đã hủy hiện đúng trên cả hai loại máy.
- **Cần bạn:** thử trên điện thoại của bạn.

#### 28. Cài web như ứng dụng 🟢

- **Hướng làm:** thêm `manifest.webmanifest`, biểu tượng và phần lưu tạm giao diện. **Không** lưu tạm dữ liệu tiền hay ghi chú trên máy.
- **Xong khi:** cài được trên Android và iPhone, mất mạng thì hiện màn báo mất mạng, bản mới không bị kẹt bản cũ.
- **Bước sau:** thông báo đẩy từ web.

#### 22. Giá vàng, tỷ giá, giá xăng 🟡

- **Bạn nhắn:** "giá vàng hôm nay", "tỷ giá đô", "thêm giá vàng vào bản tin sáng".
- **Hướng làm:** module `marketprice`, mỗi nguồn là một Impl của `MarketPriceSource`. Nhớ tạm 30 phút. Luôn ghi nguồn và giờ cập nhật.
- **Nguồn:**

| Loại | Tình trạng |
|---|---|
| Vàng SJC, DOJI | [VNAppMob](https://vapi-vnappmob.readthedocs.io/en/latest/gold.html) có API trả giá mua, bán. Chưa thấy API chính thức của SJC |
| Tỷ giá | [VNAppMob](https://vapi-vnappmob.readthedocs.io/en/latest/exchange_rate.v2.html) có tỷ giá Vietcombank, khóa mặc định hết hạn sau 15 ngày |
| Xăng | Chưa tìm được nguồn ổn định, để sau |

- **Lưu ý:** nguồn lỗi thì bỏ phần đó khỏi bản tin, không hiện giá cũ như giá mới. Bot chỉ báo giá, không khuyên mua bán.
- **Xong khi:** đọc kỹ điều khoản của nguồn, có test cho dữ liệu hỏng và giá bất thường.

#### 20. Nhớ chỗ để đồ 🟢

- **Hiện có:** **đã dùng được phần chính.** Lưu "hộ chiếu để ngăn kéo thứ hai" rồi hỏi "passport của mình ở đâu" bot tìm ra.
- **Còn thiếu:** đổi chỗ thì phải thay chỗ cũ, và thêm từ đồng nghĩa.
- **Hướng làm:**
  - "Hộ chiếu giờ để ở két" thì cập nhật ghi chú cũ sau khi hỏi lại, giữ chỗ cũ trong lịch sử.
  - Chuyển bảng từ đồng nghĩa trong `NoteVocabulary` sang `resources/reference/synonyms.csv` rồi bổ sung.
  - Chỉ thêm bộ tìm theo nghĩa chạy trên máy nếu đo thấy từ đồng nghĩa chưa đủ.
- **Xong khi:** 50 cặp câu lưu và hỏi khác từ, tìm đúng ít nhất 45.

### Đợt D · Sổ tiền sâu

#### 9. Nhập sao kê ngân hàng 🔴

- **Hướng làm:**
  - Module `bankstatement`: `StatementReader` có Impl cho Excel `.xlsx` và CSV, `StatementImportService`.
  - Nhận cột theo tên như "Ngày giao dịch", "Ghi nợ", "Ghi có", "Nội dung". Không nhận ra thì cho bạn chọn cột trên web và nhớ cho lần sau.
  - Hiện bảng xem trước trên web, gợi ý nhóm chi, bạn tích duyệt rồi mới ghi.
- **Bảng:** `statement_import(file_hash, imported_at)`, `statement_row(fingerprint, entry_id)`.
- **Hằng số:** tối đa 2.000 dòng, 5 MB mỗi file.
- **Lưu ý:** gửi lại cùng file không ghi trùng; khoản bạn đã nhắn tay thì đánh dấu "có thể trùng"; chuyển giữa hai ví của mình không tính là chi. Chặn file nén độc hại.
- **Cần bạn:** 2 đến 3 file sao kê thật, đã che tên và số tài khoản. Mình chưa tìm được tài liệu mô tả cột của từng ngân hàng.

#### 13. Tiền trọ 🟡

- **Hiện có:** "tiền trọ 3tr chia 3 người" đã tính được mỗi người 1 triệu.
- **Bạn nhắn:** "phòng 3tr, điện 3.500 một số, nước 100k một người", "điện tháng này 1.250", "chia tiền trọ".
- **Hướng làm:** module `rent`. Bạn nhập số điện mới, bot trừ số cũ, tính tổng và chia đầu người. Ghi nợ từng người bằng sổ nợ có sẵn, kèm mã QR của món 8.
- **Bảng:** `rent_room`, `rent_meter_reading`, `rent_bill`.
- **Lưu ý:** đơn giá do bạn nhập theo chủ trọ. Số mới nhỏ hơn số cũ thì hỏi lại. Tiền lẻ khi chia phải cộng đúng bằng tổng.
- **Xong khi:** có người vào ở giữa tháng vẫn chia đúng theo số ngày.

### Đợt E · Sức khỏe, học

#### 16. Cân nặng, huyết áp, nước uống 🟡

- **Bạn nhắn:** "cân nặng 65kg", "huyết áp 120/80", "uống 2 cốc nước", "cân nặng tháng này thế nào".
- **Hướng làm:** module `healthmetric`, enum `HealthMetricKind` giữ đơn vị và khoảng nhập hợp lệ. Biểu đồ dùng lại trang Biểu đồ trên web.
- **Bảng:** `health_metric(kind, value_enc, measured_at)`.
- **Lưu ý:** khoảng hợp lệ chỉ để bắt lỗi gõ, bot không chẩn đoán. Hỏi đồng ý trước như món 15.
- **Dễ nhầm:** "65k" là tiền, "65kg" là cân nặng, "120/80" không phải ngày.

#### 17. Nhật ký tối 🟢

- **Bạn nhắn:** "bật nhật ký 21h30", trả lời câu hỏi của bot, "tháng này mình viết gì".
- **Hướng làm:** module `journal`. Câu hỏi lấy từ `resources/reference/journal-prompts.txt`, 60 câu xoay vòng.
- **Bảng:** `journal_entry(entry_date, content_enc)`.
- **Lưu ý:** chỉ nhận câu trả lời trong 3 giờ sau khi hỏi. Nếu bạn nhắn một lệnh rõ như "ăn phở 50k" thì vẫn ghi chi, không nuốt vào nhật ký. Bỏ qua 7 tối liền thì bot tự ngừng hỏi và báo cách bật lại.

#### 21. Thẻ ôn bài 🟡

- **Bạn nhắn:** "thêm từ: apple = quả táo", dán nhiều dòng, "ôn bài", "hôm nay còn mấy thẻ".
- **Hướng làm:** module `flashcard`. Lịch ôn theo thuật toán SM-2 trong `utils/SpacedRepetitionCalculator`: nhớ tốt thì giãn ra, quên thì ôn lại sớm. Nút: Quên, Khó, Nhớ, Dễ.
- **Bảng:** `flashcard_deck`, `flashcard(front_enc, back_enc, due_on, interval_days, ease_percent, lapses)`.
- **Hằng số:** 10 thẻ mới mỗi ngày, tối đa 1.000 thẻ một bộ.
- **Xong khi:** bỏ học một tuần rồi quay lại không bị dồn hết thẻ cùng lúc.

### Đợt F · Dùng chung

#### 26. Bình chọn 🟢

- **Bạn nhắn trong nhóm:** "bình chọn tối nay ăn gì: lẩu, phở, nướng", "chốt đi".
- **Hướng làm:** `TeamPollService` trong module `team`. Telegram dùng bình chọn có sẵn, [tối đa 12 lựa chọn](https://core.telegram.org/bots/api). Phải tắt chế độ ẩn danh thì bot mới biết ai chọn gì, và thêm `poll_answer` vào danh sách tin bot nhận. Nơi không có bình chọn thì trả lời bằng số.
- **Bảng:** `team_poll`, `team_poll_vote`.
- **Xong khi:** "chốt" thì đóng bình chọn, báo kết quả và hỏi có đặt nhắc cho nhóm không. Hòa phiếu thì nói là hòa.

#### 27. Quỹ nhóm 🟡

- **Bạn nhắn trong nhóm:** "quỹ đá bóng mỗi người 100k hạn 30/12", "Nam đóng rồi", "ai chưa đóng", "chi quỹ 200k thuê sân".
- **Hướng làm:** `TeamFundService`. Người tạo quỹ là thủ quỹ, chỉ thủ quỹ được xác nhận đã đóng và ghi chi.
- **Bảng:** `team_fund`, `team_fund_payment`, `team_fund_expense`.
- **Lưu ý:** nhắc người chưa đóng tối đa một lần mỗi ngày. Sửa số tiền phải để lại lịch sử cho cả nhóm xem.
- **Xong khi:** số dư luôn bằng tổng đóng trừ tổng chi, kể cả khi hai người ghi cùng lúc.

#### 19. Danh sách chung 🟡

- **Phụ thuộc:** món 18.
- **Hướng làm:** **Bước 1** gắn danh sách với nhóm chat đã có, ai trong nhóm cũng thêm và gạch được. **Bước 2** danh sách chung trong chat riêng, dùng nhóm gia đình của món 12.
- **Xong khi:** mỗi món hiện ai thêm, ai gạch. Người rời nhóm không còn xem được.

#### 12. Ví chung 🔴

- **Hiện có:** mọi khoản tiền đang gắn với một người duy nhất.
- **Hướng làm:**
  - Module `household`: tạo gia đình, mời bằng mã dùng một lần, có vai chủ và thành viên.
  - Ví nào được đánh dấu chung thì thành viên mới xem được. Ví riêng tuyệt đối không lộ.
  - Mọi câu SQL tiền phải qua một chỗ kiểm quyền duy nhất trong repository. Đây là lý do món này phải chờ refactor.
- **Bảng:** `household`, `household_member`, `household_invite`; thêm `household_id` ở `finance_wallet`, `created_by` ở `spending_entry`.
- **Xong khi:** có bộ test riêng thử đọc trộm ví riêng qua chat, web, báo cáo, xuất file và ảnh. Không đường nào lọt.
- **Mặc định khi rời ví:** khoản đã ghi vẫn ở lại ví chung, tên người ghi vẫn giữ.

### Đợt G · Cần phí hoặc dịch vụ ngoài

#### 29. Bot trả lời bằng giọng nói 🟡

- **Hướng làm:** thêm phần đọc thành tiếng vào `media-runtime`, dùng `sherpa-onnx` đang có sẵn với giọng [vais1000](https://huggingface.co/csukuangfj/vits-piper-vi_VN-vais1000-medium/tree/main), nặng khoảng 63 MB. Chạy trên máy chủ, không gửi ra ngoài.
- **Service:** `SpeechSynthesisService`; `utils/SpokenTextFormatter` đổi "50.000 đ" thành "năm mươi nghìn đồng".
- **Lưu ý:** chỉ đọc khi bạn gửi giọng nói hoặc bật lên. Không đọc mật khẩu, ghi chú khóa. Mỗi lúc xử lý một câu để VPS không quá tải.
- **Cần kiểm tra:** giấy phép riêng của giọng này; hiện mới thấy kho chứa ghi MIT.

#### 25. Soạn tin hộ 🟢 rồi 💰

- **Bạn nhắn:** "viết tin xin nghỉ phép mai", "chúc sinh nhật sếp", "đòi nợ Nam khéo khéo".
- **Hướng làm:** **Bước 1 miễn phí:** 40 mẫu trong `resources/templates/messages`, tự điền tên, ngày, số tiền. **Bước 2 trả phí:** AI viết lại theo giọng bạn chọn.
- **Lưu ý:** bot chỉ soạn, bạn tự gửi.

#### 24. Tóm tắt đường link 🟡 rồi 💰

- **Hướng làm:** `LinkDigestService`. **Bước 1 miễn phí:** lấy tiêu đề, mô tả của trang. **Bước 2 trả phí:** AI tóm tắt 5 ý.
- **An toàn:** chặn địa chỉ nội bộ, tối đa 3 lần chuyển hướng, 2 MB, 10 giây. Chữ trong trang chỉ là dữ liệu, không được coi là lệnh.
- **Lưu ý:** trang cần đăng nhập thì báo không đọc được. Luôn kèm link gốc.

#### 30. AI cho câu khó 🟡 💰

- **Hiện có:** code nối Claude đã có và đang tắt.
- **Hướng làm:** chỉ gọi khi mọi bộ xử lý đều không hiểu. AI trả về **một câu lệnh chuẩn**, bot cho xem lại rồi chạy qua đường bình thường. AI không được tự ghi dữ liệu.
- **Riêng tư:** từng người phải tự bật. Che tên, số điện thoại, số tài khoản trước khi gửi.
- **Hằng số:** giới hạn số lượt mỗi người mỗi ngày và mức chi mỗi tháng.
- **Xong khi:** đo trên các câu cất riêng bot còn chưa hiểu, thấy tăng câu đúng mà ghi sai vẫn bằng 0. Không đạt thì không bật.

#### 14. Tự ghi giao dịch ngân hàng 🔴 💰

- **Hướng làm:** module `bankfeed`, nhận thông báo từ SePay, kiểm tra chữ ký. Mỗi giao dịch thành một **bản nháp** có nút chọn nhóm, không tự ghi.
- **Bảng:** `bank_feed_connection`, `bank_feed_event(provider_event_id)` để không ghi trùng.
- **Chi phí:** [SePay](https://sepay.vn/bang-gia.html) có gói miễn phí 50 giao dịch mỗi tháng, gói trả phí hiện từ 120.000 đ mỗi tháng. Có nhận tài khoản cá nhân, liệt kê 12 ngân hàng như Vietcombank, BIDV, VietinBank, MB, ACB, TPBank.
- **Chưa rõ:** trang giá chỉ nói đếm giao dịch **tiền vào**. Phải hỏi SePay xem ngân hàng của bạn có báo cả **tiền ra** không, vì ghi chi tiêu cần tiền ra.
- **Lưu ý:** bên thứ ba sẽ thấy biến động tài khoản. Bạn tự đăng ký và tự nối tài khoản.
- **Nên thử món 9 trước:** nhập sao kê không cần bên thứ ba.

## 4. Các mốc kiểm tra

Sau mỗi đợt:

1. Chạy đủ bộ test và 1.500 đoạn hội thoại. Điểm cũ không được giảm.
2. Hỏi chéo giữa các tính năng, vì thêm 30 món là thêm nhiều từ dễ nhầm. Ví dụ "sữa" có thể là đi chợ, khoản chi hoặc lời nhắc.
3. Bạn dùng thử vài ngày rồi mới sang đợt sau.
4. Sao lưu dữ liệu trước mỗi lần đưa lên VPS.

## 5. Cần bạn

| Việc | Cho món | Khi nào |
|---|---|---|
| Quét thử mã QR bằng 3 ứng dụng ngân hàng | 8 | Cuối đợt A |
| Cho biết có định bán bot không | 22, 23, 24 | Trước đợt B |
| Thử lịch và cài web trên điện thoại | 4, 28 | Đợt C |
| Gửi 2 đến 3 file sao kê đã che | 9 | Trước đợt D |
| Quyết có dùng AI trả phí không, mức chi tối đa mỗi tháng | 24, 25, 30 | Trước đợt G |
| Hỏi SePay về giao dịch tiền ra, tự đăng ký | 14 | Trước đợt G |

Chưa có câu trả lời nào ở bảng này làm chậm phần refactor hay đợt A, trừ bước quét mã QR.
