# FE-36 · Condições (configuração, Sessão e painel) — neblina

Branch `fix/fe-condicoes`, worktree `wt-fe-cond`, sem push. **O gate do Jev não passou** (ver abaixo).

## Commits
- 248b41d merge: histórico de XP e campos numéricos
- 6d455e8 feat(condicoes): o Mestre cadastra as condições e liga ou desliga a parte
- 89caab0 feat(sessao): ver, aplicar e retirar condições na ficha
- d3312c9 feat(painel): condições do grupo, aplicar em vários e avançar a rodada
- cca29a2 fix(condicoes): lista diz quem aplica e a barra do painel cabe em uma linha
- d4dfd81 test(sessao): jogador sem condição para aplicar não vê o cartão
- 9a7e93e refactor(ficha): o comentário do status volta para junto do tipo

## diff --stat (d5c8256..HEAD)
```
 src/app/app.routes.ts                              |   6 +
 src/app/core/models/condicao.model.ts              |  83 ++++
 src/app/core/models/ficha.model.ts                 |   9 +-
 src/app/core/services/api/config-api.service.ts    |  30 ++
 src/app/core/services/api/fichas-api.service.ts    |  28 ++
 .../business/config/condicao-config.service.ts     |  28 ++
 src/app/core/services/regras/partes.catalogo.ts    |   3 +-
 .../ficha-sessao-tab.component.spec.ts             |  69 +++-
 .../ficha-sessao-tab/ficha-sessao-tab.component.ts | 159 ++++++++
 .../pages/config/config-sidebar.component.spec.ts  |   9 +-
 .../pages/config/config-sidebar.component.ts       |   1 +
 .../condicoes-config.component.spec.ts             |  87 +++++
 .../condicoes-config/condicoes-config.component.ts | 434 +++++++++++++++++++++
 .../dashboard/dashboard-mestre.component.spec.ts   |  84 +++-
 .../pages/dashboard/dashboard-mestre.component.ts  | 128 +++++-
 .../pages/dashboard/painel-condicoes.component.ts  | 383 ++++++++++++++++++
 .../pages/dashboard/painel-leitura.service.ts      |  10 +
 src/app/shared/ajuda/ajuda.textos.spec.ts          |   3 +
 src/app/shared/ajuda/ajuda.textos.ts               |  15 +
 19 files changed, 1557 insertions(+), 12 deletions(-)
```
## Checks
- Vitest, 15 arquivos (com voltar-fecha.cobertura): 274/274. Depois, o teste novo da Sessão: 56/56 no arquivo.
- tsc app: ok (repetido após o último commit, que só move um import). tsc spec: erros já existentes em outros arquivos, nenhum nos tocados.
- ng build: ok. ESLint: 0 erros, 1 aviso (método vazio no spec da Sessão).
- Navegador (jar do wt-be-cond em cc59e31e, banco e portas próprios, já derrubados): 390 e 1440 claro/escuro; 360 só no escuro (medido em painel, ficha e configuração; foto conferida só do painel). Sem rolagem lateral.
  Aplicar em 3, avançar rodada e aplicar dano feitos na tela. Contraste mínimo do cartão: 6,07 (três temas, claro e escuro).

## Gate
- `jev-decide gate`: COMPLETE conf=0.45, scope_creep=0.59, security=0.2 (abaixo de 0,90).
- `jev-gate`: DECISAO=RETRY REVISAO=OPUS RISCOS=nao_mudar. O pacote manda não mudar `ajuda.textos.ts`; mudei (3 textos novos) porque o pedido de hoje manda seguir os textos de ajuda. `fila-sessao.service.ts` e `shared/components` intactos. O jev-gate rodou antes dos dois últimos commits.
- Recomendo revisão Opus antes de integrar.

## Decisões para conferir
- "Avançar rodada" inclui quem só tem dano por rodada (ex.: Sangrando), não só quem conta rodadas.
- No celular, quando a barra tem ação de condição, "Dinheiro" vai para "Mais" e o botão de XP vira "Dar XP" (leitor de tela ouve o nome completo).
- A 360 px o "Mais" do painel desce para uma segunda linha (a barra quebra por desenho).
- "Adicionar condição" fica no cabeçalho do cartão; sem condições, em "Mais" (celular) ou ao lado de Restaurar.
- Não havia diálogo de dano no painel: criado um, que envia pela fila da Sessão.
- Condição retirada pode ficar até 30 s na tela se já havia uma leitura em andamento.
- O servidor segue em revisão: conferir o contrato se ele mudar.
