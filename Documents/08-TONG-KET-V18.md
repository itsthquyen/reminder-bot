# Nâng cấp Bot Nhắc Việc ngày 16–17/12/2026

## V18 · Ví tiền, ứng hộ và giao dịch phức tạp

| Tin nhắn trong chat riêng | Kết quả sau khi xác nhận |
|---|---|
| Tạo ví Tiền mặt 2tr | Số dư đầu 2 triệu. Ví đầu tiên là mặc định. |
| Tạo ví Bank 5tr | Tạo ví thứ hai. |
| Chuyển 500k từ ví Tiền mặt sang ví Bank phí 3k | Tiền mặt còn 1.497.000 đ, Bank có 5.500.000 đ. Chỉ 3.000 đ phí vào chi tiêu. |
| Dùng ví Bank | Chọn Bank làm ví mặc định. |
| Ăn sáng 30k từ ví Tiền mặt | Ghi ngay một khoản chi từ ví được nêu, giữ mặc định Bank. |
| Danh sách ví | Xem số dư từng ví và tổng. |
| Lịch sử chuyển ví | Xem tối đa 15 lần chuyển gần nhất. |
| Đổi tên ví Bank thành Ngân hàng | Giữ nguyên liên kết các giao dịch cũ. |
| Lưu trữ ví Tiền mặt | Chỉ thực hiện khi số dư bằng 0 và ví không phải mặc định. |

Đây là sổ ghi chép, không kết nối chuyển tiền ngân hàng. Các khoản cũ chưa gắn ví không làm thay đổi số dư mới. Chi tiêu có thể khiến số dư ghi sổ âm. Chuyển nội bộ cần đủ tiền cho cả phí. Hoàn tiền và đảo khoản trả nợ dùng ví của giao dịch gốc. Khai số nợ đầu kỳ không làm phát sinh thu chi.

### Chia hóa đơn

- “Tôi trả 900k tiền ăn chia đều tôi, Nam và Lan” → kiểm tra bản xem trước → “đồng ý”. Ví giảm 900.000 đ, chi cá nhân 300.000 đ và phải thu mỗi người 300.000 đ. Nếu chia lẻ đồng, người thanh toán chịu phần dư khi có tên trong danh sách.
- “Tôi trả 900k cả bàn, chia đều 3 người tính cả tôi” → “Nam, Lan” → “đồng ý”. Kiểm tra tên và ví trước khi xác nhận.
- “Ứng hộ Nam 200k, Lan 100k” ghi toàn bộ là phải thu. Nếu trùng đúng người đang có khoản phải thu, bot cộng thêm. Không bù trừ với khoản bạn đang nợ người đó.
- “Nam trả tôi 100k” giảm số phải thu và cộng lại vào ví. “Ai nợ tôi?”, “lịch sử phải thu Nam” và “lịch sử ứng hộ” dùng để đối soát. Bot không gửi yêu cầu thanh toán cho người khác.
- Hóa đơn ứng hộ đã ghi được bảo vệ khỏi sửa riêng dòng chi. Từ V19 có thể [hoàn tác nguyên hóa đơn](09-NGU-CANH-V19.md) khi công nợ liên quan chưa thay đổi. Kiểm tra kỹ bản xem trước trong 5 phút. Nhắn “hủy” để bỏ.

### Phân tích nhiều khoản

Nhắn `/ai ăn sáng 30k; nhận thưởng 2tr` hoặc dùng nút **Phân tích AI** trên web. Luôn xem lại nhãn, chiều tiền, số tiền, chuyến và ví. Chỉ ghi sau khi xác nhận. Hỗ trợ tối đa 12 khoản độc lập trong ngày.

Khi AI tắt, bộ đọc cục bộ xử lý danh sách rõ ràng. Khi người quản trị cấu hình Claude và bật AI, nội dung sau lệnh được gửi tới nhà cung cấp với số tiền đã thay bằng mã. Nhãn và tên khác vẫn có thể xuất hiện trong câu. Không gửi thông tin nhạy cảm. Bộ phân tích không nhận toàn bộ lịch sử ví. Backend kiểm tra ánh xạ và tự lấy giá trị tiền từ câu gốc. Nếu phản hồi không hợp lệ, chưa ghi giao dịch.

## V17 và các thay đổi trước đó

Xem [hướng dẫn V17](07-HUONG-DAN-NGU-CANH-V17.md) về sổ nợ hai chiều, báo cáo nối câu, tách hóa đơn, hoàn tiền, ngân sách, lịch, ảnh, nhóm và quản lý ngữ cảnh. Số liệu kiểm thử tiếng Việt là câu mô phỏng, không phải đo trên tin nhắn thật.
