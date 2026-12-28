#!/usr/bin/env bash
# Ảnh chụp câu trả lời của bot để so trước và sau khi refactor.
#   scripts/reply-snapshot.sh chup <thư-mục>          chạy đủ kiểm thử, ghi mọi câu bot trả lời và dữ liệu đã lưu
#   scripts/reply-snapshot.sh so <thư-mục-a> <thư-mục-b>
# Cần biên dịch trước: mvn -o test-compile. Bảy phần chạy song song, mỗi phần một bản sao riêng.
set -u
BOT=$(cd "$(dirname "$0")/.." && pwd)
if [ "${1:-}" = so ]; then
  for d in "$2" "$3"; do [ "$(ls "$d"/*.txt 2>/dev/null | wc -l)" -gt 50 ] || { echo "LỖI: $d không đủ file ảnh chụp"; exit 2; }; done
  diff -rq "$2" "$3" && echo "GIỐNG HỆT: $(ls "$2" | wc -l) file" && exit 0
  diff -r "$2" "$3" | cut -c1-400 | head -"${LINES_SHOWN:-60}"; exit 1
fi
[ "${1:-}" = chup ] && [ -n "${2:-}" ] || { sed -n 2,6p "$0"; exit 2; }
mkdir -p "$2"; OUT=$(cd "$2" && pwd); rm -f "$OUT"/*.txt
command -v cygpath >/dev/null && OUT=$(cygpath -m "$OUT")
WORK=${SNAPSHOT_WORK:-$(mktemp -d)}
HEAVY=(DialogueRegressionTest FeatureTalkTest,ContextTalkTest ContextDialogueTest,AccountControlTest VietnameseCorpusTest,AssistantFlowTest)
REST=$(find "$BOT/src/test/java" -name '*Test.java' -exec basename {} .java \; | grep -vxF "$(printf '%s\n' "${HEAVY[@]}" | tr ',' '\n')" | sort)
PARTS=("${HEAVY[@]}"); for k in 0 1 2; do PARTS+=("$(echo "$REST" | awk -v k=$k 'NR%3==k' | paste -sd,)"); done
for i in "${!PARTS[@]}"; do (
  d=$WORK/part$i; rm -rf "$d"; mkdir -p "$d/target"; cp "$BOT/pom.xml" "$d/"; cp -r "$BOT/src" "$BOT/scripts" "$d/"; cp -r "$BOT/target/classes" "$BOT/target/test-classes" "$d/target/"
  cd "$d" && mvn -q -o surefire:test "-Dtest=${PARTS[$i]}" -Dsurefire.failIfNoSpecifiedTests=false -Dsurefire.runOrder=alphabetical "-Dreply.snapshot=$OUT" ${SNAPSHOT_ARGS:-} > out.log 2>&1
) & done; wait
grep -hE "^\\[ERROR\\] +[A-Za-z]+Test[.:]|HỎNG" "$WORK"/part*/out.log | cut -c1-260 | sort -u | head -30
cat "$WORK"/part*/target/surefire-reports/*.txt 2>/dev/null | awk -F"[:,]" '/^Tests run/ {t+=$2; f+=$4+$6} END {printf "%d ca, hỏng %d\n", t, f; exit !(t > 12000 && f == 0)}' \
  || { echo "LỖI: có ca hỏng hoặc không chạy đủ, xem $WORK/part*/out.log"; exit 1; }
