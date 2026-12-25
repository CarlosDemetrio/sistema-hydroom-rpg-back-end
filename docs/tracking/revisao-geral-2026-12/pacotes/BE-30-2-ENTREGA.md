# Ventoinha · BE-30-2 e BE-30-3 (menos rodadas em série)

Branch `fix/fe-menos-ondas`, worktree `scratchpad/wt-ondas`. Sem push.

- `9443158` perf(jogos): reaproveitar o GET /jogos da mesma navegação
- `34e3bcc` perf(ficha): pedir as regras junto com a ficha (e uma baixa só na mudança de regra)
- `cd51a78` merge de `fix/fe-juncao-4` (conflito em `ficha-detail.component.ts` e no spec: ficaram os dois lados)
- `fdd6fd8` perf(ficha): um pedido só de /regras quando a tela e a Sessão pedem juntas

## Medição final (antes = fix/fe-juncao-4 · depois = esta branch)
Chrome sem tela a 390 px, HTTP/2, 200 ms por pedido de API, 3 repetições iguais.

| Cenário | Pedidos | Rodadas em série | Texto na tela |
|---|---|---|---|
| Jogador: abrir ficha | 12 → 11 | 4 → 3 | igual |
| Jogador: F5 na ficha (Sessão, aparelho sem regras) | 15 → 13 | 5 → 4 | igual |
| Mestre: abrir ficha | 12 → 11 | 4 → 3 | igual |
| Mestre: F5 na ficha (Sessão, aparelho sem regras) | 16 → 14 | 5 → 4 | igual |
| Criação (Jogador e Mestre) | 3 → 3 | 2 → 2 | igual |
| Mudança de regra com a ficha aberta: baixas do pacote | 2 → 1 | 5 → 5 (uma vez 4) | |

## Abrir app, jogo e configurações
Medidos uma vez, ANTES de trazer a junção 4 (antes = 2b0041c); não repeti a pedido (só o essencial).

| Cenário | Pedidos | Rodadas | GET /jogos |
|---|---|---|---|
| Jogador: abrir o app | 6 → 4 | 5 → 3 | 3 → 1 |
| Mestre: abrir o app | 9 → 7 | 5 → 3 | 3 → 1 |
| Mestre: abrir um jogo | 4 → 3 | 3 → 2 | 2 → 1 |
| Configurações (entrada) | 4 → 3 | 3 → 3 | 2 → 1 |
| F5 nas configurações | 5 → 4 | 3 → 3 | 2 → 1 |

## Checks
- Vitest (jogador, core/services, guards, layout, config-layout, interceptors): 75 arquivos, 1284 testes, verdes.
- `tsc -p tsconfig.app.json` e build qa: ok. `tsc` dos specs já tinha erros antigos em arquivos que não toquei.
- Testes novos escritos antes do código, mas não rodei a versão vermelha.
- jev-gate (base 163b577): `DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum` (escopo=0.36).
- A suíte geral é sua.

## O que ficou de fora / a saber
- Abrir ficha ainda faz um segundo `GET /jogos`: trocar `?aba=` é nova navegação e o guard roda de novo. Não segura rodada. Sugestão, não feita.
- Jogador só adianta o pacote se a ficha veio da lista ou já foi aberta inteira neste aparelho; senão não dá para saber que não é "só resumo". Anotação nova: `ficha-completa:<usuario>:<ficha>` no localStorage.
- `/fichas/1/aparencia` deu 404 antes e depois: o jar que usei (`qa-r3.jar`) não tem a rota. Vale conferir com o servidor atual.
- Servidor, banco, login falso e navegadores meus (portas 4287/8093/8095/5471) encerrados. Uma rodada anterior minha tinha deixado servidor e navegador vivos, e foi isso que travou a medição.
