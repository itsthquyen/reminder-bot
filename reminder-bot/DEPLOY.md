# Chuẩn bị mở Bot Nhắc Việc cho người dùng

## Cấu hình riêng cho từng môi trường

1. Dùng một bot thử nghiệm để chạy thử, một bot riêng khi mở công khai. Nhắn `/id` trong chat riêng Telegram bằng tài khoản bạn sở hữu. Chép phần số vào `APP_ADMIN_TELEGRAM_IDS` của file `.env` trên máy chủ. Chỉ dùng tài khoản Telegram không liên kết thêm kênh khác để quản trị. Có thể cấu hình nhiều ID cách nhau bằng dấu phẩy. Để trống sẽ tắt quản trị. `APP_ADMIN_KEY` dùng riêng cho cấu hình Zalo.
2. Điền `APP_BASE_URL=https://...`, `BOT_DOMAIN`, thông tin bot, bí mật webhook và mật khẩu database riêng. Tạo khóa bằng `openssl rand -base64 32` khi khởi tạo một kho mới. Lưu vào `NOTES_ENCRYPTION_KEY` và giữ bản dự phòng tách khỏi máy chủ. Khi khôi phục dữ liệu phải dùng lại đúng khóa ban đầu. Không đưa khóa vào Git, ảnh màn hình hoặc tin nhắn. Đặt quyền file `.env` là 600.
3. Xem lại [trang quyền riêng tư](src/main/resources/static/privacy.html), bổ sung tên và thông tin liên hệ thật của người vận hành, đối chiếu việc lưu trữ và nhà cung cấp đang dùng. Xác định quy trình xử lý yêu cầu hỗ trợ, mất PIN và xóa dữ liệu trong bản sao. Đây là nội dung dự thảo cho chủ dịch vụ rà soát.
4. Máy cá nhân dùng H2. Docker Compose dùng PostgreSQL 17. Docker không tự chuyển lịch sử H2 hay tệp `data/notes.key` của máy cá nhân. Không sao chép cơ sở dữ liệu thử hoặc kho cá nhân lên dịch vụ công khai nếu không có nhu cầu và kế hoạch chuyển đổi.
5. Trên VPS Linux, kiểm tra cấu hình với `docker compose config -q`. Chỉ mở cổng cần thiết, để PostgreSQL trong mạng Docker. Dừng bản polling trên máy nếu dùng chung bot. Chạy `docker compose up -d --build` khi sẵn sàng và kiểm tra `docker compose ps`, `docker compose logs --tail=50 app backup`, đường dẫn HTTPS `/actuator/health` và `/privacy.html`.

## Quyền và hạn mức

| Biến | Mặc định | Hiệu lực |
|---|---:|---|
| APP_ADMIN_TELEGRAM_IDS | Trống | Danh sách tài khoản Telegram được quản trị |
| APP_MESSAGES_PER_MINUTE | 30 | Cửa sổ trượt 60 giây cho tin nhắn và nút bấm, tính trên từng tiến trình |
| APP_PHOTO_QUOTA_BYTES | 52428800 | 50 MiB ảnh gốc mỗi người, tối đa 10 MiB một ảnh |

- Thay đổi cấu hình rồi tạo lại container app. Chạy một instance ở giai đoạn đầu. Hạn mức tin nhắn lưu trong RAM và đặt lại khi khởi động. Nếu tăng số instance, chuyển bộ đếm sang kho dùng chung.
- Mở `/dangnhap` → **Cài đặt → Bảo mật và dữ liệu**. Đặt PIN 6–12 chữ số và lưu ở nơi an toàn. Không nhắn mã cho bot. Chưa có chức năng tự đặt lại khi quên PIN. Trang **Quản trị** chỉ mở sau khi tài khoản nằm trong danh sách quản trị và có PIN. Có thể tải lại trang sau khi đặt PIN.
- Telegram không tự khóa theo giờ. Nhắn `/khoa` hoặc bấm **Khóa ngay** khi đã đặt PIN để khóa thủ công. Vào Cài đặt để mở lại. Các khóa Telegram từ bản cũ không phân biệt được với hết hạn tự động, nên cần khóa lại sau nâng cấp nếu muốn. Kênh khác và phiên web không ghi nhớ vẫn mở trong 15 phút. Năm lần sai PIN liên tiếp sẽ tạm khóa xác thực PIN trong 15 phút.
- Không liên kết từ tài khoản có PIN hoặc tài khoản quản trị. Với hai kênh cá nhân, tạo mã ở tài khoản đích, nhập ở kênh chưa có PIN. Không liên kết nếu tổng dung lượng vượt hạn mức.
- Thống kê gồm tài khoản đã có kênh, người có tương tác trong 7 ngày và số tài khoản bị khóa. Khi khóa tài khoản, phiên và đường dẫn đăng nhập bị thu hồi, chặn tin nhắn đến và tạm hoãn nhắc riêng. Khi mở lại, lịch quá hạn có thể được gửi bù.
- Xuất ZIP cần PIN. Tệp chứa JSON và bản ảnh đã giải mã nếu có. Ảnh mất tệp sẽ có cờ `photoUnavailable`. Xóa tài khoản cần PIN và cụm `XÓA TÀI KHOẢN`. Dữ liệu chung vẫn thuộc nhóm, tác giả cũ được ẩn tên. Không thu hồi lịch sử tin trên hệ thống chat hoặc bản sao người khác đã tải.

## Sao lưu và diễn tập khôi phục

Docker Compose chạy dịch vụ `backup` ngay khi khởi động và 24 giờ sau mỗi lần thành công. Nếu có lỗi, dịch vụ thử lại sau một giờ. Lần đầu có thể chạy trước khi Flyway tạo bảng, hãy kiểm tra log và chạy thủ công nếu cần. Bản sao đặt trong `./backups/<mốc UTC>/`, giữ 14 bản thành công gần nhất. Bản ghi database và ảnh có thể thay đổi trong lúc sao chép, bộ kiểm tra từ chối bản thiếu tệp ảnh mà database cần. Kiểm tra dung lượng đĩa kể cả chỗ cho database và ảnh tạm. Không chạy hai lần sao lưu cùng lúc.

```sh
docker compose exec -T backup sh /ops/backup.sh once
docker compose logs --tail=60 backup
# Thay mốc minh họa bằng đúng tên thư mục đã tạo
docker compose run --rm --no-deps backup verify 20261216T090953Z
```

Công cụ dùng [pg_dump](https://www.postgresql.org/docs/17/app-pgdump.html), kiểm tra SHA-256, chạy [pg_restore](https://www.postgresql.org/docs/17/app-pgrestore.html) vào một cụm PostgreSQL tạm không mở TCP, đọc bảng và kiểm tra từng đường dẫn ảnh. Không ghi đè database đang chạy. Phép thử chưa xác nhận khóa giải mã đúng. Chỉ phục hồi từ nguồn tin cậy. Archive chứa dữ liệu nhạy cảm, chưa mã hóa toàn bộ. Bảo vệ thư mục, dùng ổ đĩa mã hóa và lưu bản mã hóa ngoài máy chủ. Không trộn khóa giải mã vào bản sao. Thiết lập cảnh báo nếu quá 26 giờ không có bản thành công.

Khi cần chuyển sang máy mới, dùng thư mục triển khai trống và project Compose riêng. Ví dụ dưới đây chỉ dành cho database và volume **mới**, chưa có người dùng. Đặt đúng `.env` và đưa bản sao đã kiểm tra vào `./backups`. Không bật polling/webhook của máy mới khi máy cũ vẫn đang chạy.

```sh
stamp=20261216T090953Z
docker compose -p bnv_recovery up -d --wait db
docker compose -p bnv_recovery exec -T db sh -c 'pg_restore --exit-on-error --no-owner --no-privileges -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < "backups/$stamp/database.dump"
docker compose -p bnv_recovery run --rm --no-deps -T --user root --entrypoint sh app -c 'tar -xzf - -C /app/data && chown -R app /app/data' < "backups/$stamp/media.tar.gz"
```

Build image app trước bước giải nén nếu cần. Trước khi mở lại, xử lý yêu cầu xóa sau mốc sao lưu, thu hồi các phiên và liên kết đăng nhập cũ, đối chiếu các lịch sắp gửi và kiểm tra mở được ghi chú, ảnh thử bằng đúng khóa. Đưa bản khôi phục lên bằng cùng project `bnv_recovery` sau khi xác nhận môi trường.

## Kiểm tra trước khi phát hành

- [ ] Chạy `mvn test`, `npm run typecheck` và `npm run build` trong thư mục tương ứng. Để chạy lại với PostgreSQL, dùng database thử **trống** và biến `TEST_DB_URL`, `TEST_DB_USER`, `TEST_DB_PASSWORD`. Bộ test tạo và xóa dữ liệu giả.
- [ ] Dùng hai tài khoản thử khác nhau. Kiểm tra người thường không truy cập được quản trị, không đọc được ghi chú và ảnh của người khác, không nhận được dữ liệu khi PIN khóa. Kiểm tra khóa và mở khóa với tài khoản thử.
- [ ] Thử giới hạn ảnh và tin, xuất ZIP, đọc ảnh, xóa tài khoản thử và kiểm tra tài khoản còn lại. Kiểm tra cả nội dung dùng chung sau khi chủ nhóm rời đi.
- [ ] Kiểm tra webhook thật, backup ngoài máy chủ, phục hồi đầy đủ, cảnh báo lỗi, kiểm thử tải và rà soát bảo mật độc lập trước khi tăng số người dùng.


## Deploy bằng một lệnh

`ops/deploy.sh` đóng gói trên máy này, tải lên, thử trên bản sao dữ liệu, sao lưu rồi mới thay bản đang chạy. Bản mới lỗi lúc khởi động thì tự quay lại bản trước.

```sh
DEPLOY_HOST=user@may-chu ops/deploy.sh thu   # chỉ thử, không đụng bot đang chạy
DEPLOY_HOST=user@may-chu ops/deploy.sh       # thử, đạt thì thay
DEPLOY_HOST=user@may-chu ops/deploy.sh lui   # quay lại bản ngay trước
```

Kiểm thử chạy trên GitHub ([test.yml](../.github/workflows/test.yml)), không chạy trên máy chủ nữa: máy chủ nhỏ bị giảm tốc sau nhiều phút chạy nặng, khiến lần khởi động ngay sau đó rất chậm. `ops/server/Dockerfile` tạo sẵn AOT cache của Java để khởi động nhanh hơn (đo trên máy phát triển: 11,9 giây còn 6,9 giây; trên máy chủ thật ngày 30/12/2026 bot ngắt 27 giây, các lần trước đó 156 đến 174 giây). Đổi lại đóng gói mất 6 đến 8 phút, bot cũ vẫn chạy trong lúc đó, và phải nghỉ 4 phút trước khi thay thì mới nhanh như vậy. `lui` chỉ đổi lại chương trình, không lùi cấu trúc dữ liệu.

## Cảnh báo khi bot hỏng

**GitHub canh sẵn, không phải cài gì:** [watch.yml](../.github/workflows/watch.yml) gọi thử `https://nvquyen.id.vn/actuator/health` mỗi 15 phút, ba lần liền không được thì GitHub gửi email cho người sửa lịch gần nhất. Đổi tên miền thì sửa địa chỉ trong tệp đó. Lịch chỉ chạy khi tệp đã ở nhánh `main`.

**Healthchecks.io, nếu muốn biết nhanh hơn 15 phút:**

1. Tạo tài khoản ở [Healthchecks.io](https://healthchecks.io) (gói miễn phí đủ dùng), tạo hai check:
   - “Bot”: period 5 phút, grace 10 phút.
   - “Sao lưu”: period 5 phút, grace 1 giờ. Bot tự báo hỏng khi quá 26 giờ chưa có bản sao lưu mới.
2. Chép hai đường dẫn ping vào `HEARTBEAT_URL` và `HEARTBEAT_BACKUP_URL` trong `.env` rồi tạo lại container app.
3. Thử: dừng app quá 15 phút trong giờ rảnh và kiểm tra có email báo.

Nhịp báo không kèm dữ liệu nào của người dùng.

## Máy chủ tự lo

`DEPLOY_HOST=user@may-chu ops/deploy.sh tu-lo` thêm đúng một dòng cron, chạy `ops/tick.sh` mỗi phút. Từ đó máy chủ tự trông bot, tự lên bản phát hành mới lúc 3 giờ sáng, tự báo khi sao lưu ngừng chạy. Lịch từng việc, cách tắt và lưu ý an toàn nằm ở [tài liệu 38](../Documents/38-HUONG-DAN-TU-DONG.md).

| Tệp | Việc |
|---|---|
| `ops/bundle.sh` | Gom một bản phát hành: jar, tệp máy chủ, tên bản, mã kiểm tra. Deploy bằng tay và GitHub dùng chung |
| `ops/server/tick.sh` | Dòng cron duy nhất gọi tệp này, trong đó có lịch của mọi việc |
| `ops/server/watch.sh` | Bot im 3 phút hoặc việc theo giờ đứng im thì bật lại, tối đa 3 lần một giờ |
| `ops/server/update.sh` | Lấy bản mới từ trang phát hành, thay lúc 3 giờ sáng |
| `ops/server/release.sh` | Thử trên bản sao dữ liệu, sao lưu, thay, quay lại khi lỗi |
| `ops/server/cleanup.sh` | Dọn jar cũ, ảnh cũ của bot, bộ đệm đóng gói. Không đụng tới dữ liệu |
| `ops/test/server-test.sh` | Thử các tệp trên với Docker giả |

GitHub chỉ tạo bản phát hành khi nhánh `main` có mã mới và đạt mọi kiểm thử ([test.yml](../.github/workflows/test.yml)).

## Sao lưu ra ngoài máy chủ

```sh
sh ops/offsite.sh bat        # tạo mật khẩu, gửi thử một bản vào chat của chủ bot rồi tải về so lại
sh ops/offsite.sh xem-khoa   # hiện hai khóa để cất vào trình quản lý mật khẩu
sh ops/offsite.sh da-cat     # cất xong, thôi nhắc
```

**Mất mật khẩu hoặc `NOTES_ENCRYPTION_KEY` thì không đọc lại được bản sao nào.** Đã bật phần tự lo thì từ đó 02:30 mỗi đêm tự chép, hỏng thì nhắn chủ bot.

Nơi lưu nằm trong tệp `.offsite` ở thư mục bot:

- `OFFSITE_TELEGRAM=co`: gửi vào chat của chủ bot, tệp tối đa 48 MB. Dưới 20 MB thì lần nào cũng tải về so từng byte. Trong chat chỉ giữ bản ngày mới nhất và các bản Chủ nhật.
- `OFFSITE_REMOTE=ten-remote:bot-backup`: một nơi đã nối bằng `rclone config`. Giữ 7 bản ngày và 4 bản tuần.

Bản sao được mã hóa trước khi rời máy chủ. Mở lại một bản:

```sh
openssl enc -d -aes-256-cbc -pbkdf2 -iter 600000 -pass file:$HOME/.bot-offsite-key -in 20261216T090953Z.tar.enc | tar -xf -
```

## Bật đọc tin thoại và hóa đơn trên máy chủ

Chạy `DEPLOY_HOST=user@may-chu ops/deploy.sh media` một lần, rồi deploy như thường. Bộ đọc chạy ngay trên máy chủ, không gửi tiếng hay ảnh đi đâu. Đo trên máy phát triển: đọc một tin thoại 6 giây cần khoảng 246 MB, một hóa đơn 128 MB, và mỗi lúc chỉ đọc một tệp. Muốn tắt: `docker image rm bot-co-media` rồi deploy lại.

## Đường dự phòng khi Telegram khó vào

**Thông báo trên trình duyệt** chạy sẵn, không cần cấu hình: mở trang web bằng Chrome hoặc Safari → Cài đặt → Bật thông báo. iPhone phải thêm trang vào màn hình chính trước.

**Zalo Bot** (khác Zalo OA):

1. Tạo bot ở [bot.zapps.me](https://bot.zapps.me/docs/), lấy token.
2. Đặt `ZALO_BOT_ENABLED=true`, `ZALO_BOT_TOKEN` và `ZALO_BOT_WEBHOOK_SECRET` (`openssl rand -hex 32`) trong `.env`, tạo lại container app. Bot tự đăng ký webhook.
3. Nhắn cho bot trên Zalo, rồi dùng /lienket để nối với tài khoản Telegram.
4. **Phải thử trước khi trông cậy vào nó:** đặt lời nhắc sau 1, 3 và 8 ngày không nhắn gì. Tài liệu của Zalo không nói bot có được nhắn trước hay không. Số tin mỗi tháng cũng có hạn, hết thì Zalo trả lỗi 429.
