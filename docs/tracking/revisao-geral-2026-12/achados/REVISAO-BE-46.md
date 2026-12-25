# BE-46 · NPC visível só com nome e imagem (`d5b249ab..d4926071`): APROVADO

## Impede publicar
Nada. Continua valendo a condição do BE-39: publicar junto com o FE-64.

## A trava única
Rodei a mesma sonda em PostgreSQL 16, com commit de verdade, antes e depois da mudança: as 62 rotas `/api/v1/fichas/{id}` × 10 perfis × 4 fichas (comum, NPC visível, NPC escondido, inexistente), 2.480 pedidos em cada versão, com corpo que passa na validação.

| Pergunta | Resultado |
|---|---|
| Escondido × inexistente, para quem não pode ver (dono de outra ficha, participante, pendente, banido, quem saiu, estranho, Mestre de outro jogo) | **0 diferenças em 434 comparações** (antes: 280). Status, mensagem e corpo iguais, inclusive nas gravações, ponto que o autor deixou coberto só pela trava |
| Mestre, administrador, dono e jogador liberado, em ficha comum, NPC visível e NPC escondido que podem ver | **Respostas idênticas às de antes** |
| Liberado que depois foi banido ou saiu do jogo | Recebe 404, como ficha inexistente |
| Rota de ficha fora do prefixo | Não achei. Listas, `npcs`, `prospeccao/pendentes`, painel do Mestre, exportação e participantes: sem dado do escondido para quem não pode ver |
| Alcança sem querer | Só as rotas de ficha. A documentação da API abre normalmente |

A única resposta que muda fora do escondido é a que o autor declarou: em ficha inexistente, 11 sub-rotas de item, anotação, imagem, vantagem e uso de prospecção agora dizem "Ficha não encontrada".

## Demais pontos
- **Aviso do avatar:** NPC visível avisa os aprovados do jogo; NPC escondido, só o liberado. Banido, pendente e quem saiu não recebem. Vai sem texto. Galeria e título do avatar avisam só o Mestre.
- **A lista do Jogador recarrega com esse aviso** (dúvida do autor): pelo código do FE-64, `tempo-real.service.ts:130` aceita qualquer aviso `ficha` do jogo. Li, não abri a tela.
- **Consultas da lista do Jogador:** 9 com 7 e com 22 NPCs; antes, 21 e 51.
- **Consultas por rota:** +1 em ficha comum e NPC visível. No escondido, +3 para o Mestre e **+5 para o jogador liberado** (32 → 37 no resumo); a entrega dizia até +4. Aceitável.
- **Ordem das listas:** os 2 testes do autor passam em PostgreSQL com o uso de índice desligado, a condição em que o defeito aparecia.
- **Junção** com `fix/revisao-geral` em `88dd0355`: sem conflito.

## Para saber, sem ação agora
1. Pela própria ficha, pedir uma imagem de outra ficha dá 403 ("não pertence à ficha") e uma imagem que não existe dá 404. Já era assim e não diz de quem é a imagem nem que há um NPC.
2. Endereço de ficha com espaço ou em hexadecimal (`/fichas/%201`, `/fichas/0x1`) dava 200 e agora dá 400 (`NpcEscondidoConfig.java:60`). A tela não monta endereço assim.

## Testes
- Em PostgreSQL: `NpcVisivelIntegrationTest` 7, `FichaOrdemIntegrationTest` 2, `ForaDoJogoIntegrationTest` 12, todos verdes.
- Em H2: `LigacaoEventosTest` 11, verdes. Essa classe fixa o próprio banco H2; na primeira rodada, com o driver do PostgreSQL forçado por mim, ela não subiu.
- Foram duas execuções na fila, e não uma: na primeira a minha sonda tinha o nome errado de uma tabela.
- Não rodei a suíte geral nem abri a tela.

Banco próprio (5487) e cópias removidos; nenhuma porta de aplicação usada; worktree do autor intacta. Sonda: `ametista-AmetistaNpcTest.java.txt`.
