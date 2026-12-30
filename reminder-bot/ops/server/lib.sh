# shellcheck shell=sh
# Phần dùng chung của các việc tự chạy trên máy chủ. Nạp bằng ". ops/lib.sh" khi đang đứng ở thư mục bot.
STATE=.tu-lo
mkdir -p "$STATE"
export TZ=ICT-7   # giờ Việt Nam, viết kiểu này thì máy không có bảng múi giờ cũng hiểu

setting() { # đọc một biến trong .env
  sed -n "s/^$1=//p" .env | tail -1 | tr -d '"\r'
}

now() { date +%s; }

log() { echo "$(date '+%d/%m %H:%M:%S') $*"; }

# Nhắn chủ bot qua Telegram, gửi được cả khi bot đang tắt. Ban đêm gửi không kêu chuông.
# Mã bot đưa qua stdin nên không hiện trong danh sách tiến trình của máy.
tell() {
  log "$1"
  token=$(setting TELEGRAM_BOT_TOKEN)
  chat=$(setting APP_ADMIN_TELEGRAM_IDS | cut -d, -f1 | tr -d ' ')
  [ -n "$token" ] && [ -n "$chat" ] || return 0
  # Cắt giữa một chữ có dấu thì Telegram từ chối cả tin, nên bỏ phần chữ hỏng
  text=$(printf '%s' "$1" | iconv -c -f UTF-8 -t UTF-8)
  silent=false
  case $(date +%H) in 22|23|0[0-6]) silent=true;; esac
  printf 'url = "https://api.telegram.org/bot%s/sendMessage"\n' "$token" |
    curl -sS -m 20 -K - --data-urlencode "chat_id=$chat" --data-urlencode "text=$text" -d "disable_notification=$silent" 2>/dev/null |
    grep -q '"ok":true' || log "Không nhắn được chủ bot"
}
