# 3a · OPS-7 esteira da nativa · fix/ops-nativa (3f96f09)

## Veredito: APROVADO para o merge. Não publicar a nativa antes dos itens abaixo.
O padrão continua JVM, com o mesmo comando, imagem e tamanho. O merge com a fix/revisao-geral não tem conflito.

## Antes de publicar a nativa
1. O passo 2 do PUBLICAR.md depende da fix/ops-partida-4 COM os ajustes do parecer da nativa: hoje, contra o código atual, a fumaça não completa o login (falta `email_verified`) e a jogadora fica pendente.
2. `deploy-cloudflare.yml`, "Imagem nativa aprovada": nada impede publicar uma imagem de commit antigo (até 7 dias) com o Worker e o front novos; um back sem uma correção de acesso subiria calado. Recomendo falhar se o `headSha` da execução diferir do commit publicado em `src/`, `pom.xml` ou `Dockerfile.native` (ou exigir `headSha` igual a `GITHUB_SHA`, mais simples).

## Ajuste pequeno
- `infra/cloudflare/Dockerfile.nativa`, linha 1: diz que a imagem "acabou de passar na fumaça, na mesma execução". Não é mais assim: é a aprovada na máquina, conferida pelo sha256.

## Conferido
- 1 vCPU, 512 MiB e 2000 MB são aceitos com `scheduling_policy: durable_object` (mínimos: 1/16 vCPU, 256 MiB, 2 GB). Fecha a dúvida da entrega. https://developers.cloudflare.com/containers/platform/limits/
- Entradas da esteira entram por `env` e são validadas por expressão regular antes do uso; permissão nova só `actions: read`.
- `pausaMs` 500 -> 200 vale também para a JVM: só pergunta mais vezes na partida.
- `node --test`, um arquivo por vez: nativa.test.ts 3/3, container.test.ts 15/15.

## Não verificado
Esteira rodando, `FROM api:nativa` pelo wrangler, pico de memória com 512 MiB (a fumaça com FUMACA_MEMORIA=512m continua obrigatória), TLS de saída na nativa. Não rodei os demais testes do Worker nem os tipos.
