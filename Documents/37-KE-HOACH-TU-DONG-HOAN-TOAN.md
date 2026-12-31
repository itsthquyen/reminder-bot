# 37 · Kế hoạch để bot tự động hoàn toàn

> Lập ngày 30/12/2026, dựa trên mã hiện có, tình trạng máy chủ xem trong ngày và vài câu thử với bot.
> **Bước 0 đến 3 đã xong và đang chạy trên máy chủ từ 23:23 ngày 30/12/2026.** Ô có dấu [x] là đã làm và đã qua kiểm thử tự động; dòng “Xong khi” của mỗi bước cần dùng thật mới biết. Cách dùng: [38-HUONG-DAN-TU-DONG.md](38-HUONG-DAN-TU-DONG.md).

## Đọc nhanh

**Mục tiêu:** bạn chỉ cần dùng bot. Ghi tiền, báo tin, tổng kết, lên bản mới, sao lưu, sửa khi treo đều tự chạy.

| Bước | Sau bước này | Cần bạn |
|---|---|---|
| **0 · Đưa bản đang chờ lên** | Tin nóng tự gửi, cùng 7 đợt cập nhật trước | Đồng ý deploy |
| **1 · Máy chủ tự lo** | Có bản mới thì đêm tự lên, hỏng tự quay lại, treo tự bật lại, tự dọn, tự sao lưu ra ngoài | Đồng ý đặt lịch chạy trên máy chủ; nơi giữ bản sao; tài khoản Healthchecks.io |
| **2 · Tự ghi chi tiêu** | Ngân hàng báo trừ tiền là bot ghi, tiền nhà và internet tới ngày tự ghi | Cài một lần trên điện thoại; cho biết điện thoại và ngân hàng đang dùng |
| **3 · Tự báo** | Một câu `bật tự động` là mở hết: tin nóng, tổng kết tuần, tổng kết tháng, nhắc khi quên ghi | Không |
| **4 · AI cho câu khó**, tùy chọn | Câu lạ vẫn hiểu, tin nước ngoài có tóm tắt tiếng Việt | Khóa API, mức chi mỗi tháng |

**Thứ tự nên làm là từ trên xuống.** Bước 1 làm trước vì xong bước đó thì bước 2 và 3 tự lên máy chủ, không phải deploy tay nữa. Bước 2 đỡ việc cho bạn nhiều nhất.

## Hiện còn phải làm tay những gì

| Việc | Hiện nay |
|---|---|
| Lên bản mới | Phải chạy lệnh deploy và ngồi xem |
| Bot treo | Docker chỉ bật lại khi bot tắt hẳn. Treo mà chưa tắt thì không ai biết |
| Dọn máy chủ | Ổ đĩa đã dùng 55%. Trong đó khoảng 8 GB là ảnh và bộ đệm Docker không còn dùng, 1,3 GB là 10 tệp jar cũ |
| Sao lưu | Tự chạy mỗi ngày, nhưng bản sao nằm ngay trên máy chủ. Mất máy là mất hết |
| Ghi chi tiêu | Cả 57 khoản đều do người dùng gửi vào, chưa ai nối ngân hàng |
| Tiền nhà, internet hằng tháng | Chưa có. Thử “tiền nhà 3tr mỗi tháng ngày 5 tự ghi giúp mình” thì bot lưu thành ghi chú |
| Tổng kết tháng | Chưa có. Tổng kết tuần đã có nhưng phải tự bật |

## Bước 0 · Đưa bản đang chờ lên

- [x] Push, đợi GitHub chạy xong kiểm thử trên PostgreSQL 17: đạt.
- [x] Chạy `ops/deploy.sh thu`: khởi động bản mới trên bản sao dữ liệu thật, đủ 4 người dùng, 11 lời nhắc, 57 khoản thu chi.
- [x] Đạt thì sao lưu rồi thay bản đang chạy. Bot ngắt 27 giây.
- [ ] Bạn nhắn bot `bật tự động`.

**Xong khi:** bot chạy bản mới, số liệu giữ nguyên, bạn nhận được bản gom đầu tiên.

## Bước 1 · Máy chủ tự lo

**Tự lên bản mới**
- [x] Mã vào nhánh `main` và đạt cả hai bộ kiểm thử thì GitHub tự đóng gói thành bản phát hành, kèm mã kiểm tra tệp.
- [x] Máy chủ 10 phút hỏi GitHub một lần. Có bản mới thì tải về, đợi tới 3 giờ sáng mới thay.
- [x] Dùng lại `release.sh` đã có: sao lưu, khởi động thử trên bản sao, so số liệu, hỏng thì giữ hoặc quay lại bản cũ.
- [x] Bot nhắn chủ bot trên Telegram: vừa lên bản nào, có gì mới, hoặc vì sao không lên.

Máy chủ tự đi lấy bản mới, nên **không phải để khóa vào máy chủ trên GitHub**. Repo đang công khai nên tải được ngay. Nếu bạn chuyển sang riêng tư thì cần thêm một khóa chỉ đọc.

**Tự sống lại và tự dọn**
- [x] Mỗi phút kiểm tra bot còn trả lời không, không trả lời 3 lần liền thì khởi động lại. Việc theo giờ đứng im quá 10 phút cũng tính là hỏng: các việc này chạy chung một luồng, một việc kẹt là không lời nhắc nào được gửi dù trang web vẫn trả lời.
- [x] Mỗi tuần dọn ảnh, bộ đệm Docker và jar cũ, giữ 3 bản gần nhất. Lần dọn đầu tiên sẽ hỏi bạn trước, chưa đồng ý thì không tự dọn.
- [ ] Mỗi đêm mã hóa bản sao lưu rồi chép ra ngoài. Mã đã xong, thêm cách gửi thẳng vào chat của bạn với bot nên không cần thêm tài khoản. **Còn chờ bạn chọn nơi lưu và cất mật khẩu.**
- [x] Tự khôi phục thử bản sao lưu. Phần này đã có sẵn và chạy mỗi ngày: bản nào không khôi phục được thì không được giữ. Mới thêm: quá 30 giờ chưa có bản mới thì nhắn bạn.
- [x] Nhận email khi cả máy chủ tắt, lúc đó bot không tự báo được. Đổi sang cho GitHub gọi thử bot mỗi 15 phút nên không cần tài khoản Healthchecks.io, xem [kế hoạch 39](39-HUONG-CAP-NHAT-TIEP-THEO.md). Chạy từ khi mã vào nhánh `main`.

**Xong khi:** ba bản liên tiếp tự lên mà không ai đụng tay; một bản cố ý làm hỏng thì bot tự giữ bản cũ và báo; tắt bot giữa chừng thì tự chạy lại trong 5 phút.

## Bước 2 · Tự ghi chi tiêu

Bot **đã đọc được tin báo của ngân hàng** khi bạn dán vào. Mình thử một tin mẫu kiểu Vietcombank trừ 52.000 đ, bot nhận đúng số tiền, ngày và nội dung rồi hỏi có ghi không. Việc còn lại là để điện thoại tự chuyển tin và cho bot tự ghi.

**Ba cách đưa giao dịch vào bot**

| Cách | Dùng được khi | Lưu ý |
|---|---|---|
| **Android tự chuyển thông báo** | Ngân hàng nào có báo trên điện thoại cũng được | Dùng ứng dụng như MacroDroid, lọc đúng ứng dụng ngân hàng. Tin đi thẳng tới bot, không qua bên thứ ba |
| **iPhone tự chuyển thông báo** | iOS 27, từ iPhone 11 trở lên | Dùng Phím tắt có sẵn của iPhone. Bản đầu của kế hoạch này ghi iPhone không làm được là **sai**: iOS 27 đã có kiểu kích hoạt bằng thông báo |
| **iPhone tự chuyển SMS** | iOS cũ hơn, ngân hàng gửi biến động số dư bằng SMS | Cũng dùng Phím tắt |
| **SePay** | Tài khoản Sacombank, TPBank hoặc VietinBank | Tài liệu SePay ghi tiền ra chỉ hỗ trợ ba ngân hàng này và có điều kiện riêng. Gói miễn phí 50 giao dịch mỗi tháng. SePay thấy giao dịch của bạn. Bot đã có sẵn phần nhận |

**Việc cần viết**
- [x] Mỗi người có một địa chỉ nhận riêng, đổi được khi lộ. Tin có mã OTP thì bỏ ngay, không lưu.
- [x] **Chế độ tự ghi, ai bật mới có.** Hiện bot cố ý không bao giờ tự ghi giao dịch ngân hàng, nên đây là thay đổi nguyên tắc.
- [x] Đoán nhóm chi theo nội dung, bạn sửa một lần thì lần sau nhớ. Không chắc thì ghi vào nhóm Khác, không đoán bừa.
- [x] Trùng với khoản bạn vừa gõ tay thì ghép làm một, không ghi hai lần. Cùng số tiền mà rõ ràng là hai việc thì ghi cả hai và hỏi trong bảng.
- [x] Chuyển giữa hai tài khoản của bạn thì không tính là chi. Rút tiền mặt, gửi tiết kiệm, nạp ví cũng vậy.
- [x] Buổi tối gửi một bảng các khoản đã tự ghi, có nút đổi nhóm và hoàn tác. Không nhắn từng khoản.
- [x] **Khoản cố định:** “tiền nhà 3tr ngày 5 hằng tháng” thì tới ngày tự ghi, báo trước một ngày.

**Xong khi:** một tuần dùng thật không có khoản nào ghi hai lần hoặc sai số tiền, và bạn sửa nhóm dưới 1 trên 10 khoản.

## Bước 3 · Tự báo

- [x] Một câu `bật tự động` mở hết: tin nóng, tổng kết tuần, tổng kết tháng, nhắc khi cả ngày chưa ghi. `tắt tự động` tắt hết, vẫn chỉnh riêng được từng thứ.
- [x] **Tổng kết tháng** gửi sáng mùng 1: thu, chi, nhóm tăng mạnh so với tháng trước, gợi ý hạn mức tháng này.
- [x] Bot tự bớt nói: phần nào bạn không bấm gì ba lần liền thì hỏi một lần có muốn tắt không. Telegram không cho bot biết bạn có đọc hay không, nên chỉ đếm theo nút bấm.
- [x] Sửa hai câu bot đang hiểu sai: “bật tổng kết tháng” bị hiểu là chốt bình chọn, “nối ngân hàng” chưa hiểu.

**Xong khi:** nhắn một câu là đủ, và một ngày bình thường không quá 5 tin tự gửi, chưa kể lời nhắc bạn đặt và tin lớn báo ngay.

## Bước 4 · AI cho câu khó, tùy chọn

- [ ] Câu bot không hiểu thì AI đề xuất, bạn bấm Lưu. Phần này đã viết, đang tắt.
- [ ] Tin nước ngoài có tóm tắt tiếng Việt. Đã viết, đang tắt.
- [ ] Cả hai đều có trần mỗi tháng. Cần khóa API của bạn và một mức chi bạn chấp nhận.

## Những việc vẫn nên hỏi bạn

- **Chuyển tiền, trả tiền:** bot không làm, kể cả khi đã nối ngân hàng. Nó chỉ đọc tin báo.
- **Nhắn cho người khác thay bạn,** ví dụ đòi nợ: bot soạn, bạn gửi.
- **Xóa dữ liệu:** luôn hỏi lại.
- **Tính năng mới:** bot không tự nghĩ và tự viết mã. Bạn nói muốn gì, có người viết và push, phần từ đó tới lúc chạy trên máy chủ là tự động.

## Tham khảo

- SePay: [tạo webhook, điều kiện của tiền ra](https://developer.sepay.vn/vi/sepay-webhooks/tao-webhook), [bảng giá](https://sepay.vn/bang-gia.html). Xem ngày 30/12/2026, nên xem lại trước khi đăng ký.
- iPhone: [kiểu kích hoạt bằng thông báo của iOS 27, có gì trong biến Thông báo](https://notikeep.app/en/ios-27-notification-automation/), [chuyển SMS tới một địa chỉ web](https://dev.to/noha1337/forward-sms-to-webhook-with-iphone-shortcut-automations-4d6), [Apple: gửi yêu cầu tới một địa chỉ web](https://support.apple.com/vi-vn/guide/shortcuts/apd58d46713f/ios).
- Android: MacroDroid, [kích hoạt khi có thông báo và tên các biến](https://macrodroidforum.com/wiki/index.php/Trigger:_Notification), [gửi tới một địa chỉ web](https://macrodroidforum.com/wiki/index.php/Action:_HTTP_Request).
- Tự deploy lên VPS: [hướng dẫn của OVHcloud](https://docs.ovhcloud.com/en/guides/bare-metal-cloud/virtual-private-servers/deploy-website-github-actions). Kế hoạch này chọn cách ngược lại, máy chủ tự lấy bản mới, để khỏi giao khóa máy chủ cho GitHub.

Phần cài trên điện thoại viết theo các tài liệu này, chưa thử trên máy thật.
