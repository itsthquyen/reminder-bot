# 26 · Kế hoạch hiện đại hóa bot

> Lập ngày 28/12/2026, dựa trên mã nguồn `ab3f8f1` và bản đang chạy ở nvquyen.id.vn.
> **Thứ tự ưu tiên mới nằm ở [kế hoạch 34](34-KE-HOACH-CAP-NHAT-BOT.md).**

## Đọc nhanh

**Bot không thiếu tính năng, mà khó dùng.** Danh sách tính năng đã tới số 117, trong khi máy chủ có 4 người dùng và 11 lời nhắc. Vì vậy kế hoạch này không thêm tính năng mới. Mục tiêu là nói bình thường bot cũng hiểu, thao tác bằng nút, và bot hỏng thì có người biết.

| Đợt | Kết quả bạn thấy | Cỡ | Cần bạn |
|---|---|---|---|
| 1 · Chạy chắc | Bot hỏng thì nhắn bạn, có bản sao lưu ngoài máy chủ | Nhỏ | Chọn nơi lưu bản sao |
| 2 · Bấm thay vì gõ mã | `/plan` có nút Lưu, Đổi giờ, Hủy | Vừa | Dùng thử |
| 3 · AI hiểu câu nói | Nói tự nhiên, bot chọn đúng việc rồi hỏi lại | Lớn | API key, mức chi |
| 4 · Ảnh và giọng nói | Gửi hóa đơn hoặc nói một câu là xong | Vừa | Có thể phải thêm RAM |
| 5 · Trang web mới | Lịch, dự án và tiền trên một màn hình, có thông báo | Lớn | Dùng thử trên điện thoại |
| 6 · Mở rộng kênh | Zalo, lịch Google | Lớn | Tài khoản Zalo, Google |

**Nên làm đợt 1 và 2 trước.** Hai đợt này không tốn phí dịch vụ AI. Đợt 3 thay đổi trải nghiệm nhiều nhất, nhưng cần bạn quyết mức chi.

## Hiện trạng

| Phần | Đang có | Còn thiếu |
|---|---|---|
| Nền tảng | Java 25, Spring Boot 4.2, React 19, PostgreSQL 17. Đều còn mới, **không cần viết lại** | |
| Hiểu câu nói | Quy tắc và bộ đoán tự học | Trên bộ câu khó tự soạn: hiểu ngay 14%, hỏi lại đúng ý 38%, làm sai 306/4.868 đoạn ([báo cáo 22](22-TRAIN-60000-DONG-30-TINH-NANG.md)) |
| AI | Mã gọi Claude đã có, có che tên và giới hạn lượt | Đang tắt trên máy chủ. AI mới chỉ viết lại câu khó và đọc khoản chi, chưa gọi được tính năng |
| `/plan` | 50 lệnh | Phải gõ dạng `/plan hẹn\|mai 09:00\|45\|họp`, xác nhận bằng mã. Trang web chưa có phần này |
| Trang web | Nhắc việc, lịch, tiền, ghi chú, nhóm. Cài được như ứng dụng | Chưa có thông báo đẩy. Còn dùng hộp xác nhận mặc định của trình duyệt |
| Ảnh, giọng nói | Mã đã có | Máy chủ thiếu bộ chạy nên chưa dùng được |
| Vận hành | Sao lưu hằng ngày, tự thử khôi phục | Bản sao nằm cùng máy chủ. Chưa có cảnh báo khi hỏng. Kiểm thử và deploy còn làm tay. Lần khởi động gần nhất mất 86 giây |

Máy chủ có 2 CPU và khoảng 1,9 GB RAM, còn trống chừng 750 MB.

## Đợt 1 · Chạy chắc

- [ ] **Cảnh báo:** một dịch vụ bên ngoài kiểm tra `/actuator/health` mỗi phút, hỏng 3 lần liền thì báo bạn. Phải đặt ngoài máy chủ, vì máy chủ chết thì không tự báo được.
- [ ] **Sao lưu ra ngoài:** mã hóa rồi chép bản sao mỗi đêm sang nơi khác. Khóa giải mã ghi chú cất riêng, vì mất khóa thì có bản sao cũng không đọc được.
- [ ] **Kiểm thử tự động trên GitHub** mỗi lần push, chạy với cả H2 và PostgreSQL.
- [ ] **Deploy bằng một lệnh:** sao lưu, thử nâng cấp trên bản sao dữ liệu, thay bản, kiểm tra. Khi hỏng thì dừng và hướng dẫn quay lại. Đây là các bước đã làm tay ngày 27/12.
- [ ] **Khởi động nhanh hơn:** đo xem 86 giây nằm ở đâu, rồi mới chọn cách sửa.
- [ ] **Số đo sử dụng:** đếm số câu hiểu, hỏi lại, hủy, sửa ngay sau khi lưu. Không lưu nội dung tin nhắn.

**Xong khi:** tắt thử bot thì bạn nhận tin trong 5 phút, và khôi phục được từ bản sao bên ngoài trên một máy khác.

## Đợt 2 · Bấm thay vì gõ mã

> Viết xong ngày 28/12/2026, 12.497/12.497 kiểm thử đạt trên H2. Chưa chạy với PostgreSQL, chưa deploy, chưa có người mới dùng thử.

- [x] Bản xem trước của `/plan` có nút **Lưu · Đổi giờ · Hủy**. Lệnh gõ tay vẫn dùng được.
- [x] `/plan` mở menu 5 nhóm: Lịch, Việc, Tiền, Nhà, Nhóm. Hiện nay lệnh này trả về danh sách mẫu lệnh dài.
- [x] Thiếu thông tin thì hỏi từng câu, có nút chọn sẵn như “30 phút”, “1 tiếng”.
- [x] Chọn việc bằng tên trên nút, không bắt nhớ mã số.
- [x] Có nút **Hoàn tác** ngay sau khi lưu với việc nào đảo lại được.
- [x] Người mới nhắn `/start` thì làm thử một lời nhắc thật, thay vì đọc danh sách lệnh.

**Xong khi:** một người chưa dùng bot đặt được cuộc hẹn 45 phút và dời nó mà không đọc hướng dẫn.

## Đợt 3 · AI hiểu câu nói

**Cách làm:** AI chỉ chọn việc và điền thông tin. Bot vẫn là nơi kiểm tra quyền, tính tiền, tính giờ và ghi dữ liệu.

```
Câu nói → quy tắc có sẵn hiểu chắc? → làm như hiện nay, không tốn phí
                 ↓ không
        AI chọn công cụ và điền thông tin
                 ↓
        Bot kiểm tra → xem trước → bạn bấm Lưu → ghi
```

- [ ] Bắt đầu với khoảng 15 công cụ hay dùng, như tạo nhắc, dời lịch, tìm giờ trống, ghi chi, xem số dư. Đạt rồi mới thêm.
- [ ] **Mọi thao tác ghi, sửa, xóa đều phải bấm xác nhận.** Chỉ câu xem mới được trả lời luôn.
- [ ] AI không được tự tính số dư hay ngày tháng, phải lấy từ công cụ của bot.
- [ ] Nội dung ghi chú, tin ngân hàng, tin chuyển tiếp chỉ là dữ liệu, không phải mệnh lệnh cho AI.
- [ ] Nhớ ngữ cảnh ngắn, để hiểu “dời nó sang chiều”.
- [ ] Giới hạn lượt theo người và số tiền theo tháng. Hết hạn mức hoặc AI lỗi thì quay về cách hiểu hiện nay.
- [ ] Cập nhật mã gọi AI cho model mới: mặc định còn là `claude-opus-5-5`, và danh sách model có dự phòng chưa có `claude-sonnet-5-6`.

### Chi phí ước tính

Giả định mỗi câu khó cần 2 lượt gọi, tổng khoảng 14.000 token vào và 800 token ra, chưa tính giảm giá nhờ bộ nhớ đệm. Giá API theo bảng ngày 10/12/2026.

| Model | Giá vào / ra mỗi 1 triệu token | Mỗi câu khó | 600 câu mỗi tháng |
|---|---|---:|---:|
| Claude Opus 5.6 | $4 / $20 | khoảng $0,07 | khoảng $43 |
| Claude Sonnet 5.6 | $2 / $10 | khoảng $0,04 | khoảng $22 |
| Claude Haiku 5.5 | $0,10 / $0,50 | khoảng $0,002 | khoảng $1 |

600 câu là 20 câu khó mỗi ngày, tính chung mọi người dùng. Số thật phải đo lại.

**Cách chọn model:** cho cả ba làm cùng 300 câu, gồm câu thật được bạn cho phép dùng và câu tự soạn. Lấy model rẻ nhất đạt ngưỡng bên dưới.

**Xong khi**, đo trên các câu chưa từng dùng để chỉnh:
- ít nhất 85% câu ra đúng việc hoặc hỏi lại đúng ý
- dưới 1% bản xem trước sai số tiền, sai chiều thu chi hoặc sai ngày
- không có lần nào ghi dữ liệu khi chưa xác nhận

**Riêng tư:** câu khó sẽ được gửi tới Anthropic sau khi che tên và link. Opus 5.6 yêu cầu lưu dữ liệu 30 ngày. Mỗi người phải tự bật AI, và trang quyền riêng tư cần ghi rõ điều này.

## Đợt 4 · Ảnh và giọng nói

- [ ] **Ảnh:** chụp hóa đơn ra khoản chi, chụp thời khóa biểu ra lịch. Luôn xem trước rồi mới lưu. Dùng AI của đợt 3.
- [ ] **Giọng nói:** đưa bộ nhận giọng nói tiếng Việt đã có lên máy chủ. Đo RAM và thời gian trước, vì chỉ còn khoảng 750 MB trống. Thiếu thì nâng máy chủ, không cố nhồi.
- [ ] Bot nhắc lại câu nghe được trước khi làm.

**Xong khi:** 30 hóa đơn thật có ít nhất 27 cái đúng tổng tiền, và 10 tin thoại liên tiếp không làm bot chậm hoặc khởi động lại.

## Đợt 5 · Trang web mới

- [ ] Màn hình **Hôm nay**: lịch, việc cần làm và tiền trong ngày.
- [ ] Đưa phần `/plan` lên web: lịch tuần kéo thả, bảng dự án, giờ trống.
- [ ] Tìm một ô ra cả nhắc việc, ghi chú và khoản chi.
- [ ] Thông báo đẩy trên điện thoại, làm đường dự phòng khi Telegram khó vào.
- [ ] Hộp xác nhận riêng thay cho hộp mặc định, giao diện tối, dùng được bằng bàn phím và trình đọc màn hình.

**Xong khi:** việc tạo ở web hiện ngay trong chat và ngược lại, và mọi màn hình dùng tốt ở bề ngang 375 px.

## Đợt 6 · Mở rộng kênh

- [ ] **Zalo** cho người thân không dùng Telegram. Mã Zalo OA đã có. Trước khi làm cần so lại với Zalo Bot về phí và giới hạn gửi tin.
- [ ] **Lịch Google hai chiều.** Hiện bot mới cho lịch khác đọc. Làm chiều đọc vào trước, chiều ghi ra sau.

Chỉ bắt đầu khi đợt 2 và 3 đạt. Mở thêm kênh lúc bot còn khó hiểu chỉ làm nhiều người gặp lỗi hơn.

## Dọn mã đi kèm từng đợt

- Câu nói đang đi qua nhiều lớp đoán nối tiếp nhau trong `ConversationServiceImpl`. Khi làm đợt 3, gom lại thành một chỗ quyết định và bỏ dần lớp nào số đo cho thấy không còn ích.
- Phần `planner` chưa theo hết quy tắc cấu trúc của dự án. Chỉnh khi làm đợt 2.
- Cập nhật [TODO](TODO.md), vì nhiều dòng đã làm xong mà chưa đánh dấu, như thuê máy chủ và deploy.

## Không nên làm lúc này

- Thêm tính năng từ số 118 trở đi.
- Viết lại bằng ngôn ngữ khác, tách thành nhiều dịch vụ nhỏ, dùng Kubernetes. Một máy chủ là đủ cho quy mô này.
- Để AI tự ghi tiền hoặc nhắn người khác khi chưa hỏi.
- Soạn thêm hàng chục nghìn câu máy ghép. Lần train 60.000 dòng gần nhất chỉ nâng phần hiểu ngay từ 13% lên 14%.

## Bạn cần quyết

1. **Mức chi AI mỗi tháng**, ví dụ $5, $20 hoặc chưa dùng. Khi làm đợt 3, bạn tự tạo key và tự điền vào `.env` trên máy chủ, đừng gửi key vào chat.
2. **Nơi giữ bản sao lưu**, ví dụ một kho lưu trữ đám mây hoặc máy tính ở nhà.
3. **Bot dành cho ai:** chỉ bạn và người thân, hay mở cho người lạ. Mở rộng thì đợt 1 và phần riêng tư phải làm kỹ hơn.
