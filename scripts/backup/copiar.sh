#!/usr/bin/env bash
# Cópia do banco, cifrada. Uso: copiar.sh <arquivo de saída .dump.age>
# Ambiente: PGURL (endereço direto do banco) e AGE_RECIPIENT (chave PÚBLICA do age; a privada fica só com o dono).
# REDE_DOCKER é usada só no ensaio local.
set -euo pipefail
saida="${1:?informe o arquivo de saída}"
: "${PGURL:?falta PGURL}" "${AGE_RECIPIENT:?falta AGE_RECIPIENT}"
imagem=postgres:18-alpine   # mesma versão do Neon
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

docker run --rm -e PGURL --network "${REDE_DOCKER:-bridge}" "$imagem" \
  sh -c 'pg_dump -Fc --no-owner --no-acl "$PGURL"' > "$tmp/copia.dump"
[ -s "$tmp/copia.dump" ] || { echo "cópia vazia" >&2; exit 1; }
tabelas="$(docker run --rm -i "$imagem" pg_restore --list < "$tmp/copia.dump" | grep -c ' TABLE DATA ' || true)"
[ "$tabelas" -gt 0 ] || { echo "cópia sem tabelas" >&2; exit 1; }
age -r "$AGE_RECIPIENT" -o "$saida" "$tmp/copia.dump"
echo "cópia pronta: $tabelas tabelas, $(wc -c < "$saida") bytes cifrados"
