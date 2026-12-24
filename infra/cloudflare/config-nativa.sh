#!/bin/sh
# Gera wrangler.nativa.jsonc a partir do wrangler.jsonc: só troca a imagem e marca o tamanho.
set -eu
cd "$(dirname "$0")"
sed -e 's#"../../Dockerfile.cloudflare"#"./Dockerfile.nativa"#' \
	-e 's#"vars": { #"vars": { "IMAGEM": "nativa", #' wrangler.jsonc > wrangler.nativa.jsonc
# se o wrangler.jsonc mudar de forma, não publicar a JVM com o nome de nativa
grep -q '"./Dockerfile.nativa"' wrangler.nativa.jsonc && grep -q '"IMAGEM": "nativa"' wrangler.nativa.jsonc ||
	{ echo "wrangler.jsonc mudou: ajuste o config-nativa.sh" >&2; exit 1; }
