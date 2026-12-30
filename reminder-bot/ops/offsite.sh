#!/bin/sh
# Mã hóa bản sao lưu mới nhất rồi chép ra ngoài máy chủ. Chạy bằng cron của máy chủ, mỗi ngày một lần.
# Cần: rclone đã nối tới nơi lưu, và tệp mật khẩu ~/.bot-offsite-key (quyền 600).
#   OFFSITE_REMOTE=ten-remote:thu-muc sh ops/offsite.sh
# Giữ mật khẩu và NOTES_ENCRYPTION_KEY ở nơi khác: mất một trong hai là không đọc lại được bản sao.
set -eu
umask 077
: "${OFFSITE_REMOTE:?Đặt OFFSITE_REMOTE, ví dụ drive:bot-backup}"
key=${OFFSITE_KEY_FILE:-$HOME/.bot-offsite-key}
[ -s "$key" ] || { echo "Thiếu tệp mật khẩu $key" >&2; exit 1; }
[ "$(stat -c %a "$key")" = 600 ] || { echo "Tệp mật khẩu phải có quyền 600" >&2; exit 1; }
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT INT TERM
# Thư mục backups thuộc về root nên đọc qua container sao lưu
stamp=$(docker compose exec -T backup sh -c "ls /backups | grep -E '^[0-9]{8}T[0-9]{6}Z$' | sort | tail -1")
echo "$stamp" | grep -Eq '^[0-9]{8}T[0-9]{6}Z$' || { echo "Chưa có bản sao lưu nào" >&2; exit 1; }
file="$tmp/$stamp.tar.enc"
docker compose exec -T backup tar -C /backups -cf - "$stamp" |
  openssl enc -aes-256-cbc -pbkdf2 -iter 600000 -salt -pass "file:$key" -out "$file"
# Giải mã thử trước khi chép đi: phải đọc được danh sách tệp và đủ dữ liệu
openssl enc -d -aes-256-cbc -pbkdf2 -iter 600000 -pass "file:$key" -in "$file" | tar -tf - | grep -q "$stamp/database.dump"
rclone copyto "$file" "$OFFSITE_REMOTE/daily/$stamp.tar.enc"
[ "$(date -u +%u)" = 7 ] && rclone copyto "$file" "$OFFSITE_REMOTE/weekly/$stamp.tar.enc"
# Giữ 7 bản ngày và 4 bản tuần
keep() {
  rclone lsf --files-only "$OFFSITE_REMOTE/$1" 2>/dev/null | grep -E '^[0-9]{8}T[0-9]{6}Z\.tar\.enc$' | sort -r | tail -n +"$(($2 + 1))" |
  while IFS= read -r old; do rclone deletefile "$OFFSITE_REMOTE/$1/$old"; done
}
keep daily 7
keep weekly 4
echo "Đã chép $stamp ra ngoài máy chủ"
