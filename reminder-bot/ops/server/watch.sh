#!/bin/sh
# Docker chỉ bật lại khi bot tắt hẳn. Tệp này lo phần còn lại: bot còn sống mà không trả lời, hoặc việc theo giờ đứng im.
# Ba phút liền không trả lời thì khởi động lại. Ba lần trong một giờ vẫn hỏng thì thôi và báo chủ bot.
set -u
. ops/lib.sh

if [ "${1:-}" = sao-luu ]; then
  # Mỗi ngày có một bản sao lưu đã thử khôi phục. Quá 30 giờ chưa có bản mới là phần sao lưu đã hỏng
  stamp=$(docker compose exec -T backup sh -c "ls /backups | grep -E '^[0-9]{8}T[0-9]{6}Z$' | sort | tail -1" </dev/null 2>/dev/null)
  if [ -z "$stamp" ]; then tell "🟠 Không thấy bản sao lưu nào trên máy chủ. Cần xem “docker compose logs --tail 50 backup”."; exit 0; fi
  made=$(date -u -d "$(echo "$stamp" | sed 's/\(....\)\(..\)\(..\)T\(..\)\(..\)\(..\)Z/\1-\2-\3 \4:\5:\6/')" +%s)
  hours=$((($(now) - made) / 3600))
  [ $hours -lt 30 ] || tell "🟠 Đã $hours giờ chưa có bản sao lưu mới. Cần xem “docker compose logs --tail 50 backup”."
  exit 0
fi

FAILS="$STATE/im"; RESTARTS="$STATE/bat-lai"; GAVE_UP="$STATE/bo-tay"
MAX_FAILS=3; MAX_RESTARTS=3; WARM_UP=420

id=$(docker compose ps -q -a app 2>/dev/null | head -1)
if [ -z "$id" ]; then log "Không thấy container của bot"; exit 0; fi
# Có người chủ động dừng bot thì không bật lại
[ "$(docker inspect -f '{{.State.Status}}' "$id" 2>/dev/null)" = running ] || exit 0

ip=$(docker inspect -f '{{range .NetworkSettings.Networks}}{{.IPAddress}} {{end}}' "$id" | cut -d' ' -f1)
code=$(curl -s -m 10 -o /dev/null -w '%{http_code}' "http://$ip:8080/actuator/health" 2>/dev/null)
if [ "$code" = 200 ]; then
  if [ -f "$FAILS" ] && [ -s "$RESTARTS" ] && [ "$(cat "$FAILS")" = cho ]; then tell "✅ Bot đã chạy lại bình thường."; fi
  rm -f "$FAILS" "$GAVE_UP"
  exit 0
fi
# Vừa khởi động thì chưa trả lời là chuyện thường
started=$(date -d "$(docker inspect -f '{{.State.StartedAt}}' "$id")" +%s)
[ $(($(now) - started)) -ge $WARM_UP ] || exit 0

fails=$(cat "$FAILS" 2>/dev/null || echo 0)
[ "$fails" = cho ] && fails=0
fails=$((fails + 1))
echo $fails > "$FAILS"
log "Bot không trả lời lần $fails (mã $code)"
[ $fails -ge $MAX_FAILS ] || exit 0

touch "$RESTARTS"
since=$(($(now) - 3600))
awk -v since=$since '$1 >= since' "$RESTARTS" > "$RESTARTS.moi" && mv "$RESTARTS.moi" "$RESTARTS"
if [ "$(wc -l < "$RESTARTS")" -ge $MAX_RESTARTS ]; then
  [ -f "$GAVE_UP" ] || tell "🔴 Bot đã được bật lại $MAX_RESTARTS lần trong một giờ mà vẫn không trả lời. Cần người xem: đăng nhập máy chủ, chạy “docker compose logs --tail 100 app”."
  touch "$GAVE_UP"
  exit 0
fi
now >> "$RESTARTS"
echo cho > "$FAILS"
[ -f "$GAVE_UP" ] || tell "🟠 Bot không trả lời trong 3 phút nên mình đang bật lại."
docker compose restart app >/dev/null 2>&1 || log "Không khởi động lại được container"
