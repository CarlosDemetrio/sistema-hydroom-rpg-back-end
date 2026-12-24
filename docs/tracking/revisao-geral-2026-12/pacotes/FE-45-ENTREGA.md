# Entrega FE-45 · Partes do jogo: tela e ponto único (Alavanca)

**Estado:** os três itens do pacote estão na branch `fix/fe-partes`, com testes, build e lint verdes, vistos na tela.
**Duas pendências para o Orquestrador:**
1. `jev-decide gate` deu COMPLETE **0,76** (abaixo de 0,90). Revisei o diff do item C e não achei defeito. O `jev-gate` do pacote deu PRONTO, revisão SONNET.
2. A `fix/revisao-geral` andou (48d5383) e agora há **conflito em 2 arquivos**: `ficha-item-adicionar-dialog.component.ts` e `interceptors/error.interceptor.ts`. Não fiz merge nem rebase. Com a `fix/fe-wizard-casca` junta limpo.

## Commits (sem push)
- 838c50e feat(regras): as telas escondem o que o Mestre desligou
- 4550233 feat(regras): tela Regras do jogo e menus sem as partes desligadas
- b34135b feat(regras): ponto único das partes do jogo no front

## Falta na criação de personagem (não mexi, é do outro builder)
- Passo de aptidões sumir com APTIDOES desligada, navegando pelo tipo do passo (avançar, voltar, retomar rascunho, concluir).
- Revisão não citar aptidões, essência nem ameaça; `preview.essencia` e `preview.ameaca` agora são `null`.
- Ao entrar na criação, chamar `PartesJogoService.reler(jogoId)`.
- A tela da criação com partes desligadas **não foi vista**. O critério de teste 4 do pacote não foi feito aqui.

## O que mudou além do texto do pacote
- Guard também nas rotas de configuração de aptidões, tipos de aptidão e membros do corpo (link direto).
- Um esperado de spec mudou: `config-sidebar` passou de 19 para 20 telas (entrou "Regras do jogo").
- `calculo-ficha.spec.ts`: só `!` por causa do tipo nulo.

## Sugestões e sobras (não fiz)
- `ajuda.textos.ts` não foi editado. Frases que seguem visíveis e citam parte desligável: `ficha.pontos`, `subirNivel.tela`, `painel.dano`, `config.classe.pontos`, `config.raca.pontos`, `config.vantagem.tipoEfeito`.
- Efeitos gravados de aptidão e essência continuam listados sem aviso (o pacote só pediu o aviso de membro).

## Verificações
- vitest, 12 specs mexidos: 220/220. Specs já existentes dos componentes mexidos: 10 arquivos, 383/383.
- `ng build`: ok (aviso antigo do `quill-delta`). eslint nos alterados: 0 erros, 49 avisos.
- `tsc` dos specs ainda acusa erros em outros arquivos que não toquei.
- Suíte geral: não rodei (é sua).

## Na tela (back próprio 8137, banco temporário `fe45-pg`, front 4237; tudo derrubado)
- Tudo desligado, em 390 e 360 claro e escuro e 1440 claro: ficha, Sessão, Mochila, painel, níveis e menu de configuração sem nenhuma parte desligada, sem "null", sem rolagem lateral, sem erro no console.
- Desligar em uso pergunta; sem uso desliga direto. Linhas com 70 px.
- Link direto volta com a frase do servidor.
- Religado: vida 15/20, essência 15/15, ameaça 1, pontos de aptidão 1, iguais aos de antes.
- Não vistos na tela: efeito salvo "vida de membro", diálogo de subir nível, `itens-config` (coberto por teste).
- 1440 escuro não foi tirado.
- Prints: `entregas/prints-fe45/`

## diff --stat (6b79a9f..HEAD)
```
 src/app/app.routes.ts                              |  19 +++
 src/app/core/calculo/calculo-ficha.spec.ts         |  14 +-
 src/app/core/calculo/calculo-ficha.ts              |  33 ++--
 src/app/core/models/ficha-item.model.ts            |   8 +-
 src/app/core/models/ficha.model.ts                 |  15 +-
 .../services/regras/partes-jogo.service.spec.ts    | 119 +++++++++++++
 .../core/services/regras/partes-jogo.service.ts    | 176 +++++++++++++++++++
 src/app/core/services/regras/partes.catalogo.ts    |  24 +++
 .../ficha-equipamentos-tab.component.ts            |  41 +++--
 .../ficha-item-adicionar-dialog.component.ts       |  37 ++--
 .../ficha-item-card/ficha-item-card.component.ts   |   5 +-
 .../ficha-item-detalhe-drawer.component.ts         |   7 +-
 .../ficha-header/ficha-header.component.spec.ts    |  10 ++
 .../ficha-header/ficha-header.component.ts         |  14 +-
 .../ficha-resumo-tab.component.spec.ts             |   6 +
 .../ficha-resumo-tab/ficha-resumo-tab.component.ts |  37 ++--
 .../ficha-sessao-tab.component.spec.ts             |   5 +
 .../ficha-sessao-tab/ficha-sessao-tab.component.ts |  49 ++++--
 .../ficha-sessao-tab/fila-sessao.service.spec.ts   |   5 +-
 .../ficha-sessao-tab/fila-sessao.service.ts        |  27 +--
 .../level-up-dialog/level-up-dialog.component.ts   |  10 +-
 .../pages/ficha-detail/ficha-detail.component.ts   |  54 ++++--
 .../jogador/stores/ficha-equipamentos.store.ts     |   9 +-
 .../mestre/pages/config/config-layout.component.ts |   9 +-
 .../pages/config/config-sidebar.component.spec.ts  |  16 +-
 .../pages/config/config-sidebar.component.ts       |  27 ++-
 .../classes-config/classes-config.component.ts     | 101 +++++------
 .../itens-config/itens-config.component.spec.ts    |  19 +++
 .../configs/itens-config/itens-config.component.ts |  83 +++++----
 .../niveis-config/niveis-config.component.ts       |  29 ++--
 .../regras-config/regras-config.component.spec.ts  | 110 ++++++++++++
 .../regras-config/regras-config.component.ts       | 187 +++++++++++++++++++++
 .../efeito-form/efeito-form.component.ts           |  16 +-
 .../vantagens-config/vantagens-config.component.ts |  11 +-
 .../pages/dashboard/dashboard-mestre.component.ts  |  22 +--
 src/app/guards/parte.guard.spec.ts                 |  60 +++++++
 src/app/guards/parte.guard.ts                      |  35 ++++
 src/app/interceptors/error.interceptor.ts          |   4 +
 src/app/shared/directives/parte.directive.spec.ts  |  45 +++++
 src/app/shared/directives/parte.directive.ts       |  24 +++
 src/app/shared/layout/sidebar.component.spec.ts    |  11 ++
 src/app/shared/layout/sidebar.component.ts         |  18 +-
 42 files changed, 1296 insertions(+), 255 deletions(-)
```

## Portões
- `jev-decide classify`: MEDIUM 0,91
- `jev-decide gate`: COMPLETE conf=0.76 scope_creep=0.36 security=0.32
- `jev-gate`: `DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum` (1ª passada deu RETRY por log sem nomes de teste; a 2ª recebeu os nomes, a verificação de tela e os critérios 1, 2, 3, 5 e 6)
