# 20 · Kế hoạch train 30.000 dòng: nói kiểu nào bot cũng hiểu

> Lập ngày 23/12/2026, nối tiếp [kế hoạch train 18](18-KE-HOACH-TRAIN-30-TINH-NANG.md) và [kế hoạch tính năng 19](19-KE-HOACH-TINH-NANG-DOT-2.md).
> Mọi con số ở mục 2 và 3 đều đo trong ngày, trên cùng mã nguồn với bản đang chạy ở VPS.

## 0. Đã làm tới đâu (23/12/2026)

**Đủ 30.000 dòng mới, bot đã học, đang nằm trên máy này. Chưa đưa lên VPS.**

| Thước đo | Trước | Sau | Mục tiêu |
|---|---:|---:|---:|
| Câu thật, phần thử 1 (1.047 câu): hiểu ngay hoặc hỏi lại trúng ý | 56% | 78% | 85% |
| Câu thật, phần thử 2 (760 câu), chưa từng đọc câu sai | 52% | 75% | 85% |
| Như hai dòng trên, tính cả khi đưa lựa chọn | 56% · 52% | 83% · 80% | 95% |
| Cùng ý nói theo 12 kiểu | 69% | 87% | 90% |
| Ghi nhầm trên 5.007 câu thật | 36 | 28 | dưới 5 |

Chưa chạm mục tiêu nào, nhưng số câu bị hụt giảm từ gần một nửa xuống khoảng 1 trên 6. Dòng "lựa chọn" chỉ đếm là bot có đưa lựa chọn, chưa kiểm từng lựa chọn có đúng ý không. Bot hỏi thừa ở 3,6% số câu không liên quan tới nó.

**Khác với kế hoạch bên dưới**

- **4.319 câu gốc tự viết, không phải 10.000.** Mỗi câu dùng tối đa 8 lần, mỗi lần một cách nói khác. Vẫn đủ 30.000 khuôn câu không trùng nhau.
- **Cứ thêm dòng kiểu này thì không còn lợi.** Học 15.000 hay 30.000 dòng cho điểm ngang nhau. Muốn giỏi hơn nữa phải có câu của người thật, vì vậy đề 21 đáng làm hơn là viết thêm.
- **Điểm trên câu thật tăng chủ yếu nhờ 8.118 câu thật đã có sẵn.** 30.000 dòng mới giúp phần kiểu nói (83 lên 107 trên 120 khi chấm riêng bộ đoán) và những ý mà câu thật không có, như nợ, đồ đạc, thuốc.
- **Độ chắc từ 0,9 mới đúng khoảng 96–97%,** nên bot chỉ trả lời thẳng câu hỏi, xem từ mức đó. Có ghi thì luôn hỏi lại.
- **Thêm một bộ nhặt chi tiết** cũng học từ 30.000 dòng, để biến câu vòng vo thành câu lệnh chuẩn: "hôm nay mình có đưa cho Tâm vay tạm 300k" thành "Tâm nợ mình 300.000 đ".

**Chưa làm:** bảng 1.500 từ vùng miền (mới có 10 nhóm từ chỉ thời gian), nhớ lựa chọn của bạn để học tiếp, chấm bằng [đề 120 tình huống](21-DE-THI-120-TINH-HUONG.md), đưa lên VPS.

**Tắt nhanh khi cần:** đặt `PHRASE_GUESS_ENABLED=false` rồi khởi động lại, bot quay về hiểu theo quy tắc. **Train lại:** trong thư mục `reminder-bot`, chạy `node scripts/phrase-corpus/build.mjs` rồi `node scripts/intent-model/train.mjs`, mất khoảng 2 phút.

## 1. Trả lời thẳng

**Nói kiểu nào cũng hiểu đúng 100% thì không ai làm được**, kể cả AI lớn. Nhắn "cái kia đi" mà trước đó chưa nói gì thì người thật cũng phải hỏi lại.

**Điều làm được:** gần như câu nào bot cũng hiểu ngay, hoặc hỏi lại trúng ý để bạn bấm một lần, và không tự ghi khi chưa chắc.

| Thước đo | Hiện nay | Mục tiêu |
|---|---:|---:|
| Câu thật do người khác viết: hiểu ngay, hoặc hỏi lại trúng ý | 52–55% | từ 85% |
| Như trên, tính cả khi đưa 3 lựa chọn để bấm | chưa có | từ 95% |
| Cùng một ý nói theo 12 kiểu | 69% | từ 90% |
| Ghi nhầm trên câu thật | 0,7% | dưới 0,1%, riêng tiền là 0 |

**Hai điều phải đổi so với lần train trước**

1. **Đếm theo cách nói khác nhau, không đếm theo dòng.** 33.000 đoạn cũ chỉ có 12.698 khuôn câu, và 899 khuôn chiếm mất một nửa.
2. **Cho bot tự học từ dữ liệu.** Trước giờ "train" là mình ngồi viết thêm quy tắc. Lần này thêm một bộ đoán ý học thẳng từ 30.000 dòng đó, chạy trên máy chủ, không tốn phí.

## 2. Bot đang hụt ở đâu

### Cùng 10 ý, mỗi ý nói theo 12 kiểu

Mười ý đơn giản hằng ngày: đặt nhắc, hỏi lịch, hủy lịch, ghi chi, hỏi chi tiêu, ghi nợ, lưu ghi chú, hỏi mưa, đi chợ, hỏi chỗ để đồ.

| Kiểu nói | Bot hiểu | Ví dụ |
|---|---:|---|
| Chuẩn | 10/10 | ăn trưa 50k |
| Không dấu | 10/10 | an trua 50k |
| Viết tắt | 8/10 | tháng này tiu bn r |
| Miền Nam | 8/10 | mai tui có mắc gì hông ta |
| Nói bằng giọng | 8/10 | trưa nay tôi ăn phở hết năm mươi nghìn |
| Đảo trật tự | 8/10 | họp mai hủy nhé |
| Miền Trung | 7/10 | hộ chiếu tui để mô rồi hè |
| Gõ sai, dính chữ | 6/10 | mai cómưa khong |
| Nhờ gián tiếp | **5/10** | bạn ghi giúp mình bữa trưa 50k được không |
| Trộn tiếng Anh | **5/10** | check weather ngày mai giúp mình |
| Rào đón, vòng vo | **4/10** | à khách mới báo hoãn, chắc mai khỏi họp nữa |
| Dài, kể chuyện | **4/10** | trưa nay đi ăn với mấy đứa cùng phòng, quán đông quá trời, phần mình hết 50k |

Có câu bot còn trả lời lạc hẳn: nhờ "thêm giúp mình trứng và sữa vào danh sách đi chợ được không" thì ra báo cáo quà tặng, còn "hộ chiếu tui để mô rồi hè" thì bị lưu thành ghi chú.

### 5.007 câu của người thật

Lấy từ [MASSIVE](https://huggingface.co/datasets/AmazonScience/massive), do người Việt khác viết, không nằm trong 33.000 đoạn cũ. Có 1.831 câu thuộc việc bot làm được.

| Ý | Số câu | Bot hiểu |
|---|---:|---:|
| Tỷ giá | 71 | 83% |
| Thời tiết | 282 | 82% |
| Đặt nhắc | 412 | 72% |
| Tin tức | 206 | 54% |
| Hỏi lịch | 281 | 48% |
| Hỏi giờ, ngày | 176 | 48% |
| Hủy lịch | 149 | 35% |
| Danh sách: xem, thêm, bỏ | 254 | 0–9% |

Ghi nhầm 36 câu, phần lớn thành ghi chú. Ví dụ "tắt các bóng đèn ở phòng tắm" bị lưu là chỗ để đồ.

### Vì sao 33.000 đoạn cũ chưa đủ

- **Lặp khuôn.** Nhiều dòng chỉ khác tên, số tiền, giờ.
- **Lệch kiểu nói.** Tiếng miền Trung 1,3%, miền Nam 0,8%, viết tắt 3,7%, rào đón 3,1%, nhờ gián tiếp 2,3%, câu từ 15 chữ trở lên 3,8%.
- **Từ vùng miền mỗi nơi một kiểu.** Bảng viết tắt dùng chung chỉ có 20 từ. Trong 123 file mẫu nhận dạng, "tui" có ở 38 file, "hông" ở 11 file, còn "rứa" và "chừ" không file nào có. Vì vậy món này hiểu "hông", món kia thì không.

## 3. Đã thử: bộ đoán ý tự học

Đây là một mô hình nhỏ, đếm xem những mẩu chữ nào hay đi với ý nào. Nó không trả lời thay bot, chỉ đoán "câu này chắc là muốn hủy lịch" kèm độ chắc. Mình đã viết bản thử và chấm trên câu nó chưa từng thấy:

| Phép thử | Đúng ngay | Đúng ý nằm trong 3 lựa chọn đầu |
|---|---:|---:|
| Phân biệt 11 ý | 85% | 97% |
| Phân biệt 34 ý | 85% | 95% |
| 34 ý, câu gõ vội (mất dấu, dính chữ, sót chữ), có học thêm bản gõ vội do máy tạo | 84% | 95% |

**Ghép với bot hiện tại** trên 1.831 câu thật, quy tắc hiểu trước, hụt mới tới bộ đoán:

| | Phần thử 1 | Phần thử 2 |
|---|---:|---:|
| Quy tắc hiện nay hiểu | 55% | 52% |
| Bộ đoán cứu thêm bằng một câu "Ý bạn là…?" | +29% | +32% |
| Cứu thêm bằng 3 lựa chọn | +13% | +12% |
| **Còn hụt** | **3%** | **5%** |

Bộ đoán chưa từng học câu nào ở cả hai phần. Riêng quy tắc thì đã được sửa dựa trên phần thử 1 ở đợt trước, nên phần thử 2 đáng tin hơn.

**Mỗi ý cần bao nhiêu câu?**

| Câu khác nhau cho mỗi ý | Đúng ngay | Trong 3 lựa chọn đầu |
|---:|---:|---:|
| 10 | 61% | 77% |
| 25 | 69% | 85% |
| 50 | 76% | 89% |
| 100 | 80% | 92% |
| 200 | 83% | 94% |

**Thêm dòng kiểu cũ thì gần như không tăng.** Cho bộ đoán học 12.569 rồi 25.137 đoạn của bộ cũ, điểm chỉ từ 26,3% lên 28,8%. Bộ cũ có tới 338 loại việc mà mỗi loại chỉ vài khuôn câu.

**Đủ nhẹ cho VPS:** 120 ý chiếm khoảng 4 đến 8 MB, mỗi câu mất chưa tới 1 phần nghìn giây trên máy này.

## 4. Năm lớp hiểu câu

| Lớp | Làm gì | Tình trạng |
|---|---|---|
| 1 · Làm sạch câu | Đổi viết tắt, từ vùng miền, lỗi gõ, số đọc bằng chữ về một dạng chung | Mới có 20 từ, làm lại thành một bảng khoảng 1.500 từ |
| 2 · Quy tắc | Câu rõ thì làm ngay như hiện nay | Có sẵn |
| 3 · Bộ đoán ý | Câu quy tắc không hiểu thì đoán, rồi hỏi lại trúng ý | Mới |
| 4 · AI | Phần còn sót lại, nếu bạn bật | Có khung, đang tắt |
| 5 · Học từ bạn | Bạn bấm chọn ý nào thì nhớ, dùng để train lại | Mới có nút gửi câu |

**Khi nào bộ đoán được làm gì**

| Độ chắc | Câu chỉ hỏi, xem | Câu có ghi, xóa, sửa |
|---|---|---|
| Từ 0,85 (đúng khoảng 98,6%) | Trả lời luôn | "Ý bạn là đặt nhắc **họp với khách** 9:00 sáng mai?" với nút Đúng, Không phải |
| 0,5 đến 0,85 | Hỏi "Ý bạn là…?" | Hỏi "Ý bạn là…?" |
| 0,2 đến 0,5 | Đưa 3 lựa chọn | Đưa 3 lựa chọn |
| Dưới 0,2 | Nhờ AI nếu bật, không thì hỏi như hiện nay | Như bên |

- **Bộ đoán không bao giờ tự ghi.** Có ghi, xóa hay sửa thì phải có một lần bấm.
- **Kiểm chéo:** quy tắc định ghi mà bộ đoán chắc từ 0,9 là việc khác thì bot hỏi lại trước. Cách này nhắm vào những ca ghi nhầm ở mục 2.
- **Giờ, số tiền, tên người** vẫn do các bộ đọc có sẵn lấy ra. Thiếu gì thì hỏi đúng thứ đó.

## 5. 30.000 dòng gồm những gì

| Phần | Dòng | Gốc |
|---|---:|---|
| Một ý nói theo nhiều kiểu: 120 ý, trung bình 200 câu mỗi ý | 24.000 | 8.000 câu gốc tự viết, mỗi câu thêm tối đa 2 biến thể |
| Câu nối, đổi ý, sửa, từ chối | 3.000 | 1.000 câu gốc, thêm tối đa 2 biến thể |
| Không phải việc của bot: tán gẫu, giả định, chuyện người khác, quảng cáo | 3.000 | 1.000 câu tự viết, 2.000 câu thật chưa dùng từ [Tatoeba](https://tatoeba.org/vi/downloads) |
| **Tổng** | **30.000** | **10.000 câu gốc tự viết**, so với 1.402 tình huống của lần trước |

**Chia theo kiểu nói,** bù vào chỗ đang yếu:

| Kiểu nói | Dòng | Kiểu nói | Dòng |
|---|---:|---|---:|
| Rào đón, vòng vo | 3.600 | Chuẩn | 2.000 |
| Nhờ gián tiếp | 3.000 | Trộn tiếng Anh | 2.000 |
| Dài, kể chuyện | 3.000 | Nói bằng giọng | 2.000 |
| Miền Nam | 2.400 | Viết tắt | 1.800 |
| Miền Trung | 2.400 | Đảo trật tự | 1.800 |

Câu không dấu, gõ sai, dính chữ **không tính vào 30.000 dòng**. Máy tự tạo từ các câu trên lúc train, vì phép thử cho thấy làm vậy là đủ.

**Chia theo mức dùng:** 30 ý dùng hằng ngày có 350 câu mỗi ý, 50 ý vừa có 190 câu, 40 ý ít gặp có 100 câu.

**120 ý**

| Nhóm | Số ý | Gồm |
|---|---:|---|
| Nhắc việc, lịch | 14 | đặt nhắc, nhắc lặp, nhắc trước, nhắc dai, hỏi lịch một ngày, hỏi lịch cả tuần, hỏi giờ rảnh, dời giờ, hủy một lịch, hủy nhiều lịch, báo xong, hoãn, hỏi giờ và ngày, còn mấy ngày tới |
| Thu chi | 16 | ghi chi, ghi thu, ghi nhiều khoản, sửa khoản, xóa khoản, hỏi tổng, hỏi theo nhóm, hỏi theo ngày, so với kỳ trước, khoản lớn nhất, đặt hạn mức, hỏi hạn mức, hôm nay tiêu được bao nhiêu, báo chi bất thường, xuất file, chuyến đi |
| Nợ | 6 | mình nợ, người khác nợ, mình trả, được trả, hỏi nợ, trả hết |
| Ví, ngân hàng | 8 | chuyển ví, số dư ví, mã QR, lưu số tài khoản, nhập sao kê, giao dịch chờ duyệt, ghi ví chung, hỏi ví chung |
| Ghi chú, đồ đạc | 8 | lưu, tìm, sửa, xóa, cất đồ, hỏi chỗ để đồ, đổi chỗ, tìm ảnh và tài liệu |
| Danh sách | 6 | thêm món, gạch món, bỏ món, xem, xóa hết, danh sách chung |
| Thời tiết, tin, giá | 7 | mưa nắng, nhiệt độ, nhắc theo thời tiết, báo sắp mưa, tin tức, tỷ giá, giá vàng |
| Sức khỏe | 8 | thêm thuốc, đã uống, bỏ liều, hỏi thuốc, cân nặng, huyết áp, uống nước, xem chỉ số |
| Học, tập trung | 9 | thêm lịch học và ca làm, hỏi lịch học, nghỉ một buổi, bắt đầu tập trung, hỏi đã tập trung bao lâu, thêm thẻ, ôn thẻ, viết nhật ký, xem nhật ký |
| Xe, phòng trọ | 8 | số km, mốc bảo dưỡng, hỏi xe, đăng kiểm, khai phòng trọ, số điện nước, chia tiền trọ, hỏi tiền trọ |
| Nhóm | 9 | giao việc, hỏi tiến độ, xong việc, tạo bình chọn, bỏ phiếu, chốt, lập quỹ, đóng quỹ, hỏi quỹ |
| Tiện ích | 8 | tóm tắt link, soạn tin, sửa bản nháp, nối lịch điện thoại, cài web, bật giọng nói, bản tin sáng, cài đặt chung |
| Nói với bot | 6 | hỏi bot làm được gì, cách dùng, chào và cảm ơn, chê bot hiểu sai, thôi không làm nữa, đồng ý |
| Mới ở kế hoạch 19 | 7 | có gì mới, hoàn tác, tìm tất cả, hôm nay có gì, mừng cưới và phúng viếng, lì xì, dán tin ngân hàng |

## 6. Cách soạn để không lặp lại lỗi cũ

1. **Không khuôn câu nào được dùng hai lần.** Thay hết số, tên, giờ bằng ký hiệu rồi so; trùng với dòng khác hoặc với bộ cũ là script báo lỗi. Bộ cũ chỉ đạt 38% theo cách đếm này.
2. **Biến thể phải khác thật.** Đổi ít nhất hai thứ trong bốn: cách mở đầu, động từ, trật tự, từ vùng miền. Chỉ thay tên hay số tiền thì không tính.
3. **Viết theo vai.** Mỗi ý lần lượt theo 10 vai, ví dụ sinh viên, nhân viên văn phòng, bà nội trợ miền Tây, bác tài xế Huế, người lớn tuổi nhắn bằng giọng nói.
4. **Viết từ tình huống, không viết từ mẫu câu của bot.** Bắt đầu từ "bạn vừa đưa Nam 300 nghìn", không bắt đầu từ "Nam mượn mình 300k".
5. **Mỗi ý có 20 câu gài bẫy:** nghe giống mà không phải, như "ước gì có 50k ăn trưa".
6. **Dòng viết theo dạng:** `mã|ý|kiểu nói|vai|câu|thứ phải đọc ra`, ví dụ `T-01234|ghi nợ|vòng vo|sinh viên|à hôm nay mình có đưa cho Nam vay tạm 300k|người=Nam, tiền=300000`.

## 7. Làm từng bước, có cổng dừng

| Bước | Việc | Xong khi |
|---|---|---|
| 0 | Sửa 4 lỗi ghi sai tiền ở [kế hoạch 19, mục 1](19-KE-HOACH-TINH-NANG-DOT-2.md#1-sửa-trước-khi-thêm). Soạn đề thi 120 tình huống | Bốn lỗi có test |
| 1 | Lớp làm sạch câu: một bảng từ dùng chung cho mọi tính năng | 12 kiểu nói tăng, bộ cũ không giảm |
| 2 | Soạn 10.500 dòng cho 30 ý dùng hằng ngày, train, đo | **Cổng 1:** phân biệt 30 ý đúng ngay từ 75%, trong 3 lựa chọn từ 90% |
| 3 | Cắm bộ đoán vào bot, có câu hỏi "Ý bạn là…?" và 3 lựa chọn | Câu thật từ 80%, không ghi nhầm thêm |
| 4 | Soạn nốt 19.500 dòng, chia ba đợt, đo sau mỗi đợt | **Cổng 2:** hai đợt liền tăng dưới 1 điểm thì mình báo bạn trước khi viết tiếp |
| 5 | Kiểm chéo và học từ lựa chọn của bạn | Ghi nhầm dưới 0,1%, tiền là 0 |
| 6 | Đưa lên VPS khi bạn đồng ý | Khởi động thử với đúng công tắc của máy chủ |

**Thời gian ước tính:** khoảng 4 tiếng, gồm 1 tiếng soạn câu và 3 tiếng viết code, train, đo. Chưa kể chờ người khác làm đề thi.

**Phần AI ở lớp 4 không bắt buộc.** Nếu bật thì chỉ những câu còn hụt mới gửi đi. Với tỷ lệ hụt 5%, cứ 1.000 câu có khoảng 50 câu cần AI, tốn chừng 1.500 đ với Haiku 5.5 theo cách tính ở [kế hoạch 19, món 66](19-KE-HOACH-TINH-NANG-DOT-2.md).

## 8. Chấm điểm thế nào cho thật

Người soạn câu cũng là người chấm thì điểm sẽ đẹp giả. Vì vậy có ba đề, từ nay không đề nào được dùng để dạy:

| Đề | Số câu | Ai viết |
|---|---:|---|
| Câu thật MASSIVE | 5.007 | Người Việt khác, đã có sẵn |
| **120 tình huống** | khoảng 480 | Bạn và vài người quen. Đề chỉ kể tình huống, mỗi người tự gõ theo cách của mình |
| Phần cất riêng của bộ cũ | 6.561 | Đã có sẵn, để chắc rằng không làm hỏng cái đang chạy |

Đề 120 tình huống là thước đo quan trọng nhất. Mình chỉ cho máy in tổng điểm, không đọc câu nào bị sai, giống cách đang làm với phần cất riêng.

## 9. Code đặt ở đâu

- **Module `phraseguess`:** `IntentGuesserService` và `IntentGuesserServiceImpl`; `constants/PhraseIntent` liệt kê 120 ý, mỗi ý ghi rõ là xem hay ghi, câu hỏi lại, câu lệnh chuẩn; `utils/TextFeatures`, `utils/IntentModel`.
- **Cắm vào khung có sẵn:** `LearnedGuesserImpl` là một `PhraseGuesser`, đứng giữa bộ đoán theo quy tắc và bộ đoán bằng AI đang có trong `aihelp`.
- **Lớp làm sạch:** `resources/reference/spoken-words.csv` thay cho `AbbreviationWords`, đọc một lần khi khởi động.
- **Dữ liệu và train:** `scripts/phrase-corpus` để soạn và kiểm trùng, `scripts/intent-model` để train. Chạy lại luôn ra đúng một kết quả. Mô hình là một file trong `resources/model`.
- **Bảng mới:** `phrase_choice(phrase_enc, guessed, chosen, created_at)`, khai trong `PersonalTables` để tải về và xóa được.
- **Công tắc:** tắt riêng bộ đoán được, bot quay về như hiện nay.

## 10. Những điều cần biết

- **Điểm ở mục 3 đo trên 11 và 34 ý.** Lên 120 ý có thể thấp hơn, nên bước 2 đo trên 30 ý trước khi viết nốt.
- **Bài 12 kiểu nói còn nhỏ,** mỗi kiểu 10 câu và do mình soạn. Nó cho biết chỗ yếu, không phải điểm chính thức. Vì đã xem câu sai nên không dùng làm đề thi nữa.
- **MASSIVE là câu dịch từ tiếng Anh,** có câu gượng và không có tiếng vùng miền. Người dùng thật có thể cho kết quả khác.
- **Bộ đoán vẫn sai:** trong những câu nó chắc từ 0,5 thì khoảng 5% là sai. Vì thế nó chỉ được hỏi, không được tự ghi.
- **Kho GitHub đang công khai.** Câu bạn nhắn thật chỉ nằm trong cơ sở dữ liệu, đã mã hóa, không đưa vào kho.
- **Không dùng dữ liệu cấm thương mại.** Ví dụ [ViLexNorm](https://github.com/ngxtnhi/ViLexNorm) có hơn 10.000 cặp câu teencode rất hợp, nhưng giấy phép chỉ cho dùng phi thương mại.

## 11. Cần bạn

1. **Làm đề 120 tình huống,** và nhờ thêm 2 đến 3 người, càng khác vùng, khác tuổi càng tốt. Mình gửi đề ở bước 0.
2. **Cho biết có cho bot nhớ lựa chọn của bạn không** để tự học. Mặc định là hỏi từng người.
3. **Quyết sau cũng được:** có bật AI cho phần còn sót hay không.

Từ bước 0 đến bước 5 mình làm được ngay, không phải chờ mục nào ở đây.
