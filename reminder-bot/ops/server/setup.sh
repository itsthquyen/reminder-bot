#!/bin/sh
# Bật hoặc tắt phần máy chủ tự lo. Chạy nhiều lần cũng chỉ có một dòng cron.
#   setup.sh bat | tat | xem
set -eu
cd "$(dirname "$0")/.."
others() { crontab -l 2>/dev/null | grep -v "cd $PWD && sh ops/tick.sh" || :; }
case "${1:-xem}" in
  bat)
    for f in lib tick watch update cleanup offsite release; do [ -f "ops/$f.sh" ] || { echo "Thiếu ops/$f.sh, deploy một lần trước đã" >&2; exit 1; }; done
    mkdir -p .tu-lo
    { others; echo "* * * * * cd $PWD && sh ops/tick.sh >> .tu-lo/nhat-ky 2>&1"; } | crontab -
    echo "Đã bật. Nhật ký: $PWD/.tu-lo/nhat-ky"
    # Vừa báo cho chủ bot, vừa thử luôn đường nhắn mà các việc sau sẽ dùng khi có chuyện
    . ops/lib.sh
    tell "🛠️ Máy chủ đã bật phần tự lo: tự bật lại khi bot treo, tự lên bản phát hành mới lúc 3 giờ sáng, báo bạn khi có trục trặc.";;
  tat) others | crontab -; echo "Đã tắt. Không xóa gì khác.";;
  xem) crontab -l 2>/dev/null | grep 'ops/tick.sh' || echo "Chưa bật"; tail -n 15 .tu-lo/nhat-ky 2>/dev/null || :;;
  *) echo "setup.sh bat|tat|xem" >&2; exit 2;;
esac
