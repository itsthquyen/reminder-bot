# 13 · Kế hoạch train ngữ cảnh cho toàn bộ chức năng

Ngày lập: 22/12/2026, trên mã `bb7be5f`. Thay cho [file 06](06-KE-HOACH-TRAIN-NGU-CANH.md).
Tài liệu đi kèm: [14 · Nguồn dữ liệu](14-NGUON-DU-LIEU-TIENG-VIET.md) · [15 · Bộ câu, hội thoại, kịch bản ghi âm](15-BO-CAU-VA-HOI-THOAI.md)

## 0. Tiến độ đến 23/12/2026

| Giai đoạn | Tình trạng |
|---|---|
| 0 · Thước đo | ✅ 500 câu, 1.500 đoạn hội thoại nối tiếp, 72 hội thoại dài. Còn thiếu 300 câu do bạn viết |
| 1 · Không ghi sai | ✅ 0 câu ghi sai trên 500 câu. Câu ngoài phạm vi bị lưu thành ghi chú còn 0,7–0,9%, chưa đạt mức 0,5% |
| 2 · Câu nối, câu sửa | ✅ Hội thoại B1–B10 ở file 15 có test từng lượt, trừ ví, tìm tài liệu và dự báo thời tiết |
| 3 · Phủ chức năng | Phần lớn. Có thêm nhóm chat, lặp theo âm lịch, tin theo chủ đề |
| 4 · Giọng nói | ✅ Đã thay bộ nhận trên máy này. Chưa cài lên VPS, chưa có bản ghi âm thật |
| 5 · Ảnh hóa đơn | Chờ 60 ảnh của bạn |
| 6 · Học từ người dùng | ✅ Có nút gửi câu và trang xem cho người quản trị |
| 7 · AI cho câu khó | Chờ bạn quyết |

### Ngữ cảnh: 1.500 đoạn hội thoại nối tiếp

Mỗi đoạn là một tình huống mở đầu rồi một câu nói tắt, nói tiếp. Trong 1.500 đoạn có hơn 1.400 câu nối khác nhau, thuộc 61 nhóm.

| | Trước | Sau |
|---|---:|---:|
| 1.200 đoạn mở: đúng / chưa hiểu / **ghi sai** | 528 / 605 / **67** | 1.200 / 0 / **0** |
| 300 đoạn cất riêng: đúng / chưa hiểu / **ghi sai** | 130 / 155 / **15** | 288 / 12 / **0** |

**Cách làm:** bot tách giờ, ngày, số tiền ra khỏi câu, bỏ các từ đệm, rồi xem phần còn lại trỏ tới mục nào. Còn chữ lạ thì không coi là câu nói tiếp. Nhờ vậy "60k cơ" sửa khoản vừa ghi, còn "hàng xóm bảo 60k cơ" thì không.

**Khi chưa rõ ý**, bot đưa lựa chọn để bấm, hoặc nhắn 1, 2, 3, "cái đầu", "cái cuối":

| Tình huống | Bot đưa ra |
|---|---|
| Nam 200k | Chi · Thu · Nam mượn mình · Mình mượn Nam |
| nhắc mình đi khám (chưa có giờ) | 30 phút nữa · Tối nay 20:00 · Sáng mai 08:00 |
| dời họp sang 16h, mà có hai lịch họp | Tên và giờ từng lịch |
| hôm trước mua áo 300k | Hai ngày gần nhất, hoặc gõ ngày khác |
| "chưa xong" sau khi bot nhắc | 10 phút · 1 tiếng · Mai |
| Nhiều lời nhắc tới cùng lúc rồi "xong rồi" | Hỏi xong việc nào |
| Câu không hiểu | Nhắc việc này · Lưu ghi chú · Tìm trong ghi chú |

300 đoạn cất riêng cũng do người viết quy tắc soạn, nên 96% vẫn là con số lạc quan.

Câu ở `reminder-bot/src/test/resources/corpus/context-1500.txt`, chạy bằng `-Dtest=ContextTalkTest`. Hội thoại dài ở `dialogue-context.txt`.

### Kết quả đo

| Phép đo | Trước | Sau |
|---|---:|---:|
| 400 câu mở: đúng / chưa hiểu / **ghi sai** | 173 / 189 / **38** | 400 / 0 / **0** |
| 100 câu cất riêng: đúng / chưa hiểu / **ghi sai** | 42 / 52 / **6** | 89 / 11 / **0** |
| Giọng nói: tỷ lệ từ nhận sai, FLEURS | 76,7% (40 đoạn) | 16,9% (100 đoạn) |

Câu do người khác viết, bộ MASSIVE:

| Loại câu | Phần đã nhìn khi sửa | | Phần không dùng để sửa | |
|---|---:|---:|---:|---:|
| | Trước | Sau | Trước | Sau |
| Đặt lịch, báo thức có nêu giờ | 23/86 | 60/86 | 9/51 | 36/51 |
| Hỏi thời tiết | 10/156 | 135/156 | 6/126 | 95/126 |
| Hỏi tin tức | 0/124 | 68/124 | 0/82 | 44/82 |
| Hỏi lịch | 1/160 | 71/160 | 0/121 | 54/121 |
| Hỏi ngày giờ | 0/88 | 28/88 | 0/64 | 16/64 |
| Câu ngoài phạm vi bị lưu nhầm | 47/1.951 | 18/1.951 | 37/1.296 | 9/1.296 |

**Đọc con số cho đúng**

- Cột "Phần không dùng để sửa" là con số đáng tin nhất. Riêng dòng cuối có nhìn vào danh sách lỗi một lần rồi sửa: trước lần sửa đó là 16/1.296.
- Trong 100 câu cất riêng của bộ 500 có một câu ("cái đó là đi lại chứ không phải ăn uống") đã được mở ra xem ngày 23/12/2026 vì gây ghi sai giữa chừng.
- 400 câu mở là câu nhìn vào để sửa nên đạt 100% là đương nhiên. 100 câu cất riêng do cùng một người viết với quy tắc nên vẫn lạc quan.
- FLEURS là giọng đọc rõ trong phòng yên tĩnh, không phải tin nhắn thoại hằng ngày.
- Các số ở mục 2 bên dưới là kết quả đo trước khi sửa.

### Lỗi thật tìm được khi thử câu dễ nhầm

| Bạn nhắn | Trước đây | Nay |
|---|---|---|
| ngày 20 đóng tiền học cho con | Ghi chi **20 đ**, vì "đóng" bỏ dấu trùng "đồng" | Đề nghị đặt nhắc ngày 20 |
| mua váy 450k | Không ghi được, vì "váy" trùng "vay" | Ghi chi 450.000 đ |
| tiền nhà lên 4 triệu | Ghi chi 4.000.000 đ | Không ghi, vì là giá tăng |
| nó mua xe 200k | Ghi **nợ** 200.000 đ, vì "nó" bỏ dấu trùng "nợ" | Hỏi "nó" là ai |
| 5 củ rưỡi | Hiểu là 5.000.000 đ | Hiểu là 5.500.000 đ |
| Câu gõ bằng bàn phím tách dấu rời khỏi chữ | Trượt phần lớn mẫu có dấu | Ghép dấu lại ngay khi nhận |

**Nằm ở đâu:** câu ở `reminder-bot/src/test/resources/corpus/field-500.psv`, hội thoại ở `dialogue-turns.txt` cùng thư mục. Chạy `mvn -Dskip.frontend=true -Dtest=FieldPhrasesTest,DialogueTurnsTest test` bằng JDK 25. Test sẽ hỏng nếu có một câu ghi sai, hoặc điểm tụt dưới mức đã đạt.

### Trước khi đưa lên VPS

1. Có thêm bảng dữ liệu `V28`, tự tạo khi khởi động. Sao lưu cơ sở dữ liệu trước.
2. Giọng nói cần cài riêng: `npm ci --prefix media-runtime` rồi `node media-runtime/download.mjs`, tải khoảng 82 MB mô hình.
3. Bộ nhận dùng 245 MB RAM cho đoạn 5 giây, khoảng 530 MB cho đoạn 30 giây, đo trên Windows. **Chưa chạy thử trên Linux.**
4. Trong nhóm Telegram, hãy gọi thẳng `@tên_bot`. Câu mở đầu bằng "bot ơi" chỉ tới được bot khi tắt chế độ riêng tư của bot trong BotFather.

## 1. Tóm tắt

1. **Trên câu mới, bot hiểu đúng 40%.** Mình viết 125 câu phủ gần hết chức năng và chạy thật: 50 đúng, 67 chưa hiểu, **8 câu ghi sai dữ liệu**.
2. **Giọng nói gần như chưa dùng được.** Bot đang dùng Whisper tiny, có tỷ lệ lỗi tiếng Việt 92–101% theo [nghiên cứu công bố](https://arxiv.org/abs/2509.02523). Trên VPS còn chưa cài.
3. **Nên làm theo thứ tự:** chặn ghi sai → hiểu câu nối và câu sửa → phủ từng chức năng → giọng nói → học từ người dùng thật.

### Vì sao 11.331 test đều đạt mà bot vẫn chưa hiểu?

Phần lớn test được sinh từ mẫu câu có sẵn, ví dụ một mẫu nhân với 15 tên người. Chúng bảo vệ những gì bot **đã** hiểu, không đo những gì bot **chưa** hiểu. Kế hoạch này thêm loại câu thứ hai.

## 2. Kết quả đo

### 2.1 Theo chức năng, 125 câu tự viết

| Chức năng | Số câu | Đúng | Ghi sai | Chưa hiểu |
|---|---:|---:|---:|---:|
| Lưu ghi chú | 6 | 6 | 0 | 0 |
| Tìm ghi chú | 4 | 3 | 0 | 1 |
| Câu ngoài phạm vi | 6 | 6 | 0 | 0 |
| Câu không được ghi | 8 | 7 | **1** | 0 |
| Thu nhập | 5 | 3 | 0 | 2 |
| Nhắc một lần | 9 | 4 | **1** | 4 |
| Nhắc lặp | 6 | 2 | **2** | 2 |
| Chi tiêu | 12 | 5 | 0 | 7 |
| Báo cáo | 4 | 2 | 0 | 2 |
| Chia tiền | 2 | 1 | 0 | 1 |
| Chuyến đi | 2 | 1 | 0 | 1 |
| Dạy bot | 2 | 1 | **1** | 0 |
| Ví | 3 | 1 | 0 | 2 |
| Giờ trống | 3 | 1 | 0 | 2 |
| Kiểu giọng nói | 8 | 3 | **2** | 3 |
| Đổi chủ đề | 3 | 1 | 0 | 2 |
| Nợ | 5 | 1 | 0 | 4 |
| Vùng miền | 6 | 1 | **1** | 4 |
| Sổ cá nhân | 6 | 1 | 0 | 5 |
| Sửa lịch | 6 | 0 | 0 | 6 |
| Sửa khoản | 3 | 0 | 0 | 3 |
| Ngân sách | 3 | 0 | 0 | 3 |
| Thời tiết, tin | 5 | 0 | 0 | 5 |
| Bản tin | 2 | 0 | 0 | 2 |
| Cài đặt | 4 | 0 | 0 | 4 |
| Tài liệu | 2 | 0 | 0 | 2 |
| **Tổng** | **125** | **50** | **8** | **67** |

Mỗi nhóm có ít câu và cố ý chọn cách nói khó, nên con số chỉ cho biết **nhóm nào yếu**. Nó không phải tỷ lệ hiểu đúng khi dùng hằng ngày. Chưa đo nhóm chat (giao việc) và ảnh hóa đơn.

### 2.2 Theo dữ liệu do người khác viết

| Phép đo | Kết quả | Ý nghĩa |
|---|---|---|
| [Duckling](https://github.com/facebook/duckling/tree/main/Duckling/Time/VI): 86 cách nói ngày giờ cụ thể | 74 đúng, 8 không đọc được, 4 khác đáp án | Đọc ngày giờ khá tốt. Lỗi nặng: "ngày 7 tháng ba" bị hiểu là 7 tháng 2 |
| [MASSIVE](https://huggingface.co/datasets/AmazonScience/massive): 86 câu đặt lịch, báo thức có nêu giờ | 23 câu tạo được lịch | "Đặt báo thức", "đánh thức tôi" tạo được 0/28 |
| Trong 22 lịch đã tạo mình xem lại | Ít nhất 5 lịch sai giờ | "Trước một giờ" bị hiểu thành 1 giờ chiều |
| MASSIVE: 156 câu hỏi thời tiết | 10 câu nhận ra | |
| MASSIVE: 124 câu hỏi tin tức | 0 câu nhận ra | |
| MASSIVE: 1.951 câu ngoài phạm vi | 47 câu bị lưu nhầm (2,4%), 0 câu ghi nhầm tiền | Câu có chữ "là" hay bị lưu thành ghi chú |

MASSIVE dịch từ tiếng Anh nên có câu không tự nhiên. Dùng để tìm lỗi, không đặt mục tiêu 100%.

## 3. Tám lỗi ghi sai, sửa trước tiên

| # | Bạn nhắn | Bot đã làm | Cần làm |
|---|---|---|---|
| 1 | thằng Nam bảo nó mua xe 50 triệu | Ghi chi 50.000.000 đ | Không ghi chuyện của người khác |
| 2 | mua sữa bốn mươi lăm nghìn và bỉm hai trăm mười nghìn | Chỉ ghi 210.000 đ, mất khoản sữa | Tách hai khoản, hoặc hỏi lại nếu còn số chưa dùng |
| 3 | bữa ni ăn chi mà hết 70k rứa | Ghi chi 70.000 đ | Nhận ra câu hỏi tiếng miền Trung |
| 4 | từ giờ nói bún chả là hiểu 40k ăn trưa nhé | Ghi chi 40.000 đ | Chuyển sang dạy bot |
| 5 | nhắc tôi hai mươi tháng mười hai lúc bảy giờ ba mươi… | Đặt 07:00 ngày 17/12 | 07:30 ngày 20/12 |
| 6 | mồng 5 tết nhắc… | Đặt 05/01 dương lịch | 10/02/2027 |
| 7 | cứ thứ 3 với thứ 5 hàng tuần… | Chỉ lặp thứ 3 | Lặp cả hai ngày |
| 8 | cách tuần thứ 6 nhắc… | Nhắc một lần | Hai tuần một lần, hoặc nói chưa hỗ trợ |

**Quy tắc chung chặn cả nhóm này:** trước khi ghi, bot kiểm tra còn con số, ngày hoặc thứ nào trong câu chưa dùng tới. Nếu còn thì hỏi lại. Lỗi 2, 5, 7 đều bị chặn bởi quy tắc này, kể cả với những câu chưa ai nghĩ ra.

**Bẫy âm lịch:** mùng 1 Tết Đinh Mùi là [06/02/2027](https://vtcnews.vn/tet-nguyen-dan-2027-la-ngay-nao-duong-lich-ar1053523.html). Lịch âm có sẵn trong Node trả về 07/02, lệch một ngày. Phải dùng cách tính theo giờ Hà Nội và có test cho các mốc này.

## 4. Các giai đoạn

### Giai đoạn 0 · Thước đo

- ✅ Đã có 500 câu. Trước đây dự kiến: đưa 125 câu ở file 15 và phép đo Duckling, MASSIVE vào project, chạy bằng một lệnh.
- Báo ba con số riêng: **đúng, chưa hiểu, ghi sai**. Không gộp thành một tỷ lệ.
- Bạn và người thân viết **300 câu chấm điểm**. Mình không xem trước khi sửa xong từng giai đoạn.

**Xong khi:** chạy lại ra đúng 50 / 67 / 8, và có 300 câu cất riêng.

### Giai đoạn 1 · Không ghi sai ✅

- Sửa 8 lỗi ở mục 3 và quy tắc "còn số chưa dùng thì hỏi".
- Sửa tháng viết bằng chữ và "trước một giờ".
- Siết việc lưu ghi chú với câu chỉ có chữ "là".

**Xong khi:** 0 câu ghi sai trên 125 câu và trên bộ MASSIVE có liên quan tới tiền, lịch. Câu ngoài phạm vi bị lưu nhầm dưới 0,5%.

### Giai đoạn 2 · Câu nối và câu sửa ✅

Trước khi sửa, sửa lịch đúng 0/6, sửa khoản 0/3. Đây là phần tạo cảm giác bot "nhớ" hay không.

- Một chỗ nhớ chung: việc vừa làm, danh sách vừa hiện, chủ đề ngay trước đó.
- Dạy các động từ dùng chung cho mọi chức năng: lùi, dời, đổi thành, hủy, xóa cái vừa rồi, thêm nữa, còn hôm qua, cái kia.
- Khi có hai thứ cùng khớp, hỏi lại bằng nút chọn.
- Thay câu "Mình chưa thấy thời gian trong câu này" bằng câu trả lời theo đúng ngữ cảnh.

**Xong khi:** hội thoại B1, B3, B5, B9 trong file 15 chạy đúng từng lượt.

### Giai đoạn 3 · Phủ từng chức năng

Làm theo đợt, mỗi đợt chạy lại thước đo.

| Đợt | Chức năng | Cần dạy | Nguồn chính | Câu dạy | Câu chấm |
|---|---|---|---|---:|---:|
| 3a | Nhắc một lần, báo thức | báo thức, đánh thức, gọi dậy, kém, rưỡi, tí nữa, âm lịch | MASSIVE, Duckling | 100 | 25 |
| 3a | Nhắc lặp | nhiều thứ, cách tuần, khung giờ, trừ ngày | Duckling | 60 | 15 |
| 3a | Giờ trống, xem lịch | rảnh lúc nào, bận gì, slot | MASSIVE | 40 | 10 |
| 3b | Chi tiêu | củ, lít, lốp, trăm rưỡi, chục, nhiều khoản trong một câu | Bot chi tiêu, nguồn tiếng lóng | 120 | 30 |
| 3b | Thu nhập | cọc, hoàn tiền, bán đồ | Tự viết | 40 | 10 |
| 3b | Báo cáo | đốt, xài, ngốn, còn hôm qua | Tự viết | 60 | 15 |
| 3b | Nợ, chia tiền | cho mượn, thiếu, một nửa, trả hết, chia 4 | Tự viết | 80 | 20 |
| 3b | Ngân sách, ví, chuyến đi | tối đa, còn được xài, rút, chuyển, kết thúc chuyến | Tự viết | 80 | 20 |
| 3c | Ghi chú, tìm ghi chú | cho xin, cái số, để đâu, câu có "là" không phải ghi chú | Bộ sẵn có, MASSIVE | 60 | 15 |
| 3c | Tài liệu | file, hợp đồng, bản scan | Tự viết | 30 | 10 |
| 3c | Sổ cá nhân | quan hệ, dị ứng, dự án, quỹ, thói quen | Tự viết | 80 | 20 |
| 3d | Thời tiết, tin | ngày mai, cuối tuần, nơi khác, chủ đề tin | MASSIVE | 60 | 15 |
| 3d | Bản tin, cài đặt, dạy bot | bật, tắt, đừng làm phiền, khóa, xuất dữ liệu bằng lời | Tự viết | 60 | 15 |
| 3d | Nhóm chat | giao, dời hạn, ai làm, xong chưa | Tự viết | 60 | 15 |
| 3e | Trò chuyện thường | cảm ơn, chào, buồn, bạn làm được gì | SEADialogues | 40 | 10 |
| 3e | Không được ghi | chuyện người khác, giá, dự định, giả sử, câu hỏi | Tự viết | 80 | 25 |
| 3e | Vùng miền, viết tắt | mô, răng, rứa, chừ, nghen, hông | ViDia2Std, ViLexNorm (chỉ đọc) | 80 | 20 |
| 3e | Đổi chủ đề | quay lại, cái kia, khoản nợ đó | Hội thoại B9 | 40 | 10 |
| | **Tổng** | | | **1.170** | **300** |

**Tiếng lóng chưa chắc nghĩa** (xị, cành): bot hỏi lại một lần rồi nhớ theo từng người.

**Xong khi:** trên 300 câu chấm, đúng từ 85%, ghi sai 0 câu, hỏi thừa dưới 5%.

### Giai đoạn 4 · Giọng nói (đã thay bộ nhận, chưa lên VPS)

1. **Thay bộ nhận giọng nói.** Thử [viet-asr](https://huggingface.co/dangvansam/viet-asr) trước: 78 MB, chạy trên CPU, giấy phép Apache-2.0, tự viết số thành chữ số. Dự phòng: PhoWhisper base.
2. **So trên cùng một bộ:** 200 câu của FLEURS và Common Voice, 100 câu hội thoại VietMed, cộng bản ghi âm của bạn. Số đo của viet-asr do tác giả tự công bố nên phải tự đo lại.
3. **Ghi âm theo kịch bản:** 40 câu × 5 người = 200 đoạn, theo file 15 phần C.
4. **Đọc số viết bằng chữ:** ba lăm, sáu tư, bảy mốt, không trăm, linh, lẻ, chục, trăm hai, củ hai.
5. **Bỏ tiếng ngập ngừng:** ờ, ừm, à không, ý mình là. Lấy phần nói sau.
6. **Mở rộng việc làm được bằng giọng nói.** Hiện chỉ tạo lịch, ghi chú và thu chi. Thêm câu hỏi chỉ đọc trước: chi bao nhiêu, mai có gì, xe để đâu.
7. **Luôn đọc lại rồi mới ghi.** Im lặng hoặc quá ồn thì báo không nghe rõ.
8. **Cài lên VPS** sau khi đo bộ nhớ. VPS có 2 GB, lúc kiểm tra còn khoảng 970 MB.

**Xong khi:** trên 200 đoạn ghi âm, đúng tiền, giờ, tên từ 90%. Không có bản ghi nào được lưu mà bạn chưa xác nhận. Trả lời trong 10 giây trên VPS.

### Giai đoạn 5 · Ảnh hóa đơn

- Bạn chụp 60 hóa đơn: siêu thị, quán ăn, chuyển khoản, viết tay. Che thông tin riêng.
- Chấm: đúng tổng tiền, đúng ngày, đúng chiều thu hay chi.
- Nếu Tesseract không đủ tốt thì mới tìm bộ đọc khác.

**Xong khi:** đúng tổng tiền từ 90% trên ảnh rõ. Ảnh mờ thì từ chối, không đoán.

### Giai đoạn 6 · Học từ người dùng thật (đã có nút gửi)

- Dưới câu trả lời "chưa hiểu", thêm nút **"Gửi câu này để dạy bot"**. Chỉ lưu khi người dùng bấm, có che số điện thoại, tài khoản và tên.
- Mỗi tuần: xem câu được gửi → ghi kết quả đúng → thêm vào bộ dạy → sửa → chạy thước đo → đưa lên VPS.
- `/hoc` vẫn dành cho cách nói riêng của từng người.

**Xong khi:** một tuần liền không có câu ghi sai, số câu "chưa hiểu" giảm so với tuần trước.

### Giai đoạn 7 · AI cho câu khó, tùy chọn

Chỉ làm nếu sau giai đoạn 3 vẫn dưới 85%.

- Bot thử quy tắc trước. Không hiểu mới hỏi Claude, kèm vài câu mẫu gần nhất trong bộ dạy.
- AI chỉ đề xuất loại việc, số tiền, giờ, tên. Mã Java kiểm tra lại và **luôn cho xem trước**.
- Không gửi mật khẩu, PIN, OTP, số tài khoản.
- So bật và tắt AI trên 300 câu chấm. Không tốt hơn rõ rệt thì không bật.

## 5. Quy tắc giữ an toàn

- Không chắc số tiền, chiều tiền hoặc ngày thì hỏi, không đoán.
- Mỗi từ mới phải có câu đối chứng: thêm "chai = 1 triệu" thì thêm "mua chai dầu 48 nghìn".
- Sửa xong một nhóm phải chạy lại toàn bộ test cũ và thước đo mới. Nhóm khác tụt thì dừng lại.
- Dữ liệu mạng chỉ dùng theo cột "Dùng" ở file 14. Không lấy tin nhắn hay bản ghi âm riêng tư của người khác.
- Ghi âm chỉ khi người nói đồng ý và biết dùng để làm gì. Không đưa vào git, xóa được khi họ yêu cầu. [Luật 91/2025/QH15](https://mps.gov.vn/chinh-sach-phap-luat/co-so-du-lieu-van-ban/luat-bao-ve-du-lieu-ca-nhan-1753688803) đã có hiệu lực từ 01/01/2026.

## 6. Ai làm gì

| Bạn | Claude |
|---|---|
| Viết hoặc nhờ người thân viết 300 câu chấm | Dựng thước đo, viết 1.170 câu dạy |
| Rủ 5 người ghi âm 40 câu | Thay và đo bộ nhận giọng nói |
| Chụp 60 hóa đơn, che thông tin riêng | Đo và sửa phần đọc hóa đơn |
| Dùng bot hằng ngày, gửi câu bot hiểu sai | Sửa, chạy test, đưa lên VPS khi bạn đồng ý |

## 7. Cần bạn quyết

1. **Có định bán bot không?** Nếu có, chỉ dùng nguồn 🟢. Nếu chỉ dùng riêng thì được đo thêm bằng nguồn 🟡.
2. **"xị" và "cành"** bạn hiểu là bao nhiêu? Không chốt thì bot hỏi lại.
3. **Có cho dùng AI trả phí** ở giai đoạn 7 không?

Ba câu này chưa chặn giai đoạn 0, 1 và 2.
