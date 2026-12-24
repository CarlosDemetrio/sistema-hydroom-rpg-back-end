# Cisma · reconferência FE-4A, ficha nova (bf9fea4..1873c80) · APROVADO
Testes: os specs ligados aos arquivos tocados, numa execução só, pela fila: 30 arquivos, 603/603. Não rodei a suíte geral nem abri tela.

- Meus 4 itens: feitos. Sessão caída (linkedSignal), 6 links pelo jogo da ficha como Mestre, visibilidade presa enquanto salva
  (o Escape tratado no host resolve o que meu ajuste não resolvia), beforeunload.
- ALTA 1 (sanfona): a regra só pega .p-accordioncontent com data-p-active='false' (conferi o atributo no PrimeNG 21.1).
  Conteúdo aberto não é cortado; o foco não muda (fechado já é visibility:hidden); abrir já tira a regra, e ao fechar o pai
  acompanha a altura do filho, então a animação não é cortada (por leitura). Usos de sanfona: aptidões e distribuidor de pontos.
- ALTA 2 (Voltar no Diário): guarda da rota + beforeunload cobrem os dois caminhos; a Bainha reproduziu na tela.
- Barra de ações empilhada: a altura é medida por ResizeObserver, a página acompanha. Cores novas definidas no claro e no escuro.

Não revisado: o que veio no merge cb481a3 da fix/revisao-geral (criação em passos etc.), só os specs que passaram.

Baixa (não segura a integração): em ficha-item-adicionar-dialog e ficha-vantagens-tab o import novo ficou colado no fim do
comentário da classe ("*/import { FichaBusinessService } ..."), entre o JSDoc e o @Component. Subir a linha para junto dos imports.

Sugestões (não fazer sem pedido): p-fieldset recolhido (configurações de classe, raça, vantagem) esconde do mesmo jeito e pode ter
o mesmo branco, não verifiquei; a visibilidade fica presa se o pedido nunca responder.
