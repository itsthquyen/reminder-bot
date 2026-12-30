#!/usr/bin/env bash
# Gom một bản phát hành vào một thư mục: app.jar, tệp máy chủ, tên bản, ghi chú, mã kiểm tra.
# Deploy bằng tay (ops/deploy.sh) và GitHub (.github/workflows/test.yml) dùng chung nên máy chủ chỉ biết một dạng.
#   ops/bundle.sh <thư mục>
set -euo pipefail
cd "$(dirname "$0")/.."
out=${1:?Thiếu thư mục}
rm -rf "$out" && mkdir -p "$out"
jars=(target/reminder-bot-*.jar)
[ ${#jars[@]} = 1 ] && [ -f "${jars[0]}" ] || { echo "Cần đúng một tệp target/reminder-bot-*.jar, đang có ${#jars[@]}" >&2; exit 1; }
cp "${jars[0]}" "$out/app.jar"
tar -czf "$out/ops.tar.gz" -C ops/server release.sh Dockerfile lib.sh tick.sh watch.sh update.sh cleanup.sh setup.sh -C .. backup.sh offsite.sh
made=$(git log -1 --format=%ct)
sha=$(git rev-parse HEAD)
name="ban-$(TZ=ICT-7 date -d "@$made" +%Y%m%d-%H%M)-${sha:0:7}"
echo "$made $sha $name" > "$out/BAN"
# Có gì mới: tên các commit từ bản trước, bỏ commit gộp nhánh và tài liệu
last=$(git describe --tags --abbrev=0 --match 'ban-*' HEAD^ 2>/dev/null || true)
{ echo "Có gì mới:"; git log --no-merges --format='• %s' ${last:+"$last"..HEAD} | grep -v '^• Tài liệu' | cut -c1-200 | iconv -c -f UTF-8 -t UTF-8 | head -n 12 || true; } > "$out/GHI-CHU.txt"
(cd "$out" && sha256sum app.jar ops.tar.gz GHI-CHU.txt BAN > SHA256SUMS)
echo "$name"
