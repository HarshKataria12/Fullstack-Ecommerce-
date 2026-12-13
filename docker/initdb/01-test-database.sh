#!/bin/sh
# Runs once when the Postgres container is first created: a separate database for the integration tests,
# so `mvn test` can never touch development data.
set -e
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<SQL
CREATE DATABASE tech_market_test OWNER "$POSTGRES_USER";
SQL
