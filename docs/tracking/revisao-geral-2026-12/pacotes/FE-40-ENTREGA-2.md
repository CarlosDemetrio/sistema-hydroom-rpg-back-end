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


---

# Complemento: três miúdos de cor do QA (commit `dfd5fa0`)

| Item | Causa e correção | Medido no navegador (claro / escuro) |
|---|---|---|
| 1 título "Sucesso" | os temas já traziam `green.800`; o print do QA é do app sem os temas. Nada mudou aqui | `#166534` no claro; `#22c55e` no escuro. Os outros tipos passam no `temas.spec` |
| 2 borda no erro | a criação não marcava o campo (`[invalid]`); as telas de configuração usavam `class.ng-invalid`, que o PrimeNG ignora sem o campo editado. Trocado por `[invalid]` (15 campos, 12 arquivos) e borda na cor de perigo do tema | borda de perigo nos 6 casos |
| 3 texto de erro 4,0:1 | o aviso solto usava o tom 600 do Aura. Agora `red.700` / `red.300`; atenção e informação também subiram | `#b91c1c` / `#fca5a5` |

- Sem CSS por tela. Cobertura nova no `temas.spec` (aviso solto e borda de erro, 3 temas x 2 modos) e um teste na criação.
- Testes de tema, ficha-form e configuração: 987/988; o que falhou era o seletor do teste novo, corrigido (step-identificacao 24/24). `tsc` do app 0, build verde (274,4 kB).
- Jev: `COMPLETE conf=0.88 scope_creep=0.52 security=0.05`, abaixo de 0,90. O que passa dos prints do QA são as telas de configuração (mesmo defeito do item 2): **conferir na revisão**. Não vi essas telas no navegador.
- Efeito do PrimeNG que aparece junto: no campo inválido o texto de dica também fica vermelho.
- Prints: `cores-erro-<tema>-<modo>.png` e `cores-aviso-<tema>-<modo>.png`, na mesma pasta (abri um). Os 12 prints de ficha e entrada são anteriores a este commit.
