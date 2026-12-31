#!/bin/bash
# Gọi bot ba lần, cách nhau đủ lâu để qua được lúc máy chủ thay bản mới. Không lần nào được thì kết thúc bằng lỗi để GitHub gửi email.
# Đã gửi trong ba giờ qua thì chỉ ghi lại, kẻo cứ 15 phút lại một email.
set -u
TRIES=3; WAIT=${WAIT:-45}; QUIET=10800
code=
for i in $(seq $TRIES); do
  answer=$(curl -s -m 20 -w '\n%{http_code}' "$ADDRESS")
  code=${answer##*$'\n'}
  if [ "$code" = 200 ] && [[ $answer == *'"status":"UP"'* ]]; then echo "Bot trả lời ở lần gọi thứ $i"; exit 0; fi
  echo "Lần $i: mã $code"
  [ "$i" = $TRIES ] || sleep "$WAIT"
done

if [ "$MANUAL" != true ]; then
  last=$(gh run list -R "$REPO" --workflow watch.yml --event schedule --status failure --limit 1 --json createdAt --jq '.[0].createdAt // empty')
  if [ -n "$last" ] && [ $(($(date +%s) - $(date -d "$last" +%s))) -lt $QUIET ]; then
    echo "::warning::Bot vẫn không trả lời (mã $code). Email đã gửi lúc $last nên lần này không gửi thêm."
    exit 0
  fi
fi
echo "::error::Bot không trả lời $TRIES lần liền (mã $code). Xem máy chủ còn chạy không, rồi “docker compose logs --tail 100 app”."
exit 1
