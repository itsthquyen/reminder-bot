#!/bin/bash
# Thử watch-bot.sh với curl và gh giả, không gọi mạng.
set -u
here=$(cd "$(dirname "$0")" && pwd); T=$(mktemp -d); export T; trap 'rm -rf "$T"' EXIT; bad=0
cat > "$T/curl" <<'X'
#!/bin/bash
n=$(($(cat "$T/calls" 2>/dev/null || echo 0) + 1)); echo $n > "$T/calls"
[ $n -ge "$UP_FROM" ] && printf '{"status":"UP"}\n200' || printf 'Bad Gateway\n502'
X
cat > "$T/gh" <<'X'
#!/bin/bash
echo "$LAST_MAIL"
X
chmod +x "$T/curl" "$T/gh"
# check <tên> <mã kết thúc mong đợi> <chữ phải có> ; UP_FROM là lần gọi đầu tiên bot trả lời
check() {
  rm -f "$T/calls"
  out=$(PATH="$T:$PATH" WAIT=0 ADDRESS=http://bot REPO=a/b bash "$here/watch-bot.sh"); got=$?
  if [ $got = "$2" ] && [[ $out == *"$3"* ]]; then echo "đạt: $1"; else echo "HỎNG: $1 → mã $got: $out"; bad=1; fi
}
export MANUAL=false LAST_MAIL='' UP_FROM=1
check "bot sống" 0 "lần gọi thứ 1"
UP_FROM=3; check "đang thay bản mới, lần thứ ba mới trả lời" 0 "lần gọi thứ 3"
UP_FROM=99; check "bot chết thì báo lỗi để có email" 1 "::error::"
LAST_MAIL=$(date -u -d '-40 minutes' +%FT%TZ); check "vừa gửi email 40 phút trước" 0 "::warning::"
LAST_MAIL=$(date -u -d '-4 hours' +%FT%TZ); check "bốn giờ rồi vẫn chết thì nhắc lại" 1 "::error::"
LAST_MAIL=$(date -u -d '-40 minutes' +%FT%TZ); MANUAL=true; check "bấm chạy tay để thử thì luôn báo lỗi" 1 "::error::"
exit $bad
