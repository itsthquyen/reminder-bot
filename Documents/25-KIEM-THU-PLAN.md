# 25 · Kiểm thử bản nâng cấp 68–117

Xem [hướng dẫn sử dụng](24-HUONG-DAN-PLAN.md) và [mã kiểm thử](../reminder-bot/src/test/java/vn/botnhacviec/PlannerFlowTest.java).

## Kết quả đóng gói

Lượt `mvn package` ngày 24/12/2026 đã đạt **12.321/12.321** kiểm thử, không có ca lỗi hoặc bỏ qua. Tệp `reminder-bot/target/reminder-bot-0.1.0.jar` đã được kiểm tra có dịch vụ /plan, các migration V37–V41, manifest và service worker. Bộ PostgreSQL bên dưới chạy riêng các ca trùng với bộ chính nên không cộng dồn.

## Phạm vi

- Mỗi mã có 12 biến thể trong `twelveContextsPerFeature`. Một số biến thể dùng cùng tình huống với tên lệnh, chữ hoa, chữ không dấu, khoảng trắng và mã số. Các biến thể tiếp theo kiểm tra chuyển ngữ cảnh, quyền truy cập, mã xác nhận cũ, hủy, quá hạn và gửi lặp. Lệnh chỉ đọc được gọi lại để kiểm tra kết quả không đổi. Chúng chạy trực tiếp qua dịch vụ hội thoại của /plan.
- 20 kịch bản bổ sung kiểm tra nhiều bước, tác vụ chạy nền, thao tác qua bộ chuyển kênh Telegram giả, ghi dữ liệu và phân quyền. Các ca kiểm thử này dùng đồng hồ giả, không gửi tin nhắn ra ngoài.
- PostgreSQL 17 trên máy thử riêng đã chạy **626/626** ca thành công, gồm 620 ca của `PlannerFlowTest` và 6 ca của `PersonalDataCoverageTest`. Thử riêng việc chuyển lược đồ tới V41, chặn thêm, sửa và xóa sau khóa sổ, hoàn tiền tháng sau và tính lại số dư. Đã dừng và dọn máy chủ thử.
- Bộ đo 30 chức năng cũ trong `FeatureTalkTest` cho kết quả từng mục giống lần đo đầu. Trong 3.000 tình huống, 2.878 đúng, 100 chưa hiểu, 22 ghi sai theo phân loại của bộ đo. Đây là giới hạn của nhánh hội thoại cũ. Bộ đo này khác bộ 4.868 đoạn của tài liệu 22.

## Kiểm tra theo nhóm

| Phạm vi | Tình huống đã kiểm tra thêm |
|---|---|
| 68–77 | Cuộc hẹn qua nửa đêm, hai khoảng sát nhau, tính giờ gửi khi có đệm, dời nhiều lịch có ngoại lệ, lịch lặp trở lại giờ cũ sau kỳ nghỉ, từ chối sửa lịch người khác. |
| 78–87 | Chặn vòng phụ thuộc, mở việc sau khi hoàn thành điều kiện, tạm dừng phiên, nhân bản mẫu theo ngày, đếm số buổi được tạo, hủy lời nhắc khi đã có phản hồi. |
| 88–97 | Hóa đơn sai tổng, hoàn vượt số còn lại, hai yêu cầu cùng xác nhận một hóa đơn, ghép ba dòng trong sổ, khóa sổ, ảnh chứng từ không thuộc tài khoản và ảnh đã xóa. |
| 98–107 | Hai thành viên cùng sửa tồn kho, danh sách chung không thêm trùng, đổi đơn vị, gia vị không định lượng, dùng lại mẫu hành lý, ghi nhận chăm sóc đúng người. |
| 108–117 | Tranh chỗ cuối, chuyển lượt chờ, đổi ca hai bên, từ chối phiếu duyệt lặp, kiểm tra ngưỡng qua lệnh chi cũ, thu hồi quyền thành viên, hạn xem, lịch sử đổi hạn và ngắt riêng một URL lịch. |

## Cách chạy lại

Trong thư mục `reminder-bot`, chạy `mvn package` để dựng giao diện, chạy toàn bộ kiểm thử và đóng gói. Chạy nhanh nhóm mới bằng `mvn "-Dskip.frontend=true" "-Dtest=PlannerFlowTest,PersonalDataCoverageTest,CodeRulesTest" test`. Theo mặc định nhóm hội thoại dùng H2. Để kiểm thử PostgreSQL, chỉ định `TEST_DB_URL`, `TEST_DB_USER`, `TEST_DB_PASSWORD` của cơ sở dữ liệu **dành riêng cho thử nghiệm**. Bộ thử có tạo, thay đổi và xóa dữ liệu.

## Giới hạn cần biết

- Các con số trên đo hành vi phần mềm với dữ liệu dựng sẵn. Chưa có đánh giá độc lập độ chính xác cho mọi cách diễn đạt tiếng Việt của 50 mục. Các thao tác phức tạp nên dùng cú pháp trong bảng lệnh.
- Chưa thử đường truyền Telegram, Zalo, nhập sao kê ngân hàng thật hoặc giao diện web trên VPS. Kiểm tra ghép ba dòng dùng giao dịch trong cơ sở dữ liệu thử. Không có kết nối tới tài khoản ngân hàng.
- Lịch lặp hỗ trợ đổi buổi kế tiếp. Ca theo chu kỳ cần số chu kỳ cụ thể. Bảng quyết toán trả trong chat. Quyền nhóm dựa trên thành viên đã được hệ thống ghi nhận. Không có đồng bộ liên tục thành viên từ nền tảng ngoài.

## Bổ sung ngày 28/12/2026: menu và nút

Toàn bộ **12.497/12.497** ca đạt trên H2, gồm 176 ca mới:

- [PlannerMenuTest](../reminder-bot/src/test/java/vn/botnhacviec/PlannerMenuTest.java), 110 ca. Đi hết từng việc trong menu qua cuộc trò chuyện giả. Ngoài ra thử bấm Lưu hai lần, bấm nút của bản xem trước cũ, đổi giờ, hoàn tác, bỏ dở, nút của người khác trong nhóm và trả lời bằng số trên Zalo.
- [AnswersTest](../reminder-bot/src/test/java/vn/botnhacviec/planner/service/impl/AnswersTest.java), 66 ca đọc ngày, giờ, thời lượng và số tiền gõ tay.

Chưa chạy migration V42 và các câu truy vấn mới trên PostgreSQL. Cần làm trước khi deploy.
