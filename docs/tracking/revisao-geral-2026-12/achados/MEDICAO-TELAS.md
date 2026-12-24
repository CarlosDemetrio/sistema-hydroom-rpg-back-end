# BE-30 · cronômetro (fechado com o que foi medido)

Pacotes prontos: `docs/tracking/revisao-geral-2026-12/pacotes/BE-30.md`. Nenhum código do projeto foi alterado. Banco temporário apagado e meus processos encerrados.

**Base:** back `61431f9`, front `48d5383`, perfil `prod`, PostgreSQL 16, Mestre e Jogador comuns, 6 fichas, 3 jogos, vantagens padrão. As branches já estão em `0ff05125` / `79a5786`: não remedi.

**Conta do tempo (calculado, não cronometrado):** ondas em série × 200 ms + idas da chamada mais pesada de cada onda × 0,8 a 8 ms. Fora: partida a frio, desenho da tela, fila no pool.

## Por tela
| Tela | Pedidos | Em série | Idas hoje → possíveis | Tempo hoje | Só com o back |
|---|---|---|---|---|---|
| Mestre: abrir app | 5 | 3 | 80 → 62 | 0,7–1,1 s | 0,6–1,0 s |
| Mestre: F5 na tela do jogo | 8 | 5 | 133 → 106 | 1,1–1,8 s | 1,1–1,6 s |
| Mestre: abrir um jogo | 4 | 3 | 77 → 62 | 0,7–1,1 s | 0,6–1,0 s |
| Mestre: painel | 16 | 3 | 372 → 344 | 0,7–1,2 s | 0,7–1,1 s |
| Mestre: abrir ficha | 24 | 4 | 540 → 319 | 1,0–2,6 s | 0,9–1,4 s |
| Jogador: abrir app | 4 | 3 | 50 → 40 | 0,6–1,0 s | 0,6–0,9 s |
| Jogador: lista de fichas | 2 | 2 | 33 → 28 | 0,4–0,7 s | 0,4–0,6 s |
| Jogador: abrir ficha | 24 | 4 | 534 → 317 | 1,0–2,6 s | 0,9–1,4 s |
| Jogador: abrir ficha (F5) | 27 | 5 | 566 → 343 | 1,2–2,9 s | 1,1–1,7 s |
| Configurações (entrada) | 23 | 4 | 500 → 278 | 1,0–2,5 s | 0,8–1,3 s |
| Mudar vida na Sessão | 1 + 3 | 2 | ver rotas | ~0,4–0,8 s | |
| Sessão parada | 2 a cada 30 s | 1 | | | |

## Por rota (idas hoje → possíveis; tempo de banco hoje a 0,8–8 ms)
| Rota | Idas | Banco hoje | De onde vêm |
|---|---|---|---|
| GET usuarios/me | 14–16 → 12 | 11–128 ms | sessão 6, usuário 3, COMMIT, jogos do usuário |
| GET jogos | 18–24 → 14–18 | 14–192 ms | + 2 por jogo (papel) |
| GET fichas/{id} | 12–13 → 11–12 | 10–104 ms | sessão, usuário, @authz |
| GET fichas/{id}/resumo | 33–34 → 32–33 | 26–272 ms | ~25 consultas de cálculo |
| GET fichas/{id}/estado-combate | 18–19 → 16–17 | 14–152 ms | |
| 15 listas de regras (simples) | 12 → 11 | 10–96 ms | sessão 6, usuário, @authz + COMMIT, lista + COMMIT, validação |
| lista classes / raças | 43 / 30 → 13 / 14 | até 344 ms | relações uma a uma |
| lista vantagens | 157 → 15 | 126 ms–1,3 s | 2 consultas por vantagem |
| GET pacote-regras (front ainda não usa) | M 209, J 173 → 69 | até 1,7 s | vantagens, classes, raças |
| Painel: fichas, participantes, pendentes | 13–16 → 12–14 | | + resumo e estado POR ficha |
| POST sessao/acoes | 28–30 → 25–27 | 22–240 ms | sessão, usuário 4x, trava, cálculo |
| PUT fichas/{id}/vida | 35 → 32 | 28–280 ms | |

## As 5 maiores causas (peso em pedidos em série)
1. **`GET /jogos` repetido em fila** — `current-game.guard.ts:62`, `header.component.ts:294`, `dashboard.component.ts:95`, `jogo-detail.component.ts:368`. Cada repetição em série custa 200 ms + 14 a 24 idas. Conserto: reaproveitar na mesma navegação (BE-30-2).
2. **Ficha em 4 ondas (5 no F5)** — `ficha-detail.component.ts:749-758`: configurações só depois de ficha+resumo; regras sozinhas no fim (`fila-sessao.service.ts:316`). Conserto: pedir junto (BE-30-3). Ganho estimado de até ~0,4 s, sem protótipo.
3. **Relações carregadas uma a uma** — `VantagemConfig.java:76,81`; `PacoteRegrasService.java:104-111`. Pesa o servidor, não a fila. Conserto: uma linha, `default_batch_fetch_size=100` (BE-30-1), depois consulta única (BE-30-5). É o que mais corta tempo da ficha no pior caso (2,6 → 1,4 s).
4. **Pool de 3 conexões contra 15 a 27 pedidos juntos** — `application-prod.properties:19`. Com 120 ms por ida, hoje: painel ~15 s, ficha ~22 s, encostando no limite de 15 s por conexão. Com o banco ao lado, muito menos (não medido). Conserto: 10 (BE-30-4).
5. **Custo fixo de cada pedido: 9 a 12 idas** — sessão JDBC são 6 (ler, gravar e reler, cada uma com COMMIT), mais `RefreshAuthoritiesFilter.java:61` e o `@authz` (`AtributoController.java:68`; cada lista ganhou 2 idas com o `participaDe`). Com o banco ao lado são 7 a 96 ms. Conserto parcial e de baixa prioridade (BE-30-6).

## Provado e não provado
- Lote, reuso do usuário e janela de validação juntos: 0 erros e 42 respostas iguais, salvo a ordem de três sublistas guardadas em `HashSet` (que já muda ao reiniciar).
- Banido leva 401 no pedido seguinte (testado com o protótipo na base anterior, `e96a59f`; o filtro não mudou no protótipo).
- **Descartado:** sessão sem transação. Trava o pool e devolve 500 em rajada.
- Não rodei a suíte nem testes (só compilei cópias, pela fila). Interrompi a última rodada de rajadas na base nova; os números de rajada e do pool 10 são majoritariamente da base anterior.
- Conexão nova custa 4 idas medidas, mais ~3 estimadas de TCP/TLS; o pool esvazia após 2 min parado.
- Zerar as idas da sessão (a releitura no fim vem do próprio Spring Session) não foi testado.
