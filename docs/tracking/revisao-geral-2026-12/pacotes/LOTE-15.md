# LOTE 15 · Cenas separadas e itens que passam e gastam
Cada frente é de um builder só, servidor primeiro e tela depois. Ler antes: PADROES-UI do projeto (tela nova: detalhar, ajuda e busca; celular 390 px primeiro; claro e escuro; PrimeNG no padrão, sem CSS por cima). Nada além do que está escrito.

## FRENTE 1 · Cenas separadas (BE-132/FE-204)
Ficha: CENAS-SEPARADAS.md. Servidor /private/tmp/claude-501/s/713755736772/scratchpad/wt-be-cenas (feat/be-cenas); telas /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe-badalares (feat/fe-cenas).
- Servidor: cena com nome e ordem por jogo; personagem, companheiro e NPC em no máximo uma cena; criar, renomear, apagar (quem estava nela fica sem cena) e mover vários de uma vez. A cena única de hoje vira a primeira na subida, uma vez, sem perder NPC. Rotas atuais de cena seguem respondendo para a tela que está no ar. Só o Mestre; o jogador não recebe nome de cena nem quem está nela.
- Tela do painel: seletor "Todos" e as cenas, criar e renomear ali, mover pelo menu do personagem ou do NPC com um toque e vários de uma vez. Sem segunda cena criada, o painel fica como hoje.

## FRENTE 2 · Passar e gastar item (BE-116/FE-188 e BE-133/FE-205)
Fichas: LOTE-11.md (BE-116/FE-188, inteira) e GASTAR-ITEM.md. Servidor /private/tmp/claude-501/s/713755736772/scratchpad/wt-be-renascimento (feat/be-itens-passar-gastar); telas /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe-npc (feat/fe-itens-passar-gastar).
- POST /api/v1/fichas/{fichaId}/itens/{itemId}/transferir {fichaDestinoId, quantidade} e POST .../gastar {quantidade}, com desfazer do gasto. Trava nas linhas para dois pedidos não duplicarem item. Fichas de jogos diferentes: recusar. Ficha morta ou abandonada não recebe nem gasta.
- Interruptor "Jogadores passam itens entre si" nas Regras do jogo, ligado por padrão, com ajuda; desligado, só o Mestre passa.
- Gastar é do dono da ficha e do Mestre. Item equipado que chega a zero sai e a ficha recalcula. Gastar não cura nem muda a ficha sozinho: a tela diz isso.

## Vale para as duas
- Colunas novas opcionais (ddl-auto=update, sem Flyway). Toda rota nova entra nas listas de VersaoDasRegrasTest, ForaDoJogo, MestreForaDoJogo e ConfiguracaoSoDoJogo quando couber.
- VOLTAR_FECHA é o primeiro de imports em tela com diálogo, menu ou lista.
- Testes só pela fila (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/testar.sh, uma chamada com só as classes ou specs tocadas). O BE-134 passa na frente na fila.
- Commits semânticos em português, sem coautoria nem nome de modelo; git add por caminho; sem push. Não editar as worktrees dos outros.
- Entrega: /private/tmp/claude-501/s/713755736772/scratchpad/entregas/<codinome>-<HHMM>-<tema>.md, até 15 linhas: hashes, diff --stat, testes, o que não foi feito. Avise quando o servidor ficar pronto e de novo quando a tela ficar. Dúvida de regra: PARE e pergunte por lá.
