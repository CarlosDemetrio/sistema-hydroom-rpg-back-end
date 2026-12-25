# Reconferência do FE-40: 76353ee + 0171942 (fix/fe-temas)

**APROVADO** nos itens 1 a 4 e no menor. O commit dos três miúdos de cor **não foi conferido**: às 21:00 ainda não havia commit, só alterações soltas na worktree.

Integrar 76353ee e 0171942 juntos (o merge sozinho ainda troca o theme-color pelo fundo).

| Item | Prova no build de 0171942 |
|---|---|
| 1 theme-color | #114534, #23261F, #38184F, igual à faixa; junção já feita no 76353ee |
| 2 troca sem rede | só Escama marcada, aviso "Não deu para baixar o tema", contraste ok; recarregando com rede, Runa entra |
| 3 abertura, 300 ms por .js | transparente e depois o fundo do tema; só as fontes do tema |
| 3 pedido travado | abre em Escama em 2,3 s, escolha "runa" mantida |
| 4 gaveta | fora dos arquivos iniciais; se o arquivo dela falha, sai "Não deu para abrir Aparência" |
| menor | emblema da Runa com 'Noto Sans Runic' |

Inicial: 1,38 MB / 269 kB em 0453a4e, 1,39 MB / 274 kB agora.
Build verde; specs de tema, aparência, layout, app.config e instalar: 13 arquivos, 114/114. Suíte geral não rodada.

**Sobra, não bloqueia** (a mesma que o autor declarou, agora reproduzida): com o pedido travado, tocar em Runa marca Runa, a tela segue em Escama e não há sinal. Quando o pedido volta, o tema entra.
