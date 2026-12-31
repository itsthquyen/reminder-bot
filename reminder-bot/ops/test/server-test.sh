#!/usr/bin/env bash
# Thử các tệp tự chạy trên máy chủ với docker, curl, crontab giả. Không cần Docker, không gọi ra mạng.
#   bash ops/test/server-test.sh          # mọi phần, chạy song song
#   bash ops/test/server-test.sh len-ban  # một phần
set -uo pipefail
cd "$(dirname "$0")/.."
SELF=$PWD/test/$(basename "$0")
if [ $# = 0 ]; then
  out=$(mktemp -d); trap 'rm -rf "$out"' EXIT; bad=0
  for part in trong-bot len-ban ban-loi viec-khac; do (bash "$SELF" $part > "$out/$part" 2>&1; echo $? > "$out/$part.ma") & done; wait
  for part in trong-bot len-ban ban-loi viec-khac; do cat "$out/$part"; [ "$(cat "$out/$part.ma")" = 0 ] || bad=1; done
  [ $bad = 0 ] && echo "ĐẠT HẾT"; exit $bad
fi
OPS=$PWD; T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
bad=0
wrong() { # trên GitHub thì hiện luôn trên trang kết quả, khỏi phải mở nhật ký
  echo "  HỎNG: $1"; bad=$((bad + 1)); [ -z "${GITHUB_ACTIONS:-}" ] || echo "::error title=server-test::${1//$'\n'/%0A}"
}
ok() { if [ "$2" = "$3" ]; then echo "  đạt: $1"; else wrong "$1 · mong “$3” · được “$2”"; fi; }
has() { if grep -qF -- "$2" "$3" 2>/dev/null; then echo "  đạt: $1"; else wrong "$1 · không thấy “$2”"; fi; }

fresh() { # một máy chủ giả mới tinh
  cd "$T"; rm -rf bot web bin; mkdir -p bot/ops web bin bot/.tu-lo
  cp "$OPS"/server/*.sh "$OPS"/{backup,offsite}.sh bot/ops/
  printf 'TELEGRAM_BOT_TOKEN=123:abc\nAPP_ADMIN_TELEGRAM_IDS=777\n' > bot/.env
  echo 200 > health; echo running > status; echo 100000 > age; : > sent; : > calls; echo 0 > broken; echo 12:00 > clock; echo 3 > weekday; echo 0 > second; "$REAL_DATE" -u +%Y%m%dT%H%M%SZ > stamp
  cat > bin/docker <<'D'
#!/usr/bin/env bash
echo "docker $*" >> "$T/calls"
case "$*" in
  *"State.Status"*) cat "$T/status";;
  *"State.StartedAt"*) echo "@$(( $(command date +%s) - $(cat "$T/age") ))";;
  *IPAddress*) echo "10.0.0.2 ";;
  *Config.Image*) echo bot-app;;
  *"{{.Image}}"*) echo sha256:cu;;
  "compose ps"*"-q"*) echo c1;;
  "compose restart app") echo 5 > "$T/age";;
  "compose exec -T db"*) [ "${3:-}${4:-}" = "-Tdb" ] && case "$*" in *pg_dump*) echo dump;; *) echo "4|11|57";; esac;;
  "compose exec -T backup sh /ops/backup.sh once") echo "Backup complete";;
  "compose exec -T backup sh -c"*) cat "$T/stamp";;
  "compose exec -T backup tar"*) s=$(cat "$T/stamp"); mkdir -p "$T/x/$s"; echo d > "$T/x/$s/database.dump"; tar -C "$T/x" -cf - "$s";;
  "exec botthu-db psql"*) [ "$(cat "$T/broken")" = lech ] && echo "4|11|50" || echo "4|11|57";;
  "exec -i botthu-db"*) cat >/dev/null;;
  "logs"*botthu-app*) [ "$(cat "$T/broken")" = thu ] && echo "APPLICATION FAILED TO START" || echo "Started BotApplication in 30 seconds";;
  "logs"*) if [ "$(cat "$T/broken")" = that ] && ! grep -q "tag bot-app-truoc bot-app" "$T/calls"; then echo "Application run failed"; else echo "Started BotApplication in 40 seconds"; fi;;
  "image inspect"*) exit 0;;
esac
exit 0
D
  cat > bin/curl <<'C'
#!/usr/bin/env bash
out=; url=; args=("$@"); config=
for ((i = 0; i < ${#args[@]}; i++)); do case ${args[i]} in -o) out=${args[i+1]};; -K) config=$(cat);; http*) url=${args[i]};; "text="*) echo "${args[i]#text=}" >> "$T/sent";; *document=@*) echo TEP >> "$T/sent"; cp "${args[i]#*document=@}" "$T/da-gui";; esac; done
[ -z "$config" ] || url=$(echo "$config" | sed 's/.*"\(.*\)"/\1/')
case $url in
  */actuator/health) code=$(cat "$T/health"); [ "$code" = im ] && { printf 000; exit 28; }; printf %s "$code";;
  *api.telegram.org/file/*) if [ "$(cat "$T/broken")" = chat ]; then echo hong > "$out"; else cp "$T/da-gui" "$out"; fi;;
  *api.telegram.org*sendDocument) echo '{"ok":true,"result":{"message_id":42,"document":{"file_name":"a.enc","file_id":"BQ-1","file_size":9}}}';;
  *api.telegram.org*getFile) echo '{"ok":true,"result":{"file_id":"BQ-1","file_path":"documents\/file_1.enc"}}';;
  *api.telegram.org*) echo '{"ok":true}';;
  *latest/download/BAN) [ -f "$T/web/BAN" ] && cp "$T/web/BAN" "$out" || exit 22;;
  *releases/download/*) [ -f "$T/web/${url##*/}" ] && cp "$T/web/${url##*/}" "$out" || exit 22;;
esac
C
  # Tên tệp jar cũ tính tới giây. Máy nhanh thay mấy bản trong cùng một giây, nên ở đây mỗi lần hỏi là một giây mới
  cat > bin/date <<'E'
#!/usr/bin/env bash
c=$(cat "$T/clock"); case "$*" in +%H%M) echo "${c/:/}";; +%H) echo "${c%:*}";; +%H:%M) echo "$c";; +%u) cat "$T/weekday";;
  +%Y%m%d-%H%M%S) n=$(($(cat "$T/second") + 1)); echo $n > "$T/second"; printf '20260101-%06d\n' $n;; *) exec "$REAL_DATE" "$@";; esac
E
  printf '#!/usr/bin/env bash\nexit 0\n' > bin/sleep; cp bin/sleep bin/flock; cp bin/sleep bin/nice
  printf '#!/usr/bin/env bash\nexec "$@"\n' > bin/nice
  printf '#!/usr/bin/env bash\nif [ "${1:-}" = -l ]; then cat "$T/cron" 2>/dev/null; else cat > "$T/cron.moi" && mv "$T/cron.moi" "$T/cron"; fi\n' > bin/crontab
  chmod +x bin/*; cd bot
}
REAL_DATE=$(command -v date); export T REAL_DATE
release() { # đăng một bản phát hành giả: giờ, tên
  echo "$1 $(printf '%040d' 7) $2" > "$T/web/BAN"; echo "jar $2" > "$T/web/app.jar"; printf 'Có gì mới:\n• Sửa một lỗi\n' > "$T/web/GHI-CHU.txt"
  tar -czf "$T/web/ops.tar.gz" -C "$OPS/server" release.sh Dockerfile lib.sh tick.sh watch.sh update.sh cleanup.sh setup.sh -C .. backup.sh offsite.sh
  (cd "$T/web" && sha256sum app.jar ops.tar.gz GHI-CHU.txt BAN > SHA256SUMS)
}
tick() { local i; for ((i = 0; i < ${1:-1}; i++)); do PATH="$T/bin:$PATH" NGHI=0 bash -c 'sh ops/tick.sh' >> "$T/log" 2>&1; done; }
at() { echo "$1" > "$T/clock"; }
export PATH="$T/bin:$PATH"

case $1 in
trong-bot)
echo "Bot im 3 phút thì bật lại, không bật vô hạn"
fresh; at 12:01; tick 3; ok "bot khỏe thì không làm gì" "$(grep -c 'restart app' "$T/calls")" 0
echo im > "$T/health"; tick 2; ok "im 2 phút chưa bật lại" "$(grep -c 'restart app' "$T/calls")" 0
tick 1; ok "im 3 phút thì bật lại" "$(grep -c 'restart app' "$T/calls")" 1; has "nhắn chủ bot" "không trả lời" "$T/sent"
tick 5; ok "đang khởi động thì chờ" "$(grep -c 'restart app' "$T/calls")" 1
echo 200 > "$T/health"; tick 1; has "báo đã chạy lại" "đã chạy lại bình thường" "$T/sent"
echo 503 > "$T/health"; for _ in 1 2 3 4; do echo 100000 > "$T/age"; tick 3; done
ok "tối đa 3 lần một giờ" "$(grep -c 'restart app' "$T/calls")" 3; has "báo bó tay" "Cần người xem" "$T/sent"
n=$(wc -l < "$T/sent"); tick 5; ok "không nhắn đi nhắn lại" "$(wc -l < "$T/sent")" "$n"
fresh; at 12:01; echo im > "$T/health"; echo exited > "$T/status"; tick 5; ok "người ta chủ động dừng thì thôi" "$(grep -c 'restart app' "$T/calls")" 0
;;
len-ban)
echo "Tự lên bản mới"
fresh; at 12:10; tick; ok "chưa có bản nào thì im" "$(cat "$T/sent")" ""
release 1798000000 ban-moi; tick; ok "tải về để chờ" "$(cut -d' ' -f3 .cho/BAN)" ban-moi; ok "chưa thay giữa ngày" "$(cat .ban 2>/dev/null)" ""
at 03:00; tick; ok "3 giờ sáng thì thay" "$(cut -d' ' -f3 .ban)" ban-moi; ok "đúng tệp mới" "$(cat app.jar)" "jar ban-moi"
has "nhắn đã lên bản mới" "tự lên bản mới ban-moi" "$T/sent"; has "kèm có gì mới" "Sửa một lỗi" "$T/sent"; ok "có tệp ops mới" "$(ls ops/tick.sh)" ops/tick.sh
echo cu > app.jar.before-20261222
for i in 1 2 3; do release 179810000$i ban-$i; at 12:10; tick; at 03:00; tick; done
ok "lên liền ba bản" "$(cut -d' ' -f3 .ban)" ban-3; ok "chỉ giữ hai jar gần nhất do mình để lại" "$(ls app.jar.ban-* | wc -l)" 2
ok "không đụng jar cũ của người khác" "$(cat app.jar.before-20261222)" cu; release 1798000000 ban-moi; : > "$T/calls"
at 03:10; tick; at 12:20; tick; ok "không thay lại lần nữa" "$(grep -c 'docker build' "$T/calls")" 0
release 1797000000 ban-cu; tick; ok "không lùi về bản cũ hơn" "$(ls .cho 2>/dev/null)" ""
release 1799000000 ban-hong-tep; echo x >> "$T/web/app.jar"; tick; ok "tệp hỏng thì bỏ" "$(ls .cho 2>/dev/null)" "";;
ban-loi)
echo "Bản mới bị lỗi"
fresh; at 12:10; echo "1798000000 $(printf '%040d' 7) ban-moi" > .ban
echo thu > "$T/broken"; release 1799100000 ban-loi; tick; at 03:00; tick
ok "không khởi động được thì giữ bản cũ" "$(cut -d' ' -f3 .ban)" ban-moi; has "nhắn lý do" "ban-loi không đạt" "$T/sent"
at 12:30; tick; ok "bản lỗi không tải lại" "$(ls .cho 2>/dev/null)" ""
echo lech > "$T/broken"; release 1799200000 ban-lech; tick; at 03:00; tick; ok "lệch số liệu thì giữ bản cũ" "$(cut -d' ' -f3 .ban)" ban-moi
echo that > "$T/broken"; release 1799300000 ban-loi-that; at 12:40; tick; at 03:00; tick
ok "lỗi lúc chạy thật thì quay lại" "$(cut -d' ' -f3 .ban)" ban-moi; ok "xóa luôn bản sao dữ liệu" "$(grep -c 'docker rm -f botthu' "$T/calls")" 0; has "xóa kèm volume" "docker rm -f -v botthu-app botthu-db" "$T/calls"; ok "gắn lại ảnh cũ" "$(grep -c 'tag bot-app-truoc bot-app' "$T/calls")" 1
echo 0 > "$T/broken"; release 1799400000 ban-tot; at 12:50; tick; at 03:00; tick; ok "bản sau vẫn lên được" "$(cut -d' ' -f3 .ban)" ban-tot
sh ops/release.sh lui > "$T/lui" 2>&1; has "lùi tay được" "Đã quay lại bản trước" "$T/lui"; at 13:00; tick; ok "lùi rồi thì không tự lên lại" "$(ls .cho 2>/dev/null)" ""
;;
viec-khac)
echo "Bật tự lo, dọn máy, chép bản sao"
fresh; echo "5 5 * * * viec-khac" > "$T/cron"; sh ops/setup.sh bat >/dev/null; sh ops/setup.sh bat >/dev/null
ok "chỉ một dòng cron" "$(grep -c 'ops/tick.sh' "$T/cron")" 1; has "giữ việc khác" "viec-khac" "$T/cron"
sh ops/setup.sh tat >/dev/null; ok "tắt được" "$(grep -c 'ops/tick.sh' "$T/cron")" 0; has "báo chủ bot khi bật" "Máy chủ đã bật phần tự lo" "$T/sent"; : > "$T/sent"
for i in 1 2 3 4 5; do echo j > "app.jar.before-$i"; touch -d "2026-12-0$i" "app.jar.before-$i"; done; echo j > app.jar
echo 7 > "$T/weekday"; at 04:30; tick; ok "chưa cho phép thì không dọn" "$(ls app.jar.before-* | wc -l)" 5
sh ops/cleanup.sh xem > "$T/xem"; ok "xem thì không xóa" "$(ls app.jar.before-* | wc -l)" 5; has "liệt kê jar cũ" "app.jar.before-1" "$T/xem"
sh ops/cleanup.sh that >/dev/null; ok "giữ 3 bản mới nhất" "$(ls app.jar.before-* | tr '\n' ' ')" "app.jar.before-3 app.jar.before-4 app.jar.before-5 "; ok "không đụng app.jar" "$(cat app.jar)" j
ok "không đụng volume" "$(grep -c volume "$T/calls")" 0
at 09:00; tick; ok "sao lưu còn chạy thì im" "$(cat "$T/sent")" ""
echo 20261201T000000Z > "$T/stamp"; tick; has "sao lưu ngừng chạy thì báo" "chưa có bản sao lưu mới" "$T/sent"; : > "$T/sent"
at 02:30; tick; ok "chưa cài thì không chép" "$(cat "$T/sent")" ""
echo OFFSITE_TELEGRAM=co > .offsite; export HOME=$T; rm -f "$T/.bot-offsite-key"; tick; has "thiếu mật khẩu thì báo" "Thiếu tệp mật khẩu" "$T/sent"
echo khoa > "$T/.bot-offsite-key"; chmod 600 "$T/.bot-offsite-key"
if [ "$(stat -c %a "$T/.bot-offsite-key")" = 600 ]; then
  tick; has "gửi bản mã hóa vào chat" TEP "$T/sent"; ok "tải về thử thấy khớp thì im" "$(grep -c 'không khớp' "$T/sent")" 0
  echo chat > "$T/broken"; : > "$T/sent"; tick; has "tải về không khớp thì báo" "không khớp" "$T/sent"; echo 0 > "$T/broken"
  echo 7 > "$T/weekday"; : > "$T/sent"; tick; has "chưa cất khóa thì Chủ nhật nhắc" "chưa ai xác nhận đã cất mật khẩu" "$T/sent"
  sh ops/offsite.sh da-cat >/dev/null; : > "$T/sent"; tick; ok "cất rồi thì thôi nhắc" "$(grep -c 'cất mật khẩu' "$T/sent")" 0
  rm -f .offsite "$T/.bot-offsite-key"; echo NOTES_ENCRYPTION_KEY=khoa-ghi-chu >> .env
  sh ops/offsite.sh bat > "$T/bat" 2>&1; has "một lệnh là bật xong" "Đã chép" "$T/bat"
  made=$(cat "$T/.bot-offsite-key"); ok "có tạo mật khẩu, đủ dài" "$([ ${#made} -ge 60 ] && echo co)" co; ok "không hiện mật khẩu" "$(grep -cF "$made" "$T/bat")" 0
  sh ops/offsite.sh bat >/dev/null 2>&1; ok "bật lại không đổi mật khẩu" "$(cat "$T/.bot-offsite-key")" "$made"
  sh ops/offsite.sh xem-khoa > "$T/khoa"; has "xem được mật khẩu" "$made" "$T/khoa"; has "xem được khóa ghi chú" khoa-ghi-chu "$T/khoa"
else echo "  bỏ qua: máy này không có quyền tệp kiểu Linux"; fi;;
*) echo "server-test.sh [trong-bot|len-ban|ban-loi|viec-khac]" >&2; exit 2;;
esac
[ $bad = 0 ] || { echo "$bad chỗ hỏng"; tail -40 "$T/log"; exit 1; }
