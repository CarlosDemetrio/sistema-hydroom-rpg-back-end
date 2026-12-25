# BE-40 · recálculo em massa deixa de ser quadrático — PRONTO

Commit `0bf74a3a`, branch `fix/be-recalculo` (de fix/revisao-geral), sem push.

## Tempo do PUT /regras (mesma montagem, banco limpo, 4 trocas; 9 fichas de jogador + NPCs)
| Fichas | Antes | Depois |
| --- | --- | --- |
| 9 | 236–399 ms | 127–360 ms |
| 39 | 1,1–1,9 s | 385–421 ms |
| 79 | 4,2–5,8 s | **534–685 ms** (meta < 1,5 s) |
| 159 | 15,5–18,4 s | 1,1–1,8 s (uma troca em 3,2 s) |

## A saída e por quê
Depois de cada ficha: `flush` e `detach` só do que é de ficha (classes `Ficha*` e `ProspeccaoUso`) e que o
laço carregou. Um arquivo, `RecalculoFichasService`, sem mudar chamadores nem consultas.
- `clear()` soltaria o que o chamador ainda devolve na resposta.
- Desligar o autoFlush esconderia das consultas o que a própria ficha acabou de criar.
- Essas entidades não têm cascata nem coleção, então soltá-las não arrasta nada.
- A configuração do jogo fica no contexto: é usada por todas e não cresce com as fichas.

Continua uma transação só; a ordem (por id) e as travas não mudaram.

## Prova (RecalculoEmMassaIntegrationTest, novo)
- Vermelho antes: 252 entidades de ficha no contexto depois do recálculo (esperado 1, a do chamador).
  É contagem, não tempo: não depende da máquina.
- Mesmos números: tudo o que está gravado nas tabelas de ficha, depois do recálculo em massa, é igual ao de
  recalcular ficha por ficha, cada uma em contexto limpo. Com raça, classe, vantagem, desvantagem, item,
  ajuste, peso acima do limite, dano, essência gasta e um NPC; repetido com Aptidões e Peso desligadas.
  Este teste já passava no código antigo.
- O chamador mantém o que tinha e a coleção preguiçosa abre.
- Falha na última ficha: a regra e as quatro fichas ficam como estavam.

## Checks
- Uma execução na fila, classes de recálculo, configuração, ficha e jogo: 1222 testes, 0 falhas, 2 pulados.
- Jev: COMPLETE conf 0,95, scope_creep 0,23, security 0,11.

## Limites
- A comparação de números é em H2; no PostgreSQL medi só o tempo.
- PostgreSQL, backend e login falso meus foram derrubados. Logs em entregas/boia-recalc-*.log.
