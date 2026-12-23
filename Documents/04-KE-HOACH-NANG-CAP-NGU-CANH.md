# 04 · Kế hoạch nâng cấp ngữ cảnh cho Bot Nhắc Việc

**Bản đề xuất 16/12/2026 · Phạm vi dự án reminder-bot · Chưa thay đổi ứng dụng**

## 1. Trải nghiệm cần đạt

Người dùng có thể nói tiếp tự nhiên, ngắt ngang để hỏi việc khác, sửa một con số, kiểm tra kết quả và hoàn tác. Khi mấy chữ “cái đó” có thể chỉ nhiều đối tượng, bot phải hỏi đúng điểm mơ hồ trước khi ghi. Mỗi thao tác phải giải thích được bằng dữ liệu đã lưu, câu vừa nhận và quyền của người gửi.

**Ưu tiên đầu tiên là thu chi và sổ nợ trong chat riêng.** Dùng chung bộ đọc tiền và quy tắc phân biệt đã thực hiện, dự định, câu hỏi, sửa sai. Mục 4A và nhóm ca D01–D32 bổ sung ngày 17/12/2026 mô tả riêng luồng thu chi. Dùng Spring Boot và cơ sở dữ liệu hiện có. Chưa cần thêm dịch vụ AI, Redis hay cơ sở dữ liệu vector.

| Lượt | Người dùng | Phản hồi hoặc hành động mong muốn |
|---|---|---|
| 1 | Tôi đang nợ Séc 2tr060k | Ghi số dư 2.060.000 đ. Chưa phát sinh thu chi. |
| 2 | Đã trả Séc 500k | Đã ghi trả Séc 500.000 đ. Còn nợ 1.560.000 đ. Kèm nút Hoàn tác và Xem lịch sử. |
| 3 | Còn bao nhiêu? | Bạn còn nợ Séc 1.560.000 đ. Đọc lại số dư hiện tại. |
| 4 | À nhầm, lúc nãy trả 450k | Xem trước việc thay khoản trả 500.000 đ thành 450.000 đ. Sau xác nhận còn 1.610.000 đ. |
| 5 | Mai 8h nhắc tôi trả nốt | Tạo lịch trả nợ Séc lúc 8h ngày mai theo múi giờ tài khoản. Khi đến hạn, đọc lại số dư. |
| 6 | Xong rồi | Nếu đang trả lời lời nhắc thì đánh dấu xong lịch. Hỏi riêng có muốn ghi trả nợ nếu vẫn còn dư. |
| 7 | Đã trả hết nợ Séc | Hiện số còn lại 1.610.000 đ để xác nhận. Sau khi đồng ý, số dư về 0 và lịch sử còn nguyên. |

**Quy ước cần chốt trước khi phát hành**. Khuyến nghị hiển thị khoản trả gốc ở mục “Tiền ra · Trả nợ”, tách khỏi tổng chi tiêu sinh hoạt để tránh cộng hai lần nếu đã ghi món mua trước đó. Nếu người dùng muốn tổng chi bao gồm trả nợ, cung cấp bộ lọc và giải thích công thức. Không âm thầm thay số báo cáo cũ. Quyết định này và bước xác nhận tất toán là đề xuất mới. Chức năng chỉ ghi sổ, không chuyển tiền. Cách tách tiền gốc và chi phí tham khảo [GnuCash, chương Loans](https://code.gnucash.org/website/docs/v2.4/C/gnucash-guide.pdf#page=92).

## 2. Hiện trạng xác định từ mã nguồn

Các đường dẫn Java dưới đây tính từ `reminder-bot/src/main/java/vn/botnhacviec/`. Đây là đánh giá tĩnh, chưa đo tỷ lệ hiểu đúng trên tin nhắn thực tế.

| Thành phần | Quan sát | Việc cần làm |
|---|---|---|
| `conversation/ConversationService.java` | Tách nhóm và chat riêng. Dạy bot, sửa, lệnh, thu chi, ghi chú, lịch và hỏi đáp đi qua nhiều nhánh có thể trả về sớm. | Giữ các cổng quyền, gom quyết định chọn ý định trước khi gọi hàm ghi. |
| `conversation/ChatEdits.java`, `ChatCoach.java` | Mục vừa xem tồn tại 30 phút. Bước sửa, xóa, bản nháp dạy bot thường 5 phút trong RAM. | Chuẩn hóa thời hạn, đối tượng, phiên bản và hành vi khi đổi chủ đề. |
| `spending/SpendingService.java`, `SpendingBatch.java` | Nhớ phạm vi báo cáo 15 phút, có xem trước nhiều khoản, chuyến đi đang mở và xác nhận riêng. Khi nhận được câu nợ, dịch vụ gọi clear. | Giữ riêng phạm vi báo cáo, đối tượng gần nhất và bản nháp. Trả nợ không tự gắn vào chuyến đang mở. |
| `spending/DebtBook.java`, migration V10 | Lưu tên mã hóa và số dư. So tên không phân biệt hoa thường, xóa dòng khi trả hết. Chưa có lịch sử trả từng phần. | Giữ ý nghĩa đặt lại số dư. Thêm mã người, lịch sử và phân biệt bên vay. |
| `spending/MoneyIntent.java`, `SpendingText.java` | Có bộ lọc dự định, câu hỏi và tiền. Nợ xử lý thêm một số dạng viết riêng. | Tách bộ đọc tiền chung. Thử lại cả ghi hàng loạt, cập nhật và hỏi đáp. |
| `assistant/AssistantService.java`, `web/DashboardService.java` | Bộ nhớ hỏi đáp 30 phút theo user ID. Web gọi assistant.answer trực tiếp. | Tách hội thoại từng phiên. Cả chat và web dùng cùng truy vấn nghiệp vụ. |
| `channel/IncomingMessage.java`, TelegramUpdateHandler, ZaloWebhook | Telegram có update_id, Zalo có msg_id trong DTO. Tin chữ tạo qua IncomingMessage.text chưa mang đủ khóa sự kiện nguồn. | Truyền định danh qua adapter đến giao dịch ghi, lưu tham chiếu tin được trả lời nếu kênh có. |
| `conversation/MessageSender.java`, PendingChoice | Lựa chọn số đã có bảng riêng, TTL 24 giờ. | Chặn lựa chọn cũ đè lên câu trả lời số tiền hoặc thời gian. Rút thời hạn riêng cho hành động tài chính. |
| `scheduler/ReminderScheduler.java`, DeliveryService, TeamJobs | Có bước nhận xử lý lịch đến hạn và gửi thông báo. | Kiểm tra trạng thái mới nhất trước khi gửi, tách gửi thông báo khỏi thay đổi nghiệp vụ. |
| `web/AccountGuard.java`, PersonalData, UserService | Đã có khóa, liên kết, xuất và xóa dữ liệu. | Thêm bảng mới vào toàn bộ vòng đời tài khoản, vô hiệu hóa nháp trên thiết bị khác khi cần. |

## 3. Kiến trúc đề xuất

```mermaid
flowchart TD
  A[Telegram / Zalo / Web] --> B[Xác thực, khóa, quyền, phạm vi]
  B --> C[Định danh sự kiện và chuẩn hóa]
  C --> D[Đọc ý định, thời gian, tiền, người]
  D --> E[Ghép ngữ cảnh và đọc dữ liệu mới nhất]
  E --> F{Quyết định}
  F --> G[Trả lời chỉ đọc]
  F --> H[Hỏi bổ sung hoặc xem trước]
  H --> I[Lưu nháp có hạn và phiên bản]
  F --> J[Kiểm tra lại quyền và phiên bản]
  J --> K[Giao dịch lưu nghiệp vụ và kết quả]
  K --> L[Gửi thông báo, đo kết quả]
```

### Ba loại bộ nhớ

| Loại | Nội dung và khóa | Hết hạn, khởi động lại |
|---|---|---|
| Phiên chat | user + tài khoản kênh hoặc phiên web + chat + workspace + chủ đề. Lưu ID đối tượng, danh sách ID vừa hiển thị theo thứ tự, bộ lọc, múi giờ và thời điểm. | Mặc định 15 phút, 30 phút với mục vừa xem. Lưu DB có hạn để phục hồi sau restart. Đọc lại quyền và bản ghi trước khi dùng. |
| Bản nháp | Một yêu cầu chờ mỗi phạm vi, mã ngẫu nhiên một lần, mục tiêu, dữ liệu mã hóa, phiên bản kỳ vọng, hạn và trạng thái. | 5 phút cho xác nhận ghi. Hủy khi khóa, đổi tài khoản, thay mục tiêu, mất quyền. Sau restart chỉ phục hồi nếu còn đủ điều kiện. |
| Dữ liệu lâu dài | Số dư, sự kiện, ghi chú, ảnh, lịch, chuyến, nhiệm vụ, tên gọi do người dùng xác nhận, mẫu /hoc. | Theo vòng đời bản ghi. Chia sẻ trong đúng tài khoản đã liên kết và quyền nhóm. Không dùng nội dung hội thoại cũ làm số dư. |

Mốc thời gian trên là cấu hình thử nghiệm. Giữ lựa chọn nhắc việc cũ của Zalo theo thời hạn hiện có nếu không xung đột. Chưa cần lưu toàn văn chat. Giới hạn tối đa một chủ đề bị ngắt và một chủ đề hiện tại, có lệnh “quay lại khoản nợ” và “quên ngữ cảnh”. Lệnh quên xóa nháp và tham chiếu, giữ sổ và lịch.

Cách biểu diễn trạng thái và trường còn thiếu tham khảo [Dialogflow Pages](https://docs.cloud.google.com/dialogflow/cx/docs/concept/page), [Parameters](https://docs.cloud.google.com/dialogflow/cx/docs/concept/parameter), [Rasa Flows](https://rasa.com/docs/reference/primitives/flows/) và [Slots](https://rasa.com/docs/reference/primitives/slots/). Áp dụng nguyên tắc, giữ các lớp Java hiện có.

### Thứ tự xử lý một tin nhắn

1. Xác thực nguồn, kiểm tra khóa và phân tách chat riêng, nhóm, phiên web. Tin nhóm không tra tài chính cá nhân kể cả khi người gửi là chủ tài khoản.
2. Nhận diện sự kiện gửi lại. Tôn trọng lệnh hủy, khóa, trợ giúp, lệnh rõ như /tim và tiền tố “ghi:”. Nội dung được trích dẫn, lời dạy bot và chữ trong ảnh luôn là dữ liệu đầu vào.
3. Nhận diện câu hỏi, phủ định, dự định, đã thực hiện, sửa sai, đặt số dư, tăng thêm, trả một phần, tất toán. Tách ý định và trường dữ liệu trước khi chọn dịch vụ. Câu “Mai nhắc trả 500k” chỉ tạo lịch. Câu “đã trả chưa?” chỉ truy vấn lịch sử.
4. Ưu tiên tham chiếu rõ trong câu, sau đó tin được trả lời, rồi câu hỏi chờ tương thích, rồi đối tượng duy nhất còn hạn. Nếu các nguồn mâu thuẫn, hỏi lại. Bí danh có dấu được ưu tiên. So không dấu chỉ để gợi ý khi chưa có bí danh đã xác nhận.
5. Khi thiếu tên, hỏi “Bạn trả 500.000 đ cho ai?” và giữ số tiền. Nếu nợ nhiều người, cho chọn theo danh sách cố định có mã. Khi nhận “Séc”, hiển thị xem trước. Không chạy lại câu rút gọn qua bộ ghi chi chung.
6. Câu hoàn chỉnh về chủ đề khác được xử lý độc lập. Hủy xác nhận ghi đang chờ nếu có nguy cơ dùng nhầm. “Có”, “1”, “xong” đứng riêng chỉ có tác dụng khi khớp một bước đang chờ. Sau hai lần chưa rõ, kết thúc nháp và đưa ví dụ cụ thể.
7. Kiểm tra quyền và phiên bản ngay khi ghi. Trả biên nhận có số trước, thay đổi, số sau và cách sửa. Tham khảo [thiết kế xác nhận](https://developers.google.com/assistant/conversation-design/confirmations) và [xử lý lỗi hội thoại](https://developers.google.com/assistant/conversation-design/errors) của Google.

## 4. Làm trước luồng trả nợ

### Quy tắc nghiệp vụ

| Câu | Hành động đề xuất |
|---|---|
| Tôi nợ Séc 2tr | Đặt số dư như hiện tại. Cùng giá trị thì trả lại xác nhận, không tạo phát sinh. Nếu số khác, cho xem mức thay đổi trước khi ghi đè. |
| Vay thêm Séc 200k | Tăng số dư thêm 200.000 đ. Nếu chưa rõ chiều vay, hỏi lại. |
| Đã trả Séc 500k | Nếu có đúng một khoản phù hợp, số tiền hợp lệ và chưa ghi, trừ trực tiếp và cho hoàn tác. Lần đầu triển khai có thể bật chế độ xem trước. |
| Trả Séc 500k | Thiếu dấu hiệu hoàn thành. Hỏi đã trả hay muốn đặt lịch. |
| Đã trả Séc 3tr khi còn nợ 2tr | Báo vượt 1tr, giữ nguyên, hỏi lại. Không tự biến phần dư thành khoản cho vay. |
| Séc trả tôi 500k | Chiều ngược lại. Khi chưa hỗ trợ phải thu, giải thích và giữ nguyên cả hai sổ. |
| Đã trả Minh 500k nhưng chưa có Minh | Hỏi là chi thông thường hay muốn khai số nợ ban đầu. Không tự tạo dư âm. |
| Tôi đã trả 500k tiền khách sạn | Nếu rõ mục đích chi thông thường, giữ luồng chi. Với tên đối tác trùng, hỏi chọn. |
| Đã trả hết nợ Séc | Đọc số dư, xác nhận tất toán một lần. Phân biệt với “xóa thông tin khoản nợ”. |
| Nhầm, hủy lần trả vừa rồi | Hiện giao dịch cụ thể và kết quả dự kiến. Khi xác nhận tạo bút toán đảo. Nếu có cập nhật chen ngang, tính lại và hỏi lại. |

### Dữ liệu và chống ghi hai lần

- **Migration cộng thêm sau V10**. Kiểm tra số phiên bản Flyway còn trống khi bắt đầu. Giữ ID personal_debt làm gốc cho khoản hiện tại. Thêm trạng thái, chiều, version. Tạo debt_event với ID, owner, debt ID, loại, giá trị trước/sau, delta có dấu, thời điểm, khóa yêu cầu, liên kết sự kiện đảo và nguồn. Khi chuyển dữ liệu, mỗi dòng cũ sinh một OPENING đúng số dư. Thời điểm nhập là thời điểm chuyển đổi, không suy đoán ngày vay. Không thể khôi phục khoản đã xóa từ V10.
- **Số học**. Dùng long VND và phép toán kiểm tra tràn. Mọi lần ghi thỏa sau = trước + delta và sau ≥ 0. Chỉ cộng tiền ra từ sự kiện trả đã hiệu lực, trừ bút toán đảo. Một nguồn tính cho cả web và chat. Không chèn thêm chi thông thường song song. Báo cáo cũ không phân loại lại tự động. Đối soát theo từng ID, chủ sở hữu và tổng trước khi bật.
- **Định danh sự kiện**. Telegram dùng bot + update_id theo [Telegram Bot API](https://core.telegram.org/bots/api#update). Zalo dùng OA + người gửi + loại + msg_id khi có, kiểm tra lại bằng payload mẫu đã ẩn danh và [tài liệu Zalo OA](https://developers.zalo.me/docs). Nếu thiếu ID đáng tin cậy, yêu cầu xác nhận bằng mã nháp duy nhất. Web tạo Idempotency-Key cho mỗi thao tác, tái sử dụng khi retry. Cùng khóa khác nội dung trả lỗi. Hai tin riêng cùng nội dung trong 2 phút chỉ cảnh báo trùng và cho phép xác nhận khoản thứ hai.
- **Giao dịch**. Dùng dịch vụ Spring riêng có phương thức public @Transactional được gọi qua bean. Ghi khóa duy nhất vào processed_event, khóa dòng theo thứ tự ổn định, đọc lại số dư và quyền, kiểm tra version, ghi sự kiện, cập nhật số dư, tiêu thụ nháp, ghi kết quả và outbox trong cùng giao dịch. Retry cùng khóa trả biên nhận cũ. Nếu gửi phản hồi thất bại chỉ gửi lại từ outbox, xem xét khả năng lặp thông báo. Không giữ khóa khi gọi API ngoài.
- **Hợp nhất tài khoản**. Không gộp hai người chỉ vì trùng tên sau liên kết. Dùng ID khác nhau và hỏi phân biệt. Mã hóa tên và nháp, giới hạn lưu thông báo, xóa theo tài khoản, xử lý cả bản ghi đã đóng. Không xuất token thao tác. Kiểm tra xuất dữ liệu có lịch sử, tên và số dư chính xác.

Căn cứ thiết kế gồm [Spring giao dịch và proxy](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html), [khóa dòng PostgreSQL](https://www.postgresql.org/docs/current/explicit-locking.html), [INSERT và ON CONFLICT](https://www.postgresql.org/docs/current/sql-insert.html), [khóa yêu cầu của Stripe](https://docs.stripe.com/api/idempotent_requests) và [mẫu transactional outbox của AWS](https://docs.aws.amazon.com/prescriptive-guidance/latest/cloud-design-patterns/transactional-outbox.html). Kiểm tra dialect thực tế trên H2 và PostgreSQL trước khi dùng cú pháp đặc thù.

## 4A. Ngữ cảnh thu chi cá nhân và chuyến đi

**Mục tiêu ngang hàng với sổ nợ.** Bot phải phân biệt ghi mới, cập nhật số cũ, tách khoản, hoàn tiền và hỏi báo cáo. Một câu có số tiền chưa đủ để quyết định ghi sổ. Bắt đầu kiểm thử ngay từ P0. Các ví dụ dưới đây là mục tiêu sau nâng cấp.

### Hai cuộc hội thoại mẫu

Giả sử hôm nay chưa có giao dịch nào và chưa mở chuyến. Bảng thể hiện kết quả sau khi đồng ý các bước cần xác nhận.

| Người dùng | Bot cần hiểu | Tổng chi hôm nay |
|---|---|---:|
| Đi Đà Nẵng hết 2tr | Ghi một khoản cá nhân. Gợi ý gắn chuyến Đà Nẵng nếu muốn. | 2.000.000 đ |
| Trong đó 800k khách sạn, 600k vé xe | Tách khoản đang nói tới, giữ 600k chưa phân loại. | 2.000.000 đ |
| Còn lại là ăn uống | Gán 600k chưa phân loại vào ăn uống. | 2.000.000 đ |
| Thêm 100k taxi | Ghi khoản mới. Không suy ra đã mở chuyến. | 2.100.000 đ |
| À taxi có 80k thôi | Sửa đúng dòng taxi từ 100k xuống 80k. | 2.080.000 đ |
| Tiền đi lại hết bao nhiêu? | Trả lời 680k gồm vé xe 600k và taxi 80k. | 2.080.000 đ |
| Thế ăn uống? | Giữ ngày và phạm vi, thay danh mục. Trả lời 600k. | 2.080.000 đ |

Ví dụ tiếp theo độc lập với bảng trên. Chưa có giao dịch trong tháng.

| Người dùng | Bot cần trả lời hoặc thực hiện |
|---|---|
| Hôm qua lương về 12tr | Ghi thu 12 triệu vào ngày hôm qua, loại Lương và thưởng. |
| Còn thưởng thêm 1tr5 | Ghi thêm 1,5 triệu. Nếu chưa rõ ngày thì hỏi “Khoản thưởng cũng nhận hôm qua hay hôm nay?”. |
| Cũng hôm qua | Chỉ hoàn thành khoản thưởng đang chờ. Tổng thu hôm qua 13,5 triệu. |
| À lương thực nhận 11tr8 | Chọn khoản lương 12 triệu dù khoản thưởng được ghi gần hơn. Xem trước và sửa. Tổng thu hôm qua 13,3 triệu. |
| Nay ăn sáng 35k, trưa 65k | Xem trước hai khoản. Ghi sau khi đồng ý, tổng chi hôm nay 100k. |
| Tháng này dư bao nhiêu? | Nếu hôm qua và hôm nay cùng tháng, trả lời chênh lệch thu chi 13,2 triệu. Nêu rõ kỳ và phạm vi dữ liệu. |
| So với tháng trước? | Giữ chỉ số chênh lệch, so cùng số ngày đã qua. Nếu thiếu dữ liệu kỳ trước, nói rõ và không tính tỷ lệ. |

### Dữ liệu cần nhớ qua từng lượt

| Trạng thái | Nội dung | Khi nào được dùng |
|---|---|---|
| Giao dịch đang nói tới | ID, phiên bản, chiều tiền, ngày, danh mục, chuyến, dòng con và nguồn tham chiếu | “Sửa thành 70k”, “khoản đó là hôm qua”. Nếu câu nêu rõ lương thì tìm ứng viên lương trước khi xét khoản gần nhất. |
| Kết quả đang xem | Danh sách ID có thứ tự, trang, phiên bản, thời điểm truy vấn | “Khoản thứ hai”, “bỏ dòng cuối”. Không chạy lại truy vấn rồi lấy thứ tự mới. |
| Bộ lọc báo cáo | Chỉ số, kỳ, múi giờ, phạm vi cá nhân hoặc chuyến, danh mục, người trả hoặc nơi mua, nhóm theo ngày/tháng | “Còn tuần trước?” chỉ thay kỳ. “Tất cả chuyến” thay phạm vi. “Bỏ lọc” xóa bộ lọc báo cáo. |
| Chuyến đang ghi | ID chuyến do người dùng mở | Xem lại chuyến cũ không làm đổi chuyến đang ghi. “Riêng khoản này để cá nhân” chỉ ghi đè một lần. |
| Bản nháp | Ý định, các trường đã biết, trường thiếu, hạn, mã xác nhận | “50k” → “tiền vào hay ra?” → “chi ăn sáng” tạo đúng một khoản. “Thôi” hủy nháp. |

Giữ bộ lọc báo cáo và giao dịch vừa ghi trong hai trường riêng. Sau khi xem báo cáo, “sửa cái đó” không được tự sửa giao dịch cũ nếu báo cáo có nhiều dòng. Khi câu nói vừa khớp nợ vừa khớp thu chi, hỏi “Bạn muốn xem số còn nợ Séc hay chênh lệch thu chi?”. Mọi tổng tiền được truy vấn lại từ dữ liệu hiện tại.

### Quy tắc phân biệt các câu gần giống nhau

| Cụm từ | Xử lý đề xuất |
|---|---|
| “thêm 20k”, “mua thêm” | Ghi mới khi rõ nội dung và chiều tiền. “Cộng 20k vào hóa đơn đó” là sửa tăng dòng cũ. |
| “thành 20k”, “chỉ 20k thôi”, “gõ nhầm” | Đặt lại giá trị của mục xác định. Xem trước chênh lệch và cho hoàn tác. |
| “trong đó”, “bao gồm”, “còn lại” | Phân bổ trên khoản gốc. Tổng dòng con bằng gốc. Nếu vượt, báo số vượt và giữ nguyên dữ liệu. |
| “tổng 200k gồm bánh 80k và sữa 120k” | Một giao dịch có hai thành phần. Không cộng cả ba số. |
| “lương 12tr, trừ bảo hiểm 1tr, nhận 11tr” | Đề nghị ghi thực nhận 11tr. Các con số mô tả phép tính không tự sinh thêm giao dịch. |
| “được hoàn 100k tiền áo” | Tìm khoản mua gốc, hỏi chọn nếu nhiều ứng viên. Ghi giảm chi vào ngày hoàn, giữ danh mục gốc. Không tăng thu nhập. |
| “tôi trả cả bàn 900k, chia đều 3 người tính cả tôi” | Xem trước tiền ra 900k, phần cá nhân 300k, ứng hộ 600k. Chỉ tạo khoản phải thu khi đã hỗ trợ, biết người và được xác nhận. |
| “chuyển 2tr từ ngân hàng sang ví của tôi”, “rút 500k ATM” | Chuyển nội bộ, không cộng doanh thu hoặc chi tiêu. Khi chưa có sổ ví, thông báo chưa ghi chuyển ví. Phí riêng có thể ghi chi. |
| “mai đóng tiền nhà 4tr”, “dự tính mua máy 15tr”, “nếu mua thì còn bao nhiêu?” | Không ghi giao dịch thật. Phân biệt yêu cầu nhắc, dự toán và mô phỏng. Chỉ đặt lịch nếu có ý định nhắc và đủ thông tin. |
| “Tháng này chỉ tiêu 3tr ăn uống” | Hỏi đây là hạn mức hay số đã chi. Nếu là hạn mức thì không ghi chi và chỉ lưu khi có tính năng ngân sách. |
| “lần nào Grab cũng xếp Đi lại” | Xem trước quy tắc cá nhân, áp dụng từ lần sau. Không tự đổi lịch sử hay suy ra GrabFood cũng là Đi lại. |

### Báo cáo và cách tránh đếm trùng

- **Thu nhập** gồm các nguồn thu thực nhận đã ghi. Tách vay, thu hồi khoản ứng, chuyển ví và hoàn tiền ra khỏi thu nhập. Các bản ghi cũ thiếu thông tin vẫn giữ nghĩa cũ đến khi người dùng phân loại lại.
- **Chi ròng trong kỳ** bằng chi cá nhân ghi nhận trong kỳ trừ hoàn chi nhận trong kỳ. Có thể âm. Hiện riêng tổng chi gốc và tiền hoàn. Khi hoàn khác tháng, không viết lại tháng cũ. Chi tiết giao dịch gốc cho xem tổng hoàn lũy kế.
- **Chênh lệch thu chi** bằng thu nhập trừ chi ròng. **Dòng tiền thực tế** tính cả trả nợ gốc và tiền ứng hộ đã trả. Không cộng trùng một sự kiện ở hai nguồn. Chưa có số dư đầu kỳ và đủ lịch sử thì không gọi chênh lệch là số tiền đang có trong ví.
- **Phạm vi**. Nêu rõ ngày bắt đầu và kết thúc, danh mục, chuyến, số giao dịch. “Tháng này” mặc định từ đầu tháng tới hôm nay. “Tháng trước” là cả tháng trước khi hỏi riêng. “So với tháng trước” so cùng số ngày, cắt ở cuối tháng ngắn hơn và hiển thị hai khoảng. Nếu kỳ gốc bằng 0, chỉ nêu chênh lệch tuyệt đối.
- **Kiểm tra số liệu**. Khi chia một khoản, tính tổng theo giao dịch gốc hoặc theo các phần, không dùng cả hai cùng lúc. Sửa một phần phải hỏi giữ tổng gốc hay đổi tổng. Tiền hoàn tích lũy không vượt phần đủ điều kiện. Tiền VND lẻ khi chia đều cần hiển thị ai chịu phần dư trước khi lưu.

### Phạm vi kỹ thuật và thứ tự đưa vào sản phẩm

| Giai đoạn | Đầu việc | Điều kiện hoàn thành |
|---|---|---|
| P0–P1 | Dùng SpendingFlowTest làm mốc. Bổ sung ví dụ thu, thưởng, lương thực nhận, sửa, tách, hoàn, chuyển nội bộ. Dùng chung bộ đọc tiền cho DebtBook, SpendingBatch, SpendingText và câu sửa. | Nhận diện đúng chiều và giá trị. Nếu chưa hỗ trợ thao tác đặc biệt thì hỏi lại hoặc báo rõ, không rơi xuống ghi chi thường. |
| P2–P3 | Dùng chung dịch vụ báo cáo cho SpendingService và FinanceController. Chuẩn hóa trạng thái đang ghi, đang xem, bộ lọc và nháp. | Truy vấn chéo sổ nợ, đổi kỳ, xem chuyến cũ, sửa đúng dòng và hủy nháp đạt trên chat riêng. |
| P4–P5 | Thêm mã danh mục ổn định, phiên bản giao dịch, bảng phân bổ và liên kết hoàn tiền. Finance.tsx cho xem gốc, thành phần, hoàn, lọc và hoàn tác. | Chat và web hiển thị cùng tổng, hỗ trợ dữ liệu cũ, kiểm tra đồng thời, xuất và xóa theo tài khoản. |
| Đợt mở rộng | Sổ ví, ngân sách, ứng hộ nhiều người, tự động hóa danh mục nâng cao. | Chỉ ước lượng sau khi chốt mô hình và quy tắc riêng. Không tính các phân hệ này vào thời lượng cơ sở của kế hoạch 04. |

Hiện FinanceController và Finance.tsx dùng trường income dạng boolean và suy danh mục từ nhãn trên backend. Đề xuất bổ sung kind, categoryId, version, originalEntryId và allocations theo hướng tương thích. Không coi hoàn tiền là thu nhập chỉ vì tiền đi vào. Duy trì đường đọc cũ cho giao dịch đơn, chặn sửa trực tiếp một vế đã liên kết. Kiểm tra lại ước lượng P4–P5 sau P0 nếu đưa đầy đủ tách, hoàn và so sánh vào bản đầu.

**Nguồn tham khảo bổ sung.** Thiết kế phân bổ dựa trên [Actual Budget về tách giao dịch](https://actualbudget.org/docs/transactions/split-transactions/). Tham khảo [chuyển tiền giữa tài khoản](https://actualbudget.org/docs/transactions/transfers/) và [tiền hoàn, bồi hoàn](https://actualbudget.org/docs/budgeting/returns-and-reimbursements/) để phân biệt tiền về với thu nhập. Cách tổ chức bộ lọc và quy tắc cá nhân tham khảo [báo cáo tùy chỉnh](https://actualbudget.org/docs/reports/custom-reports/) và [quy tắc giao dịch](https://actualbudget.org/docs/tour/rules/). Cách so kỳ, xử lý số lẻ và câu hỏi xác nhận là đề xuất riêng cho bot.

## 5. Mở rộng sang toàn bộ sản phẩm

| Khu vực | Câu thử sát thực tế | Hành vi, dữ liệu và giao diện |
|---|---|---|
| Thu chi | “Đi Đà Nẵng hết 2tr” → “trong đó 800k khách sạn” | Đề nghị tách khoản gốc thành 800k và 1,2tr, tổng vẫn 2tr. Hỏi trước khi chuyển chuyến. “Thêm 800k” là cộng mới. |
| Chuyến và báo cáo | “Tổng ăn uống Đà Nẵng tuần này?” → “còn tuần trước?” | Giữ chuyến, nhóm chi và chiều tiền, chỉ đổi thời gian. Nếu có hai chuyến cùng tên, hiển thị ngày hoặc ID. |
| Lịch và nhắc lặp | “Nhắc uống thuốc 8h mỗi ngày” → “riêng mai 9h” | Tạo ngoại lệ một lần. Lịch gốc giữ 8h. Sửa cả chuỗi phải rõ. Tách ngày địa phương, múi giờ và thời điểm UTC. Đối chiếu [RFC 5545](https://www.rfc-editor.org/rfc/rfc5545.html) về RRULE và EXDATE. |
| Ghi chú và ảnh | “Tìm hóa đơn tháng 12” → “ảnh thứ hai” → “đổi tên thành vé bay” | Dùng ID từ đúng kết quả đã gửi, kiểm tra phiên bản và quyền. Không lấy ảnh mới nhất thay cho ảnh đã mất. OCR chỉ cung cấp dữ liệu cho bản nháp. |
| Học cách nói | “Cà sáng nghĩa là cà phê sáng” | Cho xem cách mở rộng trước khi lưu, phát hiện vòng lặp, xung đột và từ khóa quản trị. Không cho mẫu tự xác nhận hành động tài chính. |
| Nhóm và công việc | “Giao Nam làm báo cáo thứ sáu” → “dời sang thứ hai” | Ràng buộc workspace, người được giao và task ID. Hai Nam phải chọn. Kiểm tra quyền lại nếu người gửi rời nhóm. Link chia sẻ không truy cập bộ nhớ riêng. |
| Tổng hợp và gửi nhắc | “Gửi lịch sáng”, “đã trả hết” trước giờ nhắc | Thống nhất múi giờ, giờ yên lặng, trạng thái mới nhất. Lịch liên kết đã tất toán thì bỏ lần nhắc trả nợ, giải thích trong lịch sử. Không chuyển nội dung nhạy cảm sang nhóm khi kênh riêng lỗi. |
| Telegram và Zalo | “2” sau khi bot vừa đưa hai danh sách | Gắn mỗi lựa chọn với một nháp và hạn. Telegram dùng nút có mã ngắn. Zalo chỉ nhận số nếu mục chọn còn duy nhất, nếu không gửi lại danh sách. |
| Web | Đang xem nợ trên web, vừa trả qua Telegram | Finance có tab Sổ nợ, lịch sử, chỉnh và hoàn tác. Ask chỉ đọc ở đợt đầu. Overview hiện riêng tiền ra trả nợ. Calendar/Reminders chỉ tới lịch liên quan. Notes và Groups liên kết đúng đối tượng. |
| Tài khoản | “Quên ngữ cảnh”, khóa chat hoặc xóa tài khoản | Settings hiển thị bộ nhớ tạm và cách xóa. Account phân biệt xóa phiên, xóa bản ghi và xóa tài khoản. Đổi PIN, khóa, đăng xuất và gỡ liên kết phải thu hồi nháp liên quan. |

### Hợp đồng tích hợp dự kiến

- `ConversationEngine.decide(envelope, session, candidates)` trả về Answer, Ask, Preview, Execute hoặc Unsupported. Mỗi trường có nguồn rõ ràng từ câu mới, tham chiếu, phiên hay mặc định. Bộ nhận diện không truy cập hàm lưu. Chỉ Execute qua kiểm tra quyền mới thay đổi nghiệp vụ.
- `GET /api/app/debts` và `GET /api/app/debts/{id}/events?cursor=…` trả số dư, chiều, version, trạng thái và lịch sử phân trang của chủ phiên.
- `POST /api/app/debts/{id}/repayments` nhận amountVnd, expectedVersion, confirmationId khi cần và Idempotency-Key. Trả eventId, beforeVnd, afterVnd, version, cashOutVnd. `POST /api/app/debt-events/{id}/reverse` yêu cầu xác nhận mới. Không nhận userId từ client.
- Sai dữ liệu trả 422, phiên bản cũ trả 409 và yêu cầu tải lại, ID ngoài phạm vi trả 404 theo chính sách ẩn tài nguyên. Duy trì API finance hiện tại, thêm trường tùy chọn để nâng cấp web độc lập. Tham khảo [ngữ nghĩa HTTP](https://www.rfc-editor.org/rfc/rfc9110.html).
- Giao diện đọc được thông báo thành công, lỗi và trạng thái đang lưu qua trình đọc màn hình, ngăn bấm lặp, cho xem lại dữ liệu trước thao tác khó đảo. Kiểm thử bàn phím và màn hình hẹp theo [WCAG 4.1.3](https://www.w3.org/WAI/WCAG22/Understanding/status-messages.html) và [WCAG 3.3.4](https://www.w3.org/WAI/WCAG22/Understanding/error-prevention-legal-financial-data.html).

## 6. Tiếng Việt, AI và quyền riêng tư

**Dùng được khi AI tắt.** Lưu chuỗi gốc đã chuẩn hóa NFC và bản đối chiếu không dấu có ánh xạ vị trí. Không bỏ dấu tên riêng trong bản ghi. Tách số tiền trước khi đọc ngày giờ, kiểm tra ngữ cảnh với 8h, 2/3, số điện thoại, mã chuyển khoản, giá ước lượng và nhiều loại tiền. Bộ đọc chung cần phân biệt 2tr060k, 2tr60k, 2 triệu 60 nghìn đều bằng 2.060.000 đ, còn 2tr6 bằng 2.600.000 đ. Cụm 2tr6k có hậu tố nghìn cần hiển thị lại giá trị để xác nhận khi dễ nhầm. Thử thêm “mình”, “tui”, “t”, “bữa trước”, “bển”, “ổng”, “cổ”, “cái hồi nãy”, “chốt”, “thôi bỏ”, lỗi gõ và chữ không dấu.

**Lộ trình nhận diện**. Bắt đầu bằng quy tắc và bộ từ điển có phiên bản. Khi đã có ca nhầm được gắn nhãn, so sánh mô hình phát hiện ý định và trích trường trên cùng bộ kiểm thử. [Unicode UAX 15](https://www.unicode.org/reports/tr15/) làm chuẩn văn bản. [PhoATIS](https://www.isca-archive.org/interspeech_2021/dao21_interspeech.pdf#page=1) gợi ý cách chia nhãn ý định và trường. [VnCoreNLP](https://aclanthology.org/N18-5012/) và [PhoBERT](https://aclanthology.org/2020.findings-emnlp.92/) là ứng viên thử nghiệm. Dữ liệu hàng không và tác vụ NLP tổng quát không chứng minh chất lượng trên tiếng Việt tài chính.

**AI tùy chọn**. Chỉ gọi khi đã lọc trường nhạy cảm và chưa giải quyết được yêu cầu. Đưa vào câu hiện tại, trạng thái tối thiểu và một số bản ghi đúng quyền. Đầu ra gồm ý định, trường, đoạn văn làm căn cứ và điểm chưa chắc. Java kiểm tra kiểu, tiền, ngày, ID và quyền. Đề xuất do AI suy ra phải xem trước khi ghi. Khi mất mạng, timeout hoặc kết quả sai cấu trúc, hỏi lại bằng mẫu cục bộ. Không gửi mã xác thực, PIN, mật khẩu, khóa, toàn bộ lịch sử nợ hoặc ảnh ngoài phạm vi. Kiểm tra cấu hình AI thực tế trước khi bật.

**Vì sao chọn lọc ngữ cảnh**. [Lost in the Middle](https://arxiv.org/abs/2307.03172) nêu hạn chế khi thông tin cần thiết nằm giữa văn bản dài. [Anthropic về quản lý ngữ cảnh](https://www.anthropic.com/engineering/effective-context-engineering-for-ai-agents) gợi ý chọn thông tin theo tác vụ. Khi cần số tiền hay lịch, truy vấn bản ghi mới nhất. Chỉ dùng tìm kiếm ngữ nghĩa cho truy hồi ghi chú sau khi đo chất lượng tìm kiếm từ khóa.

**Ranh giới tin cậy**. Nội dung lấy từ ảnh, ghi chú, lời nhắn chuyển tiếp hoặc kết quả AI không có quyền ra lệnh. Áp dụng kiểm tra quyền trên mọi lần truy xuất và ghi, kể cả callback, xuất dữ liệu và link nhóm. Mặc định không lưu nội dung câu, tên, số tiền, token trong telemetry. Tham khảo [OWASP về phân quyền](https://cheatsheetseries.owasp.org/cheatsheets/Authorization_Cheat_Sheet.html), [OWASP về prompt injection](https://genai.owasp.org/glossary/prompt-injection/) và [OpenTelemetry về dữ liệu nhạy cảm](https://opentelemetry.io/docs/security/handling-sensitive-data/).

## 7. Lộ trình và điều kiện phát hành

Ước lượng sơ bộ cho một lập trình viên toàn thời gian, chưa đo tốc độ đội. Các mốc tính theo ngày công, chưa gồm thời gian chờ cấu hình tài khoản kênh thật hoặc phê duyệt. Có thể phát hành từng phần. Mỗi giai đoạn bổ sung kiểm thử trước khi bật tính năng.

| Mốc | Ngày công | Phụ thuộc và phạm vi | Điều kiện hoàn tất |
|---|---:|---|---|
| P0 · Đo hiện trạng | 2–3 | Chạy bộ test hiện có, tạo bộ hội thoại đối chứng, chốt quy ước tiền ra, ghi quyết định thiết kế. | Có bảng lỗi từng miền, bộ ca bảo vệ và số đo ban đầu. |
| P1 · Nhận tin và đọc tiền | 3–5 | Sau P0. Chuẩn hóa envelope, tham chiếu, khóa chống lặp, MoneyParser và nhận diện câu không được ghi. | Phát lại cùng sự kiện không tăng số bản ghi. Câu cũ về tiền, lịch và ghi chú vẫn đạt. |
| P2 · Trả nợ | 5–8 | Sau P1. Migration, DebtService, lịch sử, trả từng phần, tất toán, hoàn tác, bộ lọc tiền ra, xuất và xóa. | Chuỗi Séc chạy đúng. Thử hai yêu cầu đồng thời, restart, mất phản hồi, rollback và đối soát. |
| P3 · Ngữ cảnh nhiều lượt | 5–8 | Sau P2. ConversationEngine, phiên, nháp, câu nối, chọn đối tượng, hủy, đổi chủ đề, phục hồi. | Qua bài thử đổi kênh, hết hạn, mất quyền, câu mơ hồ và cập nhật chen ngang. |
| P4 · Các miền còn lại | 6–10 | Sau P3. Thu chi và chuyến, lịch, ghi chú, ảnh, /hoc, nhóm, nhắc tự động, kênh Zalo. | Mỗi miền có ca thành công, phủ định, hỏi lại, hủy và thao tác trái quyền. |
| P5 · Web và đồng bộ | 4–7 | Có thể bắt đầu phần sổ nợ sau P2. Hoàn thiện khi P4 ổn định. | Số liệu và phiên bản khớp chat, hỗ trợ điện thoại, xuất/xóa và khóa tài khoản. |
| P6 · Phát hành và quan sát | 3–5 | Sau P4–P5. Kiểm thử tải, chạy song song chỉ đọc, bật dần, diễn tập khôi phục. | Không sai số dư, không rò chéo, có cách dừng ghi và giữ lịch sử. |
| P7 · AI tùy chọn | 4–8 | Chỉ làm khi kết quả P0–P6 chỉ ra nhóm lỗi cần tới AI. | Có lợi ích đo được so với quy tắc, trong ngân sách và không làm giảm an toàn. |

**MVP chat riêng P0–P2 khoảng 10–16 ngày công. Tổng P0–P6 khoảng 28–46 ngày công.** Đợt đầu vẫn cần gắn nhãn rõ những câu nối chưa hỗ trợ và trả lời an toàn. Chưa đưa OCR hóa đơn tự ghi, chuyển khoản thật, huấn luyện mô hình riêng hoặc thay toàn bộ kiến trúc vào MVP.

### Thứ tự các thay đổi đầu tiên

1. Thêm fixture hội thoại và kiểm thử vào SpendingFlowTest, AccountControlTest và các test kênh. Ghi riêng ca “đã trả” đang đi vào bộ ghi chi. Không dùng dữ liệu cá nhân thật trong fixture.
2. Thêm ID nguồn vào IncomingMessage và các adapter. Viết kiểm thử cho polling, webhook và nút. Chuyển các cách viết tiền vào một hàm dùng chung và giữ các kiểm thử hồi quy.
3. Tạo migration, kiểm thử chuyển từ bản V10, đối soát và dịch vụ nghiệp vụ dùng chung. Bảo vệ API và ứng dụng cũ khỏi sửa trực tiếp giao dịch liên kết.
4. Đưa nhận diện trả nợ lên trước ghi chi, sau các cổng quyền và lệnh rõ. Chạy thử chỉ đọc trên fixture, sau đó bật theo tài khoản thử nghiệm. Thu hẹp dần các nhánh cũ khi có đủ ca kiểm thử.

## 8. Đánh giá và kế hoạch vận hành

Bộ ca khởi đầu tại [05-CA-KIEM-THU-NGU-CANH.md](05-CA-KIEM-THU-NGU-CANH.md). Đây là đặc tả nghiệm thu, chưa phải kết quả chạy.

- Mở rộng lên ít nhất 300 hội thoại mô phỏng, gồm 80 tài chính, 50 lịch, 40 ghi chú và ảnh, 30 nhóm, 30 học mẫu và đổi chủ đề, 40 quyền và đa kênh, 30 lỗi giao nhận. Chia theo kịch bản gốc để biến thể gần nhau không lọt từ tập phát triển sang tập đánh giá. Giữ riêng 20% để nghiệm thu, ngoài bộ ca bắt buộc chạy mỗi lần.
- Chấm cả trạng thái cuối DB, số lần ghi, quyền, thời điểm và nội dung cần hỏi. Chấm theo từng lượt và toàn chuỗi. Dùng đồng hồ giả, H2 cho vòng nhanh và PostgreSQL thật bằng [Testcontainers](https://java.testcontainers.org/modules/databases/postgres/) cho khóa và migration. Chạy cả AI tắt, AI mô phỏng, timeout và sai schema.
- Mượn dạng thử truy hồi nhiều phiên, thay đổi thông tin, thời gian và biết từ chối khi thiếu dữ liệu từ [LongMemEval](https://arxiv.org/abs/2410.10813) và [LoCoMo](https://arxiv.org/abs/2402.17753). Chấm kết quả qua trạng thái thực theo [Anthropic về đánh giá agent](https://www.anthropic.com/engineering/demystifying-evals-for-ai-agents). Không dùng mô hình để phán quyết số dư đúng hay sai.

| Chỉ số | Định nghĩa và ngưỡng đề xuất trước phát hành |
|---|---|
| Ghi sai, ghi trùng, rò chéo | 0 lỗi trong bộ ca bắt buộc. Một lỗi là dừng bật rộng và điều tra. |
| Số dư và báo cáo | 100% khớp công thức trước/sau ở ca tài chính, kể cả rollback và đồng thời. |
| Hoàn thành chuỗi | ≥95% hội thoại có tất cả trạng thái và hành động đúng trên tập giữ lại. Báo thêm số ca đúng/tổng từng miền. |
| Câu mơ hồ | 100% ca rủi ro cao giữ nguyên dữ liệu đến khi rõ. Đo riêng tỷ lệ hỏi thừa trên ca đủ thông tin, mục tiêu ≤5%. |
| Hiệu năng | Đo p95 từ nhận tin đến quyết định, loại thời gian gửi ra kênh. Mục tiêu ban đầu dưới 500 ms với luồng cục bộ tại cùng tải P0. Đo AI riêng. |

**Theo dõi** theo [OpenTelemetry Signals](https://opentelemetry.io/docs/concepts/signals/). Ghi loại ý định, nguyên nhân hỏi lại, số lần chặn trùng, xung đột phiên bản, nháp hết hạn, độ trễ, tuổi outbox và số lần fallback. Dùng trace ID ngẫu nhiên. Không lấy tên, tin nhắn hay user ID làm nhãn. Tách sự kiện nghiệp vụ cần lưu khỏi log kỹ thuật.

**Phát hành**. Sao lưu có kiểm tra phục hồi, chạy chuyển đổi trên bản sao đã ẩn danh. So sánh quyết định cũ và mới ở chế độ chỉ đọc, tuyệt đối không gọi hai bộ ghi. Bật cho tài khoản thử rồi từng nhóm nhỏ khi chỉ số đạt. Với dự án chỉ có một người dùng, dùng tài khoản thử và bộ hội thoại mô phỏng trước tài khoản chính.

**Khi có lỗi**. Tắt cờ ghi của miền lỗi, giữ tra cứu và lịch độc lập. Không chuyển câu trả nợ về bộ ghi chi cũ. Dừng worker liên quan nếu cần, kiểm tra processed_event, debt_event và outbox. Đối soát, sửa bằng sự kiện bù đã kiểm duyệt, chạy lại bộ ca rồi mới mở. Tránh phục hồi bản sao cũ đè giao dịch mới. Giữ migration tương thích đến khi hết thời gian quan sát.

## 9. Các lựa chọn sản phẩm còn mở

1. Trả gốc được hiển thị riêng trong tiền ra như đề xuất hay tính vào tổng chi mặc định? Đề xuất giữ cả hai góc nhìn và không sửa dữ liệu cũ.
2. Cho ghi trực tiếp khi câu đã hoàn thành và chỉ có một người khớp hay luôn xác nhận? Đề xuất bắt đầu bằng xem trước, chỉ bật ghi nhanh sau khi đạt điều kiện P2.
3. Hỗ trợ cả “ai nợ tôi” ở đợt nào? Đề xuất lưu trường chiều từ đầu, mở phải thu sau khi luồng phải trả ổn định.
4. Cho xem lại chủ đề giữa các thiết bị hay chỉ chia sẻ dữ liệu đã lưu? Đề xuất chỉ chia sẻ bản ghi, mọi xác nhận thuộc đúng phiên tạo ra nó.

Các nguồn được liên kết ngay tại quyết định liên quan. Ngưỡng, thời hạn, lịch và thiết kế dữ liệu là đề xuất dành cho dự án này, chưa phải cam kết hiệu năng hoặc quy định của các nền tảng.
