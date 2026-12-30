#!/bin/sh
# Chạy trên máy chủ, được ops/deploy.sh gọi: release.sh that|thu|lui|media
set -eu
mode=${1:-that}
umask 022
counts='select (select count(*) from app_user),(select count(*) from reminder),(select count(*) from spending_entry)'
live() { docker compose exec -T db sh -c "psql -tAU \$POSTGRES_USER botnhacviec -c \"$counts\"" </dev/null; }
cleanup() {
  docker rm -f botthu-app botthu-db >/dev/null 2>&1 || :
  docker network rm botthu >/dev/null 2>&1 || :
}
trap cleanup EXIT
started() { # tên container, số lần thử (3 giây một lần)
  n=$2
  while [ "$n" -gt 0 ]; do
    docker logs --since "$3" "$1" 2>&1 | grep -q 'Started BotApplication' && return 0
    docker logs --since "$3" "$1" 2>&1 | grep -qE 'APPLICATION FAILED|Application run failed' && return 1
    n=$((n - 1)); sleep 3
  done
  return 1
}
swap() { # thay container bằng ảnh botnhacviec-v19-app:latest vừa gắn
  since=$(date -u +%Y-%m-%dT%H:%M:%SZ); t=$(date +%s)
  docker compose up -d --no-deps --no-build app </dev/null 2>&1 | tail -1
  started "$(docker compose ps -q app)" 120 "$since" || return 1
  echo "Bot ngắt khoảng $(($(date +%s) - t)) giây"
}
image=$(docker compose images -q app | head -1)
name=$(docker inspect -f '{{.Config.Image}}' "$(docker compose ps -q app)")
if [ "$mode" = lui ]; then
  docker image inspect "$name-truoc" >/dev/null || { echo "Không còn bản trước"; exit 1; }
  docker tag "$name-truoc" "$name"
  swap; echo "Đã quay lại bản trước. Dữ liệu giữ nguyên."; exit 0
fi

if [ "$mode" = media ]; then
  nice docker build -q -t bot-co-media -f media/Dockerfile.media media; rm -rf media
  echo "Đã có bộ đọc giọng nói và hóa đơn. Lần deploy tới sẽ dùng."; exit 0
fi

echo "1. Đóng gói bản mới, bot cũ vẫn chạy"
rm -rf .dong-goi && mkdir .dong-goi && mv app.jar.new .dong-goi/app.jar && mv Dockerfile.new .dong-goi/Dockerfile
base=eclipse-temurin:25-jre
[ -z "$(docker images -q bot-co-media)" ] || base=bot-co-media
nice docker build -q --build-arg BASE=$base -t "$name-moi" .dong-goi
echo "2. Thử trên bản sao dữ liệu"
cleanup; docker network create --internal botthu >/dev/null
docker run -d --name botthu-db --network botthu --memory 300m -e POSTGRES_USER=botuser -e POSTGRES_PASSWORD=thu -e POSTGRES_DB=thu postgres:17 >/dev/null
n=30; until docker exec botthu-db pg_isready -q -h 127.0.0.1 -U botuser -d thu; do n=$((n - 1)); [ $n -gt 0 ]; sleep 2; done
docker compose exec -T db sh -c 'pg_dump --no-owner --no-privileges -U $POSTGRES_USER botnhacviec' </dev/null | docker exec -i botthu-db psql -q -U botuser thu >/dev/null 2>&1
since=$(date -u +%Y-%m-%dT%H:%M:%SZ)
docker run -d --name botthu-app --network botthu --memory 800m --env-file .env -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_URL=jdbc:postgresql://botthu-db:5432/thu -e DB_USER=botuser -e DB_PASSWORD=thu -e TELEGRAM_ENABLED=false -e ZALO_ENABLED=false \
  -e TELEGRAM_BOT_TOKEN=x -e APP_SCHEDULER_ENABLED=false -e AI_ENABLED=false -e HEARTBEAT_URL= -e HEARTBEAT_BACKUP_URL= -e APP_DATA_DIR=/tmp/data "$name-moi" >/dev/null
started botthu-app 120 "$since" || { docker logs --tail 30 botthu-app 2>&1 | cut -c1-300; echo "Bản mới không khởi động được. Bot đang chạy giữ nguyên."; exit 1; }
docker logs botthu-app 2>&1 | grep -E 'Started BotApplication| ERROR ' | cut -c1-200
before=$(live); copy=$(docker exec botthu-db psql -tAU botuser thu -c "$counts")
echo "Người dùng|lời nhắc|khoản thu chi: đang chạy $before, bản sao sau nâng cấp $copy"
[ "$before" = "$copy" ] || { echo "Số liệu lệch. Bot đang chạy giữ nguyên."; exit 1; }
cleanup
if [ "$mode" = thu ]; then echo "Chỉ thử, chưa thay bản đang chạy"; docker image rm "$name-moi" >/dev/null; exit 0; fi

echo "3. Sao lưu rồi thay bản"
docker compose exec -T backup sh /ops/backup.sh once </dev/null 2>&1 | tail -1
docker tag "$image" "$name-truoc"
[ ! -f app.jar ] || cp -p app.jar app.jar.truoc
cp .dong-goi/app.jar app.jar; cp .dong-goi/Dockerfile Dockerfile; rm -rf .dong-goi
docker tag "$name-moi" "$name"; docker image rm "$name-moi" >/dev/null
echo "Nghỉ 60 giây cho máy hồi sức sau khi đóng gói"; sleep 60
if ! swap; then
  echo "Bản mới lỗi khi chạy thật, quay lại bản trước"
  docker tag "$name-truoc" "$name"; swap || echo "KHÔNG QUAY LẠI ĐƯỢC, cần xem ngay"; exit 1
fi
if [ -f backup.sh.new ]; then cat backup.sh.new > ops/backup.sh; rm backup.sh.new; docker compose restart backup </dev/null >/dev/null 2>&1; fi
echo "Sau khi thay: $(live)"
docker compose ps --format '{{.Name}} {{.Status}}'
