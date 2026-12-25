# FE-84 · Marchetaria · entrega 0945

Branch fix/fe-ajustes-p7 (sobre 5953b25), sem push. Árvore limpa.

## Commits
- 79033f7 fix(vantagens): efeito com fórmula não passa mais da largura no celular
- b0cb583 fix(sessao): deitado, o aviso de vida vai para depois de − e +
- bad57fe fix(numeros): número negativo mostrado leva o sinal de menos no app todo

## diff --stat
```
 src/app/core/models/condicao.model.ts                                 |  4 +++-
 .../components/ficha-aptidoes-tab/ficha-aptidoes-tab.component.ts     |  9 ++++----
 .../ficha-atributos-tab/ficha-atributos-tab.component.spec.ts         |  2 +-
 .../components/ficha-atributos-tab/ficha-atributos-tab.component.ts   | 12 +++++-----
 .../ficha-historico-xp/ficha-historico-xp.component.spec.ts           |  7 ++++++
 .../components/ficha-historico-xp/ficha-historico-xp.component.ts     |  4 ++--
 .../components/ficha-resumo-tab/ficha-resumo-tab.component.spec.ts    |  4 ++--
 .../components/ficha-resumo-tab/ficha-resumo-tab.component.ts         | 10 +++++----
 .../components/ficha-sessao-tab/ficha-sessao-tab.component.spec.ts    | 15 +++++++++++--
 .../components/ficha-sessao-tab/ficha-sessao-tab.component.ts         | 40 +++++++++++++++++++++------------
 .../components/ficha-vantagens-tab/ficha-vantagens-tab.component.ts   |  4 +++-
 .../components/level-up-dialog/level-up-dialog.component.ts           |  8 ++++---
 .../steps/efeitos-escolha/efeitos-escolha.component.spec.ts           |  4 ++--
 .../ficha-form/steps/efeitos-escolha/efeitos-escolha.component.ts     |  3 ++-
 .../pages/ficha-form/steps/painel-bonus/painel-bonus.component.ts     |  3 ++-
 .../pages/ficha-form/steps/step-aptidoes/step-aptidoes.component.ts   |  3 ++-
 .../pages/ficha-form/steps/step-atributos/step-atributos.component.ts |  3 ++-
 src/app/features/jogador/pages/ficha-imprimir/folha.ts                |  3 +--
 .../config/configs/classes-config/classes-config.component.spec.ts    |  2 +-
 .../mestre/pages/config/configs/classes-config/resumo-config.spec.ts  |  2 +-
 .../mestre/pages/config/configs/classes-config/resumo-config.ts       |  4 +++-
 .../pages/config/configs/itens-config/itens-config.component.ts       |  3 ++-
 .../pages/config/configs/racas-config/racas-config.component.ts       |  4 +++-
 .../configs/raridades-item-config/raridades-item-config.component.ts  |  3 ++-
 .../vantagens-config/efeito-form/efeito-form.component.spec.ts        | 14 ++++++++++++
 .../configs/vantagens-config/efeito-form/efeito-form.component.ts     | 18 +++++++++------
 .../config/configs/vantagens-config/vantagens-config.component.ts     | 14 +++++++++---
 src/app/shared/components/formula-editor/formula-editor.component.ts  |  5 +++--
 src/app/shared/components/parcelas/parcelas.component.ts              |  3 ++-
 src/app/shared/sinal-de-menos.ts                                      |  3 +++
 30 files changed, 147 insertions(+), 66 deletions(-)
```

## Prova
1. Editar Vantagem (Chromium e WebKit, claro e escuro, 360 e 390; alvo com nome de 46 letras e fórmula de 200):
   diálogo scrollWidth=clientWidth, 358/358 e 388/388. Antes: 1469/388 (lista) e 593/358 (formulário).
2. 844x390, vida zerada por condição, ficha de jogador: − e + terminam em 279, barra começa em 286 (antes 309).
   A frase vai para depois dos botões só com o celular deitado; aparece inteira ao rolar um pouco.
3. Histórico de XP: "−150 XP", nenhum hífen antes de número, sem rolagem lateral (mesmas 8 combinações).
   Função única: `menos` em shared/sinal-de-menos.ts (saiu da folha de impressão).

## Checks
- Vitest, 31 specs pela fila: 951/951 (testes.log). Testes novos vistos vermelhos antes.
  O do item 1 falhava por erro do próprio teste na primeira rodada; corrigi e confirmei o vermelho no código antigo.
  7 asserções que esperavam hífen passaram a esperar "−".
- tsc (tsconfig.app) ok; eslint exit 0 (os avisos listados não são deste pacote); ng build ok.
  tsc do tsconfig.spec acusa erros em ficha-business.service.spec e step-aptidoes.component.spec, que não toquei.

## Jev
- jev-decide gate: COMPLETE conf=0,45 scope_creep=0,51 security=0,05 (ABAIXO do 0,90 pedido). Revisei o diff.
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum (critérios 0,83 / 0,80 / 0,85).

## Ressalvas e sugestões (não mexi)
- NPC deitado: o selo "NPC" ocupa uma linha no cabeçalho e os − e + ainda passam 6 px da barra (292 x 286).
- WebKit do Playwright: a lista "Tipo de efeito" do diálogo se fecha sozinha cerca de 1 s depois de abrir, também
  sem a minha mudança (um popstate do voltar-fecha fecha a lista). Não testei em iPhone. Vale o QA conferir.
- Para medir no WebKit, escolhi a opção antes de a lista fechar.
- O menos vale para texto mostrado nos lugares que achei por busca; campos de número continuam com "-" (PrimeNG),
  e textos vindos do servidor ficam como vêm.
- Fiz a prova com banco e portas próprios (4233, 8133, 8134, 5473), já derrubados.

Prints em entregas/marchetaria-prints/.
