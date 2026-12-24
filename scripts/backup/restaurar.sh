#!/usr/bin/env bash
# Restaura uma cópia JÁ DECIFRADA num banco VAZIO. Uso: restaurar.sh <arquivo .dump>
# Antes, o dono decifra com a chave privada dele: age -d -i <arquivo-da-chave> copia.dump.age > copia.dump
# Ambiente: PGURL (endereço direto do banco vazio). REDE_DOCKER é usada só no ensaio local.
set -euo pipefail
copia="${1:?informe o arquivo .dump}"
: "${PGURL:?falta PGURL}"
docker run --rm -i -e PGURL --network "${REDE_DOCKER:-bridge}" postgres:18-alpine \
  sh -c 'pg_restore --no-owner --no-acl --exit-on-error -d "$PGURL"' < "$copia"
echo "restaurado"
