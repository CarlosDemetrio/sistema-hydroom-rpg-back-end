PODE PUBLICAR

# QA da mesa online (ensaio 21) · Sabiá · 28/12/2026

Servidor dab152d5, telas 4f1575c9, JVM normal. Nenhum defeito grave ou médio. Quatro observações leves, nenhuma impede publicar.

## A. Servidor na cópia da produção
| Item | Resultado | O que vi |
| --- | --- | --- |
| Subidas | Passou | 1ª, 2ª e 3ª subidas com 0 ERROR |
| Banco | Passou | Entraram só 6 tabelas, vazias (`mesas_online`, `mesa_presencas`, `mesa_jogadas`, `mesa_pedidos`, `mesa_pedido_respostas`, `mesa_danos`), e 1 coluna que aceita nulo (`regras_jogo.mesa_online_ligada`). Nenhuma saiu |
| Dados | Passou | As 96 tabelas antigas com o mesmo conteúdo antes, depois da 1ª e depois da 2ª subida |
| Nasce desligada | Passou | Coluna nula nos 4 jogos; conferido pela API em 2 deles (2 e 4): parte desligada, `/mesa` responde `{"aberta":false}` |

## B. Três navegadores (banco novo)
Mestre 1440 e 390, Bia 390 claro, Duda 390 escuro (5 renascimentos e 4 ascensões).

| Item | Resultado | O que vi |
| --- | --- | --- |
| 1. Sete passos da parte 12 | Passou | Todos; cada um detalhado nas linhas abaixo |
| 2. Todos veem o dado | Passou | d20, d20 + d10 da ascensão, 20 e 1 natural, número da sorte, d100, d1000, 2d6+3 e dado físico: mesmas faces e total nos três. O total fica "…" até o dado parar. Dado físico não anima |
| 3. Chamadas | Passou | 1, 2 e todos; só quem foi chamado acende; "Agora não"; "Quero rolar" (só o Mestre fica sabendo); "Digitar por Duda" com ascensão (14 + 9 + 1 = 24); cancelar, inclusive com a janela do jogador aberta; duas chamadas juntas; duas pessoas rolando no mesmo instante; livre desligada recusa também pela API |
| 4. Dano | Passou | Corpo todo 12: Bia foi de 64 a 52 sozinha em 0,4 s; o Painel recarregou e desfez. Braço 4: vida 60, braço 2 de 6. Braço que não aguenta: "Entram 7 dos 20", entraram 7. NPC 61 para 52. Resposta perdida ao aplicar e ao desfazer: nova tentativa não contou duas vezes |
| 5. Segredo | Passou | 551 respostas e 274 avisos das duas jogadoras lidos: nada de jogada escondida, dificuldade, dano da mesa, visibilidade, pedido ou nome do NPC escondido. Jogada escondida, e a anulação dela, não geram pedido nem aviso. De fora e banido: 403 nas 17 rotas. Jogadora nas 9 rotas do Mestre: 403 |
| 5. Imagens | Passou | Avatar dos colegas aparece; NPC escondido e "Só para o Mestre": 404; mesa encerrada: 403 |
| 6. Queda | Passou | 31 s sem rede com 3 jogadas no meio: acertou em 0,5 s depois da volta, sem repetir nem animar as antigas. Queda no toque em "Rolar" e resposta perdida: uma jogada só. Recarregar e o Mestre fechar a página e voltar: tudo no lugar |
| 7. Anular, encerrar, reabrir | Passou | Motivo obrigatório e visível a todos; ao encerrar, a linha some e as prospecções ficam iguais; mesas anteriores com "Ver mais antigas"; a mesa nova começa vazia |
| 8. Desligada | Passou | Painel (1440 e 390) e fichas de Bia e Duda iguais às telas do site hoje, com 0 pedido `/mesa`. No Painel há só um `div` vazio e invisível a mais. Desligar com a mesa aberta apaga tudo nas três telas |
| 8. Dado não muda ficha | Passou | 13 jogadas: só mudaram as tabelas da mesa e a de sessões de login |
| 9. Atraso | Passou | 20 jogadas, do toque ao dado nos outros dois: **mediana 0,36 s, pior 0,40 s**. Medido na mesma máquina, sem internet no meio |
| Mestre a 390 | Passou | Rolar por NPC, chamar, dano e desfazer; claro e escuro; nada sai da largura |

## Observações leves
1. **"Agora não" prende o jogador àquela chamada.** Passo: rolagem livre ligada, chamar Bia para Defesa, Bia toca "Agora não" e abre a mesa. Só há "Rolar Defesa"; a rolagem livre e o "Quero rolar" só voltam quando o Mestre cancela. O pacote diz que a chamada continua na mesa. Sugestão: deixar os dois botões.
2. **Banir com a mesa aberta não esconde o avatar.** Passo: Duda na mesa, o Mestre bane, Bia pede o arquivo do avatar: 200. Duda some da lista e perde o acesso (403) na hora. A imagem já era vista por Bia.
3. **Personagem de conta banida entra em "Todos".** Baltazar aparece em Chamar e fica "esperando" para sempre. O Painel de hoje também lista esse personagem.
4. **Nome repetido no dado da ascensão:** "d10 9 (d10)". Só ocorre porque o dado foi batizado "d10".

## Não conferi
- Atraso pela internet e no servidor de produção; imagem nativa.
- Aparelhos de verdade: usei o Chrome com tela de 390.
- Mais de três pessoas ao mesmo tempo. Dois Mestres juntos ficou de fora por decisão do dono.
- Fechei e reabri a página do Mestre, não o programa inteiro do navegador.
- Um 404 no console de cada navegador, que não veio de `/api` e já ocorria com a parte desligada: não achei a origem e não se repetiu ao recarregar.

## Limpeza
- Processos derrubados, portas 8530, 8531, 8532, 4530 e 4531 livres. Bancos `sabia_l21` (a cópia) e `sabia_l21n` apagados, com cookies e cópias de trabalho.
- Em `wt-be-mesa/target` apaguei só o jar que gerei; as classes foram recompiladas. As duas worktrees seguem nos mesmos commits, sem alteração.
- Prints em `entregas/sabia-qa-mesa-prints/`.
