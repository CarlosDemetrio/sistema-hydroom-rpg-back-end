# Gávea · FE-72 · 30db3aa (fix/fe-cura-guardada, sobre 39e3879, sem push)

Os 6 itens feitos. jev-gate PRONTO (REVISAO=SONNET, riscos nenhum). jev-decide: COMPLETE **0,85**, abaixo de 0,90: revisei o diff e não achei excesso nem ajuste.

## O que mudou na tela
- Cura escondida fica no desfazer. Botão "Desfazer +4 de vida" (no celular, "+4").
- Frase embaixo (14 px): "O número não muda: a penalidade está segurando essa cura." ou "O número baixa só 2: a penalidade está segurando o resto."
- A frase só aparece enquanto o número está cheio. Depois de outra perda o desfazer tira o valor inteiro, e o aparelho simula isso.
- Desfazer um dano sob penalidade segue mostrando o que saiu da tela (não o valor guardado, que é maior).
- A simulação antes da resposta é uma estimativa a partir do número mostrado; a resposta do servidor a substitui.

## Verificação
- Vermelho antes: 129 testes, 7 falhas (servidor antigo, fila antiga e dois casos de simulação já passavam).
- Depois: 129 de 129 (3 specs da sessão, pela fila). `tsc --noEmit` 0. `ng build` 0.
- Navegador com o jar do 367eb362, PostgreSQL meu: 390 px (iframe, a janela não desce de 500) escuro e claro, e 1440 claro. Escondida (banco 11, desfez para 7) e parcial (aparelho mostrou 3/5 antes da resposta, servidor confirmou, banco voltou a 3). Sem rolagem lateral; botão com 44 px.
- Essência, recusa parcial, servidor antigo e fila antiga: só por teste, não no navegador.
- Prints: gavea-fe72-1.jpg (390 escuro), -2.jpg (390 claro), -3.jpg (1440).
- Derrubei: API 8093, tela 4213, login falso 8098 e o container gavea-pg (5477).

## diff --stat
```
 src/app/core/models/ficha.model.ts                 |   6 ++
 .../ficha-sessao-tab.component.spec.ts             |  33 +++++++
 .../ficha-sessao-tab/ficha-sessao-tab.component.ts |  31 ++++++-
 .../ficha-sessao-tab/fila-sessao.service.spec.ts   | 101 +++++++++++++++++++++
 .../ficha-sessao-tab/fila-sessao.service.ts        |  47 +++++++++-
 5 files changed, 210 insertions(+), 8 deletions(-)
```
