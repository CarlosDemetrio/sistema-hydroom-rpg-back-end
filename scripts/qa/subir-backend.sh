#!/usr/bin/env bash
# Sobe o backend de teste (porta 8091) com Postgres descartavel e login falso.
# So admin@qa.local.test entra liberado; as demais contas nascem pendentes e ele aprova.
# BANCO=outro_nome usa um banco separado no mesmo Postgres (criado se faltar)
# Uso: ./mvnw -q package -DskipTests && scripts/qa/subir-backend.sh
set -euo pipefail
cd "$(dirname "$0")/../.."
docker inspect rpg-qa-postgres >/dev/null 2>&1 || docker run -d --name rpg-qa-postgres \
  -e POSTGRES_DB=rpg_fichas -e POSTGRES_USER=qa -e POSTGRES_PASSWORD=qa \
  -p 127.0.0.1:5463:5432 postgres:16-alpine
docker start rpg-qa-postgres >/dev/null
until docker exec rpg-qa-postgres pg_isready -U qa -d rpg_fichas >/dev/null 2>&1; do sleep 1; done
BANCO=${BANCO:-rpg_fichas}
docker exec rpg-qa-postgres psql -U qa -d rpg_fichas -Atc "select 1 from pg_database where datname='$BANCO'" | grep -q 1 ||
  docker exec rpg-qa-postgres createdb -U qa "$BANCO"
G=http://localhost:8099
P=--spring.security.oauth2.client
exec java -jar "${JAR:-target/ficha-controlador-0.0.1-SNAPSHOT.jar}" \
  --server.port=8091 --spring.datasource.url=jdbc:postgresql://localhost:5463/$BANCO \
  --spring.datasource.username=qa --spring.datasource.password=qa \
  --app.frontend.url=http://localhost:4211 --app.cors.allowed-origins=http://localhost:4211 \
  --app.rate-limit.general.capacity=5000 --app.rate-limit.auth.capacity=500 \
  --app.admin.seed-emails=admin@qa.local.test --spring.jpa.show-sql=false \
  $P.registration.google.client-id=qa $P.registration.google.client-secret=qa \
  $P.provider.google.authorization-uri=$G/auth $P.provider.google.token-uri=$G/token \
  $P.provider.google.user-info-uri=$G/userinfo $P.provider.google.user-name-attribute=sub
