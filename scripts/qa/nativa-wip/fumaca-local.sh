#!/bin/sh
# uso: fumaca-local.sh <id-da-execucao>   (FUMACA_MEMORIA e SO_NATIVA=1 são opcionais)
S=/private/tmp/claude-501/s/857109570335/scratchpad
R=/private/tmp/claude-501/s/713755736772/scratchpad/wt-n4
rm -rf $S/art $S/ensaio3 $S/img; mkdir -p $S/art $S/ensaio3/log $S/ensaio2 $S/img/jvm
gh run download $1 --repo CarlosDemetrio/sistema-hydroom-rpg-back-end -n api-nativa -D $S/art || exit 2
[ -z "$(docker images -q api:nativa)" ] || { echo "já existe uma imagem api:nativa que não é minha"; exit 2; }
docker load < $S/art/api-nativa.tar.gz >/dev/null && docker tag api:nativa fagulha-ensaio:nativa && docker rmi api:nativa >/dev/null || exit 2
if [ -z "$SO_NATIVA" ]; then
  printf 'FROM ficha:cf-arm\nENTRYPOINT ["java","-jar","/app/app.jar"]\n' > $S/img/jvm/Dockerfile
  docker build -q -t fagulha-ensaio:jvm $S/img/jvm >/dev/null 2>&1 || exit 2
fi
docker network create fagulha-net >/dev/null
docker run -d --name fagulha-pg --network fagulha-net --memory=512m -e POSTGRES_USER=ficha -e POSTGRES_PASSWORD=descartavel -e POSTGRES_DB=ficha postgres:18-alpine >/dev/null
for i in $(seq 60); do docker exec fagulha-pg pg_isready -h 127.0.0.1 -U ficha >/dev/null 2>&1 && break; sleep 1; done
python3 $S/ensaiar.py $S $S/sim/app.jar $R
cd $S/ensaio3 && GITHUB_STEP_SUMMARY=$PWD/resumo.md PGPASSWORD=descartavel python3 $S/ensaio2/fumaca.py > saida.txt 2>&1
codigo=$?
docker rm -f fagulha-app fagulha-pg >/dev/null 2>&1; docker network rm fagulha-net >/dev/null
docker rmi fagulha-ensaio:nativa fagulha-ensaio:jvm >/dev/null 2>&1
echo "fumaca $codigo"; grep -v '^só na' resumo.md | cut -c1-300
