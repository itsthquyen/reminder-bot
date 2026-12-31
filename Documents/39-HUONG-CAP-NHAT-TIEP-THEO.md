# 39 · Hướng cập nhật tiếp theo: bot làm trước, bạn chỉ bấm

> Lập ngày 31/12/2026, dựa trên số liệu đếm trên máy chủ tối cùng ngày, mã `4c3e2b7` và vài câu chạy thử với bot.
> Tiếp nối [kế hoạch 37](37-KE-HOACH-TU-DONG-HOAN-TOAN.md), bước 0 đến 3 của kế hoạch đó đã chạy.

## Tình trạng

**Mã của đợt 1, 2, 3 đã viết xong ngày 31/12/2026, cả 12.926 ca kiểm thử đều đạt, chưa đưa lên máy chủ.** Ô có dấu [x] là mã đã xong; dòng “Xong khi” của mỗi đợt phải dùng thật mới biết. Đợt 4 chưa làm.

**Còn chờ bạn**

| Việc | Khi nào |
|---|---|
| Đồng ý đưa bản này lên | Đưa lên thì đợt 1 chạy ngay, không phải cài gì |
| Mở tệp macro trên điện thoại Android thật, hoặc cài Phím tắt trên iPhone | Sau khi bản này chạy. Tệp macro viết theo tệp do MacroDroid xuất ra, **chưa thử trên máy thật** |
| Chạy `sh ops/offsite.sh bat` rồi cất hai khóa | Sau khi bản này chạy |
| Khóa API và hai công tắc `AI_ENABLED`, `NEWS_SUMMARY` | Lúc nào muốn bật đợt 3 |

**Khác với kế hoạch ban đầu**

- **Dịch tin:** viết sẵn cho mọi tin đủ điểm vào bản gom, không đợi tới lúc gửi. Nhờ vậy tin buổi sáng không phải chờ AI. Trần 1.000 tin mỗi tháng, khoảng $0,4 với Haiku.
- **Trước khi gửi câu lạ cho AI, bot xin phép từng người** và nói rõ gửi gì đi đâu.
- **Bật AI không còn kéo theo việc gửi cả sổ ghi chú đi.** Trước đây bật AI là mọi câu hỏi về ghi chú và mọi ảnh đều gửi cho AI. Giờ phần đó có công tắc riêng `AI_NOTES`, mặc định tắt.

## Đọc nhanh

**Nên ngừng thêm tính năng mới, và làm cho những thứ đang dùng tự chạy.** Bot có 129 bảng dữ liệu thì 102 bảng còn trống, nghĩa là phần lớn tính năng chưa ai dùng. Thứ được dùng mỗi ngày là ghi tiền và đọc tin, mà ghi tiền vẫn phải gõ tay từng khoản.

| Đợt | Sau đợt này | Cần bạn |
|---|---|---|
| **1 · Bot làm trước** | Khoản quen bấm một nút là ghi; 7 giờ sáng chỉ còn một tin; bot tự mời bật phần tự động; bot sập thì GitHub gửi email | Không |
| **2 · Cài một lần** | Tiêu tiền là tự vào sổ, không gõ; mỗi đêm có bản sao lưu ở ngoài máy chủ | Khoảng 15 phút, một lần |
| **3 · Hiểu câu lạ, tin tiếng Việt** | Câu bot chưa hiểu thì AI đoán, bạn bấm đúng là nó nhớ; tiêu đề tin nước ngoài có tiếng Việt | Khóa API, ước tính dưới 1 đô la mỗi tháng |
| **4 · Bot tự sửa mình** (thử nghiệm) | Nhắn “góp ý: …”, Claude viết bản sửa, bạn duyệt, 3 giờ sáng tự lên | Nối GitHub với tài khoản Claude |

**Nên bắt đầu từ đợt 1.** Đợt này không phải chờ gì, có một lỗi ghi sai cần sửa ngay, và phần góp ý của nó là nền cho đợt 4.

## Vì sao chọn hướng này

| Đo được | Nghĩa là gì |
|---|---|
| Chủ bot gõ tay 45 khoản trong 14 ngày có ghi, khoảng 3 khoản mỗi ngày | Đây là việc tay nhiều nhất còn lại |
| 18 trong 40 khoản chi có số tiền đã lặp từ 3 lần trở lên, có số tiền gõ tới 9 lần | Có thể thay tới gần nửa số khoản bằng một nút bấm. Mới so số tiền, chưa so tên khoản |
| Chưa ai nối điện thoại hay đặt khoản cố định | Phần tự ghi đã có từ 30/12 nhưng bot không tự giới thiệu |
| Lời chào người mới không nhắc tới phần tự động | Đây là lý do cả ngày 31/12 không có tin nóng: phần này chưa bật mà không ai được báo |
| 9 trong 14 tin AI gửi tối 31/12 chỉ có tiêu đề tiếng Anh. Tin chính trị thì tin nào cũng có báo Việt | Chỉ cần dịch tin AI |
| 3 người dùng có 11 lần bot không hiểu trong 15 ngày | Ít, nên nhờ AI đoán tốn rất ít tiền |

**Chạy thử thấy ba chỗ sai:**

- “ghi như hôm qua” làm khoản vừa ghi **bị dời sang hôm qua mà không hỏi**. Sổ sai mà người dùng khó nhận ra.
- “khoản hay ghi” bị hiểu là xóa khoản vừa ghi. Bot có hỏi lại trước khi xóa.
- “góp ý: nút hoàn tác khó thấy quá” bị hiểu là lệnh hoàn tác, “góp ý: cho thêm giá vàng” thì bot trả lời giá vàng. Hiện chưa có đường nào để góp ý tới chủ bot.

## Đợt 1 · Bot làm trước

**Ghi tiền bằng một nút**
- [x] Sửa ba câu sai ở trên. “Ghi như hôm qua” sẽ hiện các khoản hôm qua để bấm ghi lại, không đụng tới khoản cũ.
- [x] Khoản cùng tên, cùng số tiền từ 3 lần trong 30 ngày thành **khoản quen**. Tối đa 3 khoản nằm sẵn trên bàn phím cuối khung chat, bấm là ghi.
- [x] 21:00, hôm nào chưa ghi khoản nào thì tin nhắc ghi sổ kèm luôn các nút đó.
- [x] Bấm trùng trong ngày thì vẫn hỏi như khi gõ tay. Khi đã nối ngân hàng thì ghép với giao dịch thật, không ghi hai lần.

**Một tin buổi sáng**
- [x] Ai đã bật tin nóng thì hiện 7 giờ sáng nhận hai tin riêng, tin nào cũng có mục tin nóng. Gộp thành một: việc hôm nay, thời tiết, giá vàng, rồi tin nóng.
- [x] Ai chưa bật tin nóng thì bản tóm tắt giữ như cũ.

**Bot tự mời**
- [x] Ghi được khoản đầu tiên hoặc đặt được lời nhắc đầu tiên thì bot mời một lần: Bật hết, Chọn từng mục, Không cần. Gộp với lời mời sau 7 ngày đang có để không mời hai lần.
- [x] Người dùng cũ chỉ được mời khi họ nhắn bot lần tới. Bot không nhắn cho người đang im lặng.
- [x] Người mới nhắn thẳng một câu mà không bấm Start hiện nhận bản hướng dẫn dài 56 dòng. Ít gặp trên Telegram, nhưng nên rút còn vài dòng và nút Hướng dẫn.

**Canh bot từ bên ngoài**
- [x] Cứ 15 phút GitHub gọi thử địa chỉ kiểm tra của bot. Gọi 3 lần không được thì GitHub gửi email cho bạn. Cách này thay cho Healthchecks.io nên không cần thêm tài khoản.
- [ ] Thử thật bằng một lần cố ý cho hỏng, để chắc là email tới. Không thấy thì bật email cho Actions trong cài đặt thông báo GitHub của bạn.

GitHub có thể chạy trễ hoặc bỏ lượt khi đông, và tự tắt lịch nếu kho mã 60 ngày không có gì mới. Vì vậy đây là lớp canh thứ hai. Lớp chính vẫn là máy chủ tự kiểm tra mỗi phút.

**Góp ý ngay trong chat**
- [x] “góp ý: …” và “báo lỗi: …” được chuyển tới chủ bot, tên người và số được che trước khi gửi.

**Xong khi:** một tuần dùng thật có ít nhất một phần ba số khoản được ghi bằng nút, 7 giờ sáng chỉ có một tin, và email báo hỏng đã tới một lần.

## Đợt 2 · Cài một lần

**Điện thoại tự chuyển tin ngân hàng**
- [x] Mã nhận tin và tự ghi đã có, còn thiếu bước cài trên máy bạn. Mình làm thêm một trang mở ngay trên điện thoại: từng bước một, có nút chép, và dòng “đã nhận tin lúc …” để biết cài đúng chưa.
- [x] Android: bot gửi tệp macro đã điền sẵn địa chỉ và 18 ngân hàng, nhập vào MacroDroid là dùng. **Còn phải thử trên máy thật.**
- [ ] Xem kỹ khoảng 10 tin đầu, sửa cách đọc nếu ngân hàng của bạn viết khác mẫu.

**Bản sao lưu ngoài máy chủ**
- [x] Một lệnh `sh ops/offsite.sh bat` tạo mật khẩu mà không hiện ra và gửi thử một bản. Bạn chạy `xem-khoa` để cất mật khẩu cùng khóa mã hóa ghi chú. Mất một trong hai thì bản sao lưu không mở được.
- [x] Từ đó 2:30 mỗi đêm, tệp đã mã hóa tự gửi vào chat của bạn với bot. Hiện mỗi bản khoảng 1 MB.
- [x] Lần nào gửi xong máy chủ cũng tải tệp về và so từng byte. Việc khôi phục thử thì đã làm sẵn mỗi ngày, trước khi mã hóa.

**Xong khi:** một tuần không có khoản nào ghi hai lần hoặc sai số tiền, và một bản sao lưu lấy từ chat đã khôi phục được.

## Đợt 3 · Hiểu câu lạ, tin tiếng Việt

- [x] **Câu lạ:** AI đề xuất “có phải bạn muốn …”, bạn bấm Đúng thì bot làm và nhớ luôn. Lần sau câu cùng kiểu, dù tên khác hay số khác, cũng không cần hỏi AI nữa. Tên người, số dài và đường dẫn được che trước khi gửi đi.
- [x] **Tin nước ngoài:** tiêu đề và một hai câu tóm tắt bằng tiếng Việt cho tin chưa có báo Việt nào đưa. Con số nào không có trong bài gốc thì bỏ phần đó, và luôn ghi rõ là do AI viết.
- [x] Mỗi việc chọn model riêng: `AI_MODEL` cho câu lạ, `NEWS_SUMMARY_MODEL` cho tin.
- [x] Trần mỗi tháng cho từng việc: 200 câu lạ, 1.000 tin. Chạm trần thì bot quay về cách cũ, không báo lỗi.

| Việc | Số lượng ước tính mỗi tháng | Claude Haiku 5.5 | Claude Opus 5.6 |
|---|---|---|---|
| Dịch tin nước ngoài | tối đa 1.000 tin | khoảng $0,4 | khoảng $14 |
| Đoán câu lạ | 25 câu | dưới $0,1 | khoảng $0,3 |

**Đề xuất:** Haiku cho tin, Opus cho câu lạ, tổng khoảng $0,7 mỗi tháng. Đây là ước tính, giả sử mỗi lần gửi đi khoảng 500 token và nhận về 600 token. Số thật xem lại sau một tuần chạy. Claude Opus 5.6 đòi hãng giữ dữ liệu 30 ngày; không muốn vậy thì đổi `AI_MODEL` sang `claude-opus-5-5`, cùng giá.

**Xong khi:** trong các câu bot chưa hiểu, hơn một nửa được giải quyết bằng một lần bấm, và chi phí thật nằm dưới trần.

## Đợt 4 · Bot tự sửa mình, thử nghiệm

```
Bạn nhắn “góp ý: …”
        ↓
Bot che thông tin riêng rồi giao cho tác vụ Claude Code trên đám mây
        ↓
Claude viết bản sửa trên nhánh riêng, GitHub chạy toàn bộ kiểm thử
        ↓
Bot nhắn bạn: đã sửa gì, kiểm thử đạt chưa, đường dẫn để xem
        ↓
Bạn bấm duyệt trên GitHub  →  3 giờ sáng máy chủ tự lên bản mới
```

- [ ] Chỉ góp ý của chủ bot mới khởi động việc này. Góp ý của người khác được chuyển tới bạn trước.
- [ ] Claude không tự đưa mã vào nhánh `main`. Bật bảo vệ nhánh `main` trên GitHub để chắc điều đó.
- [ ] Kho mã đang công khai, nên góp ý gốc không được đưa lên GitHub.

**Rủi ro:** tính năng chạy Claude theo lịch hoặc theo lệnh trên đám mây đang ở dạng xem trước, cách hoạt động có thể đổi. Mỗi lần chạy tính vào hạn mức gói Claude của bạn.

**Xong khi:** ba góp ý thật đi trọn từ chat tới bản đang chạy, và bạn chỉ phải đọc rồi bấm duyệt.

## Chưa nên làm lúc này

- **Thêm tính năng mới:** 102 bảng còn trống. Nên đợi có người hỏi tới.
- **Đọc giọng nói trên máy chủ:** máy có 2 GB bộ nhớ, còn trống khoảng 760 MB. Muốn làm thì phải nâng máy.
- **Lịch Google hai chiều, Zalo Bot:** cần đăng ký và xét duyệt, chưa ai cần.
- **Bot tự duyệt mã, tự chuyển tiền:** không làm.

## Nguồn

- GitHub: [ai nhận email khi việc chạy theo lịch bị hỏng](https://docs.github.com/en/actions/concepts/workflows-and-actions/notifications-for-workflow-runs), [chạy theo lịch: tối thiểu 5 phút, có thể trễ, tự tắt sau 60 ngày](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows).
- Claude Code: [tác vụ chạy trên đám mây theo lịch, theo lệnh hoặc theo GitHub](https://code.claude.com/docs/en/routines), [địa chỉ để bot giao việc](https://platform.claude.com/docs/en/api/claude-code/routines-fire).
- Giá model: [bảng giá của Anthropic](https://platform.claude.com/docs/en/about-claude/pricing), xem ngày 31/12/2026. Mỗi triệu token gửi đi và nhận về: Haiku 5.5 là $0,1 và $0,5; Opus 5.6 là $4 và $20.
- Số liệu dùng thật: đếm trên máy chủ lúc 21:22 ngày 31/12/2026. Chỉ đếm số dòng, số tiền trùng và ngôn ngữ tiêu đề tin, không đọc tên khoản chi hay nội dung tin nhắn.
