# BE-15A: dinheiro do personagem e moedas configuráveis

Pronto na branch `fix/be-dinheiro` (worktree `wt-dinheiro`), sobre `0c4cdc48`. Sem push. Nada do pacote tinha mudado de lugar.

## Commits
```
8bfdfa2f feat(moedas): moedas configuráveis por jogo, com padrão e exclusão protegida
1d912ac8 feat(carteira): saldo por ficha que não fica negativo, extrato e troca sem repetir pedido
6b8e6c91 feat(dinheiro): dinheiro inicial por classe e raça, na exportação e na duplicação do jogo
eed13e10 feat(kit): dinheiro inicial entregue no rascunho junto do kit; cópia de ficha leva a carteira
070f3fcc test(dinheiro): contrato HTTP, concorrência e rotas novas nas cercas de acesso
```
44 arquivos, +2063 −15. Só tabelas novas (`moedas_config`, `ficha_moedas`, `ficha_moeda_movimentos`, `dinheiro_inicial`), nenhuma coluna em tabela existente.

A entrega não saiu "um commit por item com o teste antes": são 4 commits por assunto e 1 de testes. O código não foi compilado commit a commit; só o HEAD foi testado.

## Verificação
- **Testes no HEAD, numa execução** (26 arquivos de relatório): `Tests run: 344, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`.
  - Na primeira regressão falharam 20 testes de cerca (`ForaDoJogo`, `ConfiguracaoSoDoJogo`), que exigem declarar toda rota nova. Declarei as rotas; nenhuma regra de acesso mudou neles.
- **Concorrência em PostgreSQL 16**: 2/2 (10 pedidos com o mesmo id contam um; 20 gastos sobre 7 moedas, 7 valem).
- **Banco antigo, pelos endpoints**: jogo e ficha criados com o jar de `0c4cdc48`; o jar novo subiu no mesmo banco e criou as tabelas. Todas as asserções passaram: ficha sem dinheiro, padrão (201, depois 409), kit, gasto repetido, saldo insuficiente, troca, extrato, concorrência, exclusão em uso, valor grande demais, duplicar ficha e jogo, exportar e importar.
- **Teste primeiro**: o contrato HTTP foi escrito antes, mas não há execução vermelha registrada (só falhas de compilação). O de concorrência veio depois do código.
- Suíte geral não rodada (é sua). Portas 8137/8138 e os bancos `cofre_conc`/`cofre_antigo` foram derrubados.

## Gates
- `jev-decide classify`: HIGH, confiança 0,47. Fiz eu mesmo, sem subagente.
- `jev-gate`: `DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao,dinheiro,movimento` (critérios entre 0,50 e 0,95, `testes_falharam=0.40` apesar de 0 falhas).
- `jev-decide gate`: 1ª passada `COMPLETE conf=0.8`; depois de revisar o diff e ligar cada critério ao teste, `COMPLETE conf=0.99 scope_creep=0.2 security=0.56`.
- **Recomendo revisão de código em Opus** antes de integrar.

## Contrato para FE-31 e FE-32

Erro: `{timestamp,status,message,path,errors?}`. 400 = formato do corpo; 422 = regra (mostrar `message`); 403 = acesso; 404 = moeda de outro jogo; 409 = conflito.

### Moedas: `/api/v1/configuracoes/moedas`
| Método | Rota | Quem | Resposta |
|---|---|---|---|
| GET | `?jogoId=` | participante | lista em ordem |
| GET | `/{id}` | participante | moeda |
| POST | `/` | Mestre | 201 |
| POST | `/padrao?jogoId=` | Mestre | 201 com a lista; 409 se já há moeda |
| PUT | `/{id}` | Mestre | moeda |
| PUT | `/reordenar?jogoId=` `{"itens":[{"id":1,"ordemExibicao":1}]}` | Mestre | 204 |
| DELETE | `/{id}` | Mestre | 204; 409 em uso ou preço do catálogo |

```json
POST {"jogoId":1,"nome":"Prata","cor":"#c0c0c0","ordemExibicao":2,"relacao":100,"precoCatalogo":false}
resp {"id":2,"jogoId":1,"nome":"Prata","cor":"#c0c0c0","ordemExibicao":2,"relacao":100,"valorBase":100,
      "precoCatalogo":false,"dataCriacao":"...","dataUltimaAtualizacao":"..."}
```
- **No PUT, mandar sempre `relacao`**: ausente ou nulo tira o valor fixo. Os outros campos ausentes ficam como estão.
- `ordemExibicao` menor = moeda menor. `relacao` = quantas da moeda abaixo vale 1 desta. A primeira com valor é sempre 1.
- Marcar `precoCatalogo` desmarca as outras.

### Dinheiro inicial
`GET|PUT /api/v1/configuracoes/classes/{id}/dinheiro-inicial` e `.../racas/{id}/dinheiro-inicial`
```json
PUT {"itens":[{"moedaId":2,"quantidade":10}]}      // lista inteira; [] limpa; quantidade > 0
resp [{"moedaId":2,"nome":"Prata","cor":"#c0c0c0","quantidade":10}]
```

### Carteira: `/api/v1/fichas/{fichaId}/carteira`
Ler = quem lê a mochila. Escrever = dono ou Mestre; NPC só Mestre.
```json
GET  -> {"moedas":[{"moedaId":2,"nome":"Prata","cor":"#c0c0c0","relacao":100,"valorBase":100,
                    "precoCatalogo":false,"quantidade":7}], "podeEditar":true}
POST /movimentos {"id":"<uuid>","motivo":"estalagem","itens":[{"moedaId":2,"valor":-3}]}
POST /trocas     {"id":"<uuid>","deMoedaId":4,"paraMoedaId":1,"quantidade":215}   // quantidade que SAI
```
- Os dois POST respondem 200 com o mesmo formato do GET.
- `id`: 8 a 40 caracteres `[A-Za-z0-9-]`. Gerar um por ação e **repetir o mesmo** no reenvio.
- Vêm todas as moedas, com 0 quando não há. Jogo sem moedas: `moedas: []`.
- `valorBase` e `relacao` nulos = moeda sem valor fixo (sem troca).
- `podeEditar` é `false` só em ficha morta ou abandonada.
- Mensagens 422: `Você tem 3 de Prata e precisa de 5.`, `Informe um múltiplo de 100 Bronze`.

```json
GET /extrato?page=0&size=20      // size até 100; mais novo primeiro
{"content":[{"movimentoId":"...","tipo":"GANHO|GASTO|TROCA|INICIAL","moedaNome":"Bronze","delta":300,
  "saldoDepois":300,"motivo":null,"autor":"Nome","criadoEm":"2026-12-25T01:03:11"}],
 "totalElements":6,"totalPages":2,"number":0,"size":20}
```
Troca e movimento com várias moedas repetem o `movimentoId`. Moeda excluída aparece como `(excluída)`.

### Kit inicial
`GET /api/v1/fichas/{id}/kit-inicial` ganhou `"dinheiro":[{moedaId,nome,cor,quantidade,origem:"CLASSE|RACA",origemNome}]`. `temKit` também é `true` quando só há dinheiro.

## Pontos para decidir ou avisar as telas
- Ficha em rascunho que já existia só recebe o dinheiro inicial no próximo salvamento dela, como o kit.
- Se o jogador gasta o dinheiro inicial no rascunho e a classe é trocada, o que não pôde ser retirado é descontado quando entrar dinheiro, enquanto for rascunho (leitura literal do pacote).
- Moeda reordenada para antes da primeira fica com relação 1, valendo o mesmo que a de baixo.
- Na importação, o dinheiro inicial só entra em classe ou raça criada ou restaurada; homônima ativa fica como está.
