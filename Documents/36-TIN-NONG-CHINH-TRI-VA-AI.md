# 36 · Tin nóng chính trị và AI, tự động 24/24

> Viết ngày 30/12/2026. Đã đưa lên máy chủ tối 30/12/2026, bản sửa chạy từ 19:30 ngày 31/12/2026. Ai nhắn “bật tin hot” thì mới nhận. Phần này mở rộng từ [kế hoạch 35](35-KE-HOACH-THEO-DOI-TIN-AI.md), vốn chỉ có tin AI.

## Dùng thế nào

Nhắn bot một lần: **`bật tin hot`**, hoặc `bật tự động` để mở cả tổng kết tuần, tháng. **Chưa nhắn thì bot không đọc báo và không gửi gì.** Từ đó bot tự làm, không cần hỏi lại.

- **Vài phút sau khi bật:** bot gửi ngay một bản tin nóng 24 giờ qua, để bạn thấy là đang chạy.
- **Tin lớn: báo ngay,** kèm vài dòng giới thiệu của báo và tên các báo cùng đưa.
- **Tin còn lại: gom vào 7:00, 12:00 và 20:00,** mỗi chủ đề tối đa 8 tin. Bấm **📋 Xem thêm** để đọc tiếp.
- **Bản sáng đi chung với tin buổi sáng:** việc hôm nay, thời tiết, giá vàng rồi tới tin nóng, mỗi chủ đề 5 tin. Bạn đặt giờ tin sáng từ 5:00 tới 8:30 thì tin nóng đi theo giờ đó; tắt tin sáng thì bản gom vẫn gửi riêng lúc 7:00.
- **Ban đêm từ 22:00 tới 7:00:** bot giữ tin lại, sáng mới gửi. Bạn đã đặt giờ yên lặng riêng thì theo giờ đó.
- **Tin lớn dần lên:** mới là một dòng trong bản gom sáng, tới trưa có thêm nhiều báo đưa thì bot vẫn báo ngay.

| Nhắn cho bot | Kết quả |
|---|---|
| `bật tin hot` / `tắt tin hot` | Bật, tắt cả hai chủ đề |
| `bật tin chính trị`, `tắt tin AI` | Bật, tắt riêng một chủ đề |
| `tin hot`, `tin chính trị hôm nay`, `tin AI hôm nay` | Xem ngay tin đáng chú ý trong 24 giờ |
| `xem thêm tin hot` | Các tin tiếp theo, giống nút Xem thêm |
| `theo dõi thêm Biển Đông` | Tin nào nhắc tới từ này cũng báo ngay. Bỏ bằng `bỏ theo dõi Biển Đông` |
| `tin chính trị tất cả` / `tin chính trị chỉ tin lớn` | Đổi mức báo ngay |
| `tin hot ban đêm vẫn báo` | Báo cả ban đêm |
| `tin AI báo cả sự cố` | Báo khi dịch vụ OpenAI, Anthropic trục trặc |
| `tin hot trạng thái` | Xem lựa chọn của bạn và nguồn nào đang hỏng |
| `sao tin này báo ngay` | Bot nói điểm và lý do |
| `sao không thấy tin AI` | Chưa bật thì bot nói cách bật, kèm nút **📡 Bật ngay** |

Dưới mỗi tin báo ngay có hai nút: **👎 Bớt loại này** (bấm ba lần cho cùng một kiểu tin thì bot thôi báo ngay kiểu đó) và **🔖 Lưu lại** (lưu vào ghi chú).

Ai chưa bật thì `tin hot`, `tin chính trị` vẫn trả lời như trước.

## Thế nào là tin lớn

Từ **5 điểm** thì báo ngay. Mọi quy tắc đều nói được lý do, không dùng AI để quyết định.

**Chính trị**, thước đo chính là bao nhiêu báo cùng đưa trong 6 giờ:

| Dấu hiệu | Điểm |
|---|---:|
| Tin chính trị | 1 |
| 2 báo / 3 báo / từ 5 báo cùng đưa | +2 / +3 / +5 |
| Việc vừa xảy ra: tấn công, ngừng bắn, đảo chính, từ chức, kỷ luật, khởi tố, đắc cử, qua đời, cắt quan hệ, tình trạng khẩn cấp | +2 |
| Việc vừa xảy ra nhưng nhiều vụ nhỏ: biểu tình, trừng phạt, thuế quan, luật mới, lệnh cấm | +1 |
| Hội nghị, thăm hỏi, kỷ niệm | −4 |
| Phân tích, hỏi đáp, điểm tin | −4 |

- **Không cộng trừ điểm theo tên người, đảng hay nước nào.** Bot chỉ nhìn loại sự việc và số báo.
- “Lên án vụ tấn công”, “họp về vụ tấn công” là phản ứng, không được tính là việc vừa xảy ra.
- Đã báo một điểm nóng thì trong 24 giờ, diễn biến tiếp để dành cho bản gom, trừ khi có việc mới đáng kể ở đó.

**AI**, đo số báo trong 12 giờ, vì tin thường ra ban đêm giờ Việt Nam rồi sáng và trưa hôm sau báo Việt mới viết lại:

| Dấu hiệu | Điểm |
|---|---:|
| Trang chính thức của hãng | +3 |
| Ra mắt model hoặc sản phẩm | +3 |
| Kiện tụng, bị tố, thâu tóm, rò rỉ, luật, lệnh cấm | +2 |
| Có tên hãng hoặc model lớn | +1 |
| 2 báo / 3 báo / từ 5 báo cùng đưa | +2 / +4 / +5 |
| Bài hướng dẫn | −4 |
| Hãng lớn có model mới trên OpenRouter | 5 |

- **Ba báo cùng nói về một hãng lớn là đủ báo ngay.**
- **Hai hãng ít khi đi cùng nhau** mà cùng có mặt trong hai bài trong một ngày, ví dụ SpaceX và Anthropic, thì bot coi là một chuyện dù mỗi báo viết một kiểu, một thứ tiếng.

**Chống làm phiền:** mỗi chủ đề tối đa 2 tin mỗi giờ và 6 tin mỗi ngày. Từ khóa riêng tối đa 6 tin mỗi giờ và 30 tin mỗi ngày. Phần vượt vào bản gom.

## Nguồn

Đã gọi thử thật từ máy chủ và từ mạng ở Việt Nam ngày 30/12/2026.

| Chủ đề | Nguồn |
|---|---|
| **Chính trị**, 17 nguồn của 14 báo | VnExpress, Dân trí, Tuổi Trẻ, Thanh Niên, VietNamNet, VOV, VietnamPlus, Nhân Dân; Al Jazeera, France 24, DW, CNA, New York Times, Wall Street Journal |
| **AI**, 32 nguồn | OpenAI, Anthropic, Google DeepMind, Google AI, Qwen, Mistral, xAI, Meta AI, Hugging Face, NVIDIA, Microsoft; model mới trên OpenRouter; TechCrunch, The Verge, Ars Technica, Wired, The Decoder, MIT Technology Review, Hacker News; mục công nghệ của 11 báo Việt; trang sự cố của OpenAI và Anthropic |

**Không dùng được:** BBC (nhà mạng ở Việt Nam chặn), Guardian và NPR (từ chối máy chủ), Báo Chính phủ (địa chỉ RSS đã bỏ), Lao Động (RSS trống). X (Twitter) chưa làm.

**Một nguồn hỏng không ảnh hưởng nguồn khác.** Hỏng quá 24 giờ, hoặc báo im quá 7 ngày, thì bot nhắn cho chủ bot.

## Nhanh tới đâu

Bot hỏi các báo 5 phút một lần, trang của hãng AI lớn 3 phút một lần. Phần còn lại tùy báo đưa bài lên danh sách nhanh hay chậm. Đo tối 30/12/2026:

| Báo | Bài mới nhất cách lúc đo |
|---|---|
| VietnamPlus, Nhân Dân, Thanh Niên | 0–1 phút |
| VOV, VietNamNet | 4–5 phút |
| Dân trí, Tuổi Trẻ | 9–10 phút |
| VnExpress | 60 phút, vì RSS của báo này tự cập nhật chậm |

RSS của Dân trí, Tuổi Trẻ, VietNamNet và VOV có lúc đứng yên cả giờ, nên bot đọc sơ đồ tin mới mà các báo làm riêng cho máy tìm kiếm.

## Chạy thử lại 60 giờ tin thật

Mình cho mã của bot đọc lại tin từ sáng 28/12 tới chiều 30/12/2026. Bot sẽ báo ngay 6 tin, và gửi 7 bản gom:

| Lúc báo | Tin | Bài đầu tiên |
|---|---|---|
| 28/12 15:39 | Mỹ tập kích vào Cuba | 14:43 |
| 28/12 22:04 | Cuba cắt đứt quan hệ ngoại giao với Mỹ | 21:43 |
| 30/12 07:49 | Họp khẩn ở Hội đồng Bảo an về vụ không kích Cuba | 06:26 |
| 30/12 08:09 | Nga không kích Kiev trước giờ ngừng bắn | 07:23 |
| 30/12 15:09 | Qwen ra mắt Qwen-Image-3.5 | 15:00 |
| 30/12 17:34 | Ủy ban Kiểm tra Trung ương kỷ luật cán bộ | 17:16 |

Lần chạy này chưa có bài của báo nước ngoài trong ngày 28/12, vì danh sách của họ chỉ giữ khoảng một ngày. Chạy thật thì vụ Cuba có thể được báo sớm hơn.

## Vì sao ngày 31/12/2026 không có tin nào

Cả ngày 31/12 chủ bot không nhận được tin nóng. Kiểm tra trên máy chủ cho thấy **chưa ai nhắn “bật tin hot”**, nên bot chưa đọc nguồn nào. Khi soát lại bằng tin thật của ngày đó còn thấy năm chỗ phải sửa:

| Chỗ hụt | Đã sửa |
|---|---|
| Lần đầu bật, bot chỉ ghi nhớ bài đang có rồi im tới khi có bài mới. Chạy thử trên máy chủ: 8 phút sau khi bật vẫn chưa có gì để gửi | Gửi ngay bản tin 24 giờ qua |
| Hỏi bot “sao không thấy tin AI”, hay nhắn “gửi tin AI mỗi ngày cho tôi” thì bot không hiểu | Hiểu, và có nút bật ngay |
| Ai chưa đặt giờ yên lặng thì tin lớn lúc 2 giờ sáng vẫn kêu | Mặc định giữ từ 22:00 tới 7:00 |
| Tin đã là một dòng trong bản gom thì sau đó có thêm bảy báo đưa cũng không báo nữa | Lớn lên sau bản gom thì vẫn báo |
| Một chuyện AI mỗi báo viết một kiểu nên bị đếm thành nhiều chuyện lẻ | Nhận ra qua cặp hãng, thêm loại “bị tố, bị cáo buộc”, đếm trong 12 giờ |

Chạy lại tin thật bằng mã đã sửa, tin AI báo ngay trong ba ngày:

| Lúc báo | Tin | Mã cũ |
|---|---|---|
| 30/12 10:39 | Google bị đánh cắp mã của hai mô hình Gemini | không báo |
| 30/12 15:09 | Qwen ra mắt Qwen-Image-3.5 | có báo |
| 31/12 07:16 | SpaceX bị cáo buộc dùng Claude để huấn luyện Grok | không báo |

Bản sửa chạy trên máy chủ từ 19:30 ngày 31/12: đọc được cả 49 nguồn, bản tin đầu tiên tới Telegram 30 giây sau khi bật.

Không có hai chuyện nào bị gộp nhầm. Tin chính trị tăng lên nhiều nhất 3 tin báo ngay một ngày.

## Giới hạn

- **Bot so chữ trong tiêu đề,** không hiểu nội dung. Hai báo dùng chữ quá khác nhau thì một chuyện có thể hiện thành hai dòng.
- **Vài tin AI hai ngày này vẫn thành nhiều dòng,** như vụ Giám đốc AI của Meta xin lỗi và vụ ứng dụng Claude quét máy người dùng, vì tiêu đề không có điểm chung nào ngoài tên hãng.
- **Tin lớn chỉ có một báo đưa** thì chờ báo thứ hai mới báo ngay. Trang chính thức của hãng AI không phải chờ.
- **Tiêu đề báo nước ngoài giữ nguyên tiếng Anh** cho tới khi chủ bot bật phần AI ở dưới.
- **Chưa kiểm tra:** chạy lâu ngày trên máy chủ. Nên xem lại mức điểm sau khoảng một tuần dùng thật.

## Tiêu đề tiếng Việt cho báo nước ngoài

Đang tắt. Bật bằng ba dòng trong `.env` rồi tạo lại container app: `AI_ENABLED=true`, `ANTHROPIC_API_KEY=…`, `NEWS_SUMMARY=true`.

- **Tin nào được viết lại:** tin đủ điểm vào bản gom mà chưa có báo Việt nào đưa. Tin lớn viết ngay để còn báo; tin thường đợi 15 phút xem có báo Việt đưa không.
- **Không bịa số:** con số nào không có trong bài gốc thì bỏ phần đó. Dưới tin luôn ghi rõ là do AI viết.
- **Chi phí:** dùng Claude Haiku 5.5 (`NEWS_SUMMARY_MODEL`), tối đa 1.000 tin mỗi tháng (`NEWS_SUMMARY_MONTHLY_LIMIT`), ước tính không quá $0,4 mỗi tháng. Hết lượt hoặc AI hỏng thì tin vẫn gửi với tiêu đề gốc.
- **Gửi gì đi:** chỉ tiêu đề và đoạn giới thiệu của bài báo, không có gì của người dùng.

## Cho người sửa mã

- Gói `newswatch`. Thêm nguồn ở `NewsSource`, thêm loại sự việc ở `NewsEvent`, thêm tên nước và tổ chức ở `src/main/resources/news/entities.tsv`, mức điểm ở `NewsWatchConstants`.
- `NewsDigestService` lo bản gom, `MorningNewsImpl` đưa bản sáng vào tin buổi sáng, `NewsSummarizer` viết tiếng Việt.
- `TitleIndex` gộp bài cùng chuyện, `NewsScorer` chấm điểm, `NewsPicker` chọn tin cho bản gom, `LeadArticle` chọn bài đại diện.
- Bảng `news_*` tạo ở `V47__news_watch.sql`.
- Xem các nguồn còn đọc được không: `mvn test -Dtest=NewsWatchLiveTest -Dnews.live=2`.
- Chạy lại tin đã ghi: `mvn test -Dtest=NewsReplayTest -Dnews.replay=<thư mục>`. Kết quả nằm ở `ket-qua.txt` trong thư mục đó.
