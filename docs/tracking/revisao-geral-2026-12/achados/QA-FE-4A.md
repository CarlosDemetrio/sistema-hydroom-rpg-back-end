QA - Vigia · FE-4A, ficha nova (4211, inclui 7d1b507) · NÃO PASSA: 2 altas. 390 claro e escuro, Mestre e Jogador; 360, 1440 e deitado por amostragem.

PASSOU (print = achados/prints/3b/fe1-4a-<nome>.png)
- Cinco abas e barra embaixo, claro (m-390-light-*, j-light-*) e escuro (m-390-dark-*, j-dark-*): nada cortado nem coberto pela barra; sem rolagem lateral.
- Saldo negativo: "Retire 3 pontos", botão "Ajustar pontos", diálogo abre (neg-ficha, neg-dialogo). SIMULADO no navegador: a 8091 devolve 0 em vez de negativo (GET /api/v1/fichas/{id}/resumo). Não cliquei em Concluir.
- Prospecção e botões de Mestre pelo jogo DA FICHA, nos dois sentidos, com conta comum que é Mestre num jogo e jogadora no outro (papel-12-64, 9-61, 12-61, 9-64). Obs.: a conta ADMIN vê botões de Mestre em qualquer jogo (ficha-business.service.ts:308), mas o servidor nega (403); decisão antiga P-03 diz que admin não tem atalho em jogos.
- Jogador com acesso a NPC: só o resumo, sem abas nem menu (j-npc, j-npc-dark).
- Visibilidade do NPC: diálogo salva, painel lateral a 1440 atualiza (npc-visib, npc-visib-1440).
- Restaurar: confirma e volta vida, essência e membros (restaurar, restaurado).
- R39 (distribuir no 1º toque), R24 (Duplicar em tela cheia, duplicar), R37 (deitado nada de cabeçalho preso), R29 corrigidos. 360x640: vida e botões sem rolar (360x640).

DEFEITOS
ALTA 1. Aba Ficha tem ~1.900 px em branco depois do fim (ficha-y1600/y2200/y2800, ficha-fim2). Página 3894 px, último texto em 1993. A lista das 25 aptidões, com a sanfona FECHADA, fica invisível mas ocupa altura (.p-accordioncontent-content, 1901 px). Igual a 390 e 1440. Arquivo: ficha-aptidoes-tab.component.ts (p-accordion); cortar o excedente quando fechada.
ALTA 2. Diário: com "Nova anotação" aberta e texto digitado, Voltar do celular troca para a aba Sessão e o texto se perde sem perguntar; sair da ficha também. É critério do pacote ("Do Diário"), a nota da parte 1 marca como não feito.

FEIO OU CONFUSO
Média: "Comprar vantagem" quebra em duas linhas a 390 quando há "Conceder Insólitus" (R41, m-390-light-vantagens).
Média: saldo negativo mostra o mesmo aviso duas vezes, um embaixo do outro (neg-ficha).
Média: "Ajustar pontos" abre com o título "Sessao QA 2 chegou ao nível 20" e um passo numerado "1"; parece subida de nível (neg-dialogo).
Baixa: Visibilidade com dois títulos ("Visibilidade do NPC" e "Visibilidade para Jogadores"), "?" já nasce com aro de foco (R32), Salvar solto no meio em vez de rodapé; a 1440 o painel lateral repete o diálogo atrás.
Baixa: faixa "Rascunho." sozinha não diz o que falta, e o jogador a vê num NPC.
Baixa: "Sua mochila está vazia" aparece para o Mestre, na ficha de outra pessoa.
Baixa: Diário repete "Anotações" no seletor e no título logo abaixo.
Baixa: deitado (844x390) o topo ocupa a primeira tela quase toda antes da vida (deitado).

NÃO TESTADO: falha ao carregar atributos/aptidões ("Tentar novamente"), Imagens do Diário, marcar morto/abandonado, excluir NPC, concluir ajuste negativo, celular de verdade.
Vi uma vez, sem reproduzir: menus do topo abertos e aba errada em prints que meu script não abriu; alguém pode ter usado o portal.

DADOS que mexi (jogo 12 e 9): criei as fichas 62, 63, 64; ficha 61 restaurada (vida cheia); nível 1 do jogo 12 mudei e devolvi (3 pontos); visibilidade do NPC B devolvida.
