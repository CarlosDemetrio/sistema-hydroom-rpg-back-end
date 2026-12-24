# Arremate · ficha, parte 2 · fix/fe-ficha-casca (wt-fe4a), sem push

Aviso: a Candeia não chegou a revisar a parte 1 (arremate-1747.md): parou com o contexto em 88% fechando o BE-24A. A revisão das partes 1 e 2 precisa de outro revisor.

Commits depois de 7d1b507:
- f5d53a3 fix(diario): sair da ficha com anotação não salva pergunta antes
- b664eec fix(mochila): releitura após erro, peso no limite da coluna, durabilidade volta a 1 e catálogo cortado avisado
- 8684700 fix(prospeccao): "Cadastrar" abre a configuração do jogo da ficha e releitura que falha é avisada
- bf9fea4 feat(ficha): visibilidade do NPC com Salvar no rodapé do diálogo

Feito: guarda de saída do Diário (app.routes.ts, pela nota); os 4 itens da Mochila; "Cadastrar" no jogo da ficha e aviso de releitura que falha; visibilidade com Salvar no rodapé.
Sem mudança: R24 (Duplicar já está certo em 390: tela cheia, campo 348 px, rodapé fixo); R40 (o NPC já mostra o aviso de pontos na aba Ficha); R41 (cabe em uma linha a 390; quebra em duas a 375 e 360, e a barra é componente compartilhado).

Checks: anotações 21/21, ficha-detail 31/31, store 25/25, adicionar item 9/9, detalhe 1/1, prospecção 19/19, visibilidade 32/32; tsc ok; bundle gerado. Cada arquivo rodou depois da mudança nele.
Na tela (390 px, tema escuro): pergunta ao sair com anotação escrita, os dois botões; rodapé da visibilidade; Duplicar; Vantagens. Não conferi na tela: Mochila e Prospecção (só teste). Não testei o voltar do aparelho, só o "Voltar" da ficha.

Fora, falta: estados comuns (app-carregando etc. ainda não existem na base); tempo real (FE-20); "membro perdido" no cabeçalho; ordem da aba Ficha; medidor de escamas; Mural no Diário.
Sugestão: o link "membros-corpo" da aba Sessão tem o mesmo problema do "Cadastrar" (abre no jogo do topo).

Ponta: bf9fea4
