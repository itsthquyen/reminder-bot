# 06 · Kế hoạch "train" ngữ cảnh cho bot Telegram

> **Đã thay bằng [kế hoạch 13](13-KE-HOACH-TRAIN-TOAN-BO.md) ngày 22/12/2026.** Giữ lại để tham khảo, một số lỗ hổng nêu ở đây đã được vá.

Ngày lập: 17/12/2026. Bổ sung cho [kế hoạch 04](04-KE-HOACH-NANG-CAP-NGU-CANH.md) (cách nhớ ngữ cảnh) và [bộ ca 05](05-CA-KIEM-THU-NGU-CANH.md). File này chỉ nói về việc **làm cho bot hiểu được nhiều cách nói hơn**.

## 1. "Train" ở đây nghĩa là gì

Bot hiểu tin nhắn bằng quy tắc Java. Claude (khi `AI_ENABLED=true`) dùng để trả lời câu hỏi và đọc ảnh. Vì vậy "train" là bốn việc:

1. Gom các cách người Việt thật sự nhắn.
2. Gắn nhãn: câu đó muốn gì, số tiền, người, thời gian.
3. Chạy qua bot, xem câu nào sai, sửa quy tắc hoặc từ điển.
4. Giữ câu đó làm test để lần sau không hỏng lại.

Chưa nên huấn luyện mô hình riêng: chưa có dữ liệu thật để huấn luyện hay đo, và sổ tiền cần kết quả đoán trước được.

## 2. Lỗ hổng thấy khi đọc mã (chưa chạy thử để xác nhận)

| Câu | Nguy cơ | Chỗ trong mã |
|---|---|---|
| "hok ăn sáng 35k", "hông trả đâu", "khum mua" | Bộ lọc phủ định có `khong, ko, k, chua, chang`, không có `hok, hông, hong, khum, hem`. Có thể ghi nhầm khoản chưa xảy ra. | `spending/MoneyIntent.java`, mẫu `NEGATIVE` |
| "2 củ", "5 lít", "3 xị", "1 chai" | Mẫu đọc tiền không có các đơn vị này. `lit`, `chai` đang được hiểu là số lượng món. | `spending/SpendingText.java`, `MONEY`, `COUNT` |
| "1tr rưỡi", "2 trăm rưỡi" | Không thấy trong mẫu đọc tiền. | `SpendingText.java` |

Đây là việc làm đầu tiên vì lỗi ghi sai tiền khó nhận ra nhất.

## 3. Nguồn trên mạng và cách dùng

| Nguồn | Lấy được gì | Lưu ý |
|---|---|---|
| [MASSIVE (Amazon)](https://huggingface.co/datasets/AmazonScience/massive) | Có `vi-VN`, câu lệnh cho trợ lý ảo (báo thức, lịch...). Nguồn chính cho phần nhắc việc. | CC BY 4.0, phải ghi nguồn. |
| [PhoATIS](https://github.com/VinAIResearch/JointIDSF) | Cách chia nhãn ý định và trường. | Chủ đề chuyến bay, ít dùng trực tiếp. Xem giấy phép trước khi chép dữ liệu. |
| [ViLexNorm](https://github.com/ngxtnhi/ViLexNorm) | 10.467 cặp câu viết tắt, teencode và câu chuẩn. | CC BY-NC-SA 4.0: **không dùng trong bản bán**. Chỉ tham khảo kiểu viết. |
| [Todoist: ngày giờ tự nhiên](https://todoist.com/help/articles/205325931) | Các kiểu nói ngày, lặp lại, dời lịch. | Tiếng Anh, chuyển ý sang tiếng Việt. |
| [Rolly: ghi chi tiêu bằng tin nhắn](https://rollyapp.ai/vi/blog/app-ghi-chi-tieu-bang-tin-nhan) | Kiểu nhập ngắn "bún bò 50k". | Trang quảng cáo sản phẩm. |
| [expense-bot trên GitHub](https://github.com/renzrollon/expense-bot) | Cách hoàn tác, sửa danh mục trong bot Telegram. | Đọc ý tưởng, không chép mã. |
| [Rasa: sửa hướng hội thoại](https://rasa.com/docs/rasa-pro/nlu-based-assistants/glossary), [CDD](https://legacy-docs-oss.rasa.com/docs/rasa/conversation-driven-development/) | Xử lý đổi chủ đề, sửa lời, từ chối trả lời; vòng xem lại rồi gắn nhãn rồi test. | Tài liệu CDD là bản cũ. |
| [Wiktionary: cành](https://en.wiktionary.org/wiki/c%C3%A0nh) và các mục liên quan | Nghĩa tiếng lóng tiền. | Một số từ có hai nghĩa, xem mục 4. |

**Về đoạn chat trên mạng:** không cào tin nhắn của người thật từ nhóm, diễn đàn hay ảnh chụp màn hình. Chúng thường chứa tên, số điện thoại, nợ nần, và người viết không đồng ý cho dùng. Thay vào đó, học **kiểu viết** từ các bộ công khai ở trên rồi tự viết câu mới với tên và số giả.

## 4. Quy ước tiếng lóng đề xuất

| Từ | Đề xuất |
|---|---|
| k, nghìn, ngàn | × 1.000 |
| tr, triệu, củ | × 1.000.000 |
| chai | Chỉ hiểu là triệu khi không có tên món đi kèm ("trả Nam 2 chai"). "2 chai nước" vẫn là số lượng. |
| lít | Có nguồn ghi 100 nghìn hoặc 1 triệu. **Hỏi lại**, trừ khi người dùng đã dạy. "2 lít xăng" là số lượng. |
| xị | Có nguồn ghi 10 nghìn hoặc 100 nghìn. **Hỏi lại.** |
| rưỡi | Cộng nửa đơn vị đứng trước: 1tr rưỡi = 1.500.000 |
| hok, hông, hong, khum, hem | Phủ định, giống "không". Cẩn thận tên riêng "Hồng": so trên chữ có dấu trước khi bỏ dấu. |

## 5. Bộ câu huấn luyện

Lưu ở `reminder-bot/src/test/resources/corpus/*.jsonl`, mỗi dòng một câu:

```json
{"id":"m-001","turns":["hok ăn sáng 35k"],"intent":"khong_ghi","slots":{},"writes":0}
{"id":"m-002","turns":["trả Nam 2 củ","ừ đã trả rồi"],"intent":"tra_no","slots":{"nguoi":"Nam","tien":2000000},"writes":1}
```

Mục tiêu đợt đầu khoảng 600 câu:

| Nhóm | Số câu | Ví dụ |
|---|---:|---|
| Thu chi, nợ | 200 | "nay đổ xăng 50", "lương về r 12 củ" |
| Nhắc việc, lịch | 150 | "tí nữa nhắc t", "dời qua mốt" |
| Câu nối, sửa lời | 100 | "à nhầm 45 thôi", "cái hồi nãy á", "thế hôm qua?" |
| Không được ghi | 100 | hỏi, phủ định, dự định, giả sử |
| Ghi chú, hỏi đáp | 50 | "pass wifi nhà là...", "cccd t để đâu" |

Mỗi ý phải có biến thể: có dấu, không dấu, viết tắt, lỗi gõ, giọng Bắc/Trung/Nam ("mốt", "bữa", "hổng"). Để riêng 20% không nhìn đến khi sửa quy tắc, dùng để đo thật.

`ConversationMatrixTest` hiện sinh 300 hội thoại tổng hợp; bộ mới bổ sung cho nó bằng câu viết theo kiểu người thật.

## 6. Các giai đoạn

| GĐ | Việc | Xong khi |
|---|---|---|
| 0 · Đo | Viết 150 câu đầu, gồm các câu ở mục 2. Viết test đọc file JSONL và in bảng đúng/sai theo nhóm. | Có tỷ lệ đúng ban đầu và danh sách câu sai. |
| 1 · Vá tiền và phủ định | Sửa mục 2 theo quy ước mục 4. | Không còn câu phủ định nào bị ghi; test cũ vẫn đạt. |
| 2 · Viết tắt | Gom từ điển viết tắt vào một chỗ, mở rộng từ `ChatLanguage.java`. | Câu không dấu và viết tắt đúng ngang câu chuẩn. |
| 3 · Mở rộng bộ câu | Đủ 600 câu, lấy ý từ MASSIVE, Todoist, các bot chi tiêu. | Đúng ≥ 95% trên tập để riêng, 0 lần ghi sai tiền. |
| 4 · AI đỡ câu khó (tùy chọn) | Quy tắc không hiểu thì hỏi Claude, kèm 10–20 câu mẫu trong prompt, trả về ý định và trường. | Bot luôn cho xem trước, người dùng đồng ý mới ghi. Đo được là tốt hơn khi tắt AI. |
| 5 · Học từ người dùng | Khi bot không hiểu, ghi lại loại lỗi; người dùng dạy bằng `/hoc`. Muốn giữ nguyên câu để cải thiện thì phải xin phép riêng. | Mỗi tuần có danh sách lỗi mới, mỗi lỗi sửa xong thành một test. |

## 7. Quy tắc an toàn

- Không chắc số tiền hoặc chiều tiền thì hỏi lại, không đoán.
- Không đưa tin nhắn thật, tên, số nợ vào bộ câu hay vào git.
- Trước khi gửi bất cứ gì cho AI: lọc mật khẩu, PIN, OTP, số tài khoản.
- Mỗi lần thêm từ lóng, thêm cả câu đối chứng ("2 chai nước", "chị Hồng trả 50k") để không bắt nhầm.

## 8. Cần bạn quyết

1. "lít" và "xị" trong nhóm bạn dùng nghĩa bao nhiêu? Nếu không chốt, bot sẽ hỏi lại.
2. "đổ xăng 50" (không đơn vị) hiểu là 50.000 đ luôn hay hỏi lại?
3. Bản sau này có bán không? Nếu có, loại hẳn dữ liệu phi thương mại như ViLexNorm.
