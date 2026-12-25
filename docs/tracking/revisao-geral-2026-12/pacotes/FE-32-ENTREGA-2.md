# FE-32 · ajustes da revisão (Tostão)

fix/fe-carteira, commit 9696d05, sobre a junção que você trouxe. Sem push, worktree limpa.

## Feito
1. Gaveta sem X não fecha no voltar (voltar-fecha.ts) e abrir()/abrirTroca() saem se há envio no ar.
2. Ao tirar: "Dinheiro tirado de N personagens."
3. LOGIN_NO_401 na carteira e no painel; o painel para no primeiro 401.
4. "2,5" é recusado com o motivo; "1.000" vale.
5. "Trocar" relê ao abrir.
6. "Essa moeda não existe mais.", título com o nome, botão desabilitado.
7. Extrato sem os botões de primeira e última; falha de página antiga não cobre a atual.
Extra pedido pela junção: VOLTAR_FECHA na carteira e no painel (a cobertura falhava).

## Verificação
- Antes das correções: 11 testes vermelhos. Depois, a mesma execução: 11 arquivos, 132/132.
- tsc do app 0; nenhum erro de tsc de spec nos arquivos citados; eslint 0 erros (2 avisos antigos em voltar-fecha.spec); ng build gerou o pacote (o processo não saiu sozinho e eu o encerrei).
- Navegador a 390, item 1:
  - Carteira, "+" e depois "−" no segundo toque: 2 "voltar" mantêm gaveta, fundo e tela; o toque atrás não passa (nem com clique forçado); um pedido repetido idêntico; saldo +1.
  - Painel, falha no 2º de 3 com gravação feita: gaveta e fundo ficam, o link atrás não é clicável; só Bruno repete, mesmo id; +1 para cada um.
  - Imagens: entregas/tostao-provas/item1-*.png
- Os itens 2 a 7 não repeti no navegador (só em teste). No 7, não medi a 390 se o paginador ficou numa linha.
- Não rodei jev nesta passada nem a suíte geral. Portas 4347/8347/8348/5547 derrubadas.

## Sugestão (fora da revisão, não mexi)
Depois de "Tentar novamente" no painel, o aviso final conta só os da última rodada.

## git diff --stat do commit
```
 src/app/core/services/api/carteira-api.service.spec.ts                | 25 +++++++++++
 src/app/core/services/api/carteira-api.service.ts                     |  6 +--
 .../pages/ficha-detail/components/carteira/carteira.component.spec.ts | 77 +++++++++++++++++++++++++++++++++
 .../pages/ficha-detail/components/carteira/carteira.component.ts      | 30 +++++++++----
 .../features/jogador/pages/ficha-detail/components/carteira/envio.ts  | 14 ++++--
 .../mestre/pages/dashboard/dashboard-mestre.component.spec.ts         | 18 +++++++-
 src/app/features/mestre/pages/dashboard/dashboard-mestre.component.ts | 10 ++++-
 .../features/mestre/pages/dashboard/painel-dinheiro.component.spec.ts | 17 ++++++++
 src/app/features/mestre/pages/dashboard/painel-dinheiro.component.ts  | 25 +++++++++--
 src/app/shared/voltar-fecha/voltar-fecha.spec.ts                      | 13 ++++++
 src/app/shared/voltar-fecha/voltar-fecha.ts                           |  3 +-
 11 files changed, 215 insertions(+), 23 deletions(-)
```
