# Bot Nhắc Việc · Hướng dẫn ngữ cảnh V17

**Ngày 17/12/2026.** V17 là phiên bản cơ sở dữ liệu. Chức năng tài chính hoạt động bằng quy tắc tiếng Việt khi AI tắt. Mọi ví dụ bên dưới dùng tên và số giả. Nhắn trong chat riêng, mỗi lượt một tin.

## 1. Chọn câu đúng với việc muốn làm

| Muốn làm | Nhắn gì | Điều xảy ra |
|---|---|---|
| Đặt số nợ hiện tại | Tôi nợ An 2tr060k | Lưu 2.060.000 đ lần đầu. Nếu người này đã có số dư khác, xem trước rồi xác nhận. |
| Giảm số nợ | Đã trả An 500k | Còn 1.560.000 đ. Tiền ra trả gốc 500.000 đ được hiển thị riêng. |
| Trả thêm | Vừa trả thêm 200k | Còn 1.360.000 đ nếu An vẫn là người đang nói tới. |
| Sửa lần trả gần nhất | À nhầm, 250k cơ → đồng ý | Thay lần trả 200k bằng 250k. Còn 1.310.000 đ. Lưu lịch sử chỉnh sửa. |
| Thêm khoản phải thu | An nợ tôi 700k | Ghi riêng khoản phải thu từ An. |
| Nhận lại | An trả tôi 300k | An còn nợ bạn 400k. Thu hồi tiền gốc không tăng thu nhập. |
| Xem cả hai chiều | Công nợ | Phải trả 1.310.000 đ, phải thu 400.000 đ. Bot không tự bù trừ. |
| Kiểm tra chi tiết | Lịch sử nợ An hoặc lịch sử phải thu An | Xem các thay đổi của chiều đã chọn. |
| Đóng sổ | Đã trả hết nợ An → đồng ý | Khoản phải trả về 0. Lịch sử vẫn còn. |

Chỉ nhắn “trả An 500k” khi muốn bot hỏi lại việc trả đã diễn ra chưa. Khi bot đang hỏi, trả lời “ừ đã trả rồi” để ghi. Nếu đây chỉ là việc cần làm, ghi rõ “nhắc tôi mai 8h trả nợ An”. Lệnh đánh dấu xong lịch không trừ tiền.

## 2. Chia hóa đơn và sửa từng trường

1. Nhắn “đi Đà Nẵng hết 2tr”. Đây là một khoản chi. Địa danh chưa đủ để tự mở chuyến.
2. Nhắn “gắn khoản này vào chuyến Đà Nẵng”, kiểm tra tên rồi “đồng ý”. Nếu chưa có tên đó, bot đề nghị tạo chuyến riêng và giữ nguyên chuyến đang mở.
3. Nhắn “trong đó 800k khách sạn” → “đồng ý”. Gốc vẫn 2tr, còn 1,2tr chưa phân loại.
4. Nhắn “vé xe 600k” → xem đề nghị tách → “đồng ý”. Còn 600k chưa phân loại.
5. Nhắn “còn lại ăn uống” → “đồng ý”. Tổng không đổi.
6. “Thêm 100k taxi” là khoản mới. Nếu muốn gắn cùng chuyến thì mở đúng chuyến trước khi ghi hoặc gắn khoản đó sau khi ghi.

Với giao dịch chưa liên kết có thể nói “khoản này là hôm qua” hoặc “khoản này là đi lại”. Nếu đang xem danh sách chi tiết, nhắn “sửa khoản thứ hai thành 70k”. Telegram cũng hỗ trợ trả lời tin gốc của giao dịch đã ghi với “80k thôi” khi còn tham chiếu. Nếu đã sửa trên thiết bị khác, tải lại dữ liệu trước khi xác nhận.

| Tình huống | Quy ước |
|---|---|
| Tổng 200k gồm bánh 80k và sữa 120k | Một giao dịch có hai phần. Khi sửa một phần, chọn giữ tổng hoặc đổi tổng. |
| Mua áo 500k → được hoàn 100k tiền áo | Xác nhận giảm chi 100k vào ngày nhận hoàn. Không cộng thu nhập. |
| Rút ATM 500k, phí 3k | Hỏi xác nhận khoản phí. Không ghi 500k thành chi tiêu. |
| Tôi trả 900k cả bàn, chia đều 3 người tính cả tôi | Xem trước phần cá nhân 300k và phần ứng hộ 600k. Chưa tự ghi khoản phải thu cho từng người. |
| Gửi hai tin giống nhau liên tiếp | Nếu cùng mã sự kiện thì trả biên nhận cũ. Nếu khác mã nhưng nội dung giống khoản vừa ghi, bot có thể hỏi xác nhận khoản thứ hai trong 2 phút. |

## 3. Báo cáo, ngân sách và cách nói

- “Tiền ăn hôm nay bao nhiêu?” → “còn hôm qua?” → “thế đi lại?”. Bot giữ ngày khi chỉ đổi danh mục.
- “Tổng chi tháng này” → “so với tháng trước?”. Báo cáo dùng cùng số ngày đã qua, giới hạn ở cuối tháng ngắn hơn.
- “Đặt ngân sách ăn uống 1tr” → “đồng ý”. Khi ghi khoản chi đơn qua chat và đạt từ 80% hạn mức, bot thông báo số còn lại hoặc vượt. Hạn mức tính cả cá nhân và mọi chuyến, sau hoàn tiền.
- “Ngân sách ăn uống còn bao nhiêu?” → “nếu chi thêm 200k?”. Chỉ mô phỏng theo danh mục. Nếu không xem ngân sách, “nếu mua áo 300k thì còn bao nhiêu?” mô phỏng chênh lệch thu chi tháng này.
- “Lần nào Grab cũng xếp Đi lại” → “đồng ý”. Tên được khớp theo cụm từ. “GrabFood” không tự khớp mẫu “Grab”. Dùng “quy tắc chi tiêu” để xem mã và “bỏ quy tắc #1” để xóa sau khi xác nhận.
- “2 củ” tương ứng 2 triệu trong cách viết hỗ trợ, “1tr rưỡi” là 1,5 triệu. “2 chai nước” là số lượng. Với từ chỉ đơn vị còn mơ hồ, nên gửi con số kèm k hoặc tr. Sau “đổ xăng 50”, nhắn “k” để ghi 50.000 đ.
- Chênh lệch thu chi không cho biết chính xác số dư ngân hàng. Phần trả nợ và thu hồi gốc hiển thị riêng. Báo cáo không tự phân loại lại lịch sử trước nâng cấp.

## 4. Chủ đề, quyền và thời hạn

| Bộ nhớ | Hạn thông thường | Cách dùng |
|---|---:|---|
| Nháp và xác nhận tài chính | 5 phút | “Đồng ý” hoặc “hủy”. Sửa danh sách chưa lưu bằng “sửa dòng 2 thành 30k”. |
| Nợ và thu chi | 15 phút | “Quay lại khoản nợ”, “quay lại phải thu”, “quay lại báo cáo”. Luôn đọc lại dữ liệu khi xác nhận. |
| Việc nhóm vừa giao | 15 phút | Trong cùng nhóm, người vừa giao dùng /doi_han mai 15h. Bot kiểm tra quyền và hạn cũ. |
| Lịch và ghi chú vừa xem | 30 phút | “Riêng mai 9h” chỉ đổi lần lặp kế tiếp nếu ngày đó là ngày mai. “Ảnh thứ hai” chọn theo vị trí trong kết quả vừa gửi. |
| Biên nhận có mã nguồn | 7 ngày | Phục vụ chống lặp và trả lời tin gốc. Tách theo tài khoản kênh. |

“Quên ngữ cảnh” dọn nháp riêng và tham chiếu trong kênh hiện tại. Trên web, **Cài đặt → Quên ngữ cảnh tạm** dọn cho các kênh đã liên kết. Cả hai giữ dữ liệu nghiệp vụ. Lệnh /hieusai cho biết loại tình huống bot phải hỏi lại trong 7 ngày qua. Không lưu nguyên câu trong bảng thống kê. Lệnh /hoc dùng để dạy mẫu cá nhân.

## 5. Phạm vi đã kiểm chứng và giới hạn

- [Bộ câu tiếng Việt](../reminder-bot/src/test/resources/corpus/) gồm 480 hội thoại phát triển và 120 hội thoại đánh giá tách theo mẫu. Đây là câu tự tạo theo khuôn. Bộ kiểm thử so sánh các trường đã gắn nhãn và dữ liệu lưu, chưa đo độ chính xác trên người dùng thật.
- [Bộ kiểm thử luồng](../reminder-bot/src/test/java/vn/botnhacviec/) có thêm ma trận 300 hội thoại. Hai bộ được chạy bên trong JUnit nên không cộng số hội thoại vào tổng số bài JUnit.
- Đã kiểm tra H2, PostgreSQL 17, web trên màn hình rộng và hẹp, gửi lại tin, sửa lệch phiên bản, trả nợ đồng thời, hoàn tác, phân quyền và khôi phục sau khởi động. Telegram và Zalo dùng adapter giả trong kiểm thử. Không nhắn thử thay người dùng.
- Hạn chế còn lại gồm hoàn tiền cho từng phần của hóa đơn đã tách, sổ ví nhiều tài khoản, phân bổ tự động phần ứng hộ theo từng người, ngoại lệ cho một lần lặp ở xa và suy luận AI cho giao dịch. AI vẫn là tùy chọn cho hỏi đáp và ảnh. Không huấn luyện mô hình mới hay lấy tin nhắn thật làm dữ liệu.
- Bot không tự hiểu mọi cách viết mơ hồ. Với thông tin tài chính, kiểm tra người, chiều, số tiền và ngày trên biên nhận. Không gửi mã OTP, PIN, mật khẩu hoặc ảnh giấy tờ nhạy cảm vào dịch vụ AI.

## 6. Vận hành

- Đọc [hướng dẫn dự án](../reminder-bot/README.md) để chạy lại từ mã nguồn bằng JDK 25. Kiểm tra /actuator/health và /actuator/health/readiness sau khi khởi động. Chỉ nên chạy một tiến trình polling cho cùng bot.
- Nếu phát hiện sai số dư, dùng APP_FINANCE_READ_ONLY=true để dừng ghi tài chính khi khởi động lại. Để thử theo nhóm nhỏ, APP_FINANCE_WRITERS nhận danh sách ID người dùng nội bộ cách nhau bằng dấu phẩy. Khi cả hai cùng cấu hình, chế độ chỉ đọc ưu tiên.
- Khi bảo trì H2, dừng đúng quy trình, đợi Hikari đóng kết nối rồi sao lưu cả cơ sở dữ liệu và khóa mã hóa. Không chạy phiên bản xử lý nợ cũ trên schema mới. Đối soát phát sinh sau thời điểm sao lưu trước mọi quyết định khôi phục.
