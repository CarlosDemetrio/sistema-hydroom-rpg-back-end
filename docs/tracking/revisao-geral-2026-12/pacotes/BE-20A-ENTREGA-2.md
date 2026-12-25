# BE-20A, ajustes da revisão

Branch fix/be-aparencia, ponta 81c588c7, sem push.
- 8dc93ae2 concluir trava a ficha e relê antes de conferir (item 1)
- b21ba006 importação confere a aparência; concluída a ficha, quem não é Mestre não apaga (itens 2 e 3)
- 33671e6e merge da fix/revisao-geral, sem conflito
- 81c588c7 correção de dado do meu teste de importação

## diff --stat (06b856dc..b21ba006, antes do merge)
6 arquivos, +298 -20 (produção: 4 arquivos, +71 -20)

## Comportamento novo
- Importação com aparência impossível: recusa com "Aparência da raça <nome> inválida" e o campo; nada é gravado.
  Vale para toda raça do arquivo, inclusive a que já existe no jogo e seria pulada.
  Cores nulas, em branco, repetidas ou com quebra de linha são limpas, como na tela.
- Apagar altura, idade, olhos ou cabelo depois de concluída (não Mestre): 422 em aparencia.<campo>,
  "<Campo> não pode ser apagada depois de concluída a ficha". Textos novos, vale conferir.
  "Concluída" = qualquer situação diferente de rascunho.

## Testes
- Vermelho antes: concorrência (a gravação não esperou) e 3 de aparência. O caso da ficha antiga já passava.
- Depois do merge: 10 classes, 182 testes, 1 falha: dado do meu teste (a raça padrão Ikarúz tem as mesmas
  faixas da raça do cenário). Corrigi o teste e rodei só essa classe: 17/17. Produção não mudou entre as duas.
- A trava foi provada só no H2; não repeti no PostgreSQL. Suíte geral não rodada.

## Jev
jev-decide gate: COMPLETE, conf 0.72, scope_creep 0.43, security 0.24. **Abaixo do 0,90**; revisei o diff
de produção e não achei nada fora dos três itens. Não rodei o jev-gate. Pede revisão.
