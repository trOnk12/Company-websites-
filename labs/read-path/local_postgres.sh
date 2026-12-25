#!/usr/bin/env bash
# Run a drill on a disposable private local PostgreSQL 17 server.
# Requires initdb and pg_ctl on PATH. Pass the Python file and its flags.
set -euo pipefail
case "${1:-}" in
    http_cancel.py|postgres_cancel.py|pool_cancel.py) drill=$1; shift ;;
    *) echo "Use bash local_postgres.sh http_cancel.py [--rounds 2 | --skip-cancel]" >&2; exit 2 ;;
esac
test -f "$drill" || { echo "Save $drill in this folder first." >&2; exit 2; }
for tool in initdb pg_ctl python3; do
    command -v "$tool" > /dev/null || { echo "Missing $tool on PATH" >&2; exit 2; }
done
case "$(initdb --version)" in
    *" 17."*) ;;
    *) echo "Use PostgreSQL 17 binaries." >&2; exit 2 ;;
esac
umask 077
work=$(mktemp -d)
cleanup() {
    if [[ -f "$work/data/postmaster.pid" ]]; then
        pg_ctl -D "$work/data" -m fast -w stop >/dev/null || {
            echo "Could not stop the lab server. Inspect $work." >&2
            return 1
        }
    fi
    rm -rf -- "$work"
}
trap cleanup EXIT
port=$(python3 -c 'import socket; s=socket.socket(); s.bind(("127.0.0.1",0)); print(s.getsockname()[1])')
PGPASSWORD=$(python3 -c 'import secrets; print(secrets.token_hex(24))')
export PGPASSWORD
printf '%s\n' "$PGPASSWORD" > "$work/password"
initdb -D "$work/data" -U lab --auth=scram-sha-256 --pwfile="$work/password" \
    --no-locale -E UTF8 > /dev/null
pg_ctl -D "$work/data" -l "$work/log" -w start \
    -o "-h 127.0.0.1 -p $port -c unix_socket_directories= -c shared_buffers=64MB" || {
    cat "$work/log" >&2
    exit 1
}
python3 "$drill" "host=127.0.0.1 port=$port dbname=postgres user=lab" "$@"
