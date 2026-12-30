#!/usr/bin/env bash
# Đưa bản mới lên máy chủ bằng một lệnh. Chạy trên máy phát triển, trong Git Bash hoặc Linux:
#   DEPLOY_HOST=user@may-chu ops/deploy.sh thu      # chỉ thử trên bản sao dữ liệu, không đụng bot đang chạy
#   DEPLOY_HOST=user@may-chu ops/deploy.sh          # thử, đạt thì thay bản đang chạy
#   DEPLOY_HOST=user@may-chu ops/deploy.sh lui      # quay lại bản ngay trước
#   DEPLOY_HOST=user@may-chu ops/deploy.sh media    # một lần: cài bộ đọc giọng nói và hóa đơn (tải khoảng 300 MB)
# Chỉ deploy bản đã commit và đã chạy hết kiểm thử (xem .github/workflows/test.yml).
set -euo pipefail
: "${DEPLOY_HOST:?Đặt DEPLOY_HOST, ví dụ user@1.2.3.4}"
DIR=${DEPLOY_DIR:-botnhacviec-v19}
MODE=${1:-that}
cd "$(dirname "$0")/.."
SSH="ssh -o BatchMode=yes -o ServerAliveInterval=20 $DEPLOY_HOST"
if [ "$MODE" = media ]; then
  $SSH "mkdir -p $DIR/media"
  scp -o BatchMode=yes -q ops/server/Dockerfile.media media-runtime/{package.json,package-lock.json,read.mjs,download.mjs} "$DEPLOY_HOST:$DIR/media/"
elif [ "$MODE" != lui ]; then
  [ -z "$(git status --porcelain -- src pom.xml frontend/src ops)" ] || { echo "Còn thay đổi chưa commit, dừng lại." >&2; exit 1; }
  command -v mvn >/dev/null && mvn -q -B -DskipTests package
  JAR=$(ls target/reminder-bot-*.jar | head -1)
  SUM=$(sha256sum "$JAR" | cut -d' ' -f1)
  scp -o BatchMode=yes -q "$JAR" "$DEPLOY_HOST:$DIR/app.jar.new"
  scp -o BatchMode=yes -q ops/server/Dockerfile "$DEPLOY_HOST:$DIR/Dockerfile.new"
  scp -o BatchMode=yes -q ops/backup.sh "$DEPLOY_HOST:$DIR/backup.sh.new"
  $SSH "cd $DIR && [ \"\$(sha256sum app.jar.new | cut -d' ' -f1)\" = $SUM ]" || { echo "Tệp tải lên bị hỏng" >&2; exit 1; }
fi
scp -o BatchMode=yes -q ops/server/release.sh "$DEPLOY_HOST:$DIR/release.sh"
# Chạy tách rời trên máy chủ: mất mạng giữa chừng thì việc thay bản vẫn xong trọn vẹn
$SSH "cd $DIR && (nohup sh release.sh $MODE > release.log 2>&1; echo \"KET THUC \$?\" >> release.log) </dev/null >/dev/null 2>&1 &"
until $SSH "grep -q '^KET THUC' $DIR/release.log" 2>/dev/null; do sleep 10; done
$SSH "cat $DIR/release.log"
$SSH "grep -q '^KET THUC 0' $DIR/release.log"
