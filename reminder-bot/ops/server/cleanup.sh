#!/bin/sh
# Dọn máy chủ. Chỉ đụng tới: tệp jar cũ (giữ 3 bản gần nhất), ảnh Docker cũ của chính bot này, ảnh không tên,
# bộ đệm đóng gói quá 7 ngày. Không bao giờ đụng tới dữ liệu, bản sao lưu hay volume.
#   cleanup.sh xem      # chỉ liệt kê
#   cleanup.sh that     # dọn, và cho phép tự dọn mỗi tuần từ nay
#   cleanup.sh tu-dong  # cron gọi: chỉ dọn khi đã được cho phép
set -u
cd "$(dirname "$0")/.." || exit 1
. ops/lib.sh
ALLOWED="$STATE/duoc-don"; KEEP=3
old_jars() { find . -maxdepth 1 -type f \( -name 'app.jar.before-*' -o -name app.jar.bak \) -printf '%T@ %f\n' | sort -rn | tail -n +$((KEEP + 1)) | cut -d' ' -f2; }
old_images() { docker images --format '{{.Repository}}:{{.Tag}}' | grep -E '^botnhacviec[a-z0-9-]*-app:before-' || :; }
free_mb() { df -Pm . | awk 'NR==2 {print $4}'; }

show() {
  echo "Còn trống: $(free_mb) MB"
  echo "Tệp jar cũ sẽ xóa:"; old_jars | while IFS= read -r f; do du -m "$f" | awk '{print "  " $2 " (" $1 " MB)"}'; done
  echo "Ảnh cũ của bot sẽ xóa:"; old_images | sed 's/^/  /'
  docker system df
}
clean() {
  before=$(free_mb)
  old_jars | while IFS= read -r f; do rm -f -- "$f" && echo "Đã xóa $f"; done
  old_images | while IFS= read -r i; do docker image rm "$i" >/dev/null 2>&1 && echo "Đã xóa ảnh $i"; done
  docker image prune -f | tail -1
  docker builder prune -f --filter until=168h | tail -1
  echo "Lấy lại $(($(free_mb) - before)) MB"
}
case "${1:-xem}" in
  xem) show;;
  that) clean; touch "$ALLOWED";;
  tu-dong) [ ! -f "$ALLOWED" ] || clean;;
  *) echo "cleanup.sh xem|that|tu-dong" >&2; exit 2;;
esac
