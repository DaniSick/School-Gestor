#!/bin/sh
# Same secrets convention as the app image: VAR_FILE=/run/secrets/x exports VAR from the file.
set -eu
for var in $(env | grep -o '^[A-Z0-9_]*_FILE=' | sed 's/_FILE=$//'); do
    file=$(printenv "${var}_FILE")
    if [ -r "$file" ]; then
        export "$var=$(cat "$file")"
        unset "${var}_FILE"
    fi
done
exec "$@"
