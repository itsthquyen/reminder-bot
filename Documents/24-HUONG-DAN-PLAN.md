# 24 · Dùng 50 chức năng trong /plan

## Dùng bằng nút

1. Gõ `/plan` hoặc bấm **📅 Kế hoạch** ở bàn phím dưới ô nhập. Chọn Lịch, Việc, Tiền, Nhà hoặc Nhóm rồi chọn một việc.
2. Bot hỏi từng câu. Bấm nút có sẵn hoặc gõ tự nhiên như “thứ 6”, “3h chiều”, “1 tiếng rưỡi”, “500.000”. Danh sách dài thì gõ vài chữ trong tên.
3. Đọc bản xem trước rồi bấm **Lưu**, **Đổi giờ** (với lịch hẹn) hoặc **Hủy**. Chưa bấm Lưu thì chưa có gì thay đổi.
4. Lưu nhầm thì bấm **Hoàn tác** trong 10 phút. Nút này không có với các việc ghi vào sổ tiền, danh sách đi chợ, quỹ nhóm đã chi, khóa sổ, kỳ nghỉ, liên kết thiết bị hoặc tin đã gửi vào nhóm. Bot cũng từ chối nếu dữ liệu đã đổi sau lần lưu đó.

Gõ “thôi” để dừng giữa chừng. Câu hỏi để quá 10 phút thì tự bỏ. Trong nhóm, câu trả lời gõ tay phải đi sau `/plan`, ví dụ `/plan trực`, và nút của ai chỉ người đó bấm được. Từ chat riêng, bấm **Nhóm** để chọn nhóm theo tên, không cần nhớ mã. Trên Zalo, trả lời bằng số thay cho nút.

## Gõ lệnh

Phần còn lại dành cho ai thích gõ. Gõ `/plan ?` trong chat riêng để xem mẫu và mã người dùng. Trong nhóm, gõ `/plan ?` để xem mã nhóm và lệnh nhóm. Thay `@12` bằng mã nhóm thật, thay các số định danh ví dụ bằng mã bot trả về. Không dùng tên Telegram thay cho mã số.

## Thử nhanh

1. Nhắn “Mai 9h gặp khách khoảng một tiếng”. Đọc bản xem trước và cảnh báo nếu có trùng lịch.
2. Nhắn “Chiều đi, nhớ chừa 15 phút trước đó để chuẩn bị”. Bot đề xuất 14h và đặt giờ gửi nhắc lúc 13h45. Để đổi sang 15h, nhắn `/plan sửa|1|mai 15:00`.
3. Bấm **Lưu** dưới bản xem trước mới nhất, hoặc nhắn `/plan hủy`. Nút dùng một lần trong 10 phút, theo tài khoản, cuộc trò chuyện và không gian làm việc. Nếu dữ liệu liên quan thay đổi, xem lại trước khi lưu.
4. Nhắn `/plan 67` để lấy mã lịch. Ví dụ `/plan dời|42|+2 14:00` dời lịch 42 sang 14h ngày kia.

**Cách nhập.** Có thể thay tên bằng số, ví dụ `/plan 68|mai 09:00|45|họp`. Tên lệnh chấp nhận chữ không dấu. Các ô sau tên đếm từ 1 khi sửa. Ngày dùng `hôm nay`, `mai`, `+7` hoặc `2027-03-25`. Giờ theo múi giờ tài khoản hoặc nhóm. Tiền dùng số đồng, `k` hoặc `tr`. Dùng dấu chấm cho số thập phân bên trong danh sách có dấu phẩy. Mọi tên trong cùng một loại nên duy nhất kể cả khi bỏ dấu.

## Bảng tra lệnh

| Mã | Chức năng | Ví dụ |
|---|---|---|
| 68 | Đặt hẹn có thời lượng | `/plan hẹn\|mai 09:00\|45\|họp` |
| 69 | Kiểm tra trùng giờ | `/plan kiểm tra\|mai 09:15\|30` |
| 70 | Tìm giờ trống | `/plan giờ trống\|mai\|90` |
| 71 | Đặt khoảng đệm | `/plan đệm\|1\|20` |
| 72 | Dời lịch đơn | `/plan dời\|1\|mai 14:00` |
| 73 | Dời nhiều lịch | `/plan dời loạt\|mai\|+2\|đón con` |
| 74 | Đổi buổi lặp kế tiếp | `/plan riêng\|1\|14:00` |
| 75 | Tạo chu kỳ ca | `/plan chu kỳ\|mai\|08:00-16:00,20:00-06:00,-\|2` |
| 76 | Đi nghỉ | `/plan đi nghỉ\|mai\|+5\|tưới cây` |
| 77 | Dọn lịch đã nhắc | `/plan quá hạn` |
| 78 | Việc chờ | `/plan việc\|báo giá\|15\|1\|+3\|bán hàng` |
| 79 | Việc vừa thời gian | `/plan rảnh\|15` |
| 80 | Chia thành nhiều buổi | `/plan chia buổi\|đồ án\|180\|6\|+7` |
| 81 | Đặt phụ thuộc | `/plan sau\|gửi\|duyệt` |
| 82 | Mẫu dự án | `/plan mẫu\|lưu\|khai giảng` |
| 83 | Lập kế hoạch ngược | `/plan đếm ngược\|giao hàng\|+7\|đóng gói:1,nhập hàng:3` |
| 84 | Chờ phản hồi | `/plan chờ\|duyệt\|Lan\|+3` |
| 85 | Phiên tập trung | `/plan tập trung\|báo giá\|25` |
| 86 | So giờ thực tế | `/plan vượt giờ\|2` |
| 87 | Tải việc trước hạn | `/plan tải việc\|+7` |
| 88 | Đặt cọc chờ hoàn | `/plan đặt cọc\|shop\|500k` |
| 89 | Hoàn một phần | `/plan hoàn đơn\|1\|80k` |
| 90 | Tách hóa đơn | `/plan tách đơn\|siêu thị\|500k\|đồ ăn:350k,đồ nhà:150k` |
| 91 | Tìm và ghép dòng trùng | `/plan đối chiếu\|hôm nay` |
| 92 | Đối chiếu ví mặc định | `/plan kiểm ví\|820k\|kiểm kê` |
| 93 | Ứng hộ | `/plan ứng hộ\|văn phòng\|600k` |
| 94 | Bảng chứng từ chuyến đi | `/plan quyết toán\|Đà Nẵng` |
| 95 | Dòng tiền dự kiến | `/plan dòng tiền\|+10` |
| 96 | Thử mua | `/plan nếu mua\|2tr\|+10` |
| 97 | Khóa tháng | `/plan khóa sổ\|2026-09` |
| 98 | Kiểm kê kho | `/plan kho\|gạo\|3\|5kg` |
| 99 | Ngưỡng đi chợ | `/plan mức mua\|gạo\|2kg` |
| 100 | Công thức theo khẩu phần | `/plan món\|cơm\|4\|gạo:400g,thịt:300g` |
| 101 | Đi chợ theo thực đơn | `/plan thực đơn\|cơm:6` |
| 102 | So đơn giá | `/plan so giá\|gạo\|750g:90k,1kg:115k\|chợ` |
| 103 | Chỉ số điện nước | `/plan chỉ số\|điện\|1520\|1410` |
| 104 | Vị trí thùng | `/plan thùng\|B3\|phòng mới\|sách,bút` |
| 105 | Hành lý hai lượt | `/plan hành lý\|biển\|4\|áo*,kính` |
| 106 | Chăm thú cưng | `/plan @12 thú cưng\|Mít\|sáng` |
| 107 | Đón trẻ | `/plan @12 đón trẻ\|bé A\|mai\|nhận` |
| 108 | Mở và nhận ca | `/plan mở ca\|trực\|mai 08:00\|120\|3` |
| 109 | Đổi ca | `/plan đổi ca\|trực\|chiều\|2` |
| 110 | Hàng chờ | `/plan xếp hàng\|trực` |
| 111 | Biên bản bình chọn | `/plan chốt\|B\|đủ phiếu` |
| 112 | Giao việc sau họp | `/plan sau họp\|B\|lập báo cáo:2:mai` |
| 113 | Duyệt chi | `/plan chi quỹ\|thiết bị\|1500k` |
| 114 | Danh sách giới hạn người xem | `/plan @12 chia sẻ\|chợ\|2\|+3\|gạo và rau` |
| 115 | Xem trước báo cáo | `/plan @12 tiến độ` |
| 116 | Lịch sử | `/plan @12 lịch sử\|trực` |
| 117 | Liên kết lịch riêng | `/plan thiết bị\|thêm\|máy cũ` |

## Thao tác tiếp theo

### Lịch 68–77

- `/plan 70|khung|08:00|17:30` đặt giờ làm việc. Gợi ý tính lịch nhắc cá nhân trong bot, mặc định 8h–18h. Mục thiếu thời lượng được tính 1 phút. Kiểm tra lại nếu bạn còn có lịch ở ứng dụng khác.
- `/plan 68|mai 09:00|45|họp|15` dành 15 phút trước cuộc hẹn. Nếu vẫn lưu khi được cảnh báo trùng, cả hai lịch được giữ. Lệnh 71 thay mốc báo trước của lịch bằng khoảng đệm.
- `/plan 73|mai|+2|#12,#15,đón con` bỏ qua hai mã và tiêu đề chứa “đón con”. Chỉ dời các lịch đơn cá nhân. Lệnh 74 chỉ thay giờ buổi kế tiếp trong cùng ngày.
- Lệnh 75 dùng dấu trừ cho ngày nghỉ và ô cuối là số chu kỳ. Mỗi lệnh tạo tối đa 60 ngày. Lệnh 76 bỏ qua lượt gửi trong kỳ nghỉ, lịch đơn bị bỏ qua sẽ chuyển sang đã hủy. Dùng `/plan 76|mai|hủy` với đúng ngày bắt đầu để ngừng nghỉ.
- `/plan 77|42|xong`, `/plan 77|42|bỏ` hoặc `/plan 77|42|mai 10:00` xử lý một việc đã gửi và quá giờ.

### Công việc 78–87

- `/plan 78` xem danh sách. `/plan 78|sửa quạt` thêm việc không có hạn. Các ô bổ sung theo thứ tự là số phút, ưu tiên 1–3, hạn và tên dự án. `/plan 78|xong|sửa quạt` đánh dấu hoàn thành.
- Lệnh 80 chia tổng phút vào các khoảng trống từ hiện tại đến hết ngày chọn. Có thể xếp nhiều buổi trong một ngày. Lệnh 81 cần hai việc đã tồn tại. Việc đầu chờ việc sau.
- Lưu mẫu bằng 82 rồi dùng `/plan 82|tạo|khai giảng|lớp mới|+10`. Ngày đầu thay cho mốc hạn sớm nhất. Lệnh 83 tính từng bước lùi từ hạn chung.
- `/plan 84|duyệt|xong` đóng trạng thái chờ và hủy lời nhắc chưa gửi. `/plan 85|dừng`, `/plan 85|tiếp`, `/plan 85|xong` ghi thời gian thực khi kết thúc, tối đa bằng độ dài phiên. `/plan 85|xem` xem phiên đang chạy. Lệnh 86 tính từ số phút đã ghi. Lệnh 87 chỉ xét việc có hạn trong phạm vi, tối đa 63 ngày tính cả hôm nay.

### Tiền 88–97

- Dùng `/plan 88|shop|nhận|80k` hoặc `/plan 93|văn phòng|nhận|200k` để thu hồi từng phần. Xem số còn phải nhận bằng 88 hoặc 93 không có tham số. Khoản này thay đổi dòng tiền ví, tách khỏi thu chi tiêu dùng.
- 89 cần mã giao dịch, có thể tra bằng 91. 90 tạo hóa đơn mới, tổng từng mục phải khớp. Sau khi xem 91, nhập `/plan 91|hôm nay|25,31,36` để giữ dòng 25 và ghép hai dòng còn lại. Chỉ xác nhận nếu là cùng một giao dịch. Bỏ qua gợi ý để giữ riêng. Không ghép khi số tiền hoặc ví khác nhau.
- `/plan 92|820k` chỉ xem chênh lệch. Thêm lý do để được phép điều chỉnh. `/plan 94|Đà Nẵng|25|73` liên kết khoản 25 với ảnh ghi chú 73 do bạn sở hữu. Bảng trả trong chat, có thể sao chép.
- `/plan 95|thu|lương|+5|12tr`, `/plan 95|chi|điện|mai|450k`, `/plan 95|bỏ|điện` quản lý giả định theo tên. 95 và 96 dùng ví mặc định và các dòng dự kiến đã nhập trong tối đa 31 ngày tới. Câu “Nếu mua ghế 2 triệu thì sao?” dùng 7 ngày. Thử mua không ghi giao dịch.
- `/plan 97|2026-09|mở|bổ sung hóa đơn` mở lại tháng. Khóa áp dụng tại bảng giao dịch thu chi, kể cả ghi qua web và nhập tệp. Hoàn tiền tháng sau vẫn có thể liên kết giao dịch tháng đã khóa.

### Gia đình 98–107

Các lệnh 98–101 dùng được trong nhóm hoặc qua mã nhóm ở chat riêng. Kho, công thức và danh sách mua chung được tách khỏi dữ liệu cá nhân. Thành viên trong nhóm đều có thể cập nhật. Khi hai người cùng sửa một bản, người xác nhận sau cần xem lại nếu dữ liệu đã đổi.

- `/plan 98|gạo|dùng|500g` trừ, `/plan 98|gạo|thêm|2kg` cộng. 99 chỉ thêm tên khi tồn dưới ngưỡng và chưa có dòng đang chờ mua. Cập nhật tồn sau khi mua. Khối lượng dùng g hoặc kg, thể tích dùng ml hoặc l.
- `/plan 100|cơm|6` đổi số khẩu phần của món đã lưu. Dùng `muối:*vừa đủ` để giữ nguyên mô tả định tính. `/plan 101|cơm:6,xôi:2` cộng nguyên liệu và trừ tồn. `/plan 102|gạo` xem giá từng cửa hàng.
- `/plan 103|điện|1600` dùng chỉ số lần trước. Thêm `|đổi` khi thay đồng hồ. `/plan 104|B3|phòng khách` di chuyển thùng, `/plan 104|sách` tìm đồ.
- `/plan 105|núi|3|@biển,áo khoác` dùng lại mẫu đã lưu, dấu sao nhân theo số ngày. `/plan 105|núi|đi|áo` và `/plan 105|núi|về|áo` đánh dấu riêng.
- Với 106 và 107, quản trị viên nhắn riêng `/plan @12 106|Mít|mời|23`. Người 23 nhắn riêng `/plan @12 106|Mít|đồng ý`. Làm tương tự với từng tên và từng loại chăm sóc, kể cả quản trị viên. 106 ghi nhận một lần mỗi ca mỗi ngày. 107 dùng `|dự phòng` để đăng ký, `|nhận` để nhận đón, bỏ ô cuối để xem người nhận hoặc người dự phòng.

### Nhóm và quyền 108–117

- `/plan 108` xem bảng ca. `/plan 108|trực|nhận` hoặc `/plan 108|trực|bỏ` trong nhóm. Khi có chỗ, người đầu hàng chờ có 30 phút. `/plan 109|nhận|trực` để đồng ý đổi ca do người giữ ca trực đề nghị.
- 111 lấy cuộc bình chọn gần nhất theo thứ tự A, B, C. 112 chỉ giao các dòng bạn nhập, ví dụ `/plan 112|B|in vé:23:mai,gọi xe:25:+2`. Hạn mặc định 17h theo giờ nhóm.
- Cần quỹ đang mở. Thủ quỹ dùng `/plan 113|ngưỡng|1tr` để áp dụng ngưỡng cho cả lệnh chi cũ. `/plan 113|cấp|23` hoặc `/plan 113|thu|23` quản lý người duyệt. `/plan 113|thiết bị|duyệt` xác nhận một phiếu. Đề nghị lại cùng tên với số tiền khác sẽ đặt lại lượt duyệt.
- 114 chia sẻ một danh sách văn bản theo tên trong nhóm. Nhắn riêng `/plan @12 114|chợ` để đọc, `/plan @12 114|chợ|23|hủy` để thu hồi. 115 chỉ đưa tổng số việc, thêm `|gửi` rồi xác nhận mới gửi vào nhóm.
- 116 tra theo khóa đầu của lệnh, hoặc dùng `/plan @12 116|#42` để xem lịch sử việc nhóm 42. Lịch sử bắt đầu từ khi cài bản nâng cấp. Với nhóm, chỉ quản trị viên xem trong chat riêng.
- 117 tạo một URL riêng cho mỗi tên. `/plan 117|ngắt|máy cũ` vô hiệu hóa lần tải tiếp theo, dữ liệu đã tải về có thể vẫn còn.

## Phạm vi kỹ thuật

Các bảng mới được tạo bằng Flyway V37–V41. Dữ liệu kế hoạch và bản nháp được mã hóa bằng khóa ghi chú của ứng dụng. Cấu hình `app.planner.enabled=false` tắt tiếp nhận lệnh mới, các lời nhắc đã lưu vẫn do bộ gửi cũ xử lý. Không tự xóa các bảng khi tắt. Các chức năng giao tiếp bằng văn bản, chưa có trang quản lý riêng trên dashboard.

Bộ kiểm thử `PlannerFlowTest` dùng đồng hồ giả, bộ chuyển kênh giả và H2 ở chế độ PostgreSQL. Có 12 biến thể theo từng mã, kết hợp định dạng, chuyển ngữ cảnh, sai quyền, hết hạn, hủy và xác nhận lại. Đây là kiểm thử phần mềm, không phải số đo độ chính xác trên 600 cách nói tự nhiên độc lập.
