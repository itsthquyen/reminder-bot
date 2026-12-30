#!/bin/sh
# Tự lấy bản mới từ trang phát hành công khai trên GitHub. Máy chủ đi hỏi, nên không phải giao khóa vào máy chủ cho ai.
#   update.sh tim    # có bản mới thì tải về, kiểm tra tệp rồi để chờ
#   update.sh thay   # thử trên bản sao dữ liệu, đạt thì thay; lỗi thì giữ hoặc quay lại bản cũ
set -u
. ops/lib.sh
FROM=${UPDATE_FROM:-https://github.com/itsthquyen/reminder-bot/releases}
NEXT=.cho; SKIPPED="$STATE/bo-qua"; NEED_MB=2500
FILES="app.jar ops.tar.gz GHI-CHU.txt"
get() { curl -fsSL --retry 2 -m "$3" "$1" -o "$2"; }
# BAN: <giờ của commit, tính bằng giây> <mã commit> <tên bản>
valid() { grep -Eq '^[0-9]{10} [0-9a-f]{40} [A-Za-z0-9._-]{1,60}$' "$1"; }
installed() { cut -d' ' -f1 .ban 2>/dev/null | grep -E '^[0-9]{10}$' || echo 0; }

look() {
  tmp="$STATE/BAN.moi"
  get "$FROM/latest/download/BAN" "$tmp" 30 2>/dev/null || return 0   # chưa có bản nào, hoặc mất mạng
  valid "$tmp" || { log "Tệp BAN không đúng dạng"; return 0; }
  read -r made _ name < "$tmp"
  # Chỉ đi tới, không lùi: bản đưa lên bằng tay có thể mới hơn bản phát hành
  [ "$made" -gt "$(installed)" ] || return 0
  grep -qxF "$name" "$SKIPPED" 2>/dev/null && return 0
  cmp -s "$tmp" "$NEXT/BAN" && return 0
  free=$(df -Pm . | awk 'NR==2 {print $4}')
  if [ "$free" -lt $NEED_MB ]; then
    [ -f "$STATE/het-cho" ] || tell "🟠 Có bản mới $name nhưng ổ đĩa máy chủ chỉ còn $free MB nên chưa tải. Cần dọn bớt."
    touch "$STATE/het-cho"; return 0
  fi
  rm -rf "$NEXT.tai" && mkdir "$NEXT.tai"
  for f in SHA256SUMS $FILES; do
    get "$FROM/download/$name/$f" "$NEXT.tai/$f" 900 || { log "Tải $f lỗi, lần sau thử lại"; rm -rf "$NEXT.tai"; return 0; }
  done
  cp "$tmp" "$NEXT.tai/BAN"
  if ! (cd "$NEXT.tai" && sha256sum -c --quiet SHA256SUMS >/dev/null 2>&1); then log "Tệp tải về không khớp mã kiểm tra, bỏ"; rm -rf "$NEXT.tai"; return 0; fi
  rm -rf "$NEXT" "$STATE/het-cho" && mv "$NEXT.tai" "$NEXT"
  log "Đã tải bản $name, chờ tới 3 giờ sáng"
}

replace() {
  [ -f "$NEXT/BAN" ] || return 0
  read -r made _ name < "$NEXT/BAN"
  [ "$made" -gt "$(installed)" ] || { rm -rf "$NEXT"; return 0; }
  mkdir -p "$NEXT/bo" && tar -xzf "$NEXT/ops.tar.gz" -C "$NEXT/bo" --no-same-owner || { log "Không mở được ops.tar.gz"; return 0; }
  if sh "$NEXT/bo/release.sh" that "$NEXT" > release.log 2>&1; then
    away=$(sed -n 's/^Bot ngắt khoảng \([0-9]*\) giây.*/\1/p' release.log | tail -1)
    tell "🚀 Bot vừa tự lên bản mới $name lúc $(date +%H:%M), ngắt ${away:-?} giây.
$(head -n 14 "$NEXT/GHI-CHU.txt")"
    rm -rf "$NEXT"
  else
    echo "$name" >> "$SKIPPED"
    rm -rf "$NEXT"
    tell "🟠 Bản mới $name không đạt nên chưa dùng được. Bot vẫn chạy bản cũ.
Lý do: $(tail -n 3 release.log | cut -c1-300)"
  fi
}

case "${1:-tim}" in
  tim) look;;
  thay) replace;;
  *) echo "update.sh tim|thay" >&2; exit 2;;
esac
