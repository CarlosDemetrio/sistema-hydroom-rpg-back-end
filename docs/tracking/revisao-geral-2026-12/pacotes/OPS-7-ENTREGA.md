# OPS-7 · publicar com a imagem nativa (Ops - Turbina)

**Branch fix/ops-nativa, 3f96f09** (worktree wt-nativa), já com a fix/revisao-geral. Só preparado: sem push, sem disparo, sem publicação.

## O que mudou
- `deploy-cloudflare.yml`: entrada `imagem` (jvm | nativa), padrão jvm. Na nativa: baixa o artefato `api-nativa` da execução informada, confere o sha256 do arquivo, `docker load` e publica. Sem compilar, testar, lint ou tipos.
  Entradas: `nativa_execucao` e `nativa_sha256`. Permissão nova: `actions: read`.
- A troca do pacote (fumaça na mesma execução -> imagem já aprovada na máquina, pelo hash) veio da regra nova do dono. O texto do OPS-7.md não foi editado.
- Imagem publicada = `FROM api:nativa` + `SPRING_PROFILES_ACTIVE=prod`. **O Dockerfile.native não liga o perfil de produção**; sem isso ela subiria com a configuração padrão.
- Container: nativa 1 vCPU, 512 MiB, 2 GB; JVM igual (1 vCPU, 2048 MiB, 4 GB).
- Worker: pergunta se o servidor está pronto a cada 200 ms (era 500). Os limites (2 s por tentativa, 120 s no total, 8 s para sair) ficaram: servem às duas imagens.
- PUBLICAR.md: como aprovar e publicar a nativa, custo e volta para a JVM.

## Custo por mês (US$, com os 5 do plano, sem impostos)
| horas ligado | JVM | nativa |
|---|---|---|
| 85 (previsto) | 6,60 | 5,44 |
| 160 | 8,70 | 6,46 |
| 730 (sempre) | 19,73 | 9,51 |

memória (GiB×h − 25) × 0,009; disco (GB×h − 200) × 0,000252; CPU (vCPU-h − 6,25) × 0,072; negativo = 0.
CPU igual nos dois e **suposta** (10 vCPU-h em 85 h; ~19 em 160 h; ~22 em 730 h), como no OPS-1. No uso previsto a economia é de ~US$ 1,16/mês: o ganho principal é a partida (1,1 s x 11,0 s na Actions).

## Conferido nesta máquina
Testes do Worker 49/49 e tipos; ensaio sem publicar (`--dry-run --containers-rollout=none`) nas duas configurações; YAML e sintaxe do passo novo.

## Não conferido
- **Construção da imagem pelo wrangler**: este Mac não tem buildx (`unknown flag: --load`, também na JVM). `FROM api:nativa` local só será provado na primeira publicação (se falhar, nada sobe).
- A esteira nunca rodou: download do artefato de outra execução incluído.
- **512 MiB**: medido 133 MiB depois da fumaça com limite de 2 GiB; pico não medido. Pedi à Fagulha a fumaça com `FUMACA_MEMORIA=512m`; **sem ela passar, não publicar a nativa**.
- Se a conta aceita 1 vCPU com 512 MiB (não achei regra de proporção na documentação).
- **TLS de saída na nativa** (Neon, Google, Cloudinary): sem teste. Risco principal da troca.
- Sessão aberta numa imagem valer na outra.

## Para o Orquestrador
- Depende de **fix/ops-partida-4** (Fagulha, e0524fb ou depois): é ela que cria o artefato `api-nativa` e o `FUMACA_MEMORIA`. Sem ela a opção nativa não tem de onde baixar; a JVM não é afetada.
- O artefato dura 7 dias. Não há conferência de que o commit dele bate com o do código publicado; o resumo da execução mostra os dois.
- jev-gate: PRONTO, revisão SONNET (antes do último commit, que só atualiza medidas).
- Sugestão (não fiz): com partida de 1 s, daria para encurtar as 3 h que o servidor fica ligado depois de um jogo, o que baixa a conta.
