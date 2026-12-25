# Lamparina · FE-30 kit inicial no cadastro da raça — pronto

Worktree wt-kit-raca, branch fix/fe-kit-raca sobre 15f293e, sem push. Os trechos do pacote batem com a base nova.

## Commits
- f4c5a9a feat(racas): equipamentos iniciais no cadastro da raça, como no da classe
- a14b060 fix(kit): a lista de itens do kit cabe na tela do celular

13 arquivos, +239 -69 (git diff --stat 15f293e..HEAD): modelo, config-api (+spec), classe-equip-inicial (+2 specs), classes-config (+2 specs), racas-config (+2 specs), config-troca-de-jogo.spec.

## O que mudou
- API: list/add/removeEquipamentoInicial(dono, donoId); saíram os três *Classe* e o update sem uso.
- Componente: entradas dono e donoId; textos dizem "desta raça"/"à raça". Fixos, grupos, quantidade e confirmações iguais.
- Raça: seção "Equipamentos iniciais" depois das vantagens, com contagem na legenda; resposta atrasada descartada.
- Fora do texto do pacote: com item de nome longo, a lista do "Adicionar" abria de -17 a 709 px numa tela de 390, com a busca cortada. Já era assim na classe. Corrigi no componente (mesmo panelStyle do cabeçalho, nome quebra linha), então a classe muda também, só no desenho.

## Checks
- Vermelho antes: 81 de 264 no kit (a maioria pela troca de nomes da API); 1 na largura da lista.
- Uma execução pela fila: 10 arquivos, 265/265.
- tsc e ng build: ok. eslint nos alterados: 0 erros (88 avisos).
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum (critérios 0,76 a 0,86).
- jev-decide gate: COMPLETE conf=0.79 scope_creep=0.63 security=0.15. Abaixo de 0,90 e acima de 0,60 de escopo: reli o diff e não achei o que reverter; o único acréscimo é a largura da lista, que o aceite pede. Vale a revisão olhar.

## Navegador (jar de fix/revisao-geral 823e7649), 390, 360 e 1440, claro e escuro
- Sem rolagem lateral na página nem nos diálogos; "Adicionar" abre por cima do diálogo da raça.
- Adicionar fixo, grupo e remover (com confirmação) gravam em /racas/{id}/equipamentos-iniciais; outra raça volta a (0).
- A classe continua em /classes/{id}.
- "Jogo sem itens" conferido respondendo a lista de itens vazia no navegador, não com jogo vazio de verdade: o aviso leva a /mestre/config/itens.
- Prints: entregas/lamparina-kit-prints/.

Ambiente meu (lamparina-pg 5671, portas 8171, 8172, 4271) derrubado; dist/ apagado.
