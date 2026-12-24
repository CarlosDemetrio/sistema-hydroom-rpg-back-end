#!/bin/sh
# TLS na imagem nativa já compilada: Postgres com CA própria (verify-full) e HTTPS real até o Google, sem credencial.
S=/private/tmp/claude-501/s/857109570335/scratchpad; T=$S/tls; rm -rf $T; mkdir -p $T; cd $T
M=fagulha-ensaio:tls
[ -z "$(docker images -q api:nativa)" ] || { echo "já existe uma api:nativa que não é minha"; exit 2; }
docker load < $S/art/api-nativa.tar.gz >/dev/null && docker tag api:nativa $M && docker rmi api:nativa >/dev/null || exit 2
echo "arquitetura: $(docker image inspect -f '{{.Architecture}}' $M)"
docker run --rm --platform linux/amd64 --entrypoint sh $M -c 'ls -lL /etc/ssl/certs/ca-certificates.crt | awk "{print \$5, \$NF}"; grep -c "BEGIN CERTIFICATE" /etc/ssl/certs/ca-certificates.crt' 2>/dev/null

openssl req -x509 -newkey rsa:2048 -nodes -days 2 -subj "/CN=CA de teste" -keyout ca.key -out ca.crt 2>/dev/null
openssl req -newkey rsa:2048 -nodes -subj "/CN=fagulha-pg" -keyout pg.key -out pg.csr 2>/dev/null
printf 'subjectAltName=DNS:fagulha-pg\nextendedKeyUsage=serverAuth\n' > ext
openssl x509 -req -in pg.csr -CA ca.crt -CAkey ca.key -CAcreateserial -days 2 -extfile ext -out pg.crt 2>/dev/null
keytool -importcert -noprompt -alias ca -file ca.crt -keystore confia.p12 -storetype PKCS12 -storepass descartavel 2>/dev/null
chmod 644 confia.p12

docker network create fagulha-net >/dev/null
docker run -d --name fagulha-pg --network fagulha-net --memory=512m -v $T:/certs:ro \
  -e POSTGRES_USER=ficha -e POSTGRES_PASSWORD=descartavel -e POSTGRES_DB=ficha --entrypoint sh postgres:18-alpine -c \
  'cp /certs/pg.key /certs/pg.crt /tmp/ && chown postgres /tmp/pg.* && chmod 600 /tmp/pg.key && exec docker-entrypoint.sh postgres -c ssl=on -c ssl_cert_file=/tmp/pg.crt -c ssl_key_file=/tmp/pg.key' >/dev/null
for i in $(seq 60); do docker exec fagulha-pg pg_isready -h 127.0.0.1 -U ficha >/dev/null 2>&1 && break; sleep 1; done
# só conexão cifrada de fora
docker exec fagulha-pg sh -c 'sed -i "s/^host all all all/hostssl all all all/" /var/lib/postgresql/*/docker/pg_hba.conf && psql -U ficha -qc "select pg_reload_conf()" >/dev/null'

URL="jdbc:postgresql://fagulha-pg:5432/ficha?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory"
subir() { # nome, depois os argumentos do programa
  docker rm -f fagulha-app >/dev/null 2>&1
  docker run -d --platform linux/amd64 --name fagulha-app --network fagulha-net -p 127.0.0.1:18137:8081 --memory=1g -v $T/confia.p12:/tls/confia.p12:ro \
    -e SPRING_PROFILES_ACTIVE=prod -e PORT=8081 -e SPRING_DATASOURCE_URL="$URL" -e DB_USERNAME=ficha -e DB_PASSWORD=descartavel \
    -e GOOGLE_CLIENT_ID=falso -e GOOGLE_CLIENT_SECRET=falso -e FRONTEND_URL=http://telas.teste $M "$@" >/dev/null 2>&1
  for i in $(seq 90); do
    curl -sf -o /dev/null http://127.0.0.1:18137/actuator/health/liveness && return 0
    [ "$(docker inspect -f '{{.State.Running}}' fagulha-app)" = true ] || return 1
    sleep 1
  done; return 1
}
CONFIA="-Djavax.net.ssl.trustStore=/tls/confia.p12 -Djavax.net.ssl.trustStorePassword=descartavel -Djavax.net.ssl.trustStoreType=PKCS12"

echo "== 1. banco, verify-full, confiando na CA de teste"
if subir $CONFIA; then echo "subiu"; else echo "NÃO subiu"; docker logs fagulha-app 2>&1 | grep -aoE '(SSL|PKIX|Certificate|Exception)[^"\\]{0,200}' | head; fi
docker exec fagulha-pg psql -U ficha -tAc "select 'conexões: '||count(*)||', cifradas: '||count(*) filter (where s.ssl)||', versão: '||coalesce(min(s.version),'-') from pg_stat_ssl s join pg_stat_activity a using(pid) where a.client_addr is not null"

echo "== 2. controle: sem confiar na CA, tem de recusar"
if subir; then echo "SUBIU (verificação não está valendo)"; else echo "recusou:"; docker logs fagulha-app 2>&1 | grep -aoE '(PKIX path building failed|unable to find valid certification path|SSL error)[^"\\]{0,80}' | head -2; fi

echo "== 3. HTTPS até o Google, com as raízes que vêm na imagem (código inventado)"
# o banco precisa da CA de teste: aqui o confia.p12 não serve ao Google, então o banco vai sem TLS
docker exec fagulha-pg sh -c 'sed -i "s/^hostssl all all all/host all all all/" /var/lib/postgresql/*/docker/pg_hba.conf && psql -U ficha -qc "select pg_reload_conf()" >/dev/null'
URL="jdbc:postgresql://fagulha-pg:5432/ficha?sslmode=disable"
subir --logging.level.org.springframework.security=DEBUG --logging.level.org.springframework.web.client=DEBUG || echo "NÃO subiu"
destino=$(curl -s -o /dev/null -D - -c jar http://127.0.0.1:18137/oauth2/authorization/google | grep -i '^location' | tr -d '\r')
estado=$(echo "$destino" | sed -n 's/.*[?&]state=\([^&]*\).*/\1/p')
curl -s -o /dev/null -b jar -w "retorno do login: %{http_code} -> %{redirect_url}\n" "http://127.0.0.1:18137/login/oauth2/code/google?code=codigo-inventado&state=$estado"
docker logs fagulha-app 2>&1 | grep -aoE '(oauth2\.googleapis\.com[^"\\]{0,60}|Response [0-9]{3}[^"\\]{0,30}|invalid_[a-z_]+[^"\\]{0,200}|PKIX[^"\\]{0,80}|SSLHandshake[^"\\]{0,80})' | sort -u | head -8

docker rm -f fagulha-app fagulha-pg >/dev/null; docker network rm fagulha-net >/dev/null; docker rmi $M >/dev/null
