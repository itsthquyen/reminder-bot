# 35 · Kế hoạch theo dõi tin AI 24/24

> Lập ngày 30/12/2026. Các nguồn dưới đây đã được gọi thử thật từ máy chủ của bot trong ngày này.

> **Đã mở rộng:** bot theo dõi cả tin chính trị, bản gom có thêm buổi 7:00, và một câu “bật tin hot” bật cả hai. Cách dùng, nguồn và cách chấm điểm hiện nay nằm ở [tài liệu 36](36-TIN-NONG-CHINH-TRI-VA-AI.md). Phần dưới là kế hoạch ban đầu cho tin AI.

## Tình trạng (30/12/2026)

**Đợt 1, 3 và 4 đã viết xong mã. Chưa đưa lên máy chủ, chưa gửi tin thật nào.** Đợt 2 cần bot chạy thật 7 ngày để chỉnh theo phản hồi của bạn.

Khác với thiết kế ban đầu:
- **Tin đã gửi không được sửa lại** khi có thêm nguồn. Bot chỉ cộng nguồn vào điểm, không gửi lần nữa.
- **Không có nút “Đọc bài gốc”**, đường dẫn nằm ngay trong tin, bấm được trên mọi kênh.
- **Hugging Face và NVIDIA bị hạ mức.** Hai blog này chủ yếu đăng bài kỹ thuật, nên chỉ bài ra mắt có tên hãng hoặc model lớn trong tiêu đề mới báo ngay.
- **Mistral và xAI đọc bằng sơ đồ trang, Qwen có RSS**, chắc hơn dò giao diện như dự kiến. Chỉ Meta AI còn phải dò liên kết.
- **Hacker News** đọc qua API tìm kiếm, vì địa chỉ RSS dự kiến hay treo.
- **Nguồn im** phải quá 30 ngày mới báo chủ bot, không phải 14, vì vài hãng nghỉ lễ dài.
- **Bài của Meta AI** không có ngày trong danh sách, nên bot mở trang bài để lấy ngày. Bài cũ được đưa lại lên đầu trang thì không báo.
- **AI không chấm lại điểm**, chỉ viết tóm tắt. Tóm tắt có con số lạ thì bị bỏ, bot dùng tiêu đề gốc.

**Chấm thử tin thật 14 ngày qua:** cả 21 nguồn đều đọc được. Không tính Meta, có 5 bài ra mắt và 7 model mới đạt mức báo ngay, vài cái là cùng một chuyện nên số tin thật ít hơn.

## Đọc nhanh

**Làm được, và nên làm ngay trong bot đang chạy.** Máy chủ đã bật 24/24, bot đã biết đọc RSS và tự nhắn cho bạn. Không cần thuê thêm dịch vụ.

- **“Ngay lập tức” nghĩa là khoảng 1 đến 5 phút** sau khi trang gốc đăng. Bot phải đi hỏi từng trang, không trang nào ở đây tự báo cho bot.
- **Tin lớn báo ngay, tin thường gom lại.** Mười nguồn đếm được có khoảng 24 tin trong 24 giờ, nhiều tin trùng chuyện. Báo hết từng tin thì vài ngày là bạn tắt thông báo.
- **Bản đầu không tốn phí.** Muốn tóm tắt tiếng Việt và chấm độ quan trọng tốt hơn thì bật AI sau, ước tính dưới $1 mỗi tháng với model rẻ.

## Bạn sẽ thấy gì

Tin lớn, báo ngay:

```
🚨 Tin AI · OpenAI
<tiêu đề bài gốc>
Đăng 14:02 · 3 nguồn cùng đưa
<đường dẫn bài gốc>
[Bớt loại này] [Lưu lại]
```

Tin thường, gom vào 12:00 và 20:00: tối đa 10 dòng, mỗi dòng một tiêu đề và một liên kết.

| Nhắn cho bot | Kết quả |
|---|---|
| `bật tin AI` / `tắt tin AI` | Bật, tắt |
| `tin AI chỉ tin lớn` / `tin AI tất cả` | Đổi mức báo ngay |
| `tin AI theo dõi Claude` / `bỏ theo dõi Nvidia` | Từ khóa riêng của bạn, có là báo ngay |
| `tin AI hôm nay` | Xem lại trong ngày |
| `tin AI ban đêm vẫn báo` | Báo cả trong giờ yên lặng. Mặc định giữ tới khi hết giờ yên lặng bạn đã đặt |
| `tin AI báo cả sự cố` | Báo khi dịch vụ OpenAI, Anthropic trục trặc |
| `tin AI trạng thái` | Xem lựa chọn của bạn và nguồn nào đang hỏng |
| `sao tin này báo ngay` | Bot nói điểm và lý do |

## Theo dõi nguồn nào

Đã gọi thử 31 địa chỉ từ máy chủ: 29 trả về nội dung, 2 hỏng (Microsoft AI báo 410, trang tin DeepSeek báo 404).

| Nhóm | Nguồn | Hỏi lại sau | Cách đọc |
|---|---|---|---|
| **Hãng AI, báo ngay** | OpenAI, Google DeepMind, Google AI, Hugging Face, NVIDIA | 3 phút | RSS |
| | Anthropic | 3 phút | Không có RSS chính thức. Đọc sơ đồ trang (sitemap), có sẵn ngày sửa của 291 bài tin |
| | Qwen, xAI, Mistral | 10 phút | RSS với Qwen, sơ đồ trang với xAI và Mistral |
| | Meta AI | 10 phút | Dò liên kết trong trang, dễ hỏng khi trang đổi giao diện |
| **Model mới** | Danh sách model của OpenRouter | 10 phút | API công khai. Thấy mã model mới là biết, có khi trước cả bài báo |
| **Báo công nghệ** | TechCrunch AI, The Verge AI, Ars Technica AI, MIT Technology Review | 5 phút | RSS |
| **Cộng đồng** | Hacker News, bài về AI từ 150 điểm | 10 phút | API tìm kiếm. Lọc tốt nhưng chậm, vì phải đợi đủ điểm |
| **Tiếng Việt** | GenK AI, Google Tin tức “trí tuệ nhân tạo”, Dân trí công nghệ | 10 phút | RSS, chỉ vào bản gom |
| **Sự cố** | Trang trạng thái OpenAI, Anthropic | 5 phút | Atom, mặc định tắt |

**Không dùng X (Twitter) ở bản đầu.** Nhiều tin ra ở đó trước, nhưng mình chưa kiểm tra giá và điều kiện API hiện nay. Bù lại, Hacker News và báo công nghệ thường dẫn lại các tin đó.

## Thế nào là tin lớn

Chấm điểm bằng quy tắc rõ ràng, bạn hỏi “sao tin này báo ngay” thì bot giải thích được:

| Dấu hiệu | Điểm |
|---|---:|
| Đăng trên trang chính thức của hãng AI | +3 |
| Tiêu đề có ra mắt, phát hành, model mới, mã nguồn mở | +3 |
| Có tên model hoặc hãng lớn | +1 |
| Có từ khóa bạn tự theo dõi | báo ngay |
| Từ 3 nguồn khác nhau đưa cùng chuyện trong 6 giờ | +3 |
| Kiện tụng, luật, sự cố an toàn, thâu tóm | +2 |
| Bài hướng dẫn, câu chuyện khách hàng, tuyển dụng, quảng cáo | −4 |

**Từ 5 điểm thì báo ngay.** Con số này là dự kiến, sẽ chỉnh bằng tin thật ở đợt 2.

Chống làm phiền:
- Cùng một chuyện chỉ báo một lần. Nguồn sau đưa tin thì cộng vào tin đã gửi.
- Tối đa 6 tin báo ngay mỗi ngày và 2 tin mỗi giờ, trừ từ khóa bạn tự theo dõi. Phần vượt vào bản gom.
- Lần đầu bật hoặc thêm nguồn thì chỉ ghi nhớ bài cũ, không gửi dồn.
- Bấm “Bớt loại này” ba lần cho cùng một kiểu tin thì bot thôi báo ngay kiểu đó.

## Làm sao chạy được 24/24

- Mỗi nguồn hỏi riêng, chờ tối đa 15 giây. Một trang hỏng không làm chậm trang khác.
- Trang có hỗ trợ thì chỉ tải khi có bài mới (ETag, Last-Modified). Nguồn hỏng liên tiếp thì giãn dần tới 1 giờ.
- Bài đã thấy lưu trong cơ sở dữ liệu, nên khởi động lại không báo lại và không sót bài ra trong lúc bot ngắt, miễn là bài còn trong RSS.
- Nguồn im quá 30 ngày hoặc hỏng quá 24 giờ thì báo cho chủ bot, để khỏi tưởng là không có tin.
- Bot tắt thì không ai báo tin. Vì vậy cần bật cảnh báo Healthchecks.io ở [kế hoạch 34](34-KE-HOACH-CAP-NHAT-BOT.md), hiện còn chờ tài khoản.
- Muốn nhận cả khi không vào được Telegram thì bật thông báo trên trình duyệt. Phần này đã viết, chưa lên máy chủ, và đang chỉ dùng cho lời nhắc nên phải nối thêm.

## An toàn

- Chỉ gọi các địa chỉ có trong danh sách của mã, không nhận địa chỉ người dùng gõ vào.
- Nội dung trang lạ chỉ là dữ liệu. Nếu bật AI thì AI chỉ được trả về điểm và tóm tắt, không chạy được lệnh nào của bot.
- Chỉ gửi tiêu đề, liên kết và tóm tắt tự viết, không chép bài.
- Từ khóa bạn theo dõi được mã hóa, xuất và xóa được cùng tài khoản.

## Các đợt

| Đợt | Làm gì | Xong khi |
|---|---|---|
| **1 · Báo được tin** | Gói `ainews`: đọc RSS, Atom và sitemap; nhớ bài đã thấy; chấm điểm; báo ngay và bản gom; bật tắt bằng câu nói | Bài thử giả: bài mới lên trang thì tin tới trong 5 phút; khởi động lại không gửi trùng; 5 nguồn hỏng cùng lúc không ảnh hưởng nguồn khác |
| **2 · Chỉnh cho đúng ý bạn** | Chạy 7 ngày thật, bạn bấm “Bớt loại này” hoặc “Lưu lại”; gộp tin trùng; từ khóa riêng | Tin báo ngay bạn thấy đáng đọc từ 80%; không sót tin ra mắt model của hãng trong danh sách |
| **3 · Thêm hãng không có RSS** | xAI, Mistral, Meta AI, Qwen, danh sách model OpenRouter | Trang đổi giao diện thì bot báo hỏng, không im lặng |
| **4 · Tóm tắt tiếng Việt, tùy chọn** | AI viết 2 câu tiếng Việt và chấm lại tin gần ngưỡng | Trong 50 tin soát tay, không tin nào có số liệu ngoài bài gốc |

**Chi phí đợt 4** (ước tính cho 30 tin mỗi ngày, mỗi tin khoảng 800 token vào và 300 token ra, theo bảng giá đã lưu ngày 10/12/2026): Haiku 5.5 khoảng $0,2 mỗi tháng, Opus 5.5 khoảng $8. Model có suy nghĩ trước khi trả lời thì tốn hơn. Kiểm lại giá trước khi bật.

**Phần mã dùng lại:** `NewsFeedParser` (cần thêm Atom, ngày đăng và ETag), `FeatureJob` chạy theo giờ, `UserNotificationService` để nhắn. Thêm một bảng tin đã thấy và một bảng lựa chọn của người dùng.

## Bạn chọn giúp

1. **Ban đêm:** tin lớn có đánh thức bạn không? Mặc định là giữ tới sáng.
2. **Báo ngay những gì:** chỉ tin lớn (khuyên dùng) hay tất cả?
3. **Có muốn tóm tắt tiếng Việt** không? Cần API key. Không bật thì tiêu đề của báo nước ngoài giữ nguyên tiếng Anh.

Chưa trả lời vẫn làm được đợt 1 theo mặc định.

## Tham khảo

- [toad-wire](https://github.com/vola-trebla/toad-wire): chấm điểm bằng từ khóa và độ tin cậy của nguồn, có nhận ra tin nóng. Gần cách làm ở đây nhất.
- [Horizon](https://github.com/Po1nt9/Horizon): gộp tin trùng, chấm điểm, thêm bối cảnh.
- [NewsScoreAgent trên n8n](https://community.n8n.io/t/self-hosted-ai-news-agent-for-n8n-rss-llm-scoring-postgres-telegram/287255): RSS, AI chấm 1 tới 10, gửi Telegram.
- [FeedMind](https://github.com/black-hak/feedmind): bản tin hằng ngày bằng model chạy tại chỗ.
- [Yêu cầu RSS cho Anthropic ở RSSHub](https://github.com/DIYgod/RSSHub/issues/21385): trang của Anthropic không có RSS sẵn.

Mình mới đọc phần giới thiệu trong kết quả tìm kiếm, chưa chạy thử dự án nào ở trên.
