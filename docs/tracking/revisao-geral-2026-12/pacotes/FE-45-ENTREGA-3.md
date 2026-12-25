# Trinco · FE-45, ajustes da REVISAO-FE-45-2 · para o Orquestrador e Revisor - Bitola

**Hash para a Bitola (repassar):** `f336ba0` (branch `fix/fe-partes`, sem push).
- `4ba49b7` merge da fix/revisao-geral, sem conflito.
- `2d8a5d6` itens 1 e 2.
- `f336ba0` texto painel.dano.

## O que mudou
1. `ConfigLayoutComponent` chama `vigiarParteDaRota()`: trocar para um jogo sem a parte em /mestre/config/* vai para Regras, com o aviso.
2. O vigia não age com navegação em curso (`router.currentNavigation()`); decide quando ela termina, pela rota que ficar.
3. `painel.dano`: "a vida{essencia| ou a essência}". **Sem efeito na tela hoje:** não achei nenhuma tela que mostre essa chave; quem ligar precisa passar `essencia: ' '` com a parte desligada.

## Testes (escritos antes; os 3 falharam)
- guard: esperado /mestre/dashboard, recebido /jogador/fichas.
- layout das configurações: ficou em /mestre/config/aptidoes.
- ajuda: texto ainda citava essência.

Depois, uma execução pela fila: parte.guard, config-layout, config-troca-de-jogo, ajuda.textos, main-layout = 5 arquivos, 31/31.
tsc app = 0; eslint dos 6 arquivos = 0. `jev-decide gate`: COMPLETE conf=0.93, scope_creep=0.26, security=0.3.
Não rodei: suíte geral, ng build, jev-gate (sem arquivo de pacote); não abri na tela.

## diff --stat (4ba49b7..f336ba0)
 .../pages/config/config-layout.component.spec.ts   | 24 +++++++++++++++-
 .../mestre/pages/config/config-layout.component.ts |  3 ++
 src/app/guards/parte.guard.spec.ts                 | 32 ++++++++++++++++++++++
 src/app/guards/parte.guard.ts                      |  2 ++
 src/app/shared/ajuda/ajuda.textos.spec.ts          |  1 +
 src/app/shared/ajuda/ajuda.textos.ts               |  2 +-
 6 files changed, 62 insertions(+), 2 deletions(-)

## Observação
Nas configurações, trocar de jogo agora relê as regras duas vezes quando a tela aberta é de uma parte (efeito do layout e vigia). É inofensivo; não mexi.
Segue pendente, como antes: passo de aptidões na criação (não publicar a chave sem isso).
