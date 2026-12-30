#!/bin/sh
# Runs only inside the postgres:17 container. The verification server has no TCP listener.
set -eu
umask 077
root=/backups
mkdir -p "$root"
chmod 700 "$root"
work=''
tmp=''
cleanup() {
  if [ -n "$tmp" ]; then
    gosu postgres pg_ctl -D "$tmp/db" -m immediate stop >/dev/null 2>&1 || :
    case "$tmp" in /tmp/bnv-check.*) rm -rf -- "$tmp";; esac
  fi
  case "$work" in /backups/.partial.*) rm -rf -- "$work";; esac
}
trap cleanup EXIT
trap 'exit 1' INT TERM
verify() {
  dir="$1"
  (cd "$dir" && sha256sum -c SHA256SUMS && tar -tzf media.tar.gz >/dev/null)
  tmp=$(mktemp -d /tmp/bnv-check.XXXXXXXX)
  chown postgres "$tmp"
  gosu postgres initdb -U postgres -D "$tmp/db" --auth-local=trust --auth-host=reject --no-sync >/dev/null
  gosu postgres pg_ctl -D "$tmp/db" -l "$tmp/log" -o "-k $tmp -c listen_addresses='' -p 55439" -w start >/dev/null
  pg_restore --exit-on-error --no-owner --no-privileges -h "$tmp" -p 55439 -U postgres -d postgres "$dir/database.dump"
  psql -X -v ON_ERROR_STOP=1 -h "$tmp" -p 55439 -U postgres -d postgres -Atc 'select count(*) from app_user; select count(*) from reminder; select count(*) from spending_entry' > "$tmp/counts"
  psql -X -v ON_ERROR_STOP=1 -h "$tmp" -p 55439 -U postgres -d postgres -Atc 'select media_path from note where media_path is not null' > "$tmp/paths"
  mkdir "$tmp/files"
  tar -xzf "$dir/media.tar.gz" -C "$tmp/files" --no-same-owner
  while IFS= read -r path; do
    echo "$path" | grep -Eq '^/app/data/media/[0-9]+/[0-9]+\.bin$' || exit 1
    test -s "$tmp/files/${path#/app/data/}" || { echo "Missing media in archive" >&2; exit 1; }
  done < "$tmp/paths"
  echo "Restore verified (users, reminders, entries): $(tr '\n' ' ' < "$tmp/counts")"
  gosu postgres pg_ctl -D "$tmp/db" -m fast -w stop >/dev/null
  case "$tmp" in /tmp/bnv-check.*) rm -rf -- "$tmp";; esac
  tmp=''
}
save() {
  stamp=$(date -u +%Y%m%dT%H%M%SZ)
  work=$(mktemp -d "$root/.partial.XXXXXXXX")
  pg_dump --no-owner --no-privileges -Fc -f "$work/database.dump"
  if [ -d /app/data/media ]; then
    tar -C /app/data -czf "$work/media.tar.gz" media
  else
    tar -czf "$work/media.tar.gz" --files-from /dev/null
  fi
  (cd "$work" && sha256sum database.dump media.tar.gz > SHA256SUMS)
  candidate=$work
  verify "$candidate"
  test ! -e "$root/$stamp"
  mv "$candidate" "$root/$stamp"
  work=''
  echo "Backup complete $stamp"
  # Cho bot biết sao lưu còn chạy. Bảng này có từ bản V44, bản cũ hơn thì bỏ qua.
  psql -X -q -c 'insert into backup_log(finished_at) values (now())' >/dev/null 2>&1 || echo "Backup log not written" >&2
  find "$root" -mindepth 1 -maxdepth 1 -type d -name '????????T??????Z' | sort -r | tail -n +15 |
  while IFS= read -r old; do
    echo "$old" | grep -Eq '^/backups/[0-9]{8}T[0-9]{6}Z$' && test -f "$old/SHA256SUMS" && rm -rf -- "$old"
  done
}
case "${1:-once}" in
  once) save;;
  verify)
    echo "${2:-}" | grep -Eq '^[0-9]{8}T[0-9]{6}Z$' || exit 2
    verify "$root/$2";;
  daily)
    while :; do
      if sh "$0" once; then sleep 86400; else echo "Backup failed, retrying in 1 hour" >&2; sleep 3600; fi
    done;;
  *) exit 2;;
esac
