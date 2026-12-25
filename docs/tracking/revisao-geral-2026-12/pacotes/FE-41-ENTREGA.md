# FE-41 entregue · usar item, efeito próprio e dado na ficha

Branch `fix/fe-itens-uso`, worktree `wt-fe-itens`, sem push. Servidor de prova: d5993ba0, jar, banco e portas próprios.

## Commit
b34448b feat(ficha): usar item com desfazer, efeito próprio e requisito na tela

## diff --stat
```
 src/app/core/models/ficha-item.model.ts            |  25 +++
 src/app/core/models/ficha.model.ts                 |  13 +-
 src/app/core/services/api/ficha-item.service.ts    |  35 +++-
 .../ficha-ajustes/ficha-ajustes.component.ts       |  17 +-
 .../ficha-equipamentos-tab.component.spec.ts       | 209 ++++++++++++++++++++-
 .../ficha-equipamentos-tab.component.ts            | 133 ++++++++++++-
 .../ficha-item-adicionar-dialog.component.spec.ts  |   7 +
 .../ficha-item-adicionar-dialog.component.ts       |  17 +-
 .../ficha-item-card.component.spec.ts              |   9 +-
 .../ficha-item-card/ficha-item-card.component.ts   |  62 +++++-
 .../ficha-item-detalhe-drawer.component.ts         | 151 ++++++++++++++-
 .../ficha-item-efeito-dialog.component.ts          | 207 ++++++++++++++++++++
 .../ficha-resumo-tab/ficha-resumo-tab.component.ts |  17 +-
 .../ficha-sessao-tab.component.spec.ts             |  60 ++++++
 .../ficha-sessao-tab/ficha-sessao-tab.component.ts |  58 +++++-
 .../ficha-sessao-tab/fila-sessao.service.ts        |  59 ++++--
 .../pages/ficha-detail/ficha-detail.component.ts   |  11 ++
 .../jogador/stores/ficha-equipamentos.store.ts     |  83 +++++++-
 18 files changed, 1102 insertions(+), 71 deletions(-)
```

## Checks
- um-teste.sh, 11 specs tocados: 233 testes, 233 verdes (vermelho antes visto na Sessão).
- tsc e ng build: ok. eslint nos alterados: 0 erros, 9 avisos antigos.
- Tela (Chromium, Playwright): 390, 360 e 1440, claro e escuro, sem rolagem lateral, "Usar" com 44 px.
  Jogador: usar e desfazer na Sessão e na Mochila; sem sinal (sobe com o mesmo id); "Tentar de novo"; requisito; sem "Dar efeito".
  Mestre: dar, editar e retirar efeito; repor; dado do item em "Meus dados".
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum · jev-decide gate: COMPLETE conf=0.95 scope_creep=0.42 security=0.09
- Prints: entregas/escabelo-prints/

## Para o revisor confirmar
1. Item sem catálogo vem do servidor como consumível: na lista mostra "Usar", e "Equipar" fica só no detalhe.
2. Não há "Usar" nem "Repor" em rascunho (o servidor recusa).
3. O que muda fora do pacote: a Mochila já montada é relida quando a Sessão muda algo; a lista de alvos do ajuste virou função compartilhada (`alvosDoResumo`), sem mudar o ajuste; o aviso de uso rola até ficar à vista.
4. No detalhe, "Usar" aparece para qualquer item não equipado com quantidade, inclusive espada (o pacote pede assim).

## Decisões do Orquestrador (25/12, 00:10)
- Item sem catálogo: na lista continua "Equipar", como sempre foi; "Usar" fica no detalhe. Ajustar junto com o FE-42.
- Os pontos 2 a 4 estão aceitos.
