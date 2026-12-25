# Contrapeso · BE-17A: os 4 ajustes prontos

Branch fix/be-ajuste-dado, worktree wt-be17a, ponta bd8e7896, sem push, árvore limpa.

## Commits
- ad6f650b fix(ficha): a cópia de uma ficha nasce sempre cheia, com ou sem penalidade
- ae3d4f96 fix(ficha): teto sem penalidade gravado na vida e na essência (ajustes 3 e 4)
- bd8e7896 fix(ficha): desfazer devolve o que a penalidade temporária cortou (ajuste 1)

diff --stat 9180e275..bd8e7896: 11 arquivos, +332 -95.

## Checks
- Testes do revisor antes: 5 de 6 vermelhos (o sorteio já passava). Depois: verdes. Ficam em FichaTetoSemPenalidadeIntegrationTest, sorteio com 12 sementes fixas.
- um-teste.sh, Ficha*, *Sessao*, *Vida*, *Calculo*, *Vantagem*, Jogo*, *Peso*, *Item*: 53 classes, 713 testes, 0 falhas. Suíte geral não rodada.
- PostgreSQL 16, contêiner próprio: banco povoado pelo código de 9180e275, código novo por cima com ddl-auto=update criou ficha_vida.teto, ficha_essencia.teto, ficha_acoes_sessao.vida_corte e essencia_corte (nulas nas 8 fichas e 25 ações antigas). Concorrência 8/8 antes e depois. Troca de datasource temporária, não commitada.
- jev-decide gate: VERIFY_MORE 0,77 (faltava o PostgreSQL), depois COMPLETE conf=1,00 scope_creep=0,41 security=0,73.

## Para a revisão olhar
1. tetoOuTotal() é max(teto, total): teto nulo (banco antigo) ou velho nunca fica abaixo do total.
2. Desfazer mexe no valor gravado, não no mostrado. Assim vale fora de ordem e no desfazer do desfazer (um teste para cada). Curar, penalizar e desfazer a cura agora devolve o gravado exato, e a resposta traz efeito 0 se a tela não muda.
3. Testes antigos mexidos: o auxiliar definirVida da concorrência grava o teto junto do total; "duplicar ferido com penalidade leva o gravado" saiu (decisão: cópia nasce cheia).
4. Removidos, como pedido: o teste do dano com penalidade e o da fonte de peso (BE-32).

Agora sigo com o BE-32.
