# 34 · Kế hoạch cập nhật bot

> Lập ngày 30/12/2026, dựa trên mã `d8aa135`, số liệu đếm trên máy chủ và các nguồn ở cuối tệp.
> Kế hoạch này thay thứ tự ưu tiên của [kế hoạch 26](26-KE-HOACH-HIEN-DAI-HOA.md). Đợt 2 của kế hoạch đó đã xong.

## Tình trạng (cập nhật 30/12/2026)

**Mã của cả 7 đợt đã viết xong, trừ các mục ghi “chưa làm”.** Đã đưa lên máy chủ tối 30/12/2026. Chưa ai thử hết trên Telegram thật, Zalo Bot còn tắt.

> **Đính chính:** bản đầu của kế hoạch này nói bot chưa ghi được “ăn sáng 25k, cafe 15k”. Điều đó sai. Khi chạy thử, bot đã hiện hai khoản kèm nút Lưu cả 2. Đợt 1 chỉ sửa các câu còn lỗi như “30k ăn và 50k xe” và “đi chợ 12k và trà sữa 25k”.

**Còn chờ bạn hoặc chờ thử thật**

| Việc | Cần gì |
|---|---|
| Email báo khi bot hỏng | Tài khoản Healthchecks.io, hai đường dẫn ping |
| Bản sao lưu ngoài máy chủ | Chọn nơi lưu, chạy `rclone config`, cất mật khẩu |
| Đo thời gian ngắt khi deploy | Ba lần deploy bằng `ops/deploy.sh` |
| Đọc giọng nói, hóa đơn trên máy chủ | Chạy `ops/deploy.sh media`, vài chục tin thoại và hóa đơn thật |
| Giao diện Telegram mới | Dùng thử trên iPhone, Android và máy tính |
| AI cho câu khó | API key, mức chi, khoảng 100 câu thật có đồng ý |
| Zalo Bot | Token, rồi thử nhắn sau 1, 3 và 8 ngày im lặng |
| Dọn jar cũ trên máy chủ | Bạn đồng ý xóa |

## Đọc nhanh

**Bot đang được dùng gần như mỗi ngày để ghi tiền, còn phần lớn tính năng khác chưa ai dùng.** Vì vậy nên làm phần ghi tiền thật nhanh trước, rồi mới tới giọng nói, giao diện mới và AI.

| Đợt | Bạn sẽ thấy gì | Cỡ | Cần bạn |
|---|---|---|---|
| 1 · Ghi tiền nhanh | Nhắn “ăn sáng 25k, cafe 15k” là ghi đủ hai khoản; sửa tin là sửa khoản | Vừa | Không |
| 2 · Chạy chắc | Bot hỏng thì bạn nhận tin; deploy ngắt ngắn hơn; có bản sao lưu ở nơi khác | Vừa | Tài khoản theo dõi, nơi giữ bản sao |
| 3 · Giọng nói và hóa đơn | Nói một câu hoặc chụp hóa đơn, xem trước rồi lưu | Vừa | Vài chục tin thoại và hóa đơn thật; có thể nâng máy chủ |
| 4 · Giao diện Telegram mới | Bảng thu chi dễ đọc, nút có màu, trả lời riêng trong nhóm | Vừa | Dùng thử |
| 5 · Nhắc đúng lúc | Chọn giờ hoãn, lặp tính từ lúc làm xong, luân phiên việc nhà | Vừa | Không |
| 6 · AI cho câu khó | Câu quy tắc không hiểu thì AI đề xuất, bạn bấm Lưu | Lớn | API key, mức chi |
| 7 · Đường dự phòng | Nhận nhắc qua Zalo hoặc thông báo web khi Telegram khó vào | Lớn | Tài khoản Zalo |

**Nên bắt đầu với đợt 1.** Riêng Zalo nên thử nhỏ sớm, vì chưa rõ bot Zalo có được nhắn trước hay không.

## Bot đang được dùng thế nào

Mình chỉ đếm số dòng trên máy chủ, không đọc nội dung.

| Số đo | Kết quả | Ý nghĩa |
|---|---:|---|
| Khoản thu chi | 55, của 2 người | Từ 15 tới 28/12, 13 trên 14 ngày có khoản được ghi |
| Lời nhắc | 11, của 1 người | 10 cái tạo trong tuần 14/12, chỉ 1 cái trong tuần 21/12 |
| Tài khoản | 4 | 2 người có ghi dữ liệu tiền |
| Câu bot chưa hiểu | 6 | Chưa đủ để kết luận bot hiểu tốt hay kém |
| Việc nhà, đi chợ, thuốc, xe, nhật ký | Chưa thấy dữ liệu | Tính năng đã có nhưng chưa ai dùng |

**Kết luận:** chưa nên thêm nhóm tính năng mới. Mỗi đợt dưới đây chỉ làm nhanh hơn, dễ thấy hơn hoặc chắc hơn những gì đã có.

## Học được gì từ bot khác

| Nguồn | Điều đáng học | Bot mình hiện nay |
|---|---|---|
| [bot-chi-tieu](https://github.com/NguyenXuanCanh/bot-chi-tieu) | Ghi nhiều khoản trong một tin; trả lời tin của bot để sửa | Đã ghi được nhiều khoản và sửa bằng cách trả lời |
| [family-budget-vn](https://github.com/minhnove/family-budget-vn) | Nhiều dòng một tin; nút đổi nhóm chi; 21h nhắc nếu cả ngày chưa ghi; báo khi chạm 80% ngân sách | Đã có báo hạn mức. Chưa có nhắc cuối ngày |
| [finance-secretary](https://github.com/vxtor012/finance-secretary) | Quy tắc đọc trước, AI chỉ đề xuất và có giới hạn lượt mỗi ngày; nhắc hóa đơn trước 3 ngày | Cách tổ chức giống hướng của mình. AI đang tắt |
| [gemini_finace_bot](https://github.com/nmploc/gemini_finace_bot) | Xem trước có nút Lưu, Đổi nhóm, Hủy; hoàn tác chọn từ 5 khoản gần nhất | Có nút Sửa, Xóa |
| [Skeddy](https://skeddy.me/) | Hoãn từ 15 phút tới 1 ngày; lịch lặp quản lý trong Mini App | Hoãn cố định 10 phút, 1 giờ, sang mai |
| [Donetick](https://github.com/donetick/donetick) | Lặp tính từ ngày làm xong; tự luân phiên người làm | Có việc nhà. Cần rà lại hai cách này |
| [dodo](https://pkg.go.dev/github.com/mtzanidakis/dodo) | Nhắc lại tới khi xong, nhịp theo mức quan trọng | Đã có nhắc dai |
| [Todoist Ramble](https://www.todoist.com/help/articles/dictate-and-add-tasks-with-ramble-P1Raq7vVF) | Nói liền nhiều việc, xem trước, nói “bỏ cái đó” để sửa | Mã nhận giọng nói đã có, máy chủ chưa bật |
| [Dola, Toki](https://www.producthunt.com/products/dola/reviews) | Người dùng khen nhập bằng giọng nói và ảnh, nhưng chê chỉ xem lịch qua chat thì khó | Có trang web, nên mở đúng trang từ nút trong chat |
| [Cleo](https://www.moneycrashers.com/cleo-review/) | Tổng kết cuối tuần rồi mời hỏi tiếp | Đã có tổng kết tuần, nhưng phải tự bật |
| [ChatGPT Pulse](https://help.openai.com/en/articles/12293630-chatgpt-pulse) | Bị ngừng, chuyển sang lịch do người dùng tự đặt | Tin chủ động phải do người dùng chọn |
| [OpenClaw](https://www.kaspersky.com/blog/openclaw-vulnerabilities-exposed/55263/) | Bài học ngược: AI có quá nhiều quyền thì dễ bị câu lệnh lạ điều khiển | AI chỉ được đề xuất, không tự ghi |

Phần lớn bot mã nguồn mở ở trên rất nhỏ, vài sao trên GitHub. Mình lấy ý tưởng về cách dùng, không lấy mã.

## Đợt 1 · Ghi tiền nhanh

- [x] **Nhiều khoản trong một tin:** “ăn sáng 25k, cafe 15k, gửi xe 5k”, hoặc mỗi khoản một dòng. Bot hiện từng khoản, tổng và một nút Lưu tất cả.
  - *Khoản chưa rõ thu hay chi thì đoán là chi và đánh dấu để bạn xem lại trước khi lưu.*
  - Khoản nào không rõ thì hỏi riêng khoản đó.
  - Không tách nhầm “750g 90k, 1kg 115k”, “rút 500k, phí 3k” hoặc “200k gồm cơm 150k, nước 50k”.
- [x] **Sửa tin đã gửi thì sửa khoản đã ghi.** Telegram có gửi tin báo sửa, nhưng bot chưa nhận loại này. Bot trả lời số cũ và số mới, không âm thầm đổi.
- [x] **Nút Đổi nhóm** ngay dưới tin vừa ghi, gợi ý 4 nhóm hay dùng. Bot nhớ lựa chọn cho lần sau của riêng người đó.
- [x] **Hoàn tác khoản tiền** bằng bút toán đảo để vẫn còn lịch sử.
  - *Làm khác: nút Hoàn tác xóa hẳn khoản vừa ghi, không tạo bút toán đảo, nên không còn dấu vết trong sổ.*
- [x] **Nhắc cuối ngày**, chỉ gửi khi cả ngày chưa ghi gì. Bot hỏi một lần có muốn bật không. Bỏ qua 3 lần liền thì tự dừng và báo cách bật lại.
- [x] **Tổng kết tuần:** mời bật bằng một nút sau tuần đầu có ghi tiền. Dưới tin có nút “So tháng trước” và “Khoản lớn nhất”.

**Phần mã:** `expense`, `ledger`, `insight`, `channel/telegram`, `conversation`.

**Xong khi**
- 200 câu nhiều khoản chưa từng dùng để sửa mã đạt ít nhất 95% đúng, và không câu nào ghi sai tổng tiền.
- Gửi lại cùng một tin, hoặc bấm Lưu hai lần, không tạo khoản trùng.
- Toàn bộ kiểm thử cũ vẫn đạt.

## Đợt 2 · Chạy chắc

**Vì sao deploy ngắt gần 3 phút?** Máy chủ là loại `e2-small`. Theo tài liệu Google, loại này chỉ được dùng lâu dài khoảng một nửa CPU của một lõi và chỉ chạy nhanh trong thời gian ngắn. Lần deploy 29/12 chạy 13 phút kiểm thử ngay trước khi thay bản, nên bot khởi động lúc CPU nhiều khả năng đang bị hãm: 156 giây, so với 34 giây khi thử. Đây là giả thuyết hợp lý nhất, chưa được đo trực tiếp.

- [x] **Chạy kiểm thử PostgreSQL ở GitHub Actions**, không chạy trên máy chủ nữa. Máy chủ chỉ khởi động thử trên bản sao dữ liệu.
- [x] **Dùng bộ đệm khởi động của Java 25** (AOT cache) theo hướng dẫn Spring Boot. Phải tạo lại mỗi lần đổi bản. Đo trước và sau trên chính máy chủ.
  - *Đo trên máy phát triển: 11,9 giây còn 6,9 giây. Chưa đo trên máy chủ.*
- [ ] **Cảnh báo từ bên ngoài:**
  - *Mã đã xong: 5 phút một nhịp, báo hỏng khi mất database, mất Telegram hoặc quá 26 giờ chưa sao lưu. Chưa bật vì chờ tài khoản.*
  - Bot báo “còn sống” mỗi phút tới một dịch vụ như Healthchecks.io, gói miễn phí có 20 mục theo dõi.
  - Việc sao lưu hằng đêm báo riêng một mục.
  - Cảnh báo gửi qua email, vì lúc bot hỏng thì không nên trông vào chính bot.
- [ ] **Sao lưu ra ngoài máy chủ:** mã hóa trước khi chép, giữ 7 bản ngày và 4 bản tuần. Khóa giải mã ghi chú cất riêng.
  - *Tệp ops/offsite.sh đã có, đã thử mã hóa rồi giải mã. Chưa chép ra ngoài lần nào.*
- [x] **Deploy một lệnh:** gom các bước đang làm tay thành tệp trong repo, hỏng thì tự dừng và giữ bản cũ.
- [ ] **Dọn máy chủ:** ổ đĩa đã dùng 55%, trong đó có 9 bản jar cũ và bản `.bak`. Giữ 3 bản gần nhất, xóa phần còn lại sau khi bạn đồng ý.

**Xong khi**
- Tắt thử bot thì email tới trong 5 phút.
- Khôi phục được từ bản sao bên ngoài trên một máy khác.
- Ba lần deploy liên tiếp ngắt dưới 60 giây.

## Đợt 3 · Giọng nói và hóa đơn

Mã đã có sẵn trong `media-runtime`, nhưng Dockerfile trên máy chủ không đóng gói phần này.

- [ ] **Đo RAM trước.** Máy chủ còn khoảng 850 MB dùng được và đang dùng một ít bộ nhớ tạm trên đĩa. Nếu bộ nhận giọng nói làm bot chậm thì nâng lên `e2-medium`, không cố nhồi.
  - *Đo trên máy phát triển: tin thoại 6 giây cần 246 MB, hóa đơn 128 MB. Chưa đo trên máy chủ.*
- [x] **Giọng nói:** bộ `viet-asr` chạy ngay trên máy chủ, không gửi âm thanh ra ngoài. Tác giả công bố tỷ lệ sai từ 16–28% tùy bộ thử, nên **luôn hiện câu nghe được và chờ bấm Lưu**.
- [x] **Nói nhiều khoản liền nhau**, dùng lại phần tách của đợt 1.
- [x] **Hóa đơn:** chỉ lấy tổng tiền, ngày và tên cửa hàng. Không cố đọc từng món.
- [x] Xếp hàng xử lý từng tệp một, có giới hạn thời gian. Một tệp hỏng không được làm bot treo.

**Xong khi**
- 50 tin thoại thật đạt ít nhất 90% đúng số tiền ở bản xem trước.
- 30 hóa đơn thật đúng tổng tiền ít nhất 27 cái.
- 10 tin thoại liên tiếp không làm lời nhắc trễ quá 1 phút.

## Đợt 4 · Giao diện Telegram mới

Bot đang gửi chữ thường và nút thường. Năm 2026 Telegram thêm nhiều kiểu mới cho bot:

- [x] **Bảng thu chi** bằng tin nhắn định dạng mới (`sendRichMessage`): nhóm chi, số tiền, so với tháng trước. Ứng dụng cũ có thể không hiện được, nên phải giữ bản chữ thường.
- [x] **Nút có màu:** Lưu nổi bật, Xóa màu đỏ. Nút đã bấm thì khóa lại.
  - *Đã có màu. Nút đã bấm vẫn bị gỡ đi như trước, không khóa lại.*
- [x] **Giờ hiển thị theo máy người xem** (`date_time`), có ích khi đi nước ngoài hoặc nhóm ở nhiều múi giờ.
- [x] **Trả lời riêng trong nhóm:** người bấm nút thấy chi tiết của mình, cả nhóm không thấy. Telegram không cam kết tin loại này luôn tới nơi, nên không dùng cho lời nhắc quan trọng.
  - *Hiện có ở nút Việc của tôi dưới tiến độ nhóm.*
- [x] **Mở đúng trang web từ chat:** nút “Xem tháng này” mở thẳng trang Thu chi, không mở trang chủ.
- [x] **Mời thêm bot vào màn hình chính** sau khi dùng được một tuần, chỉ hỏi một lần.

**Không dùng:** danh sách tích của Telegram (`sendChecklist`), vì chỉ dành cho tài khoản doanh nghiệp.

**Xong khi:** mọi tin mới có bản chữ thường thay thế, thử được trên iPhone, Android và máy tính.

## Đợt 5 · Nhắc đúng lúc

- [x] **Hoãn linh hoạt:** 15 phút, 1 giờ, tối nay, sáng mai, hoặc tự gõ. Bot đưa lên trước lựa chọn người đó hay bấm.
- [x] **Lặp từ lúc làm xong:** “thay lõi lọc nước, 3 tháng sau khi làm xong nhắc lại”.
- [x] **Luân phiên việc nhà:** xong lượt này tự chuyển sang người kế tiếp.
- [x] **Gộp tin:** nhiều lời nhắc trong cùng 5 phút thì gửi một tin, trừ thuốc và nhắc dai.
  - *Chỉ gộp các lời nhắc tới giờ trong cùng một lượt quét 30 giây. Gộp cả 5 phút thì phải gửi sớm hoặc trễ hơn giờ đã hẹn.*
- [x] **Hỏi lại khi bị bỏ qua:** một lời nhắc lặp bị bỏ qua 5 lần thì hỏi muốn đổi giờ, giảm bớt hay dừng.

Các nghiên cứu tìm được về nhắc uống thuốc đều nhỏ. Chúng ủng hộ việc xác nhận đã làm và nhắc linh hoạt, nhưng chưa có số liệu cho thấy cách hoãn nào tốt nhất. Nên đo trên chính bot.

**Xong khi:** không lời nhắc nào mất hoặc gửi hai lần trong bài thử tắt mở bot giữa chừng.

## Đợt 6 · AI cho câu khó

Giữ thiết kế ở kế hoạch 26: quy tắc hiểu trước, AI chỉ chọn việc và điền thông tin, bot kiểm tra, bạn bấm Lưu.

- [ ] **Chỉ bắt đầu khi có đủ câu thật.** Hiện mới có 6 câu chưa hiểu. Cần khoảng 100 câu người dùng đồng ý cho dùng.
- [ ] So ba model trên cùng bộ câu, lấy loại rẻ nhất đạt ngưỡng. Kế hoạch 26 ước tính khoảng $1 đến $43 mỗi tháng cho 600 câu khó.
  - *Công cụ so đã có (AiModelCompareTest) với 22 câu tự soạn. Chưa chạy vì tốn tiền API.*
- [x] Giới hạn 20 lượt mỗi người mỗi ngày và một mức trần mỗi tháng. Hết lượt thì quay về cách hiểu hiện nay.
  - *Đang là 10 lượt mỗi người mỗi ngày, tự đổi được tới 50; trần cả bot 1.000 câu mỗi tháng, đổi bằng AI_MONTHLY_LIMIT.*
- [x] Không cho AI đọc cả sổ tiền. Câu hỏi về số liệu thì bot tự tính.
- [ ] **Quyền riêng tư:** Luật Bảo vệ dữ liệu cá nhân và Nghị định 356/2025 có hiệu lực từ 1/1/2026, có quy định về chuyển dữ liệu ra nước ngoài. Mình chưa xác định được quy định áp dụng thế nào cho một bot nhỏ. Mỗi người phải tự bật AI, và cần hỏi người am hiểu luật trước khi mở cho người lạ.

**Xong khi:** ít nhất 85% câu khó ra đúng việc hoặc hỏi lại đúng ý, dưới 1% bản xem trước sai tiền hoặc ngày, và không lần nào ghi khi chưa bấm Lưu.

## Đợt 7 · Đường dự phòng khi Telegram khó vào

Telegram bị yêu cầu chặn tại Việt Nam từ tháng 5/2025. Các bài viết gần đây nói việc truy cập còn tùy nhà mạng, nên chỉ có một kênh là rủi ro.

| Cách | Ưu điểm | Vướng |
|---|---|---|
| **Zalo Bot** (khác Zalo OA) | Miễn phí 50 người, 3 nhóm, 3.000 tin mỗi tháng. Nhận được ảnh và giọng nói | Tài liệu đã đọc không nói tới nút bấm, và **chưa rõ có được nhắn trước không**. Tin dài tối đa 2.000 ký tự |
| **Thông báo web** | Không tốn phí, dùng lại trang web đang có | iPhone phải thêm trang vào màn hình chính mới nhận được |
| **Zalo OA** | Mã đã có | Chỉ gửi được trong 7 ngày từ lần nhắn cuối, theo các bài hướng dẫn. Khó dùng cho lời nhắc xa |

- [ ] **Thử nhỏ trước:** tạo một bot Zalo, gửi một tin sau 1, 3 và 8 ngày không nhắn. Không đạt thì bỏ hướng này.
- [x] Đạt thì viết `ZaloBotAdapter` theo `ChannelAdapter` đang có. Nút bấm đổi thành “nhắn 1 để xong, 2 để hoãn”.
  - *Đã viết sẵn để thử được, mặc định tắt. Chưa gọi Zalo thật lần nào.*
- [x] Thông báo web cho lời nhắc, gửi khi Telegram báo lỗi hoặc khi người dùng chọn.
- [ ] **Lịch Google hai chiều để sau cùng.** Ứng dụng ở trạng thái thử nghiệm phải đăng nhập lại mỗi 7 ngày, còn dùng chính thức thì có thể phải qua Google xét duyệt. Hiện bot đã cho Google Lịch đọc lịch một chiều.
  - *Chưa làm.*

**Xong khi:** chặn Telegram trong bài thử mà lời nhắc vẫn tới qua kênh thứ hai, và không gửi trùng.

## Không nên làm lúc này

- Thêm nhóm tính năng mới, hoặc tự soạn thêm câu để train. Câu thật có ích hơn.
- Cho AI tự ghi tiền, tự nhắn người khác hoặc chạy lệnh.
- Dùng công cụ đăng nhập Zalo cá nhân bằng mã QR. Tài khoản có thể bị khóa.
- Tự nhận giao dịch ngân hàng cho mọi người. SePay miễn phí 50 giao dịch mỗi tháng, gói kế tiếp 120.000 đ. Mã đã có, chỉ nên bật nếu bạn muốn dùng cho riêng mình.
- Tiện ích HTML trong tin nhắn (`sendWidget`). Tính năng mới ra tháng 11/2026 và trang web hiện tại đã làm được việc này.

## Đo gì để biết có tốt lên

Chỉ đếm, không lưu nội dung tin nhắn.

| Số đo | Hiện nay | Mục tiêu sau đợt 1 |
|---|---|---|
| Số ngày có ghi tiền trong 14 ngày | 13 | Giữ từ 12 trở lên |
| Khoản bị sửa hoặc xóa trong 10 phút sau khi ghi | Chưa đo | Có số gốc, rồi giảm một nửa |
| Tin phải gửi lại vì có nhiều khoản | Chưa đo | Gần 0 |
| Người có dùng trong tuần | Chưa đo | Có số gốc |

## Bạn cần quyết

1. **Nơi giữ bản sao lưu:** máy tính ở nhà hay kho đám mây (đợt 2).
2. **Có trả thêm tiền máy chủ không,** nếu giọng nói cần nhiều RAM hơn (đợt 3).
3. **Mức chi AI mỗi tháng,** kể cả chọn không dùng (đợt 6).
4. **Bot dành cho ai:** người thân hay người lạ. Mở cho người lạ thì đợt 2 và phần riêng tư phải xong trước.

## Nguồn và độ tin cậy

**Tài liệu chính thức**
- Telegram: [nhật ký thay đổi](https://core.telegram.org/bots/api-changelog), [Bot API](https://core.telegram.org/bots/api)
- Zalo Bot: [trang chủ và giá](https://bot.zaloplatforms.com/), [gửi tin](https://bot.zaloplatforms.com/docs/apis/sendMessage/), [webhook](https://bot.zaloplatforms.com/docs/webhook/)
- [Spring Boot AOT cache](https://docs.spring.io/spring-boot/4.0/reference/packaging/aot-cache.html)
- Google: [đăng nhập OAuth](https://developers.google.com/identity/protocols/oauth2), [loại máy chủ](https://docs.cloud.google.com/compute/docs/general-purpose-machines). Số CPU của `e2-small` mới đọc qua bản tóm tắt.
- [Thông báo web trên iPhone](https://webkit.org/blog/13878/web-push-for-web-apps-on-ios-and-ipados/)
- [Giá Healthchecks.io](https://healthchecks.io/pricing), [giá SePay](https://sepay.vn/bang-gia.html)
- [viet-asr](https://huggingface.co/coflar-ai/viet-asr). Tỷ lệ sai do tác giả tự công bố.

**Nguồn thứ cấp, cần kiểm lại trước khi dựa vào**
- [So sánh 4 bot nhắc việc](https://dev.to/naderevo/4-telegram-bots-for-task-management-right-in-the-messenger-comparison-in-2026-498), do tác giả của một trong bốn bot viết
- [Tình trạng Telegram tại Việt Nam](https://thuvienphapluat.vn/chinh-sach-phap-luat-moi/vn/ho-tro-phap-luat/thong-tin-huu-ich/89544/telegram-duoc-bo-chan-o-viet-nam-telegram-vi-pham-gi-ma-bi-chan-o-viet-nam)
- [Giới hạn Zalo OA](https://flownexa.ai/vi/blog/chatbot-zalo-oa-dieu-kien-chi-phi-gioi-han)
- [Tóm tắt Nghị định 356/2025](https://www.pwc.com/vn/vn/publications/legal-news-brief/20260128-new-rules-personal-data-protection.html)
- [Nghiên cứu nhắc uống thuốc](https://arxiv.org/abs/2310.13703v1)

Mình chưa dùng thử trực tiếp bot nào ở trên. Thông tin lấy từ trang giới thiệu, README và bài đánh giá.
