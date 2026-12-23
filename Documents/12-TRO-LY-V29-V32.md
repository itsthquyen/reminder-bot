# Hướng dẫn V29–V32

Các ví dụ dưới đây dùng trong chat riêng. Với ảnh và giọng nói, dùng Telegram. Bộ nhận dạng chạy trên máy chủ của bot.

## V29 · Hóa đơn và ảnh chuyển khoản

Gửi ảnh hóa đơn với chú thích `/ocr`. Bot tìm dòng tổng tiền như “Tổng cộng 60.000 đ” rồi đối chiếu với các dòng mặt hàng. Nếu tổng các món khớp, bot tách tối đa 20 khoản. Nếu chỉ đọc chắc chắn được tổng, bot đề xuất một khoản chung. Nếu không tìm được tổng duy nhất, bot không tạo giao dịch.

Gửi ảnh giao dịch với chú thích `/ocr thu` cho tiền vào hoặc `/ocr chi` cho tiền ra. Bot không tự quyết định chiều giao dịch dựa vào số tiền. Chuyển tiền giữa hai ví của mình nên dùng lệnh chuyển ví riêng.

Kiểm tra ngày, loại, số tiền và ví trên bản nháp. Ảnh dùng ngày hiện tại theo múi giờ tài khoản. Có thể nhắn “sửa dòng 2 thành 40k”. Dùng các nút ở bản mới nhất để lưu, bỏ khoản có thể trùng hoặc hủy. Nút hết hạn sau 5 phút. Nhãn cảnh báo trùng dựa trên cùng ngày, chiều thu chi, số tiền và chuyến. Hai giao dịch hợp lệ vẫn có thể giống nhau.

## V30 · Tin nhắn thoại

Mỗi tin nên nói một yêu cầu ngắn, tối đa 30 giây và 1,8 MB với bộ nhận dạng đi kèm.

| Nói | Kiểm tra trước khi lưu |
| --- | --- |
| “Nhắc mai 8 giờ đi họp” | Đọc lại ngày giờ, nhắn “xác nhận lịch” |
| “Ghi chú mua sữa” | Đọc lại nội dung, nhắn “xác nhận ghi chú” |
| “Chi ăn sáng 35 nghìn” | Kiểm tra bản nháp thu chi rồi chọn nút lưu |

Nhắn “hủy” hoặc gửi lại nếu nghe sai. Bản nháp lịch và ghi chú hết hạn sau 5 phút. Giọng nói chỉ tạo lịch một lần với giờ cụ thể. Dùng chữ để đặt lịch lặp, nhắc trước, sửa hay xóa dữ liệu.

## V31 · Ngân sách

1. Nhắn “đặt ngân sách ăn uống 1tr tháng này” và xác nhận theo lời bot.
2. Dùng `/taichinh` hoặc “dự báo ngân sách” để xem thu, chi, chênh lệch, so sánh cùng kỳ tháng trước và hạn mức còn lại mỗi ngày.
3. Bật `/bantin 07:00 21:00` nếu muốn xem cảnh báo trong tổng kết tối. Tắt bằng `/bantin tat`.

Bot cảnh báo khi có nguy cơ vượt theo dự báo, khi đã dùng ít nhất 80%, khi hết hạn mức hoặc đã vượt. Dự báo lấy chi thực tế từ đầu tháng chia cho số ngày đã qua tính cả hôm nay rồi nhân với số ngày trong tháng. Các khoản lớn đầu tháng có thể khiến dự báo cao. Hóa đơn chưa thanh toán được hiển thị riêng.

## V32 · Giờ trống và trùng lịch

- “Tìm giờ trống mai” hiển thị tối đa 5 giờ bắt đầu.
- “Xếp lịch mai đọc sách” đề xuất giờ trống đầu tiên. Nhắn “xác nhận lịch” để lưu. Bot kiểm tra lại trước khi tạo lịch.
- “Nhắc mai 8h đi họp” giữ nguyên giờ yêu cầu. Nếu có lịch khác cách dưới 30 phút, bot cảnh báo và gợi ý giờ thay thế khi còn chỗ. Nhắn “đổi sang 9h” để dời lịch vừa tạo.

Bot tìm trong lịch cá nhân đang chờ, có tính lịch lặp và giờ yên lặng. Thời gian tìm tự động từ 08:00 đến 21:00, từng khoảng 30 phút cho hôm nay, mai và ngày kia. Đây là giả định về độ dài công việc. Bot chưa biết thời lượng cuộc họp thực tế hoặc lịch ngoài hệ thống.

## Vận hành

Chạy từ thư mục `reminder-bot`. Cài phụ thuộc bằng `npm ci --prefix media-runtime` rồi dùng `node media-runtime/download.mjs` để lấy mô hình trước khi chạy. Bản Docker chuẩn bị cả hai bước khi build, cần truy cập npm và Hugging Face trong quá trình đó. Có thể cấu hình riêng đường dẫn chương trình bằng `APP_TESSERACT` và `APP_WHISPER`. Không cần migration mới.

Từ 23/12/2026 giọng nói dùng mô hình viet-asr thay cho Whisper tiny. Cài lại bằng hai lệnh trên khi nâng cấp.

Chạy kiểm thử tích hợp bằng JDK 25 với `mvn "-Dskip.frontend=true" "-Dtest=AssistantUpgradeTest" test`. Bộ test đưa văn bản đã nhận dạng vào luồng nghiệp vụ và dùng đồng hồ giả. Độ chính xác nhận dạng trên ảnh chụp hoặc giọng nói thật phụ thuộc chất lượng đầu vào.
