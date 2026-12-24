# Fagulha · passagem: nativa PARADA (mudança do dono: servidor próprio com Coolify)

## Onde está o trabalho (nada disto foi integrado na fix/revisao-geral)
- **fix/ops-nativa-final, 8870317 (wip)**, só local. Worktree /private/tmp/claude-501/s/857109570335/scratchpad/wt-final (pasta temporária; a branch fica no repositório). Tem: fix/ops-partida-4 + fix/ops-nativa + fix/revisao-geral (até 8282ad3) + ajustes das duas revisões.
- origin fix/ops-partida: e0524fb (sem os ajustes finais). Nada mais foi enviado.

## Estado verificado
- Nativa passou 7 de 7 na Actions (execução 51668422833, 8544c48).
- Suíte simulada no conjunto final: 1288 testes, 0 falhas, 2 pulados.
- Fumaça nova (contas pendentes, ordem das listas, pico de memória): 7 de 7 na JVM e na nativa SIMULADA; o último ajuste do comparador foi conferido só sobre as respostas gravadas.
- Imagem da rodada 6 não roda nesta máquina (x86-64-v3 sem AVX na emulação). O -march=x86-64-v2 está no Dockerfile.native do wip e nunca foi compilado.

## Não feito
TLS na nativa (script escrito, nunca executado), fumaça com 512 MiB, pico de memória na nativa real.

## Aproveitável mesmo sem nativa (decidir se entra no produto)
- BE-27 já está na revisao-geral.
- Campos injetados repetidos em Classe/Raça só quebravam na nativa; sem nativa não urge.
- Sugestão: os bônus de classe são HashSet e saem em ordem aleatória na API; raças padrão empatam em ordem de exibição (vem de Map sem ordem).

## Para o Coolify
- Publicação na Cloudflare: a opção nativa do OPS-7 não foi integrada; se o deploy sai da Cloudflare, pode descartar.
- Dockerfile.cloudflare/Dockerfile.jvm-cloudrun: conferir qual serve de base para o Coolify.

## Gasto a registrar
Numa falha de um comando meu, disparei a execução 51673148615 sobre código antigo; cancelei em seguida (status: cancelled). Gastou poucos minutos da Actions.

## Limpeza
Sem contêiner, rede ou imagem minha no Docker; sem execução ativa minha na Actions.
