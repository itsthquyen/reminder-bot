# 38 · Hướng dẫn phần tự động

> Viết ngày 30/12/2026, đi cùng bước 1 đến 3 của [kế hoạch 37](37-KE-HOACH-TU-DONG-HOAN-TOAN.md).

## Dùng ngay, chỉ cần nhắn bot

| Nhắn | Bot tự làm gì từ đó |
|---|---|
| `bật tự động` | Gửi tin nóng chính trị và AI, tổng kết tuần, tổng kết tháng, và nhắc lúc 21:00 nếu cả ngày chưa ghi khoản nào |
| `tự động` hoặc `/tudong` | Hiện bảng bật tắt từng thứ |
| `tắt tự động` | Tắt hết các tin trên. Lời nhắc bạn tự đặt vẫn chạy |
| `tiền nhà 3tr ngày 5 hằng tháng tự ghi` | Ngày 5 hằng tháng tự ghi vào sổ, tối hôm trước báo một câu |
| `nối điện thoại` | Hướng dẫn để điện thoại tự chuyển tin ngân hàng tới bot |
| `bật tự ghi` | Ghi luôn giao dịch ngân hàng, 21:00 gửi một bảng để xem lại |

## Nối điện thoại để tự ghi chi tiêu

Nhắn `nối điện thoại`, chọn Android hoặc iPhone. Bot gửi một địa chỉ riêng của bạn, có nút chép. **Địa chỉ này là bí mật và chỉ hiện một lần:** ai có nó thì gửi được giao dịch giả vào sổ của bạn. Lỡ lộ thì nhắn `đổi địa chỉ điện thoại`, địa chỉ cũ ngừng dùng được ngay.

### Android, dùng MacroDroid

1. Cài **MacroDroid** từ CH Play, mở lên, cho phép đọc thông báo khi được hỏi.
2. Thêm macro. Phần **Trigger** chọn `Notification` → `Notification Received` → chọn đúng ứng dụng ngân hàng → `Any text`.
3. Phần **Action** chọn `HTTP Request`, kiểu `POST`, dán địa chỉ của bot vào ô URL.
4. Vẫn trong `HTTP Request`, mở **Content Body**, kiểu `text/plain`, điền đúng dòng này:

   ```
   {not_app_name} {not_title} {notification}
   ```

5. Lưu lại rồi bấm chạy thử macro. Bot nhắn “Đã nối được với điện thoại của bạn” là xong.

Bot nhận được tin mà không đọc ra số tiền thì thử đổi `{notification}` thành `{not_text_big}`: có ngân hàng để nội dung đầy đủ ở phần thông báo mở rộng.

Tên các biến lấy từ [tài liệu của MacroDroid](https://macrodroidforum.com/wiki/index.php/Trigger:_Notification). Máy Xiaomi, Oppo, Vivo hay tắt ứng dụng chạy nền: vào cài đặt pin, cho MacroDroid chạy không giới hạn.

### iPhone, dùng Phím tắt

**Cần iOS 27, tức là từ iPhone 11 trở lên.** Từ bản này Phím tắt mới chạy được khi có thông báo của một ứng dụng.

1. Mở **Phím tắt** → **Tự động hóa** → dấu **+** → **Thông báo** → chọn ứng dụng ngân hàng, để trống phần lọc, chọn chạy ngay.
2. Thêm tác vụ **Lấy nội dung của URL**, dán địa chỉ của bot.
3. Mở rộng tác vụ đó: phương thức `POST`, nội dung yêu cầu `JSON`, thêm một trường văn bản tên là `text`, giá trị chọn biến **Thông báo**.
4. Vào **Cài đặt → Thông báo**, ứng dụng ngân hàng phải để hiện bản xem trước. Ứng dụng bị khóa bằng khóa của iOS thì Phím tắt không đọc được.

**iOS cũ hơn:** ở bước 1 chọn **Tin nhắn** thay cho Thông báo. Cách này dùng được khi ngân hàng gửi biến động số dư bằng SMS.

**Chạm thẻ bằng Apple Pay:** tạo thêm một tự động hóa loại **Ví** (iOS cũ gọi là **Giao dịch**), ở bước 3 thêm hai trường `amount` và `merchant`, giá trị chọn Số tiền và Người bán.

> Mình viết phần này theo tài liệu, **chưa thử trên máy thật**. Tên nút trên máy bạn có thể khác đôi chút.

### Ngân hàng nào đọc được

Bot đọc theo cách viết chung của tin biến động số dư, đã thử với mẫu tin dựng theo kiểu Vietcombank, Techcombank, MB, TPBank, ACB, BIDV, Agribank. Ngân hàng khác thường cũng đọc được. Gặp tin không đọc ra số tiền, bot sẽ nhờ bạn dán tin đó vào chat.

## Bật tự ghi thì bot ghi thế nào

| Tin ngân hàng | Bot làm gì |
|---|---|
| Tiền ra | Ghi vào sổ, đoán nhóm theo nội dung. Không đoán được thì để nhóm Chi khác |
| Tiền vào là lương, thưởng, lãi, hoàn tiền | Ghi là tiền vào |
| Tiền vào khác | Hỏi bạn sau vài phút, ban đêm thì để tới sáng |
| Tiền ra từ 5 triệu mà nội dung chỉ ghi “chuyển tiền” | Hỏi, vì có thể là cho vay hoặc chuyển sang tài khoản bạn chưa nối |
| Nội dung nói tới vay, trả nợ | Hỏi, không đoán |
| Rút tiền mặt, gửi tiết kiệm, nạp ví | Không tính là chi, có nói lại trong bảng buổi tối |
| Chuyển giữa hai tài khoản của bạn | Không tính là chi. Bot nhận ra khi cùng số tiền ra ở tài khoản này, vào ở tài khoản kia trong nửa giờ |
| Có mã OTP | Bỏ ngay, không lưu |

**Không ghi hai lần**
- SMS và ứng dụng cùng báo một giao dịch: bot so giờ, số tài khoản và số dư nên chỉ ghi một.
- Bạn vừa gõ `ăn trưa 52k`, ngân hàng cũng báo trừ 52.000 đ cùng ngày: ghép làm một, giữ tên bạn đặt.
- Cùng số tiền nhưng rõ ràng là hai việc, ví dụ trà sữa 50k và nhà thuốc 50k: ghi cả hai và đánh dấu ⚠️ trong bảng để bạn quyết.

**Khi nào có thể sót:** lúc điện thoại mất mạng hoặc hết pin thì tin đó không tới bot, và ứng dụng chuyển tin không gửi lại. Cuối tháng muốn chắc thì nhập sao kê bằng `nhập sao kê`, bot tự đánh dấu dòng nào đã có trong sổ.

**Bảng 21:00:** bấm số để đổi nhóm, bỏ khoản sai, hoặc báo là chuyển giữa tài khoản của mình. Đổi nhóm một lần thì lần sau gặp lại bot tự xếp đúng. Xem lại bất cứ lúc nào bằng `khoản tự ghi`.

**Bot giữ lại gì:** số tiền, ngày, nội dung, tên ngân hàng, mấy số cuối tài khoản và số dư. Nội dung, số tài khoản và số dư được mã hóa. Số dư chỉ dùng để nhận ra tin trùng.

## Khoản cố định hằng tháng

- `tiền nhà 3tr ngày 5 hằng tháng tự ghi`: tự ghi. Không nói “tự ghi” thì bot hỏi bạn muốn tự ghi hay chỉ nhắc.
- Quên nói ngày thì bot hỏi lại: “ngày mấy hằng tháng?”.
- 19:00 tối hôm trước bot báo một câu. Nhắn `3tr2` là riêng kỳ đó ghi 3.200.000 đ.
- `khoản cố định`: xem tất cả, đổi số tiền, bỏ qua một kỳ, hoặc xóa.
- Đã chuyển khoản trước hoặc sau vài ngày thì bot nhận ra và không ghi thêm.
- **Bot chỉ ghi sổ, không chuyển tiền.** Tiền vào cố định như lương thì chưa làm.

## Tổng kết tháng

`bật tổng kết tháng`: 8:00 sáng mùng 1 gửi thu, chi, nhóm tăng mạnh, khoản lớn nhất, hạn mức bị vượt. Tháng mới chưa có hạn mức thì có nút giữ như tháng trước. Xem lại: `tổng kết tháng trước`, `tổng kết tháng 11`.

## Bot tự bớt nhắn

Ba ngày liền gửi bản gom tin, ba tuần liền gửi tổng kết tuần, hoặc ba tháng liền gửi tổng kết tháng mà bạn không bấm gì, bot hỏi **đúng một lần** có muốn tắt không. Bot không biết bạn có đọc hay không, chỉ biết bạn có bấm.

## Phần máy chủ, dành cho chủ bot

**Đã bật trên máy chủ từ 23:24 ngày 30/12/2026.** Bật bằng `DEPLOY_HOST=user@may-chu ops/deploy.sh tu-lo`: lệnh này thêm đúng một dòng cron, gọi `ops/tick.sh` mỗi phút.

| Khi nào | Máy chủ tự làm |
|---|---|
| Mỗi phút | Hỏi bot còn trả lời không. Ba phút liền không trả lời thì bật lại, tối đa 3 lần một giờ, rồi nhắn bạn. Việc theo giờ đứng im quá 10 phút cũng tính là hỏng |
| Mỗi 10 phút | Hỏi GitHub có bản phát hành mới hơn không, có thì tải về và kiểm tra tệp |
| 02:30 | Chép bản sao lưu đã mã hóa ra ngoài, nếu bạn đã chọn nơi lưu |
| 03:00 | Thử bản mới trên bản sao dữ liệu, đạt thì sao lưu rồi thay. Lỗi thì giữ hoặc quay lại bản cũ và nhắn bạn lý do |
| 04:30 Chủ nhật | Dọn tệp jar cũ và bộ đệm Docker, chỉ khi bạn đã cho phép |
| 09:00 | Quá 30 giờ chưa có bản sao lưu mới thì nhắn bạn |

**Bản phát hành** do GitHub tạo mỗi khi nhánh `main` có mã mới và đạt mọi kiểm thử. Muốn đưa bản đang ở `develop` lên thì gộp `develop` vào `main`, sau đó không phải làm gì nữa. Bản đưa lên bằng tay không bị bản phát hành cũ hơn đè.

**Lưu ý an toàn:** máy chủ chạy bất cứ bản nào phát hành trên kho mã này, nên ai vào được tài khoản GitHub của bạn là đưa được mã lên bot. Nên bật xác thực hai lớp cho GitHub.

| Lệnh, chạy trên máy chủ ở thư mục bot | Để làm gì |
|---|---|
| `sh ops/setup.sh xem` | Xem đã bật chưa và nhật ký gần đây |
| `sh ops/setup.sh tat` | Tắt phần tự lo |
| `sh ops/cleanup.sh xem` | Liệt kê những gì sẽ dọn |
| `sh ops/cleanup.sh that` | Dọn, và cho phép tự dọn hằng tuần |
| `sh ops/release.sh lui` | Quay lại bản trước. Bản vừa bỏ sẽ không tự lên lại |

### Chép bản sao lưu ra ngoài

1. Tạo mật khẩu trên máy chủ: `openssl rand -base64 48 > ~/.bot-offsite-key && chmod 600 ~/.bot-offsite-key`.
2. **Chép mật khẩu này và `NOTES_ENCRYPTION_KEY` trong `.env` vào trình quản lý mật khẩu của bạn.** Mất một trong hai là không mở lại được bản sao.
3. Tạo tệp `.offsite` trong thư mục bot, một trong hai dòng:
   - `OFFSITE_TELEGRAM=co`: gửi tệp đã mã hóa vào chat của bạn với bot, không cần thêm tài khoản. Trong chat chỉ giữ bản ngày mới nhất và các bản Chủ nhật.
   - `OFFSITE_REMOTE=ten-remote:thu-muc`: một nơi bạn đã nối bằng `rclone`.
4. Thử ngay: `sh ops/offsite.sh`.
