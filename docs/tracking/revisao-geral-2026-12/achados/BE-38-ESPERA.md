# BE-38 item 2 · gravação que esperou mais de 30 s — SEM CORREÇÃO (nada commitado)

**A espera do FE-62 não foi reproduzida e a causa dela continua desconhecida.** Sob carga leve não há travamento.
Achei outra coisa, medida: o `PUT /regras` cresce com o quadrado do número de fichas e passa de 30 s em jogo grande.
Não dá para afirmar que foi isso no FE-62: lá os `pacote-regras` ficaram presos, e aqui nunca ficaram.

## Montagem
PostgreSQL 16 próprio (5577), jar de `fix/be-canal` (8177), login falso (8178), 10 pessoas com canal aberto;
a cada aviso de regras cada uma pede pacote-regras (207 KB), regras, fichas e usuarios/me. Tudo derrubado.

## Descartado, com medida
| Suspeita | Medida |
| --- | --- |
| Carga leve trava | pool 10, 9 fichas, 15 trocas: PUT máx 504 ms, pacote-regras máx 277 ms, 615 pedidos, todos 200 |
| Canal ou open-in-view segurando conexão (precisaria de duas) | pool 2 e pool 1, 10 canais abertos: 0 "Connection is not available"; pior pedido 0,98 s |
| Fila de conexões pequena | 0 estouros em todas as rodadas, inclusive a pesada (máx. 6 consultas ativas) |
| Recalcular travando a leitura do pacote | durante PUT de 41 s, pacote-regras máx 295 ms |
| Trava com gravação de ficha | 45 PUT de ficha simultâneos: máx 174 ms, 0 deadlock no PostgreSQL |
| Front acumulando canais | por leitura: tempo-real.service fecha o anterior antes de abrir outro |

Não testado: o limite de 6 conexões por origem do navegador em HTTP/1.1 (a prova do FE-62 era local).

## Achado: PUT /regras quadrático
| Fichas no jogo | PUT /regras |
| --- | --- |
| 9 | 0,2–0,4 s |
| 39 | 1,3–1,6 s |
| 79 | 5,2–5,9 s |
| 159 | 20–23 s |

Dois PUT ao mesmo tempo com 159 fichas: o segundo espera o primeiro (trava vista no banco por 20 s) e chega a 41,7 s.
Causa: 18 de 20 amostras de pilha durante o PUT estão no autoFlush do Hibernate. Numa transação só, cada consulta
do recálculo de uma ficha revisa tudo o que as fichas anteriores já carregaram (`RecalculoFichasService.recalcular`).
Vale para qualquer mudança de configuração que recalcule, não só regras. A conexão fica ocupada o tempo todo.

## Sugestão (pacote à parte, se você quiser)
Descarregar e soltar do contexto cada ficha já recalculada. Cuidado: um `clear()` simples soltaria a entidade
que o chamador ainda devolve na resposta. Precisa de teste que compare os números antes e depois.
Não sei quantas fichas tem o maior jogo real; isso decide a urgência. Não consultei produção.

Scripts e logs: /private/tmp/claude-501/s/713755736772/scratchpad/boia-carga/
