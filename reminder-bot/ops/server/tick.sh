#!/bin/sh
# Cron gọi mỗi phút, và đây là dòng cron duy nhất. Lịch của từng việc nằm trong tệp này nên đi theo bản mới.
#   Mỗi phút: bot còn trả lời không.     Mỗi 10 phút: có bản mới trên GitHub không.
#   02:30: chép bản sao lưu ra ngoài.    03:00: thay bản đang chờ.    Chủ nhật 04:30: dọn máy.    09:00: sao lưu còn chạy không.
set -u
cd "$(dirname "$0")/.." || exit 1
. ops/lib.sh
# Đang thay bản, hoặc vòng trước chưa xong, thì bỏ qua vòng này
exec 9>"$STATE/khoa"
flock -n 9 || exit 0
export DA_KHOA=1

sh ops/watch.sh
at=$(date +%H%M)
case $at in
  0230) sh ops/offsite.sh tu-dong;;
  03[0-2]0) sh ops/update.sh thay;;
  0430) [ "$(date +%u)" = 7 ] && sh ops/cleanup.sh tu-dong;;
  0900) sh ops/watch.sh sao-luu;;
  *0) sh ops/update.sh tim;;
esac
# Nhật ký chỉ giữ phần gần đây
if [ "$at" = 0500 ] && [ -f "$STATE/nhat-ky" ]; then tail -n 2000 "$STATE/nhat-ky" > "$STATE/nhat-ky.moi" && cat "$STATE/nhat-ky.moi" > "$STATE/nhat-ky"; rm -f "$STATE/nhat-ky.moi"; fi
exit 0
