# Azulejo: ajustes dos temas (REVISAO-FE-40, itens 1 a 4 e o menor)

Ramo `fix/fe-temas`, worktree `/private/tmp/claude-501/s/914620465503/scratchpad/wt-tema`. Sem push, sem coautoria, árvore limpa.

- `76353ee` merge da `fix/revisao-geral` (0453a4e). Só o `index.html` conflitou; ficou o lado da ece2264.
- `0171942` os ajustes (12 arquivos, +218 / -56).

O `76353ee` sozinho ainda tem o app trocando o theme-color pelo fundo; o `0171942` corrige. Integrar os dois juntos.

## Feito
| Item | Como |
|---|---|
| 1 barra | `fundo {claro, escuro}` virou `barra`, igual à `--app-faixa`: #114534, #23261F, #38184F (teste confere) |
| 2 troca sem rede | a marca volta ao tema em uso e sai "Não deu para baixar o tema. Recarregue a página." |
| 3 abertura | `main.ts` baixa o tema antes do bootstrap (prazo 2 s, cai em Escama sem apagar a escolha); PrimeNG já nasce com ele |
| 4 gaveta | `@defer (when aberta; prefetch on idle)`, com "Abrindo Aparência" e aviso de erro |
| menor | `'Noto Sans Runic'` na `--app-fonte-titulo` da Runa |

## Checks
- Specs tocados e vizinhos (tema, aparência, layout, app.config, instalar): 14 arquivos, 125/125. Suíte geral não rodada.
- `tsc` do app: 0. O `tsc` dos specs acusa `node:fs`/`process` em três specs de tema que este trabalho não editou.
- Build verde. Inicial 1,39 MB (274 kB); a gaveta está em arquivo à parte, fora do `index.html`.
- Jev: `COMPLETE conf=0.95 scope_creep=0.25 security=0.12`.

## Visto no navegador (build de 390 px, backend de QA já no ar na 8091, escrita bloqueada)
- Abertura em Runa e Animus com 300 ms por .js: transparente e depois o fundo do tema; só as fontes dele.
- Pedido do tema travado: abriu em Escama em 2,8 s, escolha "runa" mantida.
- Troca sem rede: aviso na tela e só Escama marcada.
- Gaveta abre pelo menu.

## Prints (ficha e entrada, três temas, claro e escuro)
`/private/tmp/claude-501/s/713755736772/scratchpad/entregas/prints-azulejo-temas/` (12 arquivos, `<tela>-<tema>-<modo>.png`). Abri quatro; sem folha lado a lado.

## Sobra (não mexi)
- Se o pedido do tema **travar** na abertura, tocar nele depois na gaveta espera o mesmo pedido, sem sinal, até ele terminar ou a página ser recarregada. Lido no código, não reproduzido.
