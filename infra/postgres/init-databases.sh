
#!/usr/bin/env bash
set -euo pipefail

psql \
  -v ON_ERROR_STOP=1 \
  --username "$POSTGRES_USER" \
  --dbname postgres \
  -v catalogue_db="$CATALOGUE_DB" \
  -v catalogue_user="$CATALOGUE_DB_USER" \
  -v catalogue_password="$CATALOGUE_DB_PASSWORD" \
  -v media_db="$MEDIA_DB" \
  -v media_user="$MEDIA_DB_USER" \
  -v media_password="$MEDIA_DB_PASSWORD" <<'SQL'

SELECT format(
    'CREATE ROLE %I LOGIN PASSWORD %L',
    :'catalogue_user',
    :'catalogue_password'
) \gexec

SELECT format(
    'CREATE DATABASE %I OWNER %I',
    :'catalogue_db',
    :'catalogue_user'
) \gexec

SELECT format(
    'CREATE ROLE %I LOGIN PASSWORD %L',
    :'media_user',
    :'media_password'
) \gexec

SELECT format(
    'CREATE DATABASE %I OWNER %I',
    :'media_db',
    :'media_user'
) \gexec

SQL
