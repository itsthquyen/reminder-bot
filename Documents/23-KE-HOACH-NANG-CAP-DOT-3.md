# 23 · Nâng cấp Bot Nhắc Việc đợt 3

**Đề xuất 50 tính năng và cải tiến, từ 68 đến 117.** Bắt đầu bằng việc giúp người dùng sắp xếp một ngày bận rộn. Sau đó mở rộng sang công việc, tiền bạc, gia đình và nhóm. Mỗi đợt có thể phát hành riêng.

## Nên làm ngay

Chọn **68–72** làm bản đầu trên Telegram cá nhân. Người dùng biết cuộc hẹn nào bị trùng, chọn được giờ thay thế và kiểm tra kết quả trước khi lưu. Chỉ cần dữ liệu trong bot. Chưa cần kết nối lịch ngoài, mua dịch vụ AI hay xây thêm trang web.

> **Bạn** — Mai 9h gặp khách, khoảng một tiếng.  
> **Bot** — Bạn có lịch họp từ 9h đến 9h30. Mình còn thấy hai khoảng trống trong lịch bot, 9h30–10h30 và 14h–15h. Bạn muốn chọn giờ nào?  
> **Bạn** — Chiều đi, nhớ chừa 15 phút trước đó để chuẩn bị.  
> **Bot** — Mai chuẩn bị từ 13h45, gặp khách từ 14h đến 15h. Cuộc họp sáng giữ nguyên. [Lưu] [Đổi giờ] [Hủy]

Ví dụ giả định cả hai khoảng đều trống, 13h45 cũng trống và người dùng đã đặt giờ làm việc. Khi lưu, bot hiển thị ngày cụ thể và kiểm tra lại lịch.

### Căn cứ và phạm vi

- [Kế hoạch 17](17-KE-HOACH-30-TINH-NANG.md) và [kế hoạch 19](19-KE-HOACH-TINH-NANG-DOT-2.md) liệt kê 67 mục. Số thứ tự dùng để tra cứu, không đồng nghĩa cả 67 mục đã chạy. Ví dụ bản tin sáng đã được mở rộng trong commit `cc882f8`. Mục 62 về đọc lịch ngoài cần kiểm tra riêng trước khi sử dụng.
- [Báo cáo 22](22-TRAIN-60000-DONG-30-TINH-NANG.md) ghi nhận 14% hiểu ngay, 38% hỏi lại có lựa chọn đúng và 306/4.868 đoạn làm sai. Đây là bộ câu mô phỏng cho 30 tính năng. Cần đo lại trên phiên bản bắt đầu phát triển, tách riêng kết quả người dùng thực tế.
- Bot đã có nhắc trước, giờ yên lặng, dự án, thu chi, danh sách chung và bình chọn. Các mục bên dưới mô tả phần mở rộng. Khi rà soát từng mục, giữ lại phần đã chạy tốt và chỉ triển khai hành vi còn thiếu.

## Đợt 0 · Chặn lỗi trước khi mở rộng

- [ ] Chạy lại các tình huống ở mục 1 của kế hoạch 19 và lưu kết quả theo phiên bản. Kiểm tra riêng nhầm số dư với tiền giao dịch, thu với chi và hỏi với ghi. Xác minh lại việc đóng gói web và cảnh báo khi bot ngừng chạy.
- [ ] Tách câu hỏi, bản nháp và lệnh xác nhận. “Nếu dời họp sang mai thì sao?” chỉ xem thử. “Thôi” hủy đúng bản nháp đang mở. Khi không rõ người dùng nói đến việc nào, đưa danh sách ngắn để chọn.
- [ ] Gắn mỗi thao tác xác nhận với người dùng, cuộc trò chuyện, phiên bản dữ liệu và hạn dùng. Bấm hai lần chỉ lưu một lần. Từ chối nút cũ nếu lịch đã thay đổi.
- [ ] Chạy thử bằng dữ liệu giả. Theo dõi số lần hỏi lại, hủy, sửa ngay sau khi lưu và gửi trùng. Không ghi nội dung riêng tư vào số liệu này.

## Danh sách phát triển

**N** là thay đổi nhỏ trên luồng có sẵn, **V** cần thêm quy tắc hoặc trường dữ liệu, **L** liên quan nhiều luồng, quyền truy cập hoặc xử lý nền. Đây là ước lượng tương đối. Các câu trong bảng là ví dụ dùng để nghiệm thu.

### Đợt 1 · Lịch cá nhân

| Mã | Tính năng | Ví dụ và kết quả mong đợi | Cỡ |
|---|---|---|---|
| 68 | Thời lượng cuộc hẹn | “Họp lúc 9h trong 45 phút” → giữ cả giờ bắt đầu và kết thúc. Lời nhắc cũ chưa có thời lượng vẫn hoạt động. | V |
| 69 | Báo trùng lịch | “9h15 đi ngân hàng” → cảnh báo nếu đang họp, cho giữ cả hai. Hai lịch chạm đầu cuối được phép. | V |
| 70 | Tìm khoảng trống cá nhân | “Mai rảnh lúc nào để làm báo cáo 90 phút?” → đưa tối đa ba khoảng đủ dài trong giờ người dùng chọn. | V |
| 71 | Chừa giờ chuẩn bị và di chuyển | “Chừa 20 phút đi đường trước mỗi buổi dạy” → tính cả phần này khi tìm giờ trống, báo nếu vướng lịch. | V |
| 72 | Xem thử lịch sau khi đổi | “Chuyển sang chiều đi” → hiện giờ cũ, giờ mới và các lịch bị ảnh hưởng, chỉ lưu sau xác nhận. | V |
| 73 | Dời hàng loạt có chọn lọc | “Dời việc cá nhân chiều nay sang mai, trừ đón con” → cho bỏ chọn từng việc, áp dụng cùng lúc hoặc giữ nguyên. | L |
| 74 | Ngoại lệ cho chuỗi lặp | “Riêng thứ Sáu này học muộn một tiếng” → chỉ đổi một buổi, tuần sau trở lại bình thường. | V |
| 75 | Lịch ca theo chu kỳ | “Hai ngày ca sáng, hai ngày ca đêm, nghỉ hai ngày” → hỏi ngày bắt đầu và giờ ca, xem thử hai chu kỳ kể cả ca qua đêm. | L |
| 76 | Chế độ đi nghỉ | “Nghỉ từ 10 đến hết 14, vẫn nhắc tưới cây” → tạm ngưng lịch đã chọn, tự bật lại, không gửi dồn. | V |
| 77 | Dọn lịch quá hạn | “Còn việc gì tồn?” → nhóm theo tuổi việc, cho đánh dấu xong, đặt lại giờ hoặc bỏ từng việc. | N |

**Mốc đạt** — Thử một tuần có lịch lặp, ca qua đêm, ngày nghỉ và hai lịch sát nhau. Không mất ngoại lệ sau khi khởi động lại. Khi thiếu thời lượng, báo rõ giới hạn của gợi ý giờ trống.

### Đợt 2 · Từ việc cần làm đến dự án

| Mã | Tính năng | Ví dụ và kết quả mong đợi | Cỡ |
|---|---|---|---|
| 78 | Hộp việc chưa xếp lịch | “Để đó, khi nào rảnh thì sửa quạt” → giữ trong danh sách chờ, không tự đặt giờ. | N |
| 79 | Việc vừa với thời gian rảnh | “Có 15 phút thì làm gì?” → lọc việc chờ theo thời lượng và ưu tiên, tách việc chưa ước lượng. | V |
| 80 | Chia việc lớn thành nhiều buổi | “Chia 3 giờ viết bài thành 6 buổi tuần này” → dùng 70, báo số buổi chưa xếp được. | L |
| 81 | Việc phụ thuộc nhau | “Gửi báo giá sau khi duyệt giá vốn” → chỉ mở việc sau khi việc trước xong, chặn vòng phụ thuộc. | V |
| 82 | Mẫu dự án dùng lại | “Tạo đợt khai giảng như tháng trước” → sao chép các bước theo mốc mới, bỏ trạng thái cũ và tệp riêng. | V |
| 83 | Lập kế hoạch ngược | “Thứ Sáu giao hàng, đóng gói trước 1 ngày, nhập hàng trước 3 ngày” → tính từ hạn giao, cảnh báo mốc đã qua. | V |
| 84 | Danh sách đang chờ phản hồi | “Chờ Lan duyệt đến thứ Năm” → nhắc riêng mình nếu chưa có kết quả, không tự nhắn Lan. | N |
| 85 | Gắn phiên tập trung với việc | “Tập trung làm đồ án 25 phút” → cộng thời gian thực vào đồ án, trừ thời gian tạm dừng. | V |
| 86 | So sánh dự kiến với thực tế | “Tuần này việc nào tốn gấp đôi dự tính?” → so 85 với ước lượng, bỏ mục thiếu dữ liệu. | N |
| 87 | Báo quá tải trong tuần | “Tuần sau có kịp không?” → so thời lượng cần làm với giờ trống trước từng hạn, chỉ ra ngày thiếu giờ. | L |

**Mốc đạt** — Tạo dự án mẫu, làm hai phiên, dời hạn rồi xem lại. Tổng phút giữ nguyên, việc đã xong không tự mở lại, các việc chưa đủ điều kiện không được đề xuất.

### Đợt 3 · Quản lý tiền sát thực tế

| Mã | Tính năng | Ví dụ và kết quả mong đợi | Cỡ |
|---|---|---|---|
| 88 | Khoản tiền đang chờ xử lý | “Đặt cọc 500k, chờ hoàn” → tách tiền đã ra khỏi ví với chi phí cuối cùng. | V |
| 89 | Hoàn tiền một phần | “Shop trả lại 80k cho đơn hôm qua” → nối với đơn gốc, cập nhật chi ròng và chặn hoàn quá số còn lại. | V |
| 90 | Tách một hóa đơn theo mục | “Siêu thị 500k gồm đồ ăn 350k, đồ nhà 150k” → một hóa đơn, hai mục, kiểm tra tổng trước khi ghi. | V |
| 91 | Đối chiếu ba nguồn | Một khoản xuất hiện trong chat, tin ngân hàng và sao kê → gợi ý ghép, cho giữ riêng nếu là hai lần mua thật. | L |
| 92 | Kiểm kê ví | “Đếm lại còn 820k” → hiện chênh lệch, chỉ tạo điều chỉnh khi xác nhận, lưu lý do. | V |
| 93 | Khoản chi hộ chờ công ty trả | “Ứng 600k mua văn phòng phẩm” → theo dõi số còn phải nhận và các lần được trả, tách khỏi tiêu dùng cá nhân. | V |
| 94 | Hồ sơ quyết toán | “Gom chứng từ công tác Đà Nẵng” → nhóm theo chuyến, đánh dấu khoản thiếu ảnh và xuất bảng riêng. | V |
| 95 | Dòng tiền dự kiến theo ngày | “Từ giờ đến ngày lương hôm nào có thể thiếu tiền?” → tính theo số dư và khoản dự kiến đã chọn, hiện giả định. | L |
| 96 | Thử kịch bản mua sắm | “Nếu mua ghế 2 triệu thì sao?” → so với 95, không ghi giao dịch hay sửa ngân sách. | N |
| 97 | Chốt sổ theo tháng | “Khóa sổ tháng 9” → chặn sửa ngầm từ chat, web và nhập tệp, yêu cầu mở lại kèm lý do. | L |

**Mốc đạt** — Hóa đơn 500.000 đ xuất hiện ở ba nguồn, sau khi ghép và hoàn 80.000 đ thì chi ròng là 420.000 đ. Nhập lại tệp không đổi tổng. Không tính khoản hoàn thành thu nhập. Thử cả trường hợp hoàn ở tháng sau khi tháng gốc đã khóa.

### Đợt 4 · Gia đình và sinh hoạt

| Mã | Tính năng | Ví dụ và kết quả mong đợi | Cỡ |
|---|---|---|---|
| 98 | Kho đồ tiêu hao | “Nhà còn 3 túi gạo, mỗi túi 5kg” → lưu số lượng và quy cách, trừ dần theo lần dùng. | V |
| 99 | Bổ sung đồ sắp hết | “Còn dưới 2kg thì thêm gạo vào danh sách đi chợ” → chỉ thêm một dòng cho đến khi mua xong. | V |
| 100 | Tính nguyên liệu theo khẩu phần | “Nấu món này cho 6 người thay vì 4” → nhân định lượng theo công thức đã lưu, giữ nguyên mục không đo được. | N |
| 101 | Đi chợ theo thực đơn tuần | “Mua đủ cho ba bữa đã chọn” → cộng nguyên liệu trùng, trừ tồn kho rồi cho duyệt phần còn thiếu. | L |
| 102 | Sổ giá theo đơn vị | “Gói 750g giá 90k hay 1kg giá 115k rẻ hơn?” → so cùng đơn vị và lưu giá theo cửa hàng nếu muốn. | N |
| 103 | Nhật ký chỉ số điện nước | “Điện tháng này 1520, tháng trước 1410” → tính 110 đơn vị, hỏi lại khi số giảm hoặc đổi công tơ. | V |
| 104 | Tìm đồ theo thùng khi chuyển nhà | “Đóng sách vào thùng B3” → chuyển cả thùng sang phòng mới, tìm từng cuốn vẫn thấy vị trí. | V |
| 105 | Danh sách hành lý theo chuyến | “Đi 4 ngày có trẻ nhỏ” → ghép mẫu đã lưu và số ngày, tích riêng lượt đi và lượt về. | V |
| 106 | Bàn giao việc chăm thú cưng | “Mình cho Mít ăn lúc 7h rồi” → đánh dấu đúng ca, báo người cùng chăm nếu định ghi lần hai. | V |
| 107 | Đón con có người dự phòng | “Ai đón bé chiều nay?” → xem người đã nhận, nếu chưa ai nhận thì đề nghị người dự phòng đã đồng ý. | L |

**Mốc đạt** — Hai người cùng cập nhật danh sách vẫn không mua trùng do bot tạo hai dòng. Với 106–107, chỉ thành viên được mời và đã nhận lời mới xem được. Chưa có xác nhận thì luôn hiển thị “chưa có người nhận”.

### Đợt 5 · Phối hợp nhóm và kiểm soát dữ liệu

| Mã | Tính năng | Ví dụ và kết quả mong đợi | Cỡ |
|---|---|---|---|
| 108 | Bảng ca còn trống | “Mở 3 chỗ trực sáng thứ Bảy” → thành viên tự nhận, không nhận vượt số chỗ. | V |
| 109 | Đổi ca hai bên xác nhận | “Đổi ca thứ Hai với An” → hiện lịch hai bên, giữ ca cũ tới khi bên kia đồng ý và kiểm tra lại trùng lịch. | L |
| 110 | Danh sách chờ sự kiện | “Đủ người rồi, xếp mình vào hàng chờ” → khi trống, mời lần lượt và đặt hạn trả lời. | V |
| 111 | Biên bản quyết định | “Chốt phương án B theo bình chọn” → lưu kết quả tại thời điểm chốt, người chốt và lý do. | V |
| 112 | Theo dõi việc sau họp | “Từ biên bản tạo ba đầu việc” → cho duyệt từng dòng, người nhận và hạn trước khi giao. | V |
| 113 | Duyệt chi quỹ nhóm | “Khoản trên 1 triệu cần hai người duyệt” → chỉ trừ quỹ khi đủ hai người có quyền khác nhau, sửa tiền phải duyệt lại. | L |
| 114 | Quyền xem theo từng danh sách | “Cho An xem danh sách mua đồ đến Chủ nhật” → hết hạn tự thu quyền, không mở các danh sách còn lại. | L |
| 115 | Xem trước nội dung chia sẻ | “Gửi tiến độ vào nhóm” → xem đúng bản mà nhóm sẽ nhận, ẩn ghi chú riêng và số tiền theo mặc định. | V |
| 116 | Lịch sử thay đổi từng việc | “Ai đổi hạn việc này?” → hiện người sửa, thời điểm, giá trị trước và sau trong phạm vi được phép. | V |
| 117 | Thu hồi liên kết chia sẻ theo thiết bị | “Ngắt lịch trên máy cũ” → vô hiệu riêng liên kết đã đặt tên, cảnh báo bản đã tải có thể vẫn còn. | V |

**Mốc đạt** — Hai người tranh chỗ cuối chỉ một người nhận được. Người đã rời nhóm không mở được liên kết riêng hoặc dùng nút duyệt cũ. Thử quyền cả từ chat lẫn web.

## Cách triển khai bản đầu

| Thứ tự | Việc cần làm | Kiểm tra trước khi sang bước tiếp |
|---|---|---|
| 1 | Đo lại đợt 0. Đọc luồng từ `VietnameseTimeParser` qua `ReminderDraftService` đến `ReminderService`. Chốt cách phân biệt thời lượng với thời điểm nhắc. | “Sau 30 phút gọi mẹ”, “gọi mẹ trong 30 phút lúc 8h” và “nhắc trước 30 phút” ra ba kết quả khác nhau. |
| 2 | Làm 68. Bổ sung thời lượng tùy chọn, giữ nguyên thời điểm gửi nhắc. Dùng múi giờ người dùng để hiển thị. | Đọc được lịch cũ. Hẹn 23h30 trong 60 phút kết thúc 00h30 hôm sau. |
| 3 | Làm 69–70. Dùng chung phép kiểm tra giao nhau cho lịch đơn và các lần lặp trong khoảng đang xét. Lịch chỉ có giờ bắt đầu được đánh dấu riêng. | Không khẳng định rảnh chắc chắn khi thiếu dữ liệu. Không đề xuất giờ đã qua hoặc ngoài khung đã chọn. |
| 4 | Làm 71–72. Tính thêm khoảng đệm trước khi đưa lựa chọn qua `ChoicePromptService`. Kiểm tra lại khi lưu, đồng bộ các lần gửi đang chờ với `ReminderDeliveryService`. | Nếu lịch khác chen vào lúc đang chọn, đưa gợi ý mới. Sau khi dời, giờ cũ không phát nhắc. |
| 5 | Mở thử cho tài khoản kiểm thử, sau đó mới mở rộng. Có công tắc tắt gợi ý và giữ cách đặt nhắc cũ. | Tắt tính năng vẫn đọc và gửi đúng các lịch đã lưu. Không cần xóa dữ liệu để quay lại. |

### Thứ tự phụ thuộc và điều kiện phát hành

- **Lịch** — Làm 68 → 69 → 70 → 71 → 72. Làm 74 trước 73 để tránh dời cả chuỗi ngoài ý muốn. Chỉ xét lịch trong bot cho tới khi xác minh mục 62.
- **Dự án** — 78 và 70 hỗ trợ 79–80. Làm 85 trước 86. Dùng 68–71 và 81 khi tính 87.
- **Tiền** — Ưu tiên 90 → 91 → 89. Chỉ mở 95–96 khi có nguồn số dư và lịch tiền dự kiến rõ ràng. Nếu thiếu, yêu cầu nhập hoặc chọn nguồn. Làm 97 sau khi kiểm kê mọi đường ghi sổ.
- **Gia đình và nhóm** — 98 → 99, kết hợp 100 để làm 101. Tách phần kiểm tra quyền của 114 và ghi lịch sử của 116 làm trước 106–113. Thử 108 trước 109–110.
- **Kênh sử dụng** — Đề xuất thử trên Telegram riêng trước. Với thao tác cần nút, chuẩn bị cách trả lời bằng số và hủy bằng chữ. Chỉ mở trên nhóm, Zalo hoặc web sau khi kiểm tra quyền và xử lý bấm lặp trên từng kênh.

### Bộ kiểm thử đề xuất

1. Mỗi mục có ít nhất 12 hội thoại độc lập gồm 4 câu trực tiếp, 2 câu không dấu hoặc viết tắt, 2 câu sửa giữa chừng, 2 câu dễ nhầm và 2 câu hủy hoặc lặp thao tác. Tổng tối thiểu **600 hội thoại**. Tách câu đánh giá khỏi dữ liệu dạy bot.
2. Với bản đầu, chạy 60 hội thoại mới và bộ cũ, gồm `CalendarFeaturesTest`, `FeatureTalkTest` và các kịch bản nhắc việc. Chạy `mvn test` trong `reminder-bot`. So sánh dữ liệu đã lưu và số lần gửi với kết quả mong đợi.
3. Mục tiêu thử nghiệm cho 60 đoạn đầu là ít nhất 54 đoạn hoàn thành đúng ngay hoặc sau tối đa một lần hỏi lại. Báo riêng số hiểu ngay, hỏi lại đúng, bỏ cuộc và làm sai. Một nút đúng xuất hiện chưa được tính là xong.
4. Dừng phát hành nếu bộ kiểm thử còn trường hợp tự ghi khi chỉ hỏi, sai tiền, sai người nhận, lộ dữ liệu, gửi trùng hoặc mất lịch. Chạy lại bộ cũ trên cùng dữ liệu và điều tra mọi trường hợp trước đúng nay sai.

**Điểm quyết định sau bản đầu** — Nếu còn nhầm giờ hoặc sửa nhầm lịch, ưu tiên sửa và bổ sung câu đối chứng. Khi đạt tiêu chí, chọn 74, 73 và 77 để xử lý tuần bận rộn. Nếu nhu cầu chính chuyển sang thu chi, có thể làm 90, 91 và 89 độc lập ngay sau đợt 0.
