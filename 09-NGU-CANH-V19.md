# V19 · Cách nhắn tự nhiên và hoàn tác ứng hộ

## Ví dụ trong chat riêng

| Bạn nhắn | Bot xử lý |
|---|---|
| Bot ơi, bún bò 35k nha | Ghi khoản ăn uống. |
| Hqa đổ xg 50k | Ghi tiền xăng cho hôm qua. |
| Hnay xài bn? → thế tháng trc? | Xem chi hôm nay, rồi đổi kỳ. |
| Mình vừa mượn của Lan 2tr | Tăng số nợ Lan. |
| Vừa trả Lan → 500k → chốt đi | Hỏi số tiền thiếu, xem trước rồi trừ sau xác nhận. |
| Còn Nam thì sao? | Tìm Nam theo chiều nợ đang xem. |
| Nhắc giùm mình bữa mốt 9h đi họp | Tạo lịch sau hai ngày theo giờ tài khoản. |
| Đang tính mua áo 500k | Chưa ghi khoản chi. |

Các từ xác nhận như “chốt đi” có thể thực hiện thao tác đang chờ. Kiểm tra số tiền và người trước khi xác nhận. Nhắn “thôi bỏ” để hủy.

## Hoàn tác nguyên hóa đơn

1. Nhắn “lịch sử ứng hộ” để kiểm tra mã hóa đơn.
2. Nhắn “hoàn tác ứng hộ #12” với đúng mã hoặc “hoàn tác hóa đơn chung vừa rồi” để chọn hóa đơn còn hiệu lực gần nhất.
3. Kiểm tra tiền trả lại ví, dòng chi cá nhân bị bỏ và số phải thu sau hoàn tác. Nhắn “đồng ý” trong 5 phút hoặc “hủy”.

Trên web mở **Thu chi → Lịch sử chuyển ví và ứng hộ → Hoàn tác ứng hộ**. Nhập mã, xem trước và xác nhận. Nếu một khoản phải thu liên quan đã thay đổi sau lúc chia, bot từ chối đảo tự động. Không có lệnh chuyển tiền thật. Hóa đơn đã đảo vẫn xuất hiện trong lịch sử.

## Kiểm thử

Hai tập practice và challenge được sinh bằng lệnh `node scripts/generate-vietnamese.mjs` trong thư mục reminder-bot. Có 120 mẫu mới, mỗi mẫu 15 biến thể, tổng 1.800 hội thoại mới. Cộng với 600 hội thoại cũ thành 2.400. Bộ kiểm thử kiểm tra dữ liệu ghi và trường đã gắn nhãn. Tập challenge đã được dùng để tìm và sửa lỗi, nên kết quả là kiểm thử hồi quy, chưa phải độ chính xác trên tin nhắn tự nhiên chưa từng thấy.

Xem thêm [hướng dẫn ví và phân tích giao dịch V18](08-TONG-KET-V18.md).
