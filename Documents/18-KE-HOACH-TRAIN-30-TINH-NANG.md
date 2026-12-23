# 18 · Kế hoạch train ngữ cảnh cho 30 tính năng

> Lập ngày 23/12/2026, đi kèm [kế hoạch 30 tính năng](17-KE-HOACH-30-TINH-NANG.md) và [kế hoạch refactor](16-KE-HOACH-REFACTOR.md).
> Bộ hội thoại nằm trong `reminder-bot/src/test/resources/corpus/features/`, mỗi tính năng một file.

## 0. Kết quả sau khi train, 23/12/2026

Phần mở là phần được xem khi sửa bot. Phần cất riêng chỉ dùng để chấm: mình chỉ đọc tổng điểm, không đọc câu sai. Mục tiêu ở [mục 7](#7-khi-nào-coi-là-đạt) là 95% và 85%.

| # | Tính năng | Phần mở | Cất riêng | Đạt cả hai |
|---:|---|---:|---:|:---:|
| 1 | Nhắc dai | 95,5% | 84% | 🟡 |
| 2 | Thời khóa biểu, ca làm | 94,8% | 94,5% | 🟡 |
| 3 | Nhắc theo thời tiết | 97,8% | 89,5% | ✅ |
| 4 | Nối lịch điện thoại | 87% | 88% | 🟡 |
| 5 | Xe cộ | 99% | 100% | ✅ |
| 6 | Đếm giờ tập trung | 96% | 95% | ✅ |
| 7 | Báo hạn mức, tổng kết tuần | 98,8% | 91% | ✅ |
| 8 | Mã QR chuyển khoản | 95,1% | 72% | 🟡 |
| 9 | Nhập sao kê | 99,7% | 100% | ✅ |
| 10 | Hôm nay tiêu được bao nhiêu | 98,3% | 74% | 🟡 |
| 11 | Báo chi bất thường | 98,2% | 88% | ✅ |
| 12 | Ví chung | 99,2% | 89,7% | ✅ |
| 13 | Tiền trọ | 99,5% | 99,5% | ✅ |
| 14 | Giao dịch ngân hàng | 97,3% | 98,6% | ✅ |
| 15 | Theo dõi thuốc | 98,1% | 99% | ✅ |
| 16 | Chỉ số sức khỏe | 99,3% | 94,6% | ✅ |
| 17 | Nhật ký tối | 99,2% | 98,1% | ✅ |
| 18 | Danh sách đi chợ | 94% | 94% | 🟡 |
| 19 | Danh sách chung | 96,6% | 87,7% | ✅ |
| 20 | Nhớ chỗ để đồ | 99,7% | 89% | ✅ |
| 21 | Thẻ ôn bài | 99,5% | 98% | ✅ |
| 22 | Giá vàng, tỷ giá | 96,2% | 87% | ✅ |
| 23 | Cảnh báo sắp mưa | 96,6% | 99% | ✅ |
| 24 | Tóm tắt link | 93,2% | 93,7% | 🟡 |
| 25 | Soạn tin hộ | 77,6% | 80,1% | 🟡 |
| 26 | Bình chọn | 100% | 98,8% | ✅ |
| 27 | Quỹ nhóm | 100% | 100% | ✅ |
| 28 | Cài web như ứng dụng | 99% | 98,7% | ✅ |
| 29 | Giọng nói | 94,2% | 79% | 🟡 |
| 30 | AI cho câu khó | 98% | 99,5% | ✅ |

- **21/30 tính năng đạt cả hai mốc.** Mục tiêu "ghi sai 0" chưa đạt: phần lớn tính năng còn vài đoạn làm khác nhãn.
- **Soạn tin hộ thấp nhất**, vì nhiều đoạn đòi viết bài dài. Mẫu có sẵn không làm được, phải có AI trả phí.
- **Mã QR và "tiêu được bao nhiêu" lệch nhiều giữa hai phần**, tức là bot đang thuộc câu đã thấy hơn là hiểu cách nói mới. Hai món này nên được train tiếp trước.
- **Bộ cũ không giảm:** 1.200/1.200 đoạn mở, 288/300 đoạn cất riêng, không ghi sai đoạn nào.
- Điểm từng tính năng được đo riêng ngay sau khi sửa tính năng đó. Lần chạy đủ cuối cùng chỉ lấy một trên 11 đoạn để chắc rằng không món nào tụt xuống dưới mức đã chốt trong `feature-scores.txt`.
- **Điểm khi dùng thật sẽ thấp hơn**, vì người soạn tình huống cũng là người viết quy tắc.

## 1. Tóm tắt

- **33.000 đoạn hội thoại**, mỗi tính năng 1.100 đoạn, không đoạn nào trùng nhau. Mỗi đoạn có từ 2 lượt nói và ghi rõ bot phải làm gì.
- **13.354 đoạn có câu của người thật**, lấy từ 5 bộ dữ liệu mở trên mạng.
- **6.561 đoạn cất riêng** để chấm điểm, không dùng khi sửa bot.
- **Bot hiện nay ghi nhầm 9%** số câu lẽ ra không được ghi gì. Đây là thứ phải sửa trước khi thêm tính năng.

Phần dưới là kế hoạch lúc ban đầu, trước khi viết code. Kết quả nằm ở mục 0.

## 2. Bộ hội thoại

| # | Tính năng | Đoạn | Tình huống tự soạn | Câu nối là câu thật | Chen câu thật vào giữa | Cất riêng |
|---:|---|---:|---:|---:|---:|---:|
| 1 | [Nhắc dai](../reminder-bot/src/test/resources/corpus/features/01-nhac-dai.psv) | 1.100 | 47 | 250 | 200 | 210 |
| 2 | [Thời khóa biểu, ca làm](../reminder-bot/src/test/resources/corpus/features/02-thoi-khoa-bieu.psv) | 1.100 | 48 | 250 | 200 | 236 |
| 3 | [Nhắc theo thời tiết](../reminder-bot/src/test/resources/corpus/features/03-nhac-theo-thoi-tiet.psv) | 1.100 | 41 | 250 | 200 | 228 |
| 4 | [Nối lịch điện thoại](../reminder-bot/src/test/resources/corpus/features/04-lich-dien-thoai.psv) | 1.100 | 47 | 250 | 200 | 226 |
| 5 | [Xe cộ](../reminder-bot/src/test/resources/corpus/features/05-xe-co.psv) | 1.100 | 44 | 250 | 200 | 214 |
| 6 | [Đếm giờ tập trung](../reminder-bot/src/test/resources/corpus/features/06-dem-gio-tap-trung.psv) | 1.100 | 46 | 250 | 200 | 217 |
| 7 | [Báo hạn mức và tổng kết tuần](../reminder-bot/src/test/resources/corpus/features/07-bao-han-muc.psv) | 1.100 | 46 | 250 | 200 | 195 |
| 8 | [Mã QR chuyển khoản](../reminder-bot/src/test/resources/corpus/features/08-ma-qr.psv) | 1.100 | 46 | 191 | 200 | 215 |
| 9 | [Nhập sao kê ngân hàng](../reminder-bot/src/test/resources/corpus/features/09-nhap-sao-ke.psv) | 1.100 | 48 | 238 | 200 | 183 |
| 10 | [Hôm nay tiêu được bao nhiêu](../reminder-bot/src/test/resources/corpus/features/10-hom-nay-tieu-duoc-bao-nhieu.psv) | 1.100 | 48 | 233 | 200 | 226 |
| 11 | [Báo chi bất thường](../reminder-bot/src/test/resources/corpus/features/11-chi-bat-thuong.psv) | 1.100 | 50 | 250 | 200 | 244 |
| 12 | [Ví chung](../reminder-bot/src/test/resources/corpus/features/12-vi-chung.psv) | 1.100 | 52 | 250 | 200 | 213 |
| 13 | [Tiền trọ](../reminder-bot/src/test/resources/corpus/features/13-tien-tro.psv) | 1.100 | 47 | 250 | 200 | 215 |
| 14 | [Tự ghi giao dịch ngân hàng](../reminder-bot/src/test/resources/corpus/features/14-ngan-hang-tu-dong.psv) | 1.100 | 49 | 250 | 200 | 214 |
| 15 | [Theo dõi thuốc](../reminder-bot/src/test/resources/corpus/features/15-theo-doi-thuoc.psv) | 1.100 | 49 | 250 | 200 | 240 |
| 16 | [Cân nặng, huyết áp, nước uống](../reminder-bot/src/test/resources/corpus/features/16-chi-so-suc-khoe.psv) | 1.100 | 46 | 250 | 200 | 221 |
| 17 | [Nhật ký tối](../reminder-bot/src/test/resources/corpus/features/17-nhat-ky.psv) | 1.100 | 46 | 250 | 200 | 215 |
| 18 | [Danh sách đi chợ](../reminder-bot/src/test/resources/corpus/features/18-di-cho.psv) | 1.100 | 51 | 250 | 200 | 216 |
| 19 | [Danh sách chung](../reminder-bot/src/test/resources/corpus/features/19-danh-sach-chung.psv) | 1.100 | 44 | 250 | 200 | 212 |
| 20 | [Nhớ chỗ để đồ](../reminder-bot/src/test/resources/corpus/features/20-nho-cho-de-do.psv) | 1.100 | 39 | 203 | 200 | 222 |
| 21 | [Thẻ ôn bài](../reminder-bot/src/test/resources/corpus/features/21-the-on-bai.psv) | 1.100 | 48 | 250 | 200 | 216 |
| 22 | [Giá vàng, tỷ giá, giá xăng](../reminder-bot/src/test/resources/corpus/features/22-gia-vang-ty-gia.psv) | 1.100 | 45 | 250 | 200 | 213 |
| 23 | [Cảnh báo sắp mưa](../reminder-bot/src/test/resources/corpus/features/23-canh-bao-mua.psv) | 1.100 | 47 | 250 | 200 | 206 |
| 24 | [Tóm tắt đường link](../reminder-bot/src/test/resources/corpus/features/24-tom-tat-link.psv) | 1.100 | 44 | 250 | 200 | 237 |
| 25 | [Soạn tin hộ](../reminder-bot/src/test/resources/corpus/features/25-soan-tin.psv) | 1.100 | 47 | 250 | 200 | 211 |
| 26 | [Bình chọn trong nhóm](../reminder-bot/src/test/resources/corpus/features/26-binh-chon.psv) | 1.100 | 43 | 239 | 200 | 250 |
| 27 | [Quỹ nhóm](../reminder-bot/src/test/resources/corpus/features/27-quy-nhom.psv) | 1.100 | 48 | 250 | 200 | 208 |
| 28 | [Cài web như ứng dụng](../reminder-bot/src/test/resources/corpus/features/28-cai-web.psv) | 1.100 | 49 | 250 | 200 | 226 |
| 29 | [Bot trả lời bằng giọng nói](../reminder-bot/src/test/resources/corpus/features/29-tra-loi-bang-giong-noi.psv) | 1.100 | 47 | 250 | 200 | 214 |
| 30 | [AI cho câu khó](../reminder-bot/src/test/resources/corpus/features/30-ai-cau-kho.psv) | 1.100 | 50 | 250 | 200 | 218 |
| | **Tổng** | **33.000** | **1.402** | **7.354** | **6.000** | **6.561** |

**Ba loại đoạn**

| Loại | Ví dụ | Dạy bot điều gì |
|---|---|---|
| Tự soạn | danh sách đi chợ: đậu phụ, bột giặt, nước mắm >> mua hết rồi >> hết 75 ngàn | Hiểu câu nói tắt nhờ câu trước |
| Câu nối là câu thật | đi chợ nhớ mua nước rửa chén, cà chua >> *bỏ trứng ra khỏi danh sách* | Cách nói của người khác, không phải của người viết quy tắc |
| Chen câu thật vào giữa | cần mua giấy vệ sinh, trái cây >> *Tôi đã ở Paris.* >> thêm nước rửa chén nữa | Không ghi câu tán gẫu, và vẫn nhớ đang nói chuyện gì |

Bộ có cả câu không dấu, viết tắt (ko, dc, mk, hnay) và từ đệm (ê, nha, nghen).

**Dạng file:** `mã|nhóm|nguồn|tập|kiểu gõ|các lượt|việc phải làm`

```
18-0783|Đang đi mua|tự soạn|mở|chuẩn|danh sách đi chợ: đậu phụ, bột giặt, nước mắm >> mua hết rồi >> hết 75 ngàn|EXPENSE_ADD amount=75000
```

Dấu `~` ở đầu lượt là bot hoặc hệ thống báo, ví dụ tới giờ nhắc. `NONE` là không được ghi gì. `ASK` là phải hỏi lại.

## 3. Nguồn trên mạng

**Đã dùng**

| Nguồn | Nội dung | Giấy phép | Dùng cho |
|---|---|---|---|
| [MASSIVE tiếng Việt](https://huggingface.co/datasets/AmazonScience/massive) | Câu ra lệnh cho trợ lý ảo | CC BY 4.0 | Báo thức, lịch, thời tiết, danh sách, tỷ giá, email, âm lượng |
| [Tatoeba](https://tatoeba.org/vi/downloads) | 33.328 câu đời thường | CC BY 2.0 | Câu chen ngang, kể chuyện, tâm trạng |
| [WildChat](https://huggingface.co/datasets/allenai/WildChat-1M) | Người Việt chat thật với AI, nhiều lượt | ODC-BY | "ngắn gọn thôi", "viết cụ thể hơn", câu ngoài phạm vi |
| [SMS tiếng Việt](https://huggingface.co/datasets/trannguyenthaituan/vietnamese_sms_dataset) | Tin OTP, ngân hàng, quảng cáo | CC BY 4.0 | Mã QR, sao kê, ngân hàng |
| [VietMed](https://huggingface.co/datasets/leduckhai/VietMed) | Lời nói thật trong y tế | MIT | Thuốc, chỉ số sức khỏe |

Ghi công đầy đủ ở [NGUON.md](../reminder-bot/src/test/resources/corpus/features/NGUON.md).

**Đã xem nhưng không dùng**

| Nguồn | Vì sao |
|---|---|
| [SEADialogues](https://huggingface.co/datasets/SEACrowd/SEADialogues) | Hội thoại do máy sinh, và bắt phần dùng lại phải cùng giấy phép |
| [Hỏi đáp y khoa](https://huggingface.co/datasets/hungnm/vietnamese-medical-qa) | Là câu hỏi bệnh nhân gửi bác sĩ, nguồn gốc chưa rõ |
| [Aya](https://huggingface.co/datasets/CohereLabs/aya_dataset), [OASST2](https://huggingface.co/datasets/OpenAssistant/oasst2) | Phần lớn là câu đố và bài văn, không giống nhắn cho trợ lý |
| [ViWOZ](https://arxiv.org/abs/2203.07742), OpenSubtitles | Giấy phép chưa rõ |

**Mạng không có sẵn hội thoại cho phần lớn 30 tính năng này.** Mình chưa tìm thấy bộ mở nào về tiền trọ, quỹ nhóm, nhắc uống thuốc hay chỗ để đồ. Vì vậy tình huống chính phải tự soạn, còn câu thật dùng để thử thách bot.

## 4. Điểm xuất phát

Cho bot hiện tại chạy 2.800 đoạn thuộc phần mở của 28 tính năng. Hai tính năng 26 và 27 chỉ diễn ra trong nhóm nên chưa đo.

| | Số câu | Bot ghi nhầm |
|---|---:|---:|
| Câu lẽ ra không được ghi gì | 861 | **80 (9%)** |
| trong đó câu của người thật | 438 | 38 (9%) |

Vài ca như "mã giảm giá SALE50 hết hạn thứ 6" lưu thành ghi chú cũng chấp nhận được, nên con số thật thấp hơn một chút.

**Lỗi thật tìm được, thêm vào bước R0 của refactor**

| Câu | Bot đang làm |
|---|---|
| viết cho tôi 1 đoạn văn 1000 từ tả hồ gươm | **Ghi thu 1.000 đ** |
| phim đó doanh thu 120k | **Ghi thu 120.000 đ** |
| Tin quảng cáo "soan GAMEV5 gui 888... Cuoc 500.000d" | **Ghi chi 500.000 đ** |
| wifi nhà là 88888888 | **Ghi chi 88.888.888 đ**, đáng lẽ là ghi chú |
| mã OTP là 123456 | Lưu thành ghi chú |
| Tôi là một bác sĩ · nói chung là mệt · im lặng là vàng | Lưu thành ghi chú vì có chữ "là" |

Lỗi cuối chiếm nhiều nhất. Câu có dạng "A là B" đang bị coi là thông tin cần nhớ.

## 5. Mỗi tính năng phải nhớ gì và dễ nhầm gì

| Tính năng | Phải nhớ giữa các lượt | Dễ nhầm nhất |
|---|---|---|
| 1 · Nhắc dai | Đang nhắc việc nào, đã nhắc mấy lần | "biết rồi" không phải là "xong rồi" |
| 2 · Thời khóa biểu, ca làm | Môn vừa nói, tuần này hay từ nay về sau | 2-4-6 là thứ, giờ hay số nhà |
| 3 · Nhắc theo thời tiết | Điều kiện đang đặt, nơi ở | Than trời mưa không phải là đặt nhắc |
| 4 · Nối lịch điện thoại | Lịch vừa đặt, máy đang nối | "lịch" là lịch treo tường, lịch sử |
| 5 · Xe cộ | Xe nào, mốc nào | km không phải tiền; 12.000 km không phải 12.000 đ |
| 6 · Đếm giờ tập trung | Phiên đang chạy, hiệp thứ mấy | "25 phút nữa nhắc" là lời nhắc thường |
| 7 · Báo hạn mức và tổng kết tuần | Nhóm chi vừa nói, tuần đang xem | "tối đa 5 người", "hạn nộp báo cáo" |
| 8 · Mã QR chuyển khoản | Người đang đòi, số tiền, tài khoản | Không nhận mật khẩu, OTP; mã cửa là ghi chú |
| 9 · Nhập sao kê ngân hàng | File đang duyệt, dòng thứ mấy | Tin quảng cáo có số tiền không phải giao dịch |
| 10 · Hôm nay tiêu được bao nhiêu | Hạn mức đang tính, từ ngày nào | "hôm nay tiêu hết 50k" là khoản chi |
| 11 · Báo chi bất thường | Nhóm vừa bị báo | "gấp đôi", "bất thường" trong chuyện khác |
| 12 · Ví chung | Đang ở ví nào, ai vừa ghi | "ví dụ", "ví da"; không lộ ví riêng |
| 13 · Tiền trọ | Phòng, tháng, số điện vừa nhập | 1.250 là số điện, không phải tiền |
| 14 · Tự ghi giao dịch ngân hàng | Giao dịch đang chờ duyệt | OTP không được lưu; quảng cáo không phải giao dịch |
| 15 · Theo dõi thuốc | Thuốc nào, cữ nào | Hỏi liều thì mời hỏi bác sĩ; "thuốc lá" |
| 16 · Cân nặng, huyết áp, nước uống | Loại chỉ số, của ai | 65k là tiền, 65kg là cân nặng, 3/1 là tỉ số |
| 17 · Nhật ký tối | Bot vừa hỏi gì, ngày nào | Đang viết nhật ký vẫn ghi được "ăn phở 50k" |
| 18 · Danh sách đi chợ | Danh sách, món vừa thêm, món thứ mấy | "mua trứng 30k", "mua trứng rồi", "nhắc mua trứng" |
| 19 · Danh sách chung | Ai thêm, ai nhận, ai đã mua | Tán gẫu trong nhóm không phải là thêm món |
| 20 · Nhớ chỗ để đồ | Món vừa hỏi, chỗ cũ và chỗ mới | "để mai tính", "để dành", hỏi người ở đâu |
| 21 · Thẻ ôn bài | Thẻ đang hỏi, bộ đang mở | "quên mang ô", "nhớ bạn quá" không phải chấm thẻ |
| 22 · Giá vàng, tỷ giá, giá xăng | Loại giá, số lượng đang đổi | "áo vàng", "giá như", mua vàng là khoản chi |
| 23 · Cảnh báo sắp mưa | Chuyến đi, giờ đi và về | Kể chuyện bị ướt mưa; mua ô là khoản chi |
| 24 · Tóm tắt đường link | Bài đang đọc | Chữ trong trang không phải lệnh của bạn |
| 25 · Soạn tin hộ | Bản nháp, người nhận, giọng văn | "Nam trả 50k rồi" là trả nợ, không phải soạn tin |
| 26 · Bình chọn trong nhóm | Cuộc bình chọn đang mở, ai đã chọn gì | "1 vé dư", "2 đứa mình" không phải phiếu bầu |
| 27 · Quỹ nhóm | Quỹ nào, ai là thủ quỹ | "đóng cửa", "quỹ thời gian"; chỉ thủ quỹ được ghi chi |
| 28 · Cài web như ứng dụng | Máy và trình duyệt đang dùng | "cài báo thức" là lời nhắc |
| 29 · Bot trả lời bằng giọng nói | Đang đọc phần nào | Không đọc to mật khẩu, ghi chú khóa |
| 30 · AI cho câu khó | Bản đề xuất đang chờ bạn đồng ý | Nói chơi, giả sử, kể chuyện phim thì không ghi |

## 6. Cách train từng tính năng

Bot hiểu bằng quy tắc, nên "train" là sửa quy tắc theo nhóm lỗi, không phải huấn luyện mô hình.

1. **Đo trước.** Chạy 1.100 đoạn, ghi số đúng, chưa hiểu, ghi sai.
2. **Viết tính năng** theo cấu trúc `service`, `service/impl`, `constants`. Mẫu câu đặt trong `<Module>PhrasePatterns`.
3. **Sửa theo nhóm lỗi** của phần mở. Không chép nguyên câu vào code. Một quy tắc phải sửa được ít nhất 3 câu khác nhau.
4. **Chấm phần cất riêng.** Chỉ in tổng điểm, không xem câu nào sai.
5. **Chạy chéo** với 29 bộ còn lại. Dạy đi chợ mà làm hỏng khoản chi thì phải sửa ngay.
6. **Thử câu dễ nhầm mới**, ít nhất 30 câu chưa có trong bộ.
7. **Dùng thật một tuần.** Câu bạn bấm "Gửi câu này để dạy bot" được thêm vào bộ, sau khi che tên và số.

**Thứ tự** theo bảy đợt A đến G của [kế hoạch 17](17-KE-HOACH-30-TINH-NANG.md). Trước đợt A, sửa các lỗi ở mục 4.

## 7. Khi nào coi là đạt

| Thước đo | Phần mở | Cất riêng |
|---|---:|---:|
| Ghi sai dữ liệu | 0 | 0 |
| Làm đúng việc | từ 95% | từ 85% |
| Còn nhớ chuyện sau một câu chen ngang | từ 95% | từ 85% |

Thêm hai điều kiện:

- Bộ cũ 1.500 đoạn và 500 câu không được giảm điểm.
- Tính năng về sức khỏe, ngân hàng, ví chung: ghi sai hoặc lộ một lần cũng không cho chạy.

**Thời gian chạy (ước từ lần đo 2.800 đoạn mất một phút):** một tính năng dưới một phút. Cả 33.000 đoạn khoảng 10 phút khi chia ba phần, nên chỉ chạy đủ trước mỗi lần đưa lên VPS.

## 8. Những điều cần biết

- **33.000 đoạn không phải 33.000 tình huống khác nhau.** Có 1.402 tình huống tự soạn, mỗi tình huống ghép với nhiều câu mở đầu, tên, số tiền và cách gõ khác nhau. Đếm riêng câu nói cuối thì có khoảng 19.300 câu khác nhau.
- **Người soạn tình huống cũng là người viết quy tắc**, nên điểm sẽ đẹp hơn thực tế. Phần câu thật và phần cất riêng giúp bớt sai lệch này. Phần cất riêng được chọn theo cả tình huống, để không có bản gần giống nằm bên phần mở.
- **Một số câu thật hơi gượng**, vì MASSIVE được dịch từ tiếng Anh. Nhãn của câu MASSIVE và câu kể chuyện được gán theo nhóm, chưa soát từng câu.
- **Việc phải làm có thể đổi** khi bắt tay vào code. Khi đổi thì sửa trong `frames` rồi tạo lại, không sửa tay file `.psv`.
- **Đã lọc riêng tư:** bỏ câu có tên riêng, số dài, liên kết. Đây là lọc bằng máy, vẫn có thể sót.

## 9. Cần bạn

1. **Soạn giúp 20 câu mỗi tính năng bạn hay dùng**, theo cách bạn hay nhắn. Đây là phần quý nhất vì không ai khác viết được.
2. **Xem thử vài chục đoạn** của 5 tính năng đợt A, chỗ nào thấy bot nên làm khác thì báo mình.

## 10. Tạo lại bộ này

```
cd reminder-bot
node scripts/context-corpus/build.mjs
```

Tình huống nằm ở `scripts/context-corpus/frames`, câu thật đã lọc ở `scripts/context-corpus/real`. Chạy lại luôn ra đúng bộ cũ. Script tự báo lỗi khi có tính năng dưới 1.000 đoạn, đoạn trùng khác đáp án, còn chỗ trống hoặc có số điện thoại.
