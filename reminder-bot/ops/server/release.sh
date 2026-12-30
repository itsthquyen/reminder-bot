#!/bin/sh
# Chạy trên máy chủ, đứng ở thư mục bot. Do ops/deploy.sh hoặc ops/update.sh gọi:
#   release.sh thu <thư mục bản mới>    # chỉ thử trên bản sao dữ liệu
#   release.sh that <thư mục bản mới>   # thử, đạt thì sao lưu rồi thay; lỗi thì quay lại bản cũ
#   release.sh lui                      # quay lại bản ngay trước
#   release.sh media                    # cài bộ đọc giọng nói và hóa đơn
set -eu
mode=${1:-thu}
new=${2:-}
umask 022
here=$(cd "$(dirname "$0")" && pwd)   # nơi có Dockerfile và các tệp ops đi cùng bản mới
mkdir -p .tu-lo
# Đang thay bản thì việc tự trông bot phải đứng yên
if [ -z "${DA_KHOA:-}" ]; then
  exec 9>.tu-lo/khoa
  flock -w 1200 9 || { echo "Có việc khác đang giữ máy chủ, thử lại sau"; exit 1; }
fi
counts='select (select count(*) from app_user),(select count(*) from reminder),(select count(*) from spending_entry)'
live() { docker compose exec -T db sh -c "psql -tAU \$POSTGRES_USER botnhacviec -c \"$counts\"" </dev/null; }
cleanup() {
  # -v: database thử chứa bản sao dữ liệu thật, phải xóa cùng container chứ không để lại trên ổ đĩa
  docker rm -f -v botthu-app botthu-db >/dev/null 2>&1 || :
  docker network rm botthu >/dev/null 2>&1 || :
  rm -rf .dong-goi
}
trap cleanup EXIT
started() { # tên container, số lần thử (3 giây một lần), từ lúc nào
  n=$2
  while [ "$n" -gt 0 ]; do
    docker logs --since "$3" "$1" 2>&1 | grep -q 'Started BotApplication' && return 0
    docker logs --since "$3" "$1" 2>&1 | grep -qE 'APPLICATION FAILED|Application run failed' && return 1
    n=$((n - 1)); sleep 3
  done
  return 1
}
answers() { # bot trả lời được thật, không chỉ in dòng đã khởi động
  ip=$(docker inspect -f '{{range .NetworkSettings.Networks}}{{.IPAddress}} {{end}}' "$1" | cut -d' ' -f1)
  n=20
  while [ "$n" -gt 0 ]; do
    [ "$(curl -s -m 10 -o /dev/null -w '%{http_code}' "http://$ip:8080/actuator/health" || :)" = 200 ] && return 0
    n=$((n - 1)); sleep 3
  done
  return 1
}
swap() { # thay container bằng ảnh vừa gắn tên $name
  since=$(date -u +%Y-%m-%dT%H:%M:%SZ); t=$(date +%s)
  docker compose up -d --no-deps --no-build app </dev/null 2>&1 | tail -1
  id=$(docker compose ps -q app)
  started "$id" 120 "$since" || return 1
  echo "Bot ngắt khoảng $(($(date +%s) - t)) giây"
  answers "$id"
}
install_ops() { # đổi tên đè lên để tệp đang chạy dở không bị sửa giữa chừng
  mkdir -p ops
  for f in lib tick watch update cleanup setup offsite release; do
    [ -f "$here/$f.sh" ] || continue
    cp "$here/$f.sh" "ops/.$f.moi" && mv "ops/.$f.moi" "ops/$f.sh"
  done
  # backup.sh đang được gắn vào container sao lưu nên phải ghi vào đúng tệp cũ
  if [ -f "$here/backup.sh" ] && ! cmp -s "$here/backup.sh" ops/backup.sh; then
    cat "$here/backup.sh" > ops/backup.sh
    docker compose restart backup </dev/null >/dev/null 2>&1 || echo "Chưa khởi động lại được phần sao lưu"
  fi
}
running=$(docker compose ps -q app)
name=$(docker inspect -f '{{.Config.Image}}' "$running")

if [ "$mode" = lui ]; then
  docker image inspect "$name-truoc" >/dev/null 2>&1 || { echo "Không còn bản trước"; exit 1; }
  docker tag "$name-truoc" "$name"
  swap
  # Đừng để đêm tới máy chủ lại tự lên đúng bản vừa bỏ
  [ ! -f .ban ] || cut -d' ' -f3 .ban >> .tu-lo/bo-qua
  if [ -f .ban.truoc ]; then mv .ban.truoc .ban; else rm -f .ban; fi
  echo "Đã quay lại bản trước. Dữ liệu giữ nguyên."; exit 0
fi

if [ "$mode" = media ]; then
  nice docker build -q -t bot-co-media -f media/Dockerfile.media media; rm -rf media
  echo "Đã có bộ đọc giọng nói và hóa đơn. Lần deploy tới sẽ dùng."; exit 0
fi

[ "$mode" = thu ] || [ "$mode" = that ] || { echo "release.sh thu|that|lui|media" >&2; exit 2; }
[ -f "$new/app.jar" ] || { echo "Không thấy bản mới trong “$new”"; exit 1; }
(cd "$new" && sha256sum -c --quiet SHA256SUMS) || { echo "Tệp không khớp mã kiểm tra"; exit 1; }

echo "1. Đóng gói $(cut -d' ' -f3 "$new/BAN"), bot cũ vẫn chạy"
rm -rf .dong-goi && mkdir .dong-goi && cp "$new/app.jar" "$here/Dockerfile" .dong-goi/
base=eclipse-temurin:25-jre
[ -z "$(docker images -q bot-co-media)" ] || base=bot-co-media
nice docker build -q --build-arg BASE=$base -t "$name-moi" .dong-goi
rm -rf .dong-goi

echo "2. Thử trên bản sao dữ liệu"
cleanup; docker network create --internal botthu >/dev/null
docker run -d --name botthu-db --network botthu --memory 300m -e POSTGRES_USER=botuser -e POSTGRES_PASSWORD=thu -e POSTGRES_DB=thu postgres:17 >/dev/null
n=30; until docker exec botthu-db pg_isready -q -h 127.0.0.1 -U botuser -d thu; do n=$((n - 1)); [ $n -gt 0 ] || { echo "Database thử không chạy"; exit 1; }; sleep 2; done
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
# Giữ ảnh vừa đóng gói: lần sau thay thật bằng đúng tệp này thì khỏi đóng gói lại, trên máy nhỏ mất gần 5 phút
if [ "$mode" = thu ]; then echo "Chỉ thử, chưa thay bản đang chạy"; exit 0; fi

echo "3. Sao lưu rồi thay bản"
docker compose exec -T backup sh /ops/backup.sh once </dev/null 2>&1 | tail -1
older=$(docker images -q "$name-truoc" | head -1)
docker tag "$(docker inspect -f '{{.Image}}' "$running")" "$name-truoc"
[ ! -f app.jar ] || cp -p app.jar "app.jar.ban-$(date +%Y%m%d-%H%M%S)"
cp "$new/app.jar" app.jar; cp "$here/Dockerfile" Dockerfile
docker tag "$name-moi" "$name"; docker image rm "$name-moi" >/dev/null
# Đóng gói vét hết sức của máy nhỏ. Đo ngày 30/12/2026: khởi động ngay mất 87 đến 97 giây, nghỉ 4 phút rồi mới thay thì chỉ 20 giây
echo "Nghỉ ${NGHI:-240} giây cho máy hồi sức sau khi đóng gói"; sleep "${NGHI:-240}"
if ! swap; then
  echo "Bản mới lỗi khi chạy thật, quay lại bản trước"
  docker tag "$name-truoc" "$name"; swap || echo "KHÔNG QUAY LẠI ĐƯỢC, cần xem ngay"; exit 1
fi
[ ! -f .ban ] || cp .ban .ban.truoc
cp "$new/BAN" .ban
install_ops
# Chỉ bỏ những thứ do chính tệp này để lại: ảnh của bản trước nữa, và tệp jar cũ hơn hai bản gần nhất
if [ -n "$older" ] && [ "$older" != "$(docker images -q "$name-truoc" | head -1)" ]; then docker image rm "$older" >/dev/null 2>&1 || :; fi
find . -maxdepth 1 -type f -name 'app.jar.ban-*' | sort -r | tail -n +3 | while IFS= read -r f; do rm -f -- "$f"; done
echo "Sau khi thay: $(live)"
docker compose ps --format '{{.Name}} {{.Status}}'
