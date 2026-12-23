# 19 · Kế hoạch tính năng đợt 2: 37 món mới

> Lập ngày 23/12/2026, nối tiếp [kế hoạch 30 tính năng](17-KE-HOACH-30-TINH-NANG.md). Các món đánh số tiếp từ 31 đến 67.
> Dòng "Hiện có" là kết quả hỏi thử bot bằng 81 đoạn hội thoại trong ngày lập, trên cùng mã nguồn với bản đang chạy ở VPS, dùng dữ liệu giả.

## 0. Đọc nhanh

- **37 tính năng mới, chia 7 đợt.** 35 món miễn phí, 2 món cuối cần AI trả phí.
- **Có 10 việc phải sửa trước khi thêm.** Bốn trong số đó là **ghi sai tiền**, đang có trên bản chạy thật ([mục 1](#1-sửa-trước-khi-thêm)).
- **Mỗi đợt đứng riêng được.** Xong đợt nào dùng được đợt đó, đổi thứ tự cũng được.
- **Thời gian:** 30 món trước mất khoảng 6 tiếng rưỡi viết code và chạy test. 37 món này ước khoảng 8 đến 11 tiếng, vì có vài món lớn hơn như trang web và AI. Chưa kể soạn hội thoại.

**Năm món đáng làm trước nhất**

| Món | Vì sao |
|---|---|
| 36 · Điện thoại tự gửi giao dịch ngân hàng | Điều bạn hỏi từ đầu. Từ iOS 27, iPhone có cách làm miễn phí, không cần SePay. Còn phải thử trên máy thật |
| 37 · Sổ hiếu hỉ, lì xì | Mùng 1 Tết là 6/2/2027, mà bot đang ghi ngược chiều tiền lì xì |
| 31 · Bot tự giới thiệu | Có 67 món mà hỏi "có tính năng gì mới" bot không trả lời được thì không ai biết để dùng |
| 55 · Nhắc hộ người khác | "Nhắc mẹ uống thuốc" hiện chỉ nhắc bạn, mẹ không nhận được gì |
| 60 · Zalo Bot miễn phí | Telegram ở Việt Nam vào được hay không tùy mạng, nên người thân khó dùng |

**Cỡ việc:** 🟢 nhỏ, 🟡 vừa, 🔴 lớn, 💰 có trả phí.

## 1. Sửa trước khi thêm

Tìm được khi hỏi thử để lập kế hoạch này. Bốn dòng đầu là ghi sai tiền.

> **Tình trạng 23/12:** dòng 1 đến 5 và dòng 7 đã sửa, có test, đang nằm trên máy này. **Bản trên VPS vẫn còn lỗi** cho tới khi cập nhật. Dòng 6, 8, 9, 10 chưa làm.

| # | Bạn nhắn, hoặc chỗ hỏng | Bot đang làm | Phải làm |
|---:|---|---|---|
| 1 | TK 0123 GD: -50,000VND … SD 1,200,000VND ND: TT CA PHE | Ghi chi **1.200.000 đ**, là số dư | Đọc đúng 50.000 đ, hỏi rồi mới ghi |
| 2 | lì xì cháu Bi 100k | Ghi **thu** 100.000 đ | Ghi chi |
| 3 | Lan mừng cưới mình 1 triệu | Ghi **chi** 1.000.000 đ | Ghi thu |
| 4 | chia lương 12tr: 50% thiết yếu, 30% cá nhân, 20% tiết kiệm | Ghi thu 12.000.000 đ, không hỏi | Hỏi: chia khoản lương đã ghi, hay ghi khoản mới |
| 5 | Lan mừng cưới mình bao nhiêu | Trả lời khoản **bạn** mừng Lan | Nói là chưa có |
| 6 | 30/4 nghỉ mấy ngày · tối qua ngủ 6 tiếng · mùng 1 tháng giêng năm sau là ngày mấy dương | Đề nghị đặt lời nhắc | Trả lời, hoặc nói chưa biết |
| 7 | Dán tin ngân hàng dạng "TK …\|GD: …\|SD: …" | Lưu nguyên tin, có cả số dư, thành ghi chú | Hỏi có ghi khoản chi không |
| 8 | `Dockerfile` bỏ sót thư mục `frontend/public` | Dựng từ mã nguồn thì mất phần cài web như ứng dụng | Chép thêm thư mục đó. VPS hiện không bị ảnh hưởng |
| 9 | Bot ngừng khoảng 7 phút chiều 23/12 | Không có gì tự báo cho bạn | Máy chủ tự kiểm mỗi phút, hỏng 3 lần liền thì nhắn bạn |
| 10 | Năm món đợt trước chưa đạt 85% ở phần cất riêng: 8 (72%), 10 (74%), 29 (79%), 25 (80%), 1 (84%) | | Train lại trước khi thêm món mới |

Về dòng 1 và 7: mình thử 9 mẫu tin theo dạng của 7 ngân hàng, tự soạn với số giả. Bot ghi sai 1 mẫu, lưu 2 mẫu thành ghi chú, không hiểu 6 mẫu.

## 2. Thứ tự làm

| Đợt | Tính năng | Vì sao xếp ở đây | Cần có trước |
|---|---|---|---|
| **0 · Sửa trước** | 10 việc ở mục 1 | Đang ghi sai tiền trên bản thật | |
| **H · Dễ dùng hơn** | 31 Bot tự giới thiệu · 32 Một tin nhiều việc · 33 Hoàn tác mọi thứ · 34 Tìm một lần ra hết · 35 Tin sáng đủ mục | Các đợt sau đều cắm vào những khung này | Đợt 0 |
| **I · Tiền** | 36 Giao dịch từ điện thoại · 37 Hiếu hỉ, lì xì · 38 Trả góp · 39 Sổ tiết kiệm, tài sản · 40 Thuê bao · 41 Chia lương vào hũ · 42 Tính nhanh · 43 Nhìn lại tháng, năm | Dùng hằng ngày, và món 37 phải kịp Tết | |
| **K · Nhà cửa, sức khỏe** | 44 Hạn dùng, bảo hành · 45 Việc định kỳ · 46 Đồ cho mượn · 47 Giỗ, lịch âm, ngày nghỉ · 48 Hôm nay ăn gì · 49 Không khí · 50 Tập luyện, giấc ngủ | Nhỏ, độc lập, miễn phí | |
| **L · Học và làm** | 51 Chấm công, buổi dạy · 52 Lịch ôn thi · 53 Điểm trung bình · 54 Tra từ Anh–Việt | Dùng lại thời khóa biểu, thẻ ôn, đếm giờ | |
| **M · Người thân và nhóm** | 55 Nhắc hộ · 56 Báo bình an · 57 Chia tiền nhóm · 58 Trực nhật, bốc thăm · 59 Giờ rảnh chung | Gửi tin cho người khác nên phải chắc phần đồng ý | 56 cần 55 |
| **N · Kênh mới, kết nối** | 60 Zalo Bot · 61 Thông báo từ web · 62 Đọc lịch Google · 63 Siri, chia sẻ, vị trí · 64 Gọi bot trong khung chat khác · 65 Trang web cho tính năng mới | Mỗi món cần bạn thử trên máy thật | |
| **O · AI** 💰 | 66 AI dùng được mọi tính năng · 67 Đọc ảnh thành lịch, khoản chi | Chờ bạn quyết mức chi | |

Nếu muốn người nhà dùng sớm, kéo món 60 và 55 lên ngay sau đợt I.

## 3. Quy tắc chung

Giữ nguyên 9 quy tắc ở [kế hoạch 17, mục 2](17-KE-HOACH-30-TINH-NANG.md#2-quy-tắc-chung-cho-cả-30-món), thêm:

1. **Còn lỗi ghi sai tiền thì chưa mở đợt mới.**
2. **Mọi lần ghi đều hoàn tác được**, tính từ khi xong món 33.
3. **Không gửi gì cho người khác khi họ chưa đồng ý.** Họ chặn được bất cứ lúc nào.
4. **Số liệu theo luật và theo giá** nằm trong `resources/reference`, kèm ngày hiệu lực và nguồn. Quá ngày thì bot nói rõ là số cũ.
5. **Địa chỉ nhận tin từ bên ngoài** có mã riêng từng người, đổi được, giới hạn số lần gọi. Mã nằm trong header, không nằm trên địa chỉ, vì địa chỉ hay bị ghi vào nhật ký máy chủ.
6. **Trang quyền riêng tư** lên phiên bản mới cùng lúc với các món 36, 55, 56, 62, 66, 67.

**Chỗ nối có sẵn:** `FeatureHandler` cho chat riêng, `GroupFeatureHandler` cho nhóm, `FeatureJob` cho việc chạy theo giờ, `PersonalTables` để xuất, xóa và gộp dữ liệu. Code vẫn theo `service` chỉ có interface, `service/impl` chứa code, chữ và số ở `constants`. File cơ sở dữ liệu mới bắt đầu từ `V37`.

**Bốn khung làm trong đợt H, mọi món sau phải khai vào:**

| Khung | Để làm gì |
|---|---|
| `FeatureIntro` | Món nào cũng hiện trong menu và trong "có gì mới" |
| `UndoStep` | Món nào ghi được thì hoàn tác được |
| `SearchSource` | Món nào giữ chữ thì tìm ra được |
| `BriefingSection` | Món nào có việc hôm nay thì vào tin sáng |

Món nào quên khai thì test báo lỗi, giống cách `PersonalDataCoverageTest` đang canh bảng dữ liệu.

## 4. Chi tiết

### Đợt H · Dễ dùng hơn

#### 31. Bot tự giới thiệu, có gì mới 🟢

- **Hiện có:** "có tính năng gì mới" bot không hiểu. "Bạn làm được gì" chỉ kể nhắc việc, thu chi, nợ, ghi chú, thời tiết.
- **Bạn nhắn:** "có tính năng gì mới", "bạn làm được gì", "giúp mình chuyện tiền", "mã QR dùng thế nào", "đừng gợi ý nữa".
- **Hướng làm:**
  - Module `featureguide`. Mỗi tính năng khai một `FeatureIntro`: tên, nhóm, hai câu mẫu, ngày ra mắt.
  - Menu chia 6 nhóm: Nhắc việc, Tiền, Nhà và sức khỏe, Học và làm, Nhóm và gia đình, Cài đặt. Bấm vào thì ra câu mẫu để thử.
  - "Có gì mới" kể các món ra mắt sau lần bạn xem gần nhất. Món đang tắt thì không kể.
  - Gợi ý đúng lúc, ví dụ gõ tay nhiều khoản chi trong ngày thì chỉ cách nhập sao kê.
  - Làm kèm: nút Lưu màu xanh, nút Xóa màu đỏ. Telegram [cho bot đổi màu nút](https://core.telegram.org/bots/api-changelog) từ tháng 2/2026.
- **Bảng:** `feature_guide_state(seen_until, hints_off, last_hint_on)`.
- **Hằng số:** `MAX_HINTS_PER_DAY` 1.
- **Dễ nhầm:** "có tin gì mới" là hỏi tin tức. "Có gì mới" trống không thì đưa cả hai lựa chọn.
- **Xong khi:** test báo lỗi nếu có tính năng chưa khai lời giới thiệu.

#### 32. Một tin nhiều việc 🟡

- **Hiện có:** "ăn phở 50k và nhắc mình 3h chiều gọi khách" tách đúng. "Mai 8h họp, trưa nay ăn phở 50k, nhớ mua sữa" và "ngày mai 3 việc: 8h họp, 10h gọi khách, 3h nộp báo cáo" thì bot không làm gì.
- **Hướng làm:**
  - Module `messagesplit`. Tách theo dấu phẩy, chấm phẩy, xuống dòng, "và", "rồi". Ngày ở đầu câu dùng chung cho các vế sau.
  - Chỉ tách khi từ hai vế trở lên tự đủ nghĩa: có giờ, có số tiền, hoặc có động từ ra lệnh.
  - Hiện bản xem trước từng dòng, bấm "Làm hết" hoặc bỏ riêng từng dòng.
- **Hằng số:** `MAX_PARTS` 8.
- **Dễ nhầm:** "mua trứng, sữa, rau" là một danh sách; "họp với Nam, Lan" là một lịch.
- **Xong khi:** hai câu trên ra đúng ba việc mỗi câu; có vế không hiểu thì nói rõ vế nào; chưa bấm thì chưa ghi gì.

#### 33. Hoàn tác mọi thứ 🟡

- **Hiện có:** "hoàn tác" chỉ chạy với tiền: thu chi, nợ, sao kê. Vừa đặt lịch xong mà nhắn "hoàn tác" thì bot không hiểu.
- **Bạn nhắn:** "hoàn tác", "bỏ cái vừa rồi", "hoàn tác 3 việc gần nhất", "nãy giờ bạn ghi những gì".
- **Hướng làm:**
  - Module `undo`. `FeatureResult` mang thêm `UndoStep`: loại, mã mục, trạng thái trước khi đổi (đã mã hóa). Phần thu chi, lịch, ghi chú, nợ cũ cũng phát ra bước này.
  - Mục đã bị sửa sau đó thì không đè lên, bot báo để bạn chọn.
  - Thêm nút "↩️ Hoàn tác" dưới các tin xác nhận.
- **Bảng:** `undo_entry(kind, ref_id, before_enc, done_at, undone_at)`.
- **Hằng số:** `KEEP_HOURS` 24, `MAX_STEPS` 20.
- **Dễ nhầm:** "bỏ liều này", "bỏ hạn mức", "bỏ trứng khỏi danh sách".
- **Xong khi:** mỗi loại ghi đều có test ghi rồi hoàn tác, ra đúng trạng thái cũ.

#### 34. Tìm một lần ra hết 🟡

- **Hiện có:** "tìm tất cả về Đà Lạt" không ra gì, vì mỗi loại dữ liệu có chỗ tìm riêng.
- **Bạn nhắn:** "tìm tất cả về Đà Lạt", "tháng 10 mình làm gì ở Huế", "cái gì liên quan tới Nam".
- **Hướng làm:**
  - Interface `SearchSource`, mỗi module một Impl: ghi chú, lịch, thu chi, nợ, nhật ký, chỗ để đồ, tài liệu, danh bạ, danh sách.
  - `GlobalSearchService` gộp theo nhóm, xếp hạng bằng `NoteSearchRanker` có sẵn.
  - Dữ liệu đang mã hóa thì giải mã trong bộ nhớ lúc tìm, không tạo bản chữ rõ.
- **Hằng số:** 3 kết quả mỗi nhóm, bấm "Xem thêm" để mở tiếp.
- **Lưu ý:** ghi chú mật khẩu vẫn che như hiện nay. Ví chung chỉ ra khoản bạn được xem.
- **Xong khi:** 30 câu hỏi trên dữ liệu mẫu ra đúng nhóm; module giữ chữ mà không khai thì test báo lỗi.

#### 35. Tin sáng đủ mục 🟢

- **Hiện có:** tin sáng có lịch nhắc, việc cá nhân, thời tiết, tin tức. "Hôm nay của mình có gì" chỉ trả lời lịch nhắc.
- **Bạn nhắn:** "hôm nay của mình có gì", "tin sáng bỏ tin tức", "thêm không khí vào tin sáng".
- **Hướng làm:** interface `BriefingSection`, mỗi module tự đưa phần của mình: tiết học và ca làm, thuốc, hóa đơn và trả góp tới hạn, tiền còn tiêu được, xe, đồ sắp hết hạn, giỗ và sinh nhật. `BriefingServiceImpl` chỉ ghép lại.
- **Bảng:** `briefing_choice(section, enabled, position)`.
- **Hằng số:** `MAX_LINES` 12. Mục trống thì bỏ qua.
- **Xong khi:** một mục lỗi không làm mất cả bản tin; tắt được từng mục.

### Đợt I · Tiền

#### 36. Điện thoại tự gửi giao dịch ngân hàng 🟡

- **Hiện có:** nhập sao kê (món 9) và SePay (món 14, đang tắt). Dán tin báo số dư thì bot chưa đọc được, có mẫu còn ghi sai (mục 1).
- **Vì sao làm được lúc này:** Phím tắt trên iOS 27 [chạy được khi có thông báo từ một ứng dụng](https://support.apple.com/en-us/149045), và [lọc được theo chữ trong thông báo](https://www.macstories.net/stories/ios-and-ipados-27-review/13/). Phím tắt cũng [gửi được dữ liệu tới một địa chỉ web](https://support.apple.com/guide/shortcuts/apd58d46713f/ios).
- **Hướng làm:**
  - **Bước 1 · Dán tin.** `BankAlertParser` trong module `bankfeed` đọc 4 số cuối tài khoản, dấu cộng trừ, số tiền, giờ, nội dung. Số đứng sau "SD", "SDC", "So du" không bao giờ được coi là số tiền giao dịch.
  - **Bước 2 · Điện thoại tự gửi.** Địa chỉ nhận riêng cho mỗi người, vào thẳng `BankFeedService.receive` đang có. Mỗi giao dịch là một bản nháp có nút chọn nhóm chi, bot không tự ghi.
  - Bot hướng dẫn cài từng bước theo loại máy:

| Máy | Cách gửi |
|---|---|
| iPhone iOS 27 trở lên | Phím tắt chạy khi ứng dụng ngân hàng báo |
| iPhone cũ hơn | Phím tắt chạy [khi có tin nhắn SMS](https://support.apple.com/guide/shortcuts/add-automations-apdfbdbd7123/ios) |
| Android | Ứng dụng như [MacroDroid](https://www.macrodroid.com/): có thông báo thì gửi tới địa chỉ của bot |

- **Bảng:** thêm cột `source` vào `bank_feed_connection`, dùng lại `bank_feed_event` để chống trùng.
- **Hằng số:** `MAX_ALERTS_PER_HOUR` 60.
- **An toàn:** tin có mã OTP bị từ chối ngay ở cửa vào, không lưu, không ghi nhật ký. Không lưu số dư.
- **Giới hạn:**
  - Cách này dựa trên tài liệu, **chưa thử trên điện thoại thật**.
  - Có người báo trên [diễn đàn của Apple](https://developer.apple.com/forums/thread/852334) là iOS 27.0.1 đôi khi bỏ sót thông báo. Mình chỉ đọc được phần tóm tắt, chưa mở được trang. Vì vậy cuối tháng vẫn nên nhập sao kê để đối chiếu.
  - SMS không đủ cho khoản nhỏ: Vietcombank [ngừng gửi tin cho giao dịch dưới 50.000 đ](https://vietnamfinance.vn/tu-112024-ngan-hang-dong-loat-tang-phi-sms-banking-d105383.html) từ năm 2024.
- **Cần bạn:** loại máy và bản iOS, 3 đến 5 tin báo thật đã che số, cài thử theo hướng dẫn.
- **Xong khi:** 9 mẫu tin đọc đúng; tin OTP và quảng cáo không bao giờ thành giao dịch; gửi lại hai lần không ghi trùng.

#### 37. Sổ hiếu hỉ, lì xì 🟢

- **Hiện có:** "mừng cưới Lan 500k" ghi đúng khoản chi. Chiều ngược lại và lì xì thì đang ghi sai (mục 1).
- **Bạn nhắn:** "Lan mừng mình 1 triệu", "phúng viếng bác Ba 300k", "lì xì 5 cháu mỗi đứa 50k", "hồi cưới mình Nam mừng bao nhiêu", "Nam mời cưới ngày 5/1".
- **Hướng làm:**
  - Module `giftbook`, đọc câu trước phần thu chi. Ai đưa cho ai quyết định là chi hay thu.
  - Mỗi lần ghi tạo luôn một khoản trong sổ thu chi. Sửa hoặc xóa ở đây thì bên kia đổi theo.
  - Có người mời cưới thì đặt lời nhắc và nhắc lại trước đây họ đã mừng bạn bao nhiêu.
  - Nhập danh sách khách mừng từ Excel bằng `SpreadsheetReader` có sẵn.
- **Bảng:** `gift_record(person_enc, occasion, direction, amount, event_on, entry_id)`.
- **Lưu ý:** bot chỉ đưa lịch sử hai bên, không khuyên nên mừng bao nhiêu.
- **Dễ nhầm:** "mừng quá", "chúc mừng sinh nhật"; "mừng tuổi bà" là chi, "được bà mừng tuổi" là thu.
- **Xong khi:** 40 câu hai chiều đúng dấu tiền. **Phải xong trước 6/2/2027.**

#### 38. Trả góp, vay có lãi 🟡

- **Hiện có:** "mua điện thoại trả góp 12 tháng mỗi tháng 1tr2" bot không hiểu. Sổ nợ chưa tách gốc và lãi.
- **Bạn nhắn:** "trả góp điện thoại tháng này rồi", "còn mấy kỳ", "vay ngân hàng 100 triệu 24 tháng lãi 10% dư nợ giảm dần", "trả hết sớm thì còn bao nhiêu".
- **Hướng làm:**
  - Module `loan`, `utils/LoanSchedule` tính lịch trả theo ba kiểu: trả đều, gốc đều lãi giảm dần, lãi trên số vay ban đầu.
  - Trả một kỳ thì ghi một khoản chi và giảm dư nợ. Nhắc trước hạn 3 ngày, có mặt trong tin sáng.
- **Bảng:** `loan(name_enc, principal, yearly_rate, method, terms, first_due_on, monthly_amount)`, `loan_payment(term_no, due_on, paid_on, amount, interest, entry_id)`.
- **Lưu ý:** số của bot là ước tính. Phí trả sớm theo hợp đồng của bạn.
- **Dễ nhầm:** "trả Nam 500k" là trả nợ bạn bè.
- **Xong khi:** vay 100 triệu, 24 tháng, 10% mỗi năm, gốc đều thì kỳ đầu ra đúng 5.000.000 đ; tiền lẻ dồn hết vào kỳ cuối.

#### 39. Sổ tiết kiệm và tổng tài sản 🟡

- **Hiện có:** "gửi tiết kiệm 50tr kỳ hạn 6 tháng lãi 5.5%" thì bot hỏi tiền vào hay ra. "Mình có tổng cộng bao nhiêu tiền" thì không hiểu.
- **Hướng làm:**
  - Module `asset`. Sổ tiết kiệm có ngày đáo hạn, lãi dự kiến, nhắc trước 3 ngày để chọn rút hay gửi tiếp.
  - Tổng tài sản: ví, sổ tiết kiệm, vàng và đồ giá trị, cộng tiền người khác nợ mình, trừ tiền mình nợ và dư nợ trả góp.
  - Chốt số đầu mỗi tháng để vẽ biểu đồ trên web.
- **Bảng:** `saving_deposit(bank_enc, amount_enc, yearly_rate, opened_on, months)`, `asset_item(kind, name_enc, quantity, value_enc, valued_on)`, `net_worth_month(month, total_enc)`.
- **Lưu ý:** gửi tiết kiệm là chuyển tiền của mình, không tính là chi. Bot không khuyên đầu tư.
- **Xong khi:** một khoản không bị cộng hai lần giữa ví và sổ tiết kiệm; đáo hạn cuối tháng 2 đúng.

#### 40. Thuê bao và dùng thử 🟢

- **Hiện có:** "Netflix 260k mỗi tháng" bot không hiểu. "Dùng thử Canva hết hạn 30/12" thì đề nghị nhắc đúng ngày hết hạn, dễ không kịp hủy.
- **Bạn nhắn:** "mỗi tháng mình tốn bao nhiêu tiền thuê bao", "hủy Netflix rồi", "Spotify tăng lên 65k".
- **Hướng làm:** module `subscription`, chu kỳ tháng, quý, năm. Dùng thử thì nhắc trước 2 ngày kèm nút "Đã hủy", "Giữ lại". Sao kê có cùng nơi bán, cùng số tiền ba tháng liền thì bot hỏi có phải thuê bao không.
- **Bảng:** `subscription(name_enc, amount, cycle, next_on, trial_ends_on, cancelled_on)`.
- **Dễ nhầm:** hóa đơn điện nước vẫn ở mục hóa đơn sẵn có.
- **Xong khi:** đổi giá giữa chừng vẫn giữ lịch sử; hủy rồi thì không nhắc nữa.

#### 41. Chia lương vào các hũ 🟢

- **Hiện có:** có hạn mức theo nhóm chi, chưa có hũ. Câu chia lương đang bị ghi thành khoản thu (mục 1).
- **Bạn nhắn:** "chia lương: 50% thiết yếu, 30% cá nhân, 20% tiết kiệm", "hũ cá nhân còn bao nhiêu", "chuyển 200k từ hũ chơi sang hũ ăn".
- **Hướng làm:** module `moneyjar`. Mỗi hũ có tỷ lệ và các nhóm chi thuộc về nó. Khi lương về, bot hỏi có chia như mọi khi không. Khoản chi trừ vào hũ theo nhóm.
- **Bảng:** `money_jar(name_enc, percent, position)`, `money_jar_category(jar_id, category)`, `money_jar_fill(jar_id, amount, entry_id, filled_on)`.
- **Lưu ý:** nhóm chi đã thuộc một hũ thì cảnh báo theo hũ, không báo thêm theo hạn mức.
- **Xong khi:** tổng các hũ luôn bằng số tiền đã chia; tỷ lệ chưa đủ 100% thì nói rõ phần còn lại.

#### 42. Tính nhanh 🟢

- **Hiện có:** chỉ tính được hai số. Không hiểu "giảm 30% của 450k còn bao nhiêu", "15% của 2 triệu", "5 dặm bằng bao nhiêu km", "điện tháng này 320 số hết bao nhiêu", "lương gross 20tr thì thực nhận bao nhiêu".
- **Hướng làm:** module `quickcalc`, mỗi loại một bộ tính. Số liệu theo luật đọc từ file, không viết trong code:

| Số liệu | Đang áp dụng | Nguồn |
|---|---|---|
| Thuế lương theo tháng | 5% tới 10 triệu, 10% tới 30, 20% tới 60, 30% tới 100, 35% phần trên 100 triệu. Giảm trừ 15,5 triệu, mỗi người phụ thuộc 6,2 triệu | [EY, Luật 109/2025/QH15](https://www.ey.com/vi_vn/technical/tax/tax-and-law-updates/luat-thue-thu-nhap-ca-nhan-109-2025-qh15) |
| Bảo hiểm người lao động đóng | 8% + 1,5% + 1%. Trần tính hai khoản đầu là 50,6 triệu | [CareerLink](https://www.careerlink.vn/cam-nang-viec-lam/luat-lao-dong/muc-dong-bhxh-2027) |
| Điện sinh hoạt từ 1/11/2026, chưa VAT | 1.901 · 2.289 · 2.894 · 3.456 · 3.844 đ, đổi bậc ở số 100, 200, 400, 700 | [CafeF](https://cafef.vn/thong-tin-moi-nhat-ve-gia-ban-le-dien-sinh-hoat-theo-5-bac-188261104132000865.chn) |

- **Lưu ý:** luôn ghi "ước tính" và ngày của số liệu. Đối chiếu văn bản gốc trước khi đưa lên.
- **Dễ nhầm:** "giảm 2kg" là cân nặng; "750k chia 4 người" đang chạy đúng ở sổ nợ, giữ nguyên.
- **Xong khi:** 320 số điện ra 766.280 đ chưa VAT; lương 20 triệu, không có người phụ thuộc, ra 17.780.000 đ.

#### 43. Nhìn lại tháng, nhìn lại năm 🟡

- **Hiện có:** có tổng kết tuần về tiền. "Tổng kết năm nay của mình" bot không hiểu.
- **Hướng làm:**
  - Module `recap`, interface `RecapSource`, mỗi module đưa một hai con số: chi nhiều nhất vào đâu, số việc đã xong, chuỗi thói quen dài nhất, số từ đã thuộc, số ngày viết nhật ký.
  - Bot chọn 8 điều đáng nói nhất, gửi chữ kèm một ảnh thẻ tự vẽ. Ảnh không có số tiền, trừ khi bạn chọn.
- **Gửi lúc:** 9:00 mùng 1 hằng tháng, và tối 31/12.
- **Bảng:** `recap_setting(monthly, yearly, show_money)`.
- **Lưu ý:** dữ liệu của bạn mới có từ giữa tháng 12/2026, nên bản năm 2026 sẽ mỏng. Bản tháng 1/2027 mới đầy đủ.
- **Xong khi:** số liệu khớp trang báo cáo; tháng không có gì thì không gửi.

### Đợt K · Nhà cửa, sức khỏe

#### 44. Hạn dùng, bảo hành, giấy tờ 🟢

- **Hiện có:** "hộp sữa hết hạn 5/1" thì đề nghị nhắc đúng ngày 5/1, đã muộn. "Máy giặt bảo hành 2 năm từ hôm nay" bị hiểu thành hỏi chi tiêu đồ gia dụng. "Hộ chiếu hết hạn 3/2028" không hiểu.
- **Bạn nhắn:** "tuần này có gì sắp hết hạn", "máy giặt còn bảo hành không", hoặc gửi ảnh hóa đơn kèm "bảo hành tới 12/2028".
- **Hướng làm:** module `expiry`, nhắc trước tùy loại. Gắn với ảnh hóa đơn trong ghi chú, hỏi bảo hành thì gửi lại cả ảnh.
- **Bảng:** `expiry_item(kind, title_enc, expires_on, lead_days, note_id, closed_at)`.
- **Hằng số:** đồ ăn nhắc trước 2 ngày, bảo hành 14 ngày, giấy tờ 60 ngày, hộ chiếu 210 ngày vì nhiều nước đòi còn hạn 6 tháng.
- **Dễ nhầm:** đăng kiểm thuộc sổ xe (món 5), dùng thử thuộc món 40, hạn nộp bài là lời nhắc.
- **Xong khi:** "3/2028" hiểu là hết tháng 3; dùng hết hoặc vứt rồi thì thôi nhắc.

#### 45. Việc định kỳ: lần cuối làm khi nào 🟢

- **Hiện có:** "mình vừa thay lõi lọc nước", "lần cuối thay lõi lọc nước là khi nào", "mỗi 3 tháng nhắc tẩy giun cho mèo" đều không hiểu.
- **Học từ:** [Tody](https://apps.apple.com/app/id595339588) tính hạn theo lần làm thật, không theo ngày cố định trên lịch.
- **Hướng làm:** module `upkeep`. Hạn sau bằng lần cuối cộng chu kỳ. Không có chu kỳ thì chỉ ghi nhớ, đủ ba lần thì bot gợi ý chu kỳ theo khoảng cách thật. Dùng cho lõi lọc, giặt rèm, cắt tóc, khám răng, tưới cây, thuốc cho thú cưng.
- **Bảng:** `upkeep_item(title_enc, every_days, next_on)`, `upkeep_log(item_id, done_on)`.
- **Dễ nhầm:** "vừa ăn phở 50k" là khoản chi; thay nhớt thuộc sổ xe; việc làm hằng ngày thuộc mục thói quen.
- **Xong khi:** làm sớm hay trễ thì hạn sau đều tính lại từ ngày làm thật.

#### 46. Đồ cho mượn, đồ đi mượn 🟢

- **Hiện có:** "cho Nam mượn cái máy khoan" thì bot tưởng là tiền. "Mượn sách của Lan" thì không hiểu.
- **Bạn nhắn:** "ai đang giữ đồ của mình", "Nam trả máy khoan rồi", "mình đang mượn gì của Lan".
- **Hướng làm:** module `lending`, tách khỏi sổ nợ tiền. Sau 14 ngày chưa trả thì hỏi có muốn nhắc không.
- **Bảng:** `lent_item(item_enc, person_enc, direction, lent_on, due_on, returned_on)`.
- **Dễ nhầm:** "cho Nam mượn 300k" là nợ. Câu có cả đồ và tiền thì hỏi lại.
- **Xong khi:** 40 câu mượn đồ và mượn tiền đi đúng hai sổ.

#### 47. Giỗ, kỷ niệm, lịch âm, ngày nghỉ 🟢

- **Hiện có:** "giỗ ông nội 12/3 âm lịch" đổi đúng ra 18/4/2027 nhưng chỉ đề nghị nhắc một lần. "Lịch âm tháng này", "Tết còn bao nhiêu ngày" không hiểu, dù "còn bao nhiêu ngày nữa tới Tết" thì hiểu.
- **Hướng làm:**
  - Module `specialday`. Giỗ và kỷ niệm lặp hằng năm theo lịch âm hoặc dương, nhắc trước 7 ngày và 1 ngày, đếm năm thứ mấy.
  - Đổi ngày âm dương hai chiều bằng `LunarCalendar` có sẵn, xem lịch tháng có cả hai, nhắc rằm và mùng 1 nếu bật.
  - Ngày nghỉ lễ để trong `resources/reference/holidays.csv`, mỗi năm cập nhật một lần.
- **Dữ liệu năm 2027:** Tết nghỉ từ 4/2 đến 10/2 với công chức, theo [Thông báo 11483/TB-BNV](https://vtcnews.vn/lich-nghi-tet-nguyen-dan-dinh-mui-2027-ar1054475.html). [CareerLink](https://www.careerlink.vn/cam-nang-viec-lam/luat-lao-dong/lich-nghi-le-2027) ghi có thêm hai ngày nghỉ hưởng lương mới là 27/7 và 24/11. Phải đối chiếu văn bản gốc rồi mới dùng.
- **Bảng:** `special_day(title_enc, kind, lunar, day, month, first_year)`.
- **Dễ nhầm:** "30/4 nghỉ mấy ngày" là câu hỏi; "nghỉ buổi Toán thứ 4" thuộc thời khóa biểu.
- **Xong khi:** tháng nhuận và ngày 30 của tháng thiếu chạy đúng; 100 cặp ngày âm dương khớp bảng lịch đối chiếu.

#### 48. Hôm nay ăn gì 🟡

- **Hiện có:** "tối nay ăn gì", "nấu gì với trứng và cà chua" không hiểu.
- **Hướng làm:**
  - Module `meal`, bộ 200 món Việt tự soạn trong `resources/reference/dishes.csv`: nguyên liệu chính, thời gian nấu, mức tiền, món chay.
  - Lọc theo đồ đang có, số người, dị ứng đã lưu, món đã gợi ý trong 7 ngày.
  - Nút "Món khác", "Thêm nguyên liệu vào danh sách đi chợ", "Lên thực đơn cả tuần".
- **Bảng:** `meal_plan(on_date, slot, dish_code)`, `meal_taste(dish_code, liked)`.
- **Lưu ý:** chỉ gợi ý món, không tư vấn dinh dưỡng hay bệnh.
- **Dễ nhầm:** "tối nay ăn phở 50k" là khoản chi; "ăn gì chưa" là lời chào.
- **Xong khi:** đã lưu dị ứng thì không bao giờ gợi ý món có thứ đó.

#### 49. Không khí, bụi mịn 🟢

- **Hiện có:** "không khí hôm nay thế nào" không hiểu.
- **Hướng làm:** `AirQualityService` trong module `daily`, cùng nhà cung cấp Open-Meteo đang dùng. Trả lời mức bụi, chỉ số AQI, giờ nào trong ngày đỡ nhất. "Bụi trên 150 thì báo mình" dùng lại luật của món 3.
- **Hằng số:** `ALERT_AQI` 150, báo tối đa một lần mỗi ngày.
- **Giới hạn nguồn:**
  - Ở Việt Nam, [Open-Meteo](https://open-meteo.com/en/docs/air-quality-api) chỉ có mô hình toàn cầu với ô rộng 45 km, nên là ước tính cho cả vùng, không phải số đo gần nhà.
  - [WAQI](https://aqicn.org/api/) có số đo từ trạm thật, miễn phí, nhưng cấm dùng trong ứng dụng thu tiền.
- **Xong khi:** câu trả lời luôn ghi "ước tính" và nguồn; nguồn lỗi thì nói rõ.

#### 50. Tập luyện, giấc ngủ 🟢

- **Hiện có:** "chạy bộ 5km 30 phút" không hiểu. "Tối qua ngủ 6 tiếng" bị hiểu là đặt nhắc 20:00 tối nay.
- **Bạn nhắn:** "ngủ 11h dậy 6h", "tập gym 45 phút", "tuần này chạy bao nhiêu km", "mục tiêu tuần chạy 15km".
- **Hướng làm:** mở rộng module `healthmetric`: thêm giấc ngủ và số bước vào `HealthMetricKind`, buổi tập có bảng riêng. Hỏi đồng ý trước như món 16.
- **Bảng:** `workout(kind, minutes, distance_m, done_at)`.
- **Dễ nhầm:** "chạy Grab 450k" là khoản thu; "chạy deadline"; "11h đi ngủ nhé" là lời nhắc.
- **Xong khi:** giấc ngủ qua nửa đêm tính đúng và gắn đúng ngày.

### Đợt L · Học và làm

#### 51. Chấm công, buổi dạy, tiền công 🟡

- **Hiện có:** "hôm nay tăng ca 2 tiếng" bị hiểu thành hỏi tiền lương. "Hôm nay dạy Nam 1 buổi", "hôm nay mình đi làm từ 8h đến 17h30" không hiểu.
- **Bạn nhắn:** "vào ca", "tan ca", "dạy Nam 1 buổi", "Nam 200k một buổi", "tháng này dạy Nam mấy buổi", "tính tiền tháng này", "Nam đóng tiền rồi".
- **Hướng làm:**
  - Module `worklog`. Mỗi công việc tính theo giờ, theo ca hoặc theo buổi; hệ số tăng ca do bạn nhập.
  - Hết ca trong thời khóa biểu thì bot hỏi đủ ca không.
  - Cuối tháng ra số buổi và số tiền, kèm mã QR gửi phụ huynh. Bấm "Đã nhận" thì ghi khoản thu.
- **Bảng:** `work_job(name_enc, pay_kind, rate, overtime_percent)`, `work_log(job_id, on_date, minutes, units, paid_entry_id)`.
- **Dễ nhầm:** "gia sư 200k một buổi" là đơn giá, không phải tiền đã nhận.
- **Vì sao đáng làm:** đây là bản thử nhỏ cho hướng gia sư ở [kế hoạch 03](03-HUONG-MO-RONG.md), dùng cho chính bạn trước.
- **Xong khi:** ca qua nửa đêm, đổi giá giữa tháng đều tính đúng.

#### 52. Lịch ôn thi 🟡

- **Hiện có:** "thi Giải tích ngày 15/1 còn 5 chương chưa học" không hiểu.
- **Hướng làm:** module `examplan`. Chia phần còn lại vào các ngày trước khi thi, chừa 2 ngày cuối để ôn lại, tránh giờ đã bận bằng bộ tìm giờ trống có sẵn. Mỗi tối hỏi đã xong chưa, trễ thì chia lại. Nối với đếm giờ tập trung và thẻ ôn.
- **Bảng:** `exam_plan(title_enc, exam_at, reserve_days)`, `exam_unit(plan_id, label_enc, planned_on, done_on)`.
- **Dễ nhầm:** "thi 15/1" không có phần cần học thì chỉ là lời nhắc.
- **Xong khi:** không đủ ngày thì nói thẳng mỗi ngày phải học mấy phần; hai môn gần nhau không dồn vào một ngày.

#### 53. Điểm trung bình 🟢

- **Hiện có:** "điểm Toán 8.5 3 tín chỉ" không hiểu.
- **Bạn nhắn:** "điểm trung bình của mình bao nhiêu", "cần mấy điểm Lý để được 3.2", "học lại Toán được 9".
- **Hướng làm:** module `grade`. Thang 10, thang 4 và bảng đổi điểm chọn theo trường của bạn, vì mỗi trường một khác.
- **Bảng:** `course_grade(term, name_enc, credits, score)`, `grade_setting(scale, retake_rule)`.
- **Dễ nhầm:** "điểm hẹn 8h30", "điểm danh", "thời điểm".
- **Xong khi:** tính ngược đúng; mục tiêu không thể đạt thì nói là không thể.

#### 54. Tra từ Anh–Việt 🟡

- **Hiện có:** "resilient nghĩa là gì" không hiểu.
- **Hướng làm:** module `dictionary`, dùng dữ liệu [Wiktionary tiếng Việt](https://kaikki.org/viwiktionary/), có khoảng 119.000 từ tiếng Anh kèm nghĩa tiếng Việt. Lọc còn từ, loại từ, nghĩa; đọc từ đĩa để không tốn RAM của VPS. Nút "Thêm vào thẻ ôn", "Mỗi ngày 5 từ".
- **Giấy phép:** CC BY-SA và GFDL. Phải ghi nguồn trong bot, và file dữ liệu đã chỉnh cũng phải giữ giấy phép đó.
- **Lưu ý:** món này tra từng từ. Dịch cả câu thuộc món 66.
- **Dễ nhầm:** "ý nghĩa của việc này", "nghĩa là mai nghỉ à".
- **Xong khi:** 200 từ thông dụng đều có nghĩa; gõ sai thì gợi ý từ gần nhất.

### Đợt M · Người thân và nhóm

#### 55. Nhắc hộ người khác 🟡

- **Hiện có:** "nhắc mẹ uống thuốc lúc 8h tối" đặt nhắc cho **bạn**. "Nhắn cho Lan: mai họp 8h nhé" cũng bị hiểu là lịch của bạn.
- **Hướng làm:**
  - Module `relay`. Người nhận phải đồng ý một lần bằng mã mời, dùng lại cách mời của ví chung.
  - Lần đầu, bot hỏi "Nhắc bạn hay nhắn thẳng cho mẹ?" rồi nhớ lựa chọn.
  - Mẹ nhận tin có ghi ai nhờ, bấm "Xong" thì bạn được báo. Quá 30 phút chưa bấm cũng báo bạn.
- **Bảng:** `relay_contact(person_id, alias_enc, accepted_at, muted_at)`, `relay_reminder(reminder_id, to_user_id, answered_at)`.
- **Hằng số:** `MAX_PER_DAY` 10 tin cho một người.
- **An toàn:** không gửi trong giờ yên lặng của người nhận.
- **Xong khi:** có test riêng chứng minh người chưa đồng ý không nhận được tin nào.

#### 56. Báo bình an 🟡

- **Hiện có:** "10 giờ tối mình chưa về thì báo cho mẹ" không hiểu.
- **Học từ:** [Snug](https://snug.helpscoutdocs.com/article/25-welcome-to-snug), bấm xác nhận trước giờ hẹn, quá giờ thì báo người thân.
- **Hướng làm:** module `safecheck`. Tới giờ bot hỏi bạn về chưa, hỏi lại sau 15 phút, thêm 10 phút nữa không trả lời thì nhắn người thân đã đồng ý ở món 55. Có kiểu hằng ngày cho người già ở một mình.
- **Bảng:** `safe_check(deadline_at, daily, contact_id, note_enc, status)`.
- **Lưu ý:** không phải dịch vụ cấp cứu. Mất mạng hoặc bot ngừng thì không báo được, nên phải xong dòng 9 ở mục 1 trước và nói rõ khi bật.
- **Xong khi:** trả lời ở kênh nào cũng dừng đếm; đổi giờ, hủy đều đúng.

#### 57. Chia tiền nhóm 🟡

- **Hiện có:** nhóm mới có quỹ thu trước (món 27), chưa có chia sau.
- **Bạn nhắn trong nhóm:** "mình trả 600k tiền lẩu, chia 4 người", "trừ Lan ra", "ai nợ ai", "Nam chuyển mình rồi".
- **Hướng làm:**
  - Module `groupbill`. Khi chốt, gộp các khoản để số lần chuyển ít nhất, giống ["simplify debts" của Splitwise](https://splitwise.uservoice.com/knowledgebase/articles/107220-what-does-the-simplify-debts-setting-do).
  - Mỗi người có nút lấy mã QR của người mình phải trả. Người nhận bấm "Đã nhận" mới tính là xong.
  - Bấm "Phần của mình" thì chỉ người bấm thấy câu trả lời, nhờ [loại tin mới của Telegram](https://core.telegram.org/bots/api#ephemeral-messages-and-commands).
- **Bảng:** `group_bill(title_enc, paid_by, amount, on_date)`, `group_bill_share(bill_id, member_id, amount)`, `group_settlement(from_id, to_id, amount, confirmed_at)`.
- **Dễ nhầm:** "chia việc", "chia đội"; đóng quỹ thuộc món 27.
- **Xong khi:** tổng phải trả luôn bằng tổng được nhận, tiền lẻ cộng đúng, hai người ghi cùng lúc không mất khoản.

#### 58. Trực nhật xoay vòng, bốc thăm 🟢

- **Hiện có:** "bốc thăm Nam, Lan, Hùng" không hiểu.
- **Bạn nhắn:** "trực nhật: Nam, Lan, Hùng, mỗi tuần đổi", "tuần này ai đổ rác", "đổi lượt với Lan", "chia 10 người thành 2 đội", "tung đồng xu".
- **Hướng làm:** module `dutyroster`. Đổi lượt phải được người kia đồng ý. Bốc thăm dùng `SecureRandom` và hiện đủ danh sách tham gia. Phần bốc thăm dùng được cả trong chat riêng.
- **Bảng:** `duty_roster(title_enc, period, next_on, turn)`, `duty_member(roster_id, member_id, position)`.
- **Xong khi:** có người rời nhóm thì vòng xoay vẫn chạy; tạm dừng dịp Tết được.

#### 59. Giờ rảnh chung 🟡

- **Hiện có:** "mời Lan đi cà phê thứ 7, Lan rảnh lúc nào" thì bot đưa ra giờ rảnh của **bạn**.
- **Bạn nhắn trong nhóm:** "tuần này cả nhóm rảnh lúc nào", "chốt tối thứ 6".
- **Hướng làm:** module `grouptime`. Bot đưa 6 đến 10 khung giờ, mỗi người bấm khung mình rảnh. Ai cho phép thì bot tự điền từ lịch của họ, chỉ lấy bận hay rảnh. "Chốt" thì đặt nhắc cho cả nhóm và gửi file lịch.
- **Bảng:** `meet_plan(title_enc, closes_at)`, `meet_slot(plan_id, starts_at, ends_at)`, `meet_answer(slot_id, member_id, free)`.
- **Xong khi:** có test riêng chứng minh không ai thấy nội dung lịch của người khác.

### Đợt N · Kênh mới, kết nối

#### 60. Zalo Bot miễn phí 🟡

- **Vì sao:**
  - Telegram [bị yêu cầu chặn ở Việt Nam](https://e.vnexpress.net/news/tech/tech-news/vietnam-orders-telecom-operators-to-block-telegram-4889832.html) từ tháng 5/2025. Từ tháng 7/2025 [có lúc vào lại được, không đều giữa các mạng](https://www.vietnamplus.vn/telegram-bat-ngo-truy-cap-duoc-tro-lai-tai-viet-nam-post1048792.vnp). Mình không tìm thấy thông báo bỏ chặn.
  - Bot đã nối được Zalo OA nhưng chưa bật, và OA chỉ cho nhắn trong một khoảng thời gian sau khi người dùng nhắn tới.
- **Gói miễn phí:** [tối đa 3 bot, 50 người mỗi bot, 3.000 tin mỗi tháng, 3 nhóm chat (thử nghiệm)](https://bot.zaloplatforms.com/). Gói 129.000 đ mỗi tháng còn ghi "Sắp ra mắt".
- **Hướng làm:**
  - Gói `channel/zalobot`, thêm một `ChannelAdapter` mới, kiểm mã bí mật của [webhook](https://bot.zaloplatforms.com/docs/webhook/).
  - Tài liệu không nói tới nút bấm, nên dùng cách trả lời bằng số đang có. Tin dài quá [2.000 ký tự](https://bot.zaloplatforms.com/docs/apis/sendMessage/) thì cắt ra.
  - Đếm số tin trong tháng, tới 80% thì gộp lời nhắc và báo bạn.
- **Chưa rõ, phải thử thật:** tài liệu không nói bot có được nhắn trước bất cứ lúc nào không. Bot nhắc việc bắt buộc phải nhắn trước, nên thử điều này **đầu tiên**, trước khi viết phần còn lại.
- **Quy định của Zalo:** tên bắt đầu bằng "Bot", phải cho người dùng biết đang nói chuyện với phần mềm.
- **Cần bạn:** tự tạo bot và tự đặt mã trên máy chủ.
- **Xong khi:** gộp được với tài khoản Telegram bằng `/lienket`; 7 ngày liền không sót lời nhắc nào.

#### 61. Thông báo đẩy từ web 🟡

- **Hiện có:** web cài được như ứng dụng (món 28), chưa báo được khi đang đóng.
- **Hướng làm:** module `webpush` theo chuẩn Web Push, miễn phí, khóa tự tạo trên máy chủ. Là đường dự phòng khi Telegram không vào được. Màn hình khóa chỉ hiện "Có lời nhắc" nếu bạn chọn ẩn.
- **iPhone:** [từ iOS 16.4](https://webkit.org/blog/13878/web-push-for-web-apps-on-ios-and-ipados/), phải thêm web vào màn hình chính rồi bấm nút cho phép.
- **Bảng:** `web_push_device(endpoint_enc, keys_enc, label_enc, last_ok_at)`.
- **Xong khi:** không báo trùng với Telegram; gỡ ứng dụng thì địa chỉ cũ tự bị xóa.

#### 62. Đọc lịch Google, Outlook 🟡

- **Hiện có:** một chiều, điện thoại đọc lịch của bot (món 4). Bot không biết lịch ngoài nên tìm giờ trống có thể sai.
- **Hướng làm:**
  - Module `calendarimport`. Bạn dán ["địa chỉ bí mật ở định dạng iCal"](https://support.google.com/calendar/answer/37648) của Google Calendar. Bot chỉ đọc, không cần đăng nhập Google.
  - Tải lại 30 phút một lần bằng `PageFetcher` đã chặn địa chỉ nội bộ. Đọc lịch lặp bằng thư viện như ical4j, kiểm giấy phép trước khi thêm.
  - Lịch ngoài hiện trong "mai có gì", tin sáng, tìm giờ trống và cảnh báo trùng giờ.
- **Bảng:** `calendar_source(url_enc, label_enc, last_ok_at)`, `calendar_busy(source_id, starts_at, ends_at, title_enc)`.
- **Lưu ý:** ai có địa chỉ này đều đọc được lịch của bạn, nên bot mã hóa và không hiện lại. Lỡ lộ thì bấm Reset trong Google. Tài khoản công ty, trường học có thể không có mục này.
- **Xong khi:** lịch lặp, buổi bị hủy lẻ, sự kiện cả ngày và múi giờ khác đều đúng.

#### 63. Siri, nút Chia sẻ, chuyển tiếp tin, vị trí 🟡

- **Hiện có:** bot chỉ nhận chữ, ảnh, tệp và giọng nói trong khung chat. Code chưa đọc vị trí, danh thiếp, và chưa biết một tin là chuyển tiếp.
- **Hướng làm,** bốn bước nhỏ:
  1. **Tin chuyển tiếp:** đó là lời người khác nên không tự ghi, mà hỏi đặt lịch, lưu, ghi chi hay tóm tắt.
  2. **Vị trí:** lưu chỗ gửi xe, quán ngon vào sổ chỗ để đồ. "Xe mình để đâu" thì gửi lại bản đồ.
  3. **Danh thiếp:** lưu vào liên hệ.
  4. **Siri và nút Chia sẻ:** iPhone dùng Phím tắt gửi câu nói tới bot, Android dùng nút Chia sẻ của web đã cài.
- **Bảng:** `quick_key(key_hash, label_enc, last_used_at, revoked_at)`; thêm tọa độ đã mã hóa ở `kept_item`.
- **An toàn:** mã của Siri chỉ được thêm, không đọc được dữ liệu, thu hồi được từng mã.
- **Xong khi:** tin chuyển tiếp có số tiền không bao giờ tự thành khoản chi.

#### 64. Gọi bot trong khung chat khác 🟡

- **Hiện có:** chưa có.
- **Bạn gõ khi đang chat với bạn bè:** `@tên_bot qr 200k`, `@tên_bot rảnh mai`, `@tên_bot wifi nhà`.
- **Hướng làm:** `InlineQueryService` trong `channel/telegram`, dùng [chế độ inline](https://core.telegram.org/bots/inline). Chỉ bạn thấy kết quả cho tới khi bấm gửi.
- **Chỉ cho gọi:** mã QR nhận tiền, giờ rảnh, bình chọn, ghi chú bạn đánh dấu được chia sẻ. Không bao giờ có số tiền, nợ, sức khỏe, mật khẩu.
- **Cần bạn:** bật `/setinline` trong BotFather.
- **Xong khi:** tài khoản khác gõ đúng câu đó không thấy gì của bạn.

#### 65. Trang web cho tính năng mới 🔴

- **Hiện có:** chưa có trang cho thời khóa biểu, thuốc, xe, sức khỏe, thẻ ôn, nhật ký, danh sách, ví chung, tiền trọ, duyệt sao kê.
- **Hướng làm:** một khung dùng chung cho danh sách, chi tiết, sửa, xóa; mỗi module thêm một controller mỏng gọi service có sẵn. Thứ tự: duyệt sao kê, thời khóa biểu, danh sách, ví chung (kèm xuất Excel), thuốc và sức khỏe, xe và tiền trọ, thẻ ôn và nhật ký. Trang của các đợt H đến M thêm dần theo khung này.
- **Xong khi:** một bộ test gọi thử mọi địa chỉ mới bằng tài khoản khác và không đọc được gì; dùng tốt trên điện thoại, nền sáng và tối.

### Đợt O · AI 💰

#### 66. AI dùng được mọi tính năng 🔴 💰

- **Hiện có:** món 30 (đang tắt) chỉ đoán một câu khó thành một câu lệnh.
- **Bạn nhắn:** "chuyến Đà Lạt tháng 10 hết bao nhiêu, ở khách sạn nào", "tuần sau mình bận hôm nào nhất", "dịch sang tiếng Anh: tôi đang bận".
- **Hướng làm:** mở rộng `aihelp`, mỗi tính năng khai một công cụ cho AI. Công cụ đọc thì chạy ngay trong dữ liệu của bạn. Công cụ ghi chỉ tạo bản xem trước để bạn bấm. Soạn tin dài, tóm tắt bài và dịch câu cũng đi đường này.
- **Chi phí ước tính cho 1.000 câu**, theo [giá công bố](https://platform.claude.com/docs/en/about-claude/pricing) ngày 23/12/2026:

| Mô hình | 1.000 câu | Ghi chú |
|---|---:|---|
| Haiku 5.5 | khoảng 29.000 đ | Rẻ nhất |
| Sonnet 5.6 | khoảng 570.000 đ | |
| Opus 5.6 | khoảng 1.140.000 đ | Cùng giá với mô hình đang ghi sẵn trong cấu hình |

  Cách tính: mỗi câu gọi 2 lượt, tổng 8.500 token vào và 500 token ra, 26.000 đ một đô. Chưa kể phần AI suy nghĩ thêm, nên phải đo thật trên 200 câu trước khi bật. Lần nạp đầu tối thiểu 5 đô, đủ khoảng 4.500 câu với Haiku.
- **Riêng tư:** từng người tự bật. Che số điện thoại, số tài khoản, mật khẩu bằng `OutboundMasker`. Sức khỏe và nhật ký mặc định không gửi đi.
- **Hằng số:** trần chi mỗi tháng do bạn đặt. Hết trần thì bot quay về cách hiểu bằng quy tắc như hiện nay.
- **Xong khi:** trên các câu cất riêng bot chưa hiểu, số câu đúng tăng mà ghi sai vẫn bằng 0. So Haiku với Sonnet rồi mới chọn.

#### 67. Đọc ảnh thành lịch, khoản chi 🟡 💰

- **Hiện có:** `/ocr` đọc hóa đơn trên máy này. VPS chưa cài phần đọc ảnh và nghe giọng nói.
- **Hướng làm:** module `imagereading`. Ảnh thời khóa biểu ra bảng xem trước của món 2; thiệp mời, giấy hẹn khám ra lời nhắc; hóa đơn ra từng khoản chi. Hóa đơn in rõ thì dùng bộ đọc có sẵn, ảnh khó mới gọi AI.
- **Chi phí ước tính:** mỗi ảnh lớn khoảng 30 đ với Haiku 5.5, 540 đ với Sonnet 5.6.
- **Riêng tư:** hỏi trước khi gửi ảnh ra ngoài. Ảnh giấy tờ tùy thân thì không gửi.
- **Cần bạn:** 5 ảnh thời khóa biểu và các ảnh hóa đơn đã nhắc ở [kế hoạch 13](13-KE-HOACH-TRAIN-TOAN-BO.md).
- **Xong khi:** luôn cho xem trước; đọc không chắc ô nào thì tô ô đó để bạn sửa.

## 5. Chống hiểu nhầm giữa 67 món

Càng nhiều món càng nhiều từ dùng chung. Đây là những từ phải có test riêng ngay từ đầu:

| Từ | Có thể là | Phân biệt bằng |
|---|---|---|
| hết hạn | Đăng kiểm xe (5), dùng thử (40), đồ ăn, giấy tờ (44), hạn nộp | Danh từ đứng trước |
| trả | Trả nợ, trả góp (38), trả đồ (46) | Có tên người và tiền, có chữ "góp", hay có đồ vật |
| mượn | Tiền (sổ nợ), đồ (46) | Có số tiền hay có đồ vật |
| mừng, lì xì | Hiếu hỉ (37), "mừng quá" | Có người và số tiền, ai đưa cho ai |
| buổi, ca | Thời khóa biểu (2), tính công (51), "buổi sáng" | Sắp tới hay đã làm xong |
| chạy | Chạy bộ (50), chạy Grab (thu nhập), "chạy deadline" | Đơn vị km, phút hay tiền |
| thay | Thay nhớt (5), thay lõi lọc (45), "thay đổi" | Vật được thay |
| ngủ | Giấc ngủ đã qua (50), nhắc đi ngủ | "hôm qua", "tối qua", hay giờ sắp tới |
| điểm | Điểm thi (53), điểm hẹn, điểm danh | Có tên môn hoặc tín chỉ |
| nghỉ | Ngày lễ (47), nghỉ một buổi học (2), soạn đơn xin nghỉ (25) | Hỏi hay báo |
| hũ, quỹ, ví | Hũ (41), quỹ nhóm (27), ví chung (12) | Đang ở nhóm hay chat riêng |
| nhắc, nhắn cho | Nhắc hộ (55), soạn tin (25), lịch của mình | Người đó đã đồng ý nhận tin chưa |

**Thứ tự đọc câu trong `FeatureKind`:** món có dấu hiệu chắc chắn đứng trước (36, 38, 37, 46, 51, 44). Món chung chung như 34, 42, 48 đứng cuối.

## 6. Train

Giữ cách làm của [kế hoạch 18](18-KE-HOACH-TRAIN-30-TINH-NANG.md): mỗi món ít nhất 1.000 đoạn, soạn 1.100, cất riêng khoảng 20% để chấm. Tổng cộng **40.700 đoạn**. Mỗi đợt soạn hội thoại trước, đo điểm xuất phát, rồi mới viết code. Cách soạn theo [kế hoạch 20](20-KE-HOACH-TRAIN-30000-DONG.md): đếm theo cách nói khác nhau, không ghép mẫu cho đủ dòng.

**Câu của người thật đã có sẵn trong dự án**

| Nguồn | Số câu | Dùng cho |
|---|---:|---|
| Tatoeba, chuyện ăn uống | 1.063 | 48 |
| VietMed và Tatoeba, sức khỏe | 1.160 | 50 |
| MASSIVE, đặt và hỏi lịch | 1.354 | 32, 47, 62 |
| Tatoeba, chuyện học | 621 | 52, 53 |
| Tatoeba, nhà cửa và gia đình | 491 | 45, 47, 55 |
| SMS: ngân hàng 67, OTP 153, quảng cáo 293 | 513 | 36 |
| MASSIVE, hỏi nghĩa của từ | 258 | 54 |
| MASSIVE, tính toán | 77 | 42 |

**Chưa có câu thật nào** cho hiếu hỉ, chấm công, trả góp, chia tiền nhóm, trực nhật. Các món này phải tự soạn, nên câu bạn nhắn thật là quý nhất.

**Khi nào coi là đạt:** ghi sai bằng 0, đúng từ 95% phần mở và 85% phần cất riêng, bộ cũ không giảm điểm.

## 7. Chưa đưa vào, và vì sao

| Ý tưởng | Vì sao |
|---|---|
| Tra phạt nguội | Kênh chính thức [bắt nhập mã xác nhận](https://www.momo.vn/tin-tuc/tin-tuc-su-kien/cach-tra-cuu-phat-nguoi-nhanh-va-chinh-xac-ngay-7208) để chặn máy, và mình chưa thấy API chính thức. Bot có thể nhắc bạn tự tra mỗi tháng bằng món 45 |
| Lịch cắt điện | Mỗi vùng một trang riêng, chưa thấy API công khai |
| Theo dõi đơn hàng | API như của [GHTK](https://ghtk.vn/blog/ghtk-api/) dành cho người bán, người nhận không dùng được |
| Sổ của bé, lịch tiêm | Quy định vừa đổi theo [Thông tư 13/2026/TT-BYT](https://thuvienphapluat.vn/van-ban/The-thao-Y-te/Thong-tu-13-2026-TT-BYT-hoat-dong-tiem-chung-705873.aspx?tab=4). Phải có bảng mốc tuổi chính thức rồi mới làm |
| Chu kỳ kinh nguyệt | Làm được như món 16, nhưng dữ liệu rất nhạy cảm nên chỉ làm khi bạn muốn |
| Ghi âm cuộc họp dài | Bộ nghe hiện chỉ nhận đoạn 30 giây, VPS chỉ có 2 GB RAM |
| Nhắc khi tới gần một nơi | Bot Telegram chỉ biết vị trí khi bạn tự chia sẻ |
| Bản cho gia sư, trung tâm | [Kế hoạch 03](03-HUONG-MO-RONG.md) đặt điều kiện phải phỏng vấn trước. Món 51 là bản thử nhỏ |
| Facebook Messenger | Kế hoạch 03 để sau, khi có khách yêu cầu |
| Mua bán chứng khoán, chuyển tiền | Không làm. Bot chỉ ghi chép và nhắc |

## 8. Cần bạn

| Việc | Cho món | Khi nào |
|---|---|---|
| Cho biết dùng iPhone hay Android, bản hệ điều hành nào | 36, 61, 63 | Trước đợt I |
| Gửi 3 đến 5 tin báo số dư thật, đã che số tài khoản và số dư | 36 | Trước đợt I |
| Nhờ một người thân dùng thử | 55, 56 | Đợt M |
| Tạo Zalo Bot, tự đặt mã trên máy chủ | 60 | Khi muốn dùng Zalo |
| Bật chế độ inline trong BotFather | 64 | Đợt N |
| Cho biết có định thu tiền người dùng không | 49, 60 | Trước đợt K |
| Quyết có dùng AI trả phí không, mô hình nào, trần mỗi tháng | 66, 67 | Trước đợt O |
| Đồng ý mỗi lần đưa lên VPS | Tất cả | Sau từng đợt |

Đợt 0 và đợt H không cần gì từ bạn, bắt đầu được ngay.

## 9. Các mốc kiểm tra

Sau mỗi đợt:

1. Chạy đủ bộ test, 1.500 đoạn ngữ cảnh và hội thoại của cả 30 món cũ. Điểm cũ không được giảm.
2. Hỏi chéo theo bảng ở mục 5.
3. Chạy thử file cơ sở dữ liệu mới trên một bản sao ở VPS, và khởi động thử với đúng công tắc của máy chủ. Chiều 23/12 bot từng ngừng vì thiếu bước này.
4. Sao lưu, đưa lên khi bạn đồng ý, giữ bản cũ để quay lại.
5. Bạn dùng vài ngày rồi mới sang đợt sau.
