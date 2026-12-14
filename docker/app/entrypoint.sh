#!/bin/sh
# LedgerFlow container entrypoint.
#  - Loads Docker/Swarm secrets: for every VAR_FILE=/run/secrets/x, exports VAR with the file content.
#  - Caches config/routes/views for production.
#  - Optionally runs migrations (RUN_MIGRATIONS=true), guarded by an atomic lock so several replicas
#    starting at once do not migrate concurrently.
set -eu

for var in $(env | grep -o '^[A-Z0-9_]*_FILE=' | sed 's/_FILE=$//'); do
    file=$(printenv "${var}_FILE")
    if [ -r "$file" ]; then
        export "$var=$(cat "$file")"
        unset "${var}_FILE"
    fi
done

php artisan config:cache --no-ansi -q
php artisan route:cache --no-ansi -q
php artisan view:cache --no-ansi -q

# Wait for the database (Swarm ignores depends_on; Compose does not wait for health with list syntax).
tries=0
until php artisan db:show --no-ansi -q >/dev/null 2>&1; do
    tries=$((tries + 1))
    if [ "$tries" -ge "${DB_WAIT_TRIES:-60}" ]; then
        echo "Database not reachable after $tries attempts" >&2
        exit 1
    fi
    sleep 2
done

if [ "${RUN_MIGRATIONS:-false}" = "true" ]; then
    php artisan migrate --force --isolated --no-ansi
fi

exec "$@"
