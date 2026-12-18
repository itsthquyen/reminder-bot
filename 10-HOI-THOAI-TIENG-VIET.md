# Hướng dẫn nhắn tiếng Việt nhiều lượt

Mỗi dòng trong ví dụ là một tin nhắn riêng. Ví dụ dùng tên và số giả. Các quy tắc chạy tại máy khi AI tắt. Bot chỉ ghi sổ, không chuyển tiền.

## Sửa khoản vừa nhập

1. “Ăn trưa 90k”
2. “Ủa ghi lộn, 35k nha”
3. Kiểm tra số trên bản xem trước. Nhắn “chốt đi” để đổi hoặc “thôi giữ số cũ” để hủy.
4. “Bữa ni tui xài hết bao nhiêu rứa?”
5. “Hôm qua thì răng?”

Nếu vừa chuyển chủ đề, dùng mã cụ thể như “sửa khoản #161 thành ăn đêm bún dọc mùng”. Chỉ dùng mã của chính bạn.

## Hai chiều nợ

| Tin nhắn | Ý nghĩa |
|---|---|
| Tôi nợ Lan hai triệu sáu mươi nghìn | Số phải trả 2.060.000 đ |
| Mình gửi trả Lan 300k rồi | Khi có đúng khoản nợ tương ứng, số phải trả còn 1.760.000 đ |
| Còn nhiêu nữa vậy? | Tra cứu số còn nợ người vừa nhắc |
| Nam nợ tôi 800k | Theo dõi riêng khoản phải thu |
| Nam mới trả mình 200k | Khoản phải thu từ Nam còn 600.000 đ |
| Ai còn nợ mình vậy? | Xem danh sách phải thu |

Tên có dấu giúp bot phân biệt người và từ thông dụng. “Còn Bảo nhiêu vậy?” tìm khoản của Bảo theo chiều nợ hiện tại. “Còn bao nhiêu vậy?” hỏi số dư đang xem.

## Đổi giờ nhắc

1. “Nhắc giùm mình mai 8h đón bé”
2. “Chuyển giờ sang 9h”
3. “/list”

Lệnh đổi giờ trong ví dụ giữ ngày mai và nội dung đón bé. Chỉ áp dụng khi bot còn nhớ lịch đang chỉnh.

## Số tiền bằng chữ

Hỗ trợ cụm tiền hoàn chỉnh ở cuối câu có ngữ cảnh giao dịch. Ví dụ “mua bánh hai mươi mốt nghìn”, “tôi nợ Huy một triệu rưỡi”, “ăn trưa bốn mươi lăm ngàn”. Nên dùng số và đơn vị rõ ràng khi có nhiều khoản, từ địa phương đa nghĩa hoặc số lượng sản phẩm. Không dùng lệnh xác nhận nếu bản xem trước chưa đúng.

## Dữ liệu kiểm thử

Trong thư mục reminder-bot, chạy `node scripts/generate-dialogues.mjs` để tạo lại hai tệp JSONL. Mỗi mẫu có 24 biến thể. Mẫu thứ năm trong mỗi nhóm năm mẫu được đưa vào tập đối chiếu. Mỗi hội thoại dùng tài khoản mô phỏng riêng. Các trường kỳ vọng được kế thừa qua từng lượt.

| Nhóm | Số đoạn |
|---|---:|
| Sửa tiền và hủy sửa | 600 |
| Câu phủ định, giả định, chưa chắc | 480 |
| Trả nợ, thu hồi và đổi người | 600 |
| Hỏi báo cáo theo vùng miền | 360 |
| Đặt lịch và đổi giờ | 240 |
| Tên món và lọc ăn uống | 240 |
| Số tiền viết bằng chữ | 480 |
| **Tổng** | **3.000** |

Chạy `mvn -Dskip.frontend=true -Dtest=DialogueRegressionTest test` bằng JDK 25. Test kiểm tra tổng chi, tổng phải trả và phải thu, số giao dịch thu, số lịch, số ghi chú sau từng lượt. Khi kịch bản quy định, test kiểm tra thêm nội dung, giờ nhắc và một phần câu trả lời.

Đây là kiểm thử hồi quy bằng câu tổng hợp. Tập đối chiếu đã được dùng để tìm lỗi. Kết quả không phải thước đo độc lập cho tin nhắn thực tế, và không có bước huấn luyện trọng số mô hình.
