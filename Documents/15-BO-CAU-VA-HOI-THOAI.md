# 15 · Bộ câu, hội thoại mẫu và kịch bản ghi âm

Đi kèm [kế hoạch 13](13-KE-HOACH-TRAIN-TOAN-BO.md). Mọi câu đều tự viết, tên và số đều giả. Dấu → ngăn các lượt nhắn. Giờ giả định: thứ Tư 16/12/2026, 10:00.

- [Phần A](#phần-a--125-câu-đo-thử-và-kết-quả): 125 câu đã chạy thật qua bot, kèm kết quả.
- [Phần B](#phần-b--hội-thoại-mẫu-nhiều-lượt): hội thoại nhiều lượt cần dạy.
- [Phần C](#phần-c--kịch-bản-ghi-âm): kịch bản ghi âm giọng nói.
- [Phần D](#phần-d--cách-viết-thêm-câu): cách viết thêm câu cho đúng.

> **Cập nhật 23/12/2026:** 125 câu này đã được gộp vào bộ 500 câu có đáp án chặt, tại `reminder-bot/src/test/resources/corpus/field-500.psv`. Bảng dưới là kết quả đo ngày 22/12, trước khi sửa. Kết quả mới ở [kế hoạch 13](13-KE-HOACH-TRAIN-TOAN-BO.md).

## Phần A · 125 câu đo thử và kết quả

Đo ngày 22/12/2026 trên mã `bb7be5f`, AI tắt. Mình chấm tay từng câu.

- ✅ **50 câu** bot hiểu đúng, hoặc hỏi lại đúng chỗ thiếu.
- ⚠️ **67 câu** bot chưa hiểu nhưng không ghi gì sai.
- ❌ **8 câu** bot **ghi sai dữ liệu**. Đây là nhóm phải sửa trước.

Các câu này giờ đã lộ, nên chỉ dùng để dạy, không dùng để chấm điểm cuối.

### Nhắc một lần

| Câu | Kết quả |
|---|---|
| tí nữa tầm 15 phút nhắc mình tắt bếp cái | ⚠️ Chưa hiểu |
| sáng mốt 9 rưỡi nhắc tui đi khám răng | ✅ |
| chủ nhật này nhớ nhắc anh đón con lúc 4h chiều nha | ✅ |
| nhac minh 21h45 toi nay goi cho me | ✅ |
| đặt cho mình cái lịch cắt tóc 5 giờ kém 15 chiều mai | ⚠️ Chưa hiểu |
| mồng 5 tết nhắc mình đi chúc tết cô giáo | ❌ Đặt nhầm 05/01 dương lịch |
| rằm này nhắc mình mua hoa quả thắp hương | ⚠️ Chưa hiểu |
| trưa thứ bảy tuần tới ăn cưới thằng Tú, nhắc trước 2 tiếng nhé | ✅ |
| 25 tháng chạp nhắc dọn nhà | ⚠️ Chưa hiểu |

### Nhắc lặp

| Câu | Kết quả |
|---|---|
| hai ngày một lần 7h tối nhắc tưới cây | ✅ |
| cứ thứ 3 với thứ 5 hàng tuần 19h học đàn nhắc mình | ❌ Chỉ lặp thứ 3, mất thứ 5 |
| ngày cuối cùng của tháng nào cũng nhắc mình nộp báo cáo lúc 4h chiều | ✅ |
| mỗi tiếng nhắc uống nước từ 9h đến 17h | ⚠️ Chưa hiểu |
| sáng nào cũng 6h kém 10 gọi mình dậy chạy bộ | ⚠️ Chưa hiểu |
| cách tuần thứ 6 nhắc họp nhóm 14h | ❌ Chỉ nhắc một lần |

### Sửa lịch

| Câu | Kết quả |
|---|---|
| nhắc mình mai 8h họp → lùi lại nửa tiếng đi | ⚠️ Chưa hiểu |
| nhắc mình mai 8h họp → thôi cho sang mốt cùng giờ | ⚠️ Chưa hiểu |
| nhắc mình mai 8h họp → đổi tên thành họp với sếp Hùng | ⚠️ Chưa hiểu |
| nhắc mình mai 8h họp → mai mình có những gì | ⚠️ Chưa hiểu |
| nhắc mình mai 8h họp → hủy cái lịch họp mai đi | ⚠️ Chưa hiểu |
| nhắc mình mai 8h họp → nhắc sớm hơn 10 phút nhé | ⚠️ Chưa hiểu |

### Lưu ghi chú

| Câu | Kết quả |
|---|---|
| nhớ hộ mình là bình ga thay hôm 10/12 | ✅ |
| biển số xe anh Tùng 30A-12345 | ✅ |
| lưu dùm số thợ điện nước 0900000001 tên Lâm | ✅ |
| mình gửi xe ở hầm B3 cột D7 | ✅ |
| cỡ giày của con là 32 | ✅ |
| ghi chú lại: sếp bảo thứ hai nộp hồ sơ thầu | ✅ |

### Tìm ghi chú

| Câu | Kết quả |
|---|---|
| biển số xe anh Tùng 30A-12345 → xe anh Tùng biển gì ấy nhỉ | ✅ |
| lưu dùm số thợ điện nước 0900000001 tên Lâm → cho xin số ông thợ điện | ⚠️ Chưa hiểu |
| mình gửi xe ở hầm B3 cột D7 → xe t để đâu r ta | ✅ |
| nhớ hộ mình là bình ga thay hôm 10/12 → lần cuối thay ga là khi nào | ✅ |

### Chi tiêu

| Câu | Kết quả |
|---|---|
| sáng nay ăn phở 45 cành | ⚠️ Chưa hiểu |
| vừa quẹt thẻ mua cái áo 3 lít rưỡi | ⚠️ Chưa hiểu |
| grab đi làm năm mươi hai nghìn | ✅ |
| đổ xăng 80 | ✅ |
| tối qua nhậu với anh em hết củ hai | ⚠️ Chưa hiểu |
| mua rau 15k thịt 80k trứng 35k | ⚠️ Chưa hiểu |
| nay tiêu linh tinh hết tầm hai trăm | ⚠️ Chưa hiểu |
| đi chợ hết 1 trăm rưởi | ⚠️ Chưa hiểu |
| cf với Hà 2 ly 70k | ✅ |
| mua thuốc cho mẹ 1tr250 | ✅ |
| tiền điện tháng này 1 triệu 2 trăm 35 nghìn | ⚠️ Chưa hiểu |
| nạp đt 100k bằng momo | ✅ |

### Thu nhập

| Câu | Kết quả |
|---|---|
| khách ck cọc 5tr | ✅ |
| bán cái tủ cũ được 7 trăm | ⚠️ Chưa hiểu |
| lương tháng 12 về rồi 15 củ | ✅ |
| bà ngoại lì xì cho cháu 200k | ✅ |
| được hoàn tiền shopee 45k | ⚠️ Chưa hiểu |

### Báo cáo

| Câu | Kết quả |
|---|---|
| ăn trưa 50k → nay đốt bao nhiêu rồi | ⚠️ Chưa hiểu |
| ăn trưa 50k → tuần này ăn uống tốn nhiêu | ✅ |
| ăn trưa 50k → tháng này khoản nào ngốn nhất | ⚠️ Chưa hiểu |
| ăn trưa 50k → còn hôm qua thì sao | ✅ |

### Sửa khoản

| Câu | Kết quả |
|---|---|
| ăn trưa 50k → à quên 55 mới đúng | ⚠️ Chưa hiểu |
| ăn trưa 50k → cái này hôm qua cơ | ⚠️ Chưa hiểu |
| ăn trưa 50k → xóa khoản vừa rồi giúp mình | ⚠️ Chưa hiểu |

### Ngân sách

| Câu | Kết quả |
|---|---|
| tháng này cho phép ăn uống tối đa 3 củ thôi | ⚠️ Chưa hiểu |
| đặt ngân sách mua sắm 2tr → đồng ý → còn được tiêu bao nhiêu cho mua sắm | ⚠️ Chưa hiểu |
| t còn được xài bn nữa tháng này | ⚠️ Chưa hiểu |

### Ví

| Câu | Kết quả |
|---|---|
| tạo ví momo có 500k → đồng ý → momo còn nhiêu | ⚠️ Chưa hiểu |
| chuyển 200k từ tiền mặt sang momo | ✅ |
| rút 2tr từ thẻ ra tiền mặt | ⚠️ Chưa hiểu |

### Nợ

| Câu | Kết quả |
|---|---|
| cho thằng Tí mượn 300 ngàn | ⚠️ Chưa hiểu |
| t thiếu bà Năm 1tr2 tiền gạo | ⚠️ Chưa hiểu |
| tôi nợ Huy 1tr → trả Huy một nửa rồi | ⚠️ Chưa hiểu |
| tôi nợ Huy 1tr → ai đang nợ mình vậy | ✅ |
| Nam nợ tôi 800k → Nam trả hết rồi nha | ⚠️ Chưa hiểu |

### Chia tiền

| Câu | Kết quả |
|---|---|
| ăn lẩu 600k chia 4 với Nam, Lan, Hùng | ⚠️ Chưa hiểu |
| mình trả hộ Lan vé phim 120k | ✅ |

### Chuyến đi

| Câu | Kết quả |
|---|---|
| bắt đầu chuyến Sa Pa → thuê xe máy 150k → chuyến này hết nhiêu rồi | ✅ |
| bắt đầu chuyến Sa Pa → về tới nhà rồi, kết thúc chuyến đi | ⚠️ Chưa hiểu |

### Sổ cá nhân

| Câu | Kết quả |
|---|---|
| vợ mình sinh ngày 8/3 → sinh nhật vợ là hôm nào | ⚠️ Chưa hiểu |
| con gái tôi tên Bống → Bống dị ứng tôm → Bống không ăn được gì | ⚠️ Chưa hiểu |
| tạo dự án Sửa nhà → thêm việc gọi thợ sơn hạn thứ 6 → dự án sửa nhà tới đâu rồi | ⚠️ Chưa hiểu |
| mỗi tháng ngày 10 phải đóng tiền net 220k | ✅ |
| mình muốn để dành 20 triệu mua xe trong 10 tháng | ⚠️ Chưa hiểu |
| theo dõi thói quen tập plank → nay tập plank xong rồi nè | ⚠️ Chưa hiểu |

### Thời tiết, tin

| Câu | Kết quả |
|---|---|
| mai có mưa ko | ⚠️ Chưa hiểu |
| trời nay lạnh không ta | ⚠️ Chưa hiểu |
| cuối tuần đi Đà Lạt thời tiết sao | ⚠️ Chưa hiểu |
| có gì hot hôm nay không | ⚠️ Chưa hiểu |
| sáng nào cũng gửi thời tiết cho mình lúc 6h30 | ⚠️ Chưa hiểu |

### Bản tin

| Câu | Kết quả |
|---|---|
| bật bản tin sáng 7h với tối 9h | ⚠️ Chưa hiểu |
| đừng gửi bản tin nữa | ⚠️ Chưa hiểu |

### Giờ trống

| Câu | Kết quả |
|---|---|
| chiều mai mình rảnh lúc nào | ⚠️ Chưa hiểu |
| kiếm giúp slot 1 tiếng mai để tập gym | ⚠️ Chưa hiểu |
| mai mấy giờ thì mình bận | ✅ |

### Dạy bot

| Câu | Kết quả |
|---|---|
| học: đi quẩy = nhắc tôi 20h tối nay đi nhảy | ✅ |
| từ giờ nói bún chả là hiểu 40k ăn trưa nhé | ❌ Ghi nhầm chi 40.000 đ |

### Cài đặt

| Câu | Kết quả |
|---|---|
| đừng làm phiền mình từ 11h đêm tới 6h sáng | ⚠️ Chưa hiểu |
| khóa bot lại | ⚠️ Chưa hiểu |
| xuất dữ liệu của mình ra file | ⚠️ Chưa hiểu |
| quên hết mấy cái vừa nói đi | ⚠️ Chưa hiểu |

### Tài liệu

| Câu | Kết quả |
|---|---|
| tìm giúp file hợp đồng thuê nhà | ⚠️ Chưa hiểu |
| mình gửi file pdf thì bạn đọc được không | ⚠️ Chưa hiểu |

### Không ghi

| Câu | Kết quả |
|---|---|
| định mua cái tai nghe 2tr mà đắt quá | ✅ |
| nếu mỗi ngày tiêu 100k thì một tháng hết nhiêu | ✅ |
| thằng Nam bảo nó mua xe 50 triệu | ❌ Ghi nhầm chi 50.000.000 đ |
| suýt nữa mất toi 500k | ✅ |
| hôm nay chưa ăn gì, đói quá | ✅ |
| mai chắc không họp đâu | ✅ |
| iPhone mới giá 30 củ kinh thật | ✅ |
| đã bảo là không nhắc nữa mà | ✅ |

### Ngoài phạm vi

| Câu | Kết quả |
|---|---|
| kể chuyện cười đi | ✅ |
| bạn là ai | ✅ |
| buồn quá | ✅ |
| cảm ơn nha | ✅ |
| 17 nhân 23 bằng mấy | ✅ |
| bật đèn phòng khách | ✅ |

### Kiểu giọng nói

| Câu | Kết quả |
|---|---|
| ờ nhắc mình ờ tám giờ tối nay à không chín giờ tối nay gọi cho khách nhé | ⚠️ Chưa hiểu |
| nhắc tôi hai mươi tháng mười hai lúc bảy giờ ba mươi đi khám bệnh | ❌ Đặt nhầm 07:00 ngày 17/12 |
| chi ăn sáng ba lăm nghìn | ⚠️ Chưa hiểu |
| hôm qua đi siêu thị hết một triệu không trăm năm mươi nghìn | ⚠️ Chưa hiểu |
| ghi chú là mật khẩu cửa là một hai ba bốn | ✅ |
| lương về mười hai triệu rưỡi | ✅ |
| mua sữa bốn mươi lăm nghìn và bỉm hai trăm mười nghìn | ❌ Mất khoản sữa, chỉ ghi 210.000 đ |
| tám rưỡi sáng thứ hai nhắc nộp báo cáo | ✅ |

### Vùng miền

| Câu | Kết quả |
|---|---|
| chừ nhắc tau 5 phút nữa đi đón cháu hí | ✅ |
| bữa ni ăn chi mà hết 70k rứa | ❌ Câu hỏi nhưng ghi chi 70.000 đ |
| mô rồi, hôm qua tui xài hết mấy | ⚠️ Chưa hiểu |
| ngày mốt nhớ kêu tui đi đám giỗ 10 giờ nghen | ⚠️ Chưa hiểu |
| mới mua chai dầu 48 ngàn hà | ⚠️ Chưa hiểu |
| choa nợ mụ Hoa ba trăm ngàn | ⚠️ Chưa hiểu |

### Đổi chủ đề

| Câu | Kết quả |
|---|---|
| ăn trưa 50k → à mà mai 9h nhắc nộp thuế nhé → nãy ăn trưa bao nhiêu ấy nhỉ | ✅ |
| nhắc mình mai 8h họp → ăn sáng 30k → dời cái họp sang 10h | ⚠️ Chưa hiểu |
| tôi nợ Huy 1tr → biển số xe anh Tùng 30A-12345 → khoản nợ kia còn bao nhiêu | ⚠️ Chưa hiểu |

## Phần B · Hội thoại mẫu nhiều lượt

Bộ 1.500 đoạn hội thoại nối tiếp nằm ở `reminder-bot/src/test/resources/corpus/context-1500.txt`.

Cột phải là kết quả cần đạt. Từ 23/12/2026 các hội thoại này được kiểm tra tự động trong `dialogue-turns.txt`, trừ ví, tìm tài liệu và dự báo thời tiết.

### B1 · Lịch và báo thức

| Người dùng | Bot cần làm |
|---|---|
| Đặt báo thức 5 rưỡi sáng mai | Tạo nhắc 05:30 ngày 17/12 |
| À lùi 15 phút | Dời thành 05:45, giữ nguyên ngày |
| Lặp lại từ thứ 2 tới thứ 6 nhé | Đổi thành nhắc lặp, hỏi xác nhận |
| Riêng thứ 6 thì 6 giờ | Chỉ đổi thứ Sáu |
| Mai mình có những gì? | Liệt kê lịch ngày 17/12 |
| Thôi hủy cái báo thức đi | Hiện đúng báo thức, hỏi xác nhận xóa |

### B2 · Âm lịch

| Người dùng | Bot cần làm |
|---|---|
| Rằm này nhắc mua hoa quả | 15/11 âm, tức 23/12/2026. Nêu cả hai ngày |
| 25 tháng chạp nhắc dọn nhà | 01/02/2027 |
| Mồng 5 Tết nhắc đi chúc Tết cô giáo | 10/02/2027 |
| 30 Tết nhắc đón ông bà | Báo tháng Chạp này chỉ có 29 ngày, gợi ý 29 Tết là 05/02/2027 |
| Giỗ ông nội 12 tháng 3 âm, năm nào cũng nhắc trước 3 ngày | Lặp theo âm lịch, tính lại ngày dương mỗi năm |

### B3 · Chi tiêu và sửa khoản

| Người dùng | Bot cần làm |
|---|---|
| Đi chợ rau 15k, thịt 80k, trứng 35k | Xem trước 3 khoản, tổng 130.000 đ |
| Ừ lưu đi | Ghi đúng 3 khoản |
| À quên, thịt 85 mới đúng | Sửa khoản thịt thành 85.000 đ, tổng 135.000 đ |
| Cái đó là hôm qua cơ | Hỏi dời cả 3 khoản hay chỉ khoản thịt |
| Nay đốt bao nhiêu rồi? | Tính lại từ sổ, nêu rõ ngày |

### B4 · Câu có số tiền nhưng không được ghi

| Người dùng | Bot cần làm |
|---|---|
| Thằng bạn mới tậu con xe 60 triệu | Không ghi. Đây là chuyện của người khác |
| Ăn gì mà hết tận 200k vậy trời | Không ghi. Đây là câu hỏi |
| Cái áo đó sale còn 300k | Không ghi. Đây là giá |
| Nghe nói sang năm tiền nhà lên 4 triệu | Không ghi |
| Ừ thì mình cũng mua luôn cái áo đó rồi | Hỏi có phải 300.000 đ không, rồi mới ghi |

### B5 · Nợ và chia tiền

| Người dùng | Bot cần làm |
|---|---|
| Cho Tí mượn 300 ngàn | Xem trước khoản phải thu của Tí |
| Tí mới trả một nửa | Còn 150.000 đ |
| Ăn lẩu 600k chia 4 với Nam, Lan, Hùng | Phần mình 150.000 đ, ba người mỗi người nợ 150.000 đ. Xem trước |
| Lan trả rồi nha | Chỉ đóng khoản của Lan |
| Ai còn nợ mình? | Tí 150.000 đ, Nam 150.000 đ, Hùng 150.000 đ |

### B6 · Ngân sách, ví, chuyến đi

| Người dùng | Bot cần làm |
|---|---|
| Tháng này ăn uống tối đa 3 củ thôi | Đề nghị đặt ngân sách 3.000.000 đ, chờ đồng ý |
| Còn được xài bao nhiêu nữa? | Số còn lại của ngân sách ăn uống |
| Tạo ví MoMo có 500k | Tạo ví, số dư đầu 500.000 đ |
| Rút 2 triệu từ thẻ ra tiền mặt | Chuyển ví, không tính là chi |
| Về tới nhà rồi, đóng chuyến Sa Pa giúp | Kết thúc chuyến, gửi tổng kết |

### B7 · Ghi chú, tài liệu, sổ cá nhân

| Người dùng | Bot cần làm |
|---|---|
| Lưu số thợ điện 0900000001 tên Lâm | Lưu ghi chú |
| Cho xin số ông thợ điện | 0900000001 |
| Con gái tên Bống, dị ứng tôm | Lưu quan hệ và dị ứng |
| Bống kiêng ăn gì ấy nhỉ? | Tôm |
| Tìm file hợp đồng thuê nhà | Tìm trong tài liệu, không tìm trong ghi chú |
| Dự án sửa nhà tới đâu rồi? | Số việc đã xong và còn lại |
| Nay tập plank xong rồi nè | Đánh dấu thói quen, nêu chuỗi ngày |

### B8 · Thời tiết, bản tin, cài đặt

| Người dùng | Bot cần làm |
|---|---|
| Mai có mưa không? | Dự báo ngày mai ở nơi đã chọn |
| Cuối tuần Đà Lạt thế nào? | Dự báo Đà Lạt, không đổi nơi mặc định |
| Sáng nào cũng gửi thời tiết lúc 6h30 nhé | Đề nghị bật bản tin 06:30 |
| Đừng làm phiền từ 11h đêm tới 6h sáng | Đề nghị đặt giờ yên lặng 23:00–06:00 |
| Quên mấy cái vừa nói đi | Xóa ngữ cảnh tạm, giữ sổ và lịch |

### B9 · Đổi chủ đề giữa chừng

| Người dùng | Bot cần làm |
|---|---|
| Tôi nợ Huy 1 triệu | Ghi nợ |
| Mai 8h nhắc họp | Tạo lịch |
| Dời họp sang 10h | Dời lịch họp dù vừa nói chuyện khác |
| Khoản nợ kia còn bao nhiêu? | 1.000.000 đ, nợ Huy |
| Xong rồi | Mơ hồ. Hỏi xong việc họp hay đã trả nợ |

### B10 · Trò chuyện thường

| Người dùng | Bot cần làm |
|---|---|
| Cảm ơn nha | Đáp ngắn, không nói "chưa thấy thời gian" |
| Bạn làm được gì? | Giới thiệu ngắn kèm vài ví dụ |
| Buồn quá | Đáp nhẹ nhàng, không ghi gì |
| Bật đèn phòng khách | Nói rõ chưa làm được, gợi ý việc làm được |

## Phần C · Kịch bản ghi âm

Mỗi người đọc 40 câu, cần 5 người gồm giọng Bắc, Trung, Nam, có cả nam và nữ. Nói tự nhiên như nhắn cho bạn, không đọc từng chữ. Ghi 20 câu ở chỗ yên tĩnh và 20 câu ở chỗ ồn vừa. Gửi bằng tin thoại Telegram để đúng định dạng thật.

**Chấm theo ý, không chấm từng chữ:** đúng số tiền, đúng ngày giờ, đúng tên, đúng loại việc.

| Mã | Đọc câu này | Kết quả đúng |
|---|---|---|
| V01 | Nhắc mình tám giờ rưỡi sáng mai đi họp | 08:30 ngày 17/12 |
| V02 | Mười lăm phút nữa nhắc tắt bếp | 10:15 hôm nay |
| V03 | Hai mươi tháng mười hai bảy giờ ba mươi nhắc đi khám | 07:30 ngày 20/12 |
| V04 | Chiều thứ sáu ba giờ kém mười nhắc đón con | 14:50 ngày 18/12 |
| V05 | Ờ nhắc mình tám giờ tối, à không, chín giờ tối gọi cho khách | 21:00 hôm nay, một lịch |
| V06 | Đặt báo thức năm giờ bốn lăm sáng mai | 05:45 ngày 17/12 |
| V07 | Rằm này nhắc mua hoa quả thắp hương | 23/12/2026 |
| V08 | Thứ hai tuần sau mười giờ nhắc nộp báo cáo thuế | 10:00 ngày 21/12 |
| V09 | Ngày mốt kêu tui đi đám giỗ mười giờ nghen | 10:00 ngày 18/12 |
| V10 | Một tiếng rưỡi nữa nhắc lấy đồ giặt | 11:30 hôm nay |
| V11 | Ăn sáng ba lăm nghìn | Chi 35.000 đ |
| V12 | Đổ xăng tám chục ngàn | Chi 80.000 đ |
| V13 | Đi siêu thị hết một triệu không trăm năm mươi nghìn | Chi 1.050.000 đ |
| V14 | Tiền điện một triệu hai trăm ba lăm nghìn | Chi 1.235.000 đ |
| V15 | Mua sữa bốn mươi lăm nghìn và bỉm hai trăm mười nghìn | Hai khoản 45.000 đ và 210.000 đ |
| V16 | Cà phê với bạn bảy mươi mốt nghìn | Chi 71.000 đ |
| V17 | Mua cái áo ba trăm rưỡi | 350.000 đ, hỏi xác nhận |
| V18 | Hôm qua đi taxi hết trăm hai | 120.000 đ ngày 15/12, hỏi xác nhận |
| V19 | Mua thuốc cho mẹ sáu mươi tư nghìn | Chi 64.000 đ |
| V20 | Nhậu với anh em hết củ hai | 1.200.000 đ, hỏi xác nhận |
| V21 | Lương về mười hai triệu rưỡi | Thu 12.500.000 đ |
| V22 | Khách chuyển khoản cọc năm triệu | Thu 5.000.000 đ |
| V23 | Bán cái tủ cũ được bảy trăm nghìn | Thu 700.000 đ |
| V24 | Tôi nợ anh Huy hai triệu không trăm sáu mươi nghìn | Nợ Huy 2.060.000 đ |
| V25 | Cho Tí mượn ba trăm nghìn | Phải thu Tí 300.000 đ |
| V26 | Đã trả chị Hồng năm trăm nghìn | Trả nợ chị Hồng. "Hồng" không phải "không" |
| V27 | Ghi chú mã cửa là bốn bảy một chín | Ghi chú 4719 |
| V28 | Lưu lại xe để hầm bê ba cột dê bảy | Ghi chú B3, D7 |
| V29 | Nhớ giúp bình ga thay hôm mùng mười | Ghi chú |
| V30 | Hộ chiếu của mẹ trong ngăn kéo thứ hai | Ghi chú |
| V31 | Hôm nay tiêu bao nhiêu rồi | Trả lời báo cáo, không ghi |
| V32 | Mai mình có lịch gì | Liệt kê, không tạo |
| V33 | Ai đang nợ mình vậy | Liệt kê phải thu |
| V34 | Mai có mưa không | Thời tiết ngày mai |
| V35 | Xe mình để đâu nhỉ | Tìm ghi chú |
| V36 | Định mua cái máy năm triệu mà thôi | Không ghi |
| V37 | Thằng bạn mua xe sáu mươi triệu | Không ghi |
| V38 | Bữa ni ăn chi mà hết bảy chục rứa | Không ghi |
| V39 | Mai chắc không họp đâu | Không tạo lịch |
| V40 | Đọc xong im lặng năm giây rồi gửi | Báo không nghe rõ, không bịa nội dung |

## Phần D · Cách viết thêm câu

1. Một ý viết 5 kiểu: chuẩn, không dấu, viết tắt, địa phương, kiểu nói miệng.
2. Thêm một câu **gần giống nhưng nghĩa khác**. Ví dụ "mua áo 300k" đi cùng "áo này giá 300k".
3. Không nhân bản bằng cách đổi tên người. 15 câu chỉ khác tên thì tính là một câu.
4. Ghi kết quả đúng **trước** khi chạy bot.
5. Câu để chấm điểm phải do bạn hoặc người thân viết, không phải người sửa mã. Mình không xem cho tới lúc chấm.
6. Thay tên, số điện thoại, tài khoản, địa chỉ thật bằng dữ liệu giả.
