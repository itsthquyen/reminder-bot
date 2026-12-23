# Trợ lý cá nhân V26–V28

Các tính năng dùng trong chat riêng. Bot xử lý các mẫu câu này ở máy chủ, không cần bật AI.

## V26 · Liên kết trí nhớ

Thử lần lượt trong cùng cuộc trò chuyện.

1. “Người yêu tôi tên Linh.”
2. “Linh thích hoa tulip.”
3. “Sinh nhật cô ấy ngày 25/12.”
4. “Sắp tới nên mua gì tặng người yêu?”

Bot liên kết quan hệ, sở thích và ngày sinh theo tên. Khi hỏi sau này, dùng tên hoặc quan hệ. Đại từ như “cô ấy” cần ngữ cảnh vừa mở, tối đa 15 phút. Nếu có nhiều liên hệ trùng tên, hãy phân biệt bằng tên riêng trong Sổ cá nhân trước khi lưu.

Sở thích là một mục bộ nhớ độc lập. Dùng “cập nhật bộ nhớ Sở thích của Linh thành hoa hồng” để sửa, “quên thông tin Sở thích của Linh” để yêu cầu xóa. Đổi tên hoặc xóa liên hệ không tự đổi hay xóa mục này.

## Bản tin sáng mặc định (từ 23/12/2026)

Không cần bật gì. 7:00 mỗi sáng bot gửi việc trong ngày, thời tiết, 5 tin nóng, giá vàng, đô la và chứng khoán, kể cả hôm không có việc.

- Đổi giờ: `/tomtat 06:30`. Tắt: `/tomtat tat`. Đổi nơi xem thời tiết: `/thoitiet Đà Nẵng`.
- Nguồn: Open-Meteo, Dân trí mục Sự kiện, bảng giá PNJ, Vietcombank, VNDirect. Nguồn nào lỗi thì bỏ phần đó.
- PNJ và VNDirect là dữ liệu trên trang của họ, không phải dịch vụ có cam kết, nên có thể đổi hoặc ngưng.
- 7:00 sàn chưa mở, PNJ chưa có giá mới, nên số liệu là của phiên và bảng giá gần nhất, có ghi rõ ngày giờ.
- Hỏi lúc nào cũng được: "chứng khoán hôm nay", "giá vàng".

## V27 · Bản tin tự chọn

| Lệnh | Kết quả |
| --- | --- |
| `/bantin` | Xem trạng thái và cú pháp |
| `/bantin 07:00 21:00` | Bật hai bản tin theo múi giờ tài khoản |
| `/bantin tat` | Tắt cả hai và trở lại cấu hình `/tomtat` trước đó |

Bản tin gồm lịch hôm nay, việc đến hạn hoặc trễ hạn, hóa đơn chưa đóng đến hạn, thói quen và sinh nhật trong 7 ngày tới. Bản tối phản ánh tình trạng mới nhất. Bot bỏ qua giờ yên lặng, chỉ gửi bù trong vòng 30 phút. Chat khóa chỉ nhận thông báo chung. Mỗi khung giờ chỉ được xử lý một lần mỗi ngày, kể cả khi kênh gửi gặp lỗi.

## V28 · Cách nói tự nhiên và sửa, xóa

| Sau khi… | Có thể nhắn |
| --- | --- |
| Mở `/ghichu` | “sửa cái thứ hai thành nhà tím”, “xóa mục cuối” |
| Bot hỏi chọn ghi chú để xóa | “cái thứ hai” hoặc mã # trong danh sách |
| Tạo lịch bằng “mai 8h nhak t di lam” | “thoi doi sang chieu t6 di” |
| Xem một ghi chú hoặc tạo lịch | “cái vừa rồi hủy đi”, sau đó “xác nhận xóa” nếu đúng mục |
| Ghi “ăn sáng 35k” | “sửa thành 45k”, sau đó “đồng ý” hoặc “thôi đừng sửa nữa” |
| Xem “chi tiết thu chi hôm nay” | “xóa khoản thứ hai”, sau đó “xác nhận xóa khoản” hoặc “hủy” |
| Vừa lưu hoặc hỏi lại một thông tin trong bộ nhớ | “sửa mục này thành Mai”, “xóa mục này” |
| Vừa tạo dự án, công việc, quỹ, thói quen hoặc hóa đơn | “đổi tên mục này thành Nhà mới” |
| Muốn so sánh chi tiêu | “thang nay t tieu nhieu hon thang truoc bn” |

Vị trí tính từ 1 theo thứ tự hiển thị. Mã # là mã dữ liệu. Yêu cầu xác nhận xóa có hiệu lực 5 phút. Nếu mục thay đổi trước khi xác nhận, hãy mở lại danh sách. Khi đổi lịch sang thứ chỉ có buổi, bot dùng 08:00, 14:00 hoặc 20:00 tương ứng sáng, chiều hoặc tối. Khi nhắn “vua an sang het 35k vs cf 25”, bot hiểu 25 cùng đơn vị nghìn với 35k và đưa ra bản xem trước để kiểm tra.

## Kiểm thử

Từ thư mục `reminder-bot` với JDK 25, chạy `mvn "-Dskip.frontend=true" "-Dtest=PersonalDialogueTest,OrganizerFlowTest,AssistantFlowTest,DialogueRegressionTest" test`. Bộ kiểm thử dùng đồng hồ giả và kênh Telegram giả. Các vòng lặp trong `PersonalDialogueTest` tạo biến thể câu, kiểm tra dữ liệu còn lại sau khi sửa, hủy, đổi mục và xác nhận. Số biến thể khác với số phương thức JUnit. Đây là hội thoại tổng hợp, chưa đo độ chính xác trên tin nhắn thực tế.

Flyway thêm ba cột tùy chọn vào `app_user` qua `V26__personal_briefing.sql`. V26–V28 là các mốc tính năng, chỉ cần một migration mới.

### Các nhóm biến thể sửa và xóa

| Nhóm | Số biến thể | Điều cần kiểm tra |
| --- | ---: | --- |
| Hủy sửa và hủy xóa | 168 | Tin xác nhận gửi sau khi hủy không làm mất ghi chú |
| Thao tác theo vị trí | 80 | Chọn đúng ID trong danh sách, giữ nguyên các mục còn lại |
| Câu dễ ghi đè nhầm | 14 | Hỏi lại, đổi chủ đề hoặc chọn sai loại không ghi đè ghi chú |
| Sửa tiền và đổi ý | 36 | Chỉ ghi số tiền mới sau khi xác nhận đúng yêu cầu |

Các ca riêng kiểm tra sửa trên web sau khi xem trong chat, xác nhận hết hạn, xóa khoản theo thứ tự trong báo cáo, sửa và xóa mục bộ nhớ, đổi tên dự án và đổi lịch.
