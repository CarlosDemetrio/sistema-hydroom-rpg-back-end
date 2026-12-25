# FE-36 · ajustes da revisão (REVISAO-FE-36.md) — neblina

Branch `fix/fe-condicoes`, sobre 9766cd4, sem push.

## Commits
- 207b390 fix(sessao): a leitura pedida depois de gravar por fora da fila começa depois dela
- 358738d fix(sessao): condição some ao retirar, Mestre retira de personagem morto e a vida zerada diz a causa
- eb0ca51 fix(condicoes): trocar um efeito negativo digitando não grava mais positivo
- 2539c3b fix(painel): o aviso de dano não se perde ao fechar, e o que é de outro envio ou jogo não aparece
- d35f57d fix(condicoes): desistir da rede presa em 15 segundos
- 1fd0dcb fix(painel): Esc continua valendo depois que o botão tocado some da tela

```
 .../core/services/api/fichas-api.service.spec.ts   |  15 +++
 src/app/core/services/api/fichas-api.service.ts    |  17 ++-
 .../ficha-sessao-tab.component.spec.ts             |  33 ++++++
 .../ficha-sessao-tab/ficha-sessao-tab.component.ts |  24 +++-
 .../ficha-sessao-tab/fila-sessao.service.spec.ts   |  33 ++++++
 .../ficha-sessao-tab/fila-sessao.service.ts        |  32 +++++-
 .../condicoes-config.component.spec.ts             |  25 +++++
 .../condicoes-config/condicoes-config.component.ts |   9 +-
 .../dashboard/dashboard-mestre.component.spec.ts   |  68 ++++++++++++
 .../pages/dashboard/dashboard-mestre.component.ts  |  11 +-
 .../pages/dashboard/painel-condicoes.component.ts  | 123 +++++++++++++++++----
 11 files changed, 349 insertions(+), 41 deletions(-)
```
## Feito
- Impedem: (1) `FilaFicha.lerDeNovo`: a leitura começa depois da gravação, sem cadeia e sem apagar toque pendente; (2) Mestre retira de personagem morto; (3) fechar o dano volta à lista e a lista com dano por aplicar pergunta (X, Esc, "voltar" e "Entendi"); (4) −5 → −3 grava −3.
- Vale corrigir: recusa antiga, reenvio vazio, releitura das linhas, gaveta com a parte desligada, troca de jogo, limite de 15 s.
- Decisões: vida zerada por condição diz a causa; quatro botões a 768 px em duas linhas, sem estourar.

## Checks
- Vitest, 8 arquivos (tocados, fila da Sessão, voltar-fecha.cobertura): 239/239. Vistos vermelhos antes: 12 casos. O do limite de 15 s foi escrito depois do código e não foi visto vermelho.
- tsc app e spec (arquivos tocados) ok; build ok; ESLint 0 erros, 1 aviso antigo.
- Navegador a 390 e 768 (qa-p6.jar, build servido por proxy próprio, um Chrome; tudo derrubado):
  retirar com envio preso 4 s → a resposta velha mostra Caído e a releitura tira; Mestre retira de morto (banco vazio);
  X no dano volta à lista com 2 por aplicar; pergunta; Esc e "voltar" voltam/perguntam; −5 → "-" → −3 salvo −3; cabeçalho a 768.
  Achado na prova e corrigido: Esc não valia com o foco no body.
- A frase da vida zerada foi provada só por teste, não no navegador.

## Gate
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum
- jev-decide gate: COMPLETE conf=0.23 scope_creep=0.37 security=0.15 (abaixo de 0,90)

## Limites
- A causa da vida zerada considera condição que tira de Vida ou de um atributo; se a configuração já dava 0, a frase culpa a condição. "Outro efeito temporário" não é identificável pelo contrato.
