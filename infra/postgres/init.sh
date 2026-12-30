#!/bin/sh
set -eu
for db in auth catalog inventory cart "order" payment notification; do
  psql --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" -v ON_ERROR_STOP=1 -c "CREATE DATABASE \"$db\";"
done
