#!/bin/sh
# Mã hóa bản sao lưu mới nhất rồi chép ra ngoài máy chủ. Máy chủ tự gọi lúc 02:30 mỗi ngày khi đã có tệp .offsite.
#   offsite.sh bat       # bật lần đầu: tự tạo mật khẩu, chọn gửi vào chat, chép thử một bản
#   offsite.sh xem-khoa  # hiện hai khóa để cất vào trình quản lý mật khẩu
#   offsite.sh da-cat    # đã cất rồi, thôi nhắc mỗi tuần
#   offsite.sh           # chép ngay, để thử
#   offsite.sh tu-dong   # cron gọi: chưa cài thì thôi, hỏng thì nhắn chủ bot
# Tệp .offsite chọn một trong hai nơi:
#   OFFSITE_TELEGRAM=co                 # gửi vào chat của bạn với bot, không cần thêm tài khoản nào
#   OFFSITE_REMOTE=ten-remote:thu-muc   # một nơi rclone đã nối
# Mật khẩu nằm ở ~/.bot-offsite-key (quyền 600). Phải giữ thêm một bản mật khẩu này và NOTES_ENCRYPTION_KEY ở nơi khác:
# mất một trong hai là không đọc lại được bản sao.
set -eu
umask 077
cd "$(dirname "$0")/.."
. ops/lib.sh
# shellcheck disable=SC1091
[ ! -f .offsite ] || . ./.offsite
key=${OFFSITE_KEY_FILE:-$HOME/.bot-offsite-key}
SAVED="$STATE/da-cat-khoa"
case ${1:-} in
  bat)
    # Mật khẩu có sẵn thì giữ: đổi đi là các bản đã chép không mở được nữa
    if [ -s "$key" ]; then echo "Dùng mật khẩu đã có ở $key"; else openssl rand -base64 48 | tr -d '\n' > "$key"; chmod 600 "$key"; echo "Đã tạo mật khẩu ở $key, không hiện ra đây"; fi
    [ -f .offsite ] || echo 'OFFSITE_TELEGRAM=co' > .offsite
    sh "$0"
    echo "Còn một việc chỉ bạn làm được: chạy “sh ops/offsite.sh xem-khoa” rồi cất hai khóa đó. Mất khóa là mọi bản sao thành vô dụng."
    exit 0;;
  xem-khoa)
    [ -s "$key" ] || { echo "Chưa có mật khẩu. Chạy “sh ops/offsite.sh bat” trước" >&2; exit 1; }
    echo "Cất cả hai dòng dưới đây vào trình quản lý mật khẩu, đừng gửi qua chat:"
    printf 'Mật khẩu bản sao lưu: %s\n' "$(cat "$key")"
    printf 'NOTES_ENCRYPTION_KEY: %s\n' "$(setting NOTES_ENCRYPTION_KEY)"
    echo "Cất xong thì chạy: sh ops/offsite.sh da-cat"
    exit 0;;
  da-cat) touch "$SAVED"; echo "Đã ghi nhận, bot thôi nhắc việc cất khóa."; exit 0;;
esac
if [ "${1:-}" = tu-dong ]; then
  [ -n "${OFFSITE_REMOTE:-}${OFFSITE_TELEGRAM:-}" ] || exit 0
  if out=$(sh "$0" 2>&1); then
    log "$out"
    if [ "$(date +%u)" = 7 ] && [ ! -f "$SAVED" ]; then
      tell "🔑 Bản sao lưu vẫn tự chép mỗi đêm, nhưng chưa ai xác nhận đã cất mật khẩu. Máy chủ hỏng mà không có mật khẩu thì không mở được bản nào. Xem khóa bằng “sh ops/offsite.sh xem-khoa” trên máy chủ."
    fi
    exit 0
  fi
  tell "🟠 Chưa chép được bản sao lưu ra ngoài máy chủ: $(echo "$out" | tail -1 | cut -c1-300)"
  exit 1
fi
[ -n "${OFFSITE_REMOTE:-}${OFFSITE_TELEGRAM:-}" ] || { echo "Chưa chọn nơi lưu trong tệp .offsite" >&2; exit 1; }
[ -s "$key" ] || { echo "Thiếu tệp mật khẩu $key" >&2; exit 1; }
[ "$(stat -c %a "$key")" = 600 ] || { echo "Tệp mật khẩu phải có quyền 600" >&2; exit 1; }
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT INT TERM
# Thư mục backups thuộc về root nên đọc qua container sao lưu
stamp=$(docker compose exec -T backup sh -c "ls /backups | grep -E '^[0-9]{8}T[0-9]{6}Z$' | sort | tail -1" </dev/null)
echo "$stamp" | grep -Eq '^[0-9]{8}T[0-9]{6}Z$' || { echo "Chưa có bản sao lưu nào" >&2; exit 1; }
file="$tmp/$stamp.tar.enc"
docker compose exec -T backup tar -C /backups -cf - "$stamp" </dev/null |
  openssl enc -aes-256-cbc -pbkdf2 -iter 600000 -salt -pass "file:$key" -out "$file"
# Giải mã thử trước khi chép đi: phải đọc được danh sách tệp và đủ dữ liệu
openssl enc -d -aes-256-cbc -pbkdf2 -iter 600000 -pass "file:$key" -in "$file" | tar -tf - > "$tmp/list"
grep -q "$stamp/database.dump" "$tmp/list" || { echo "Bản mã hóa không mở lại được" >&2; exit 1; }
sunday=$(date +%u)

bot_api() { # tên hàm của Telegram, các tham số curl
  method=$1; shift
  printf 'url = "https://api.telegram.org/bot%s/%s"\n' "$(setting TELEGRAM_BOT_TOKEN)" "$method" | curl -sS -m 300 -K - "$@"
}
read_back() { # tải lại đúng tệp vừa gửi rồi so từng byte, vì bản sao chỉ có ích khi lấy về được. Bot chỉ tải được tệp dưới 20 MB
  [ "$size" -lt 20 ] || { echo "Bản sao $size MB, quá lớn để tải về thử"; return 0; }
  path=$(bot_api getFile --data-urlencode "file_id=$1" | sed -n 's/.*"file_path":"\([^"]*\)".*/\1/p' | sed 's#\\/#/#g')
  [ -n "$path" ] || return 1
  printf 'url = "https://api.telegram.org/file/bot%s/%s"\n' "$(setting TELEGRAM_BOT_TOKEN)" "$path" | curl -sS -m 300 -K - -o "$tmp/ve" || return 1
  cmp -s "$file" "$tmp/ve"
}
to_telegram() { # Telegram nhận tệp tối đa 50 MB
  size=$(($(stat -c %s "$file") / 1048576))
  [ $size -lt 48 ] || { echo "Bản sao $size MB, quá lớn để gửi qua Telegram. Đổi sang OFFSITE_REMOTE" >&2; exit 1; }
  chat=$(setting APP_ADMIN_TELEGRAM_IDS | cut -d, -f1 | tr -d ' ')
  answer=$(bot_api sendDocument --form-string "chat_id=$chat" -F disable_notification=true \
    --form-string "caption=🗄️ Bản sao lưu đã mã hóa. Mở bằng mật khẩu bạn đã cất, cách mở nằm trong DEPLOY.md." -F "document=@$file")
  id=$(echo "$answer" | sed -n 's/.*"message_id":\([0-9]*\).*/\1/p')
  [ -n "$id" ] || { echo "Telegram không nhận tệp" >&2; exit 1; }
  sent=$(echo "$answer" | sed -n 's/.*"document":{[^}]*"file_id":"\([^"]*\)".*/\1/p')
  read_back "$sent" || { echo "Đã gửi bản sao vào chat nhưng tải về thử thì không khớp" >&2; exit 1; }
  # Trong chat chỉ giữ bản ngày mới nhất và các bản Chủ nhật
  last="$STATE/ban-sao-truoc"
  [ ! -s "$last" ] || bot_api deleteMessage -d "chat_id=$chat" -d "message_id=$(cat "$last")" -o /dev/null || :
  if [ "$sunday" = 7 ]; then rm -f "$last"; else echo "$id" > "$last"; fi
}
keep() { # giữ mấy bản gần nhất
  rclone lsf --files-only "$OFFSITE_REMOTE/$1" 2>/dev/null | grep -E '^[0-9]{8}T[0-9]{6}Z\.tar\.enc$' | sort -r | tail -n +"$(($2 + 1))" |
  while IFS= read -r old; do rclone deletefile "$OFFSITE_REMOTE/$1/$old"; done
}
to_rclone() {
  rclone copyto "$file" "$OFFSITE_REMOTE/daily/$stamp.tar.enc"
  if [ "$sunday" = 7 ]; then rclone copyto "$file" "$OFFSITE_REMOTE/weekly/$stamp.tar.enc"; fi
  keep daily 7
  keep weekly 4
}
if [ -n "${OFFSITE_TELEGRAM:-}" ]; then to_telegram; fi
if [ -n "${OFFSITE_REMOTE:-}" ]; then to_rclone; fi
echo "Đã chép $stamp ra ngoài máy chủ"
