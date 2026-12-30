#!/usr/bin/env bash
# Đưa bản mới lên máy chủ bằng một lệnh. Chạy trên máy phát triển, trong Git Bash hoặc Linux:
#   DEPLOY_HOST=user@may-chu ops/deploy.sh thu      # chỉ thử trên bản sao dữ liệu, không đụng bot đang chạy
#   DEPLOY_HOST=user@may-chu ops/deploy.sh          # thử, đạt thì thay bản đang chạy
#   DEPLOY_HOST=user@may-chu ops/deploy.sh lui      # quay lại bản ngay trước
#   DEPLOY_HOST=user@may-chu ops/deploy.sh tu-lo    # một lần: máy chủ tự trông bot, tự lên bản phát hành mới lúc 3 giờ sáng
#   DEPLOY_HOST=user@may-chu ops/deploy.sh media    # một lần: cài bộ đọc giọng nói và hóa đơn (tải khoảng 300 MB)
# Chỉ deploy bản đã commit và đã chạy hết kiểm thử (xem .github/workflows/test.yml).
set -euo pipefail
: "${DEPLOY_HOST:?Đặt DEPLOY_HOST, ví dụ user@1.2.3.4}"
DIR=${DEPLOY_DIR:-botnhacviec-v19}
MODE=${1:-that}
cd "$(dirname "$0")/.."
OPT="-o BatchMode=yes -o ServerAliveInterval=20"
SSH="ssh $OPT $DEPLOY_HOST"
case $MODE in
  tu-lo) exec $SSH "cd $DIR && sh ops/setup.sh bat";;
  lui) RUN="sh ops/release.sh lui";;
  media)
    $SSH "mkdir -p $DIR/media $DIR/.cho-tay"
    scp $OPT -q ops/server/Dockerfile.media media-runtime/{package.json,package-lock.json,read.mjs,download.mjs} "$DEPLOY_HOST:$DIR/media/"
    scp $OPT -q ops/server/release.sh "$DEPLOY_HOST:$DIR/.cho-tay/"
    RUN="sh .cho-tay/release.sh media";;
  thu|that)
    [ -z "$(git status --porcelain -- src pom.xml frontend/src ops)" ] || { echo "Còn thay đổi chưa commit, dừng lại." >&2; exit 1; }
    command -v mvn >/dev/null && mvn -q -B -DskipTests package
    bash ops/bundle.sh target/ban
    $SSH "rm -rf $DIR/.cho-tay && mkdir -p $DIR/.cho-tay/bo"
    scp $OPT -q target/ban/* "$DEPLOY_HOST:$DIR/.cho-tay/"
    $SSH "tar -xzf $DIR/.cho-tay/ops.tar.gz -C $DIR/.cho-tay/bo --no-same-owner"
    RUN="sh .cho-tay/bo/release.sh $MODE .cho-tay";;
  *) echo "deploy.sh thu|that|lui|tu-lo|media" >&2; exit 2;;
esac
# Chạy tách rời trên máy chủ: mất mạng giữa chừng thì việc thay bản vẫn xong trọn vẹn
$SSH "cd $DIR && rm -f release.log && (nohup $RUN > release.log 2>&1; echo \"KET THUC \$?\" >> release.log) </dev/null >/dev/null 2>&1 &"
until $SSH "grep -q '^KET THUC' $DIR/release.log" 2>/dev/null; do sleep 10; done
$SSH "cat $DIR/release.log; [ $MODE != that ] || rm -rf $DIR/.cho-tay"
$SSH "grep -q '^KET THUC 0' $DIR/release.log"
