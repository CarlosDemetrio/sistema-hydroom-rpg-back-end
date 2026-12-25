# FE-34 · entrega (cravo)

**Pronto.** Branch `fix/fe-ajuste-dado`, ponta `454134c`, árvore limpa, sem push.
Worktree: `/private/tmp/claude-501/s/713755736772/scratchpad/wt-ajuste`.

## Commits meus
```
3b8fa5b feat(ficha): contratos e cálculo com o ajuste do Mestre
9d668a3 feat(ficha): Mestre dá ajuste e Sorte pela ficha
fc00335 feat(vantagens): o dado a rolar aparece na ficha, na sessão e na configuração
5c5afca fix(ficha): cartão de ajustes não estica no desktop e a prévia do dado não corta no celular
99232ce fix(ficha): o voltar do celular fecha o ajuste e a Sorte
454134c fix(vantagens): a etiqueta do dado simulado mantém a cor que já tinha
```
Mais dois merges da `fix/fe-peso`: `f123578` (faixas e origens) e `0b949ac` (ponta `38469c0`, com o voltar do celular e a aparência).

**Atenção na integração:** a branch depende da `fix/fe-peso`, que ainda está em revisão. Se ela mudar, é preciso juntar de novo.

`git diff --stat fix/fe-peso`: 22 arquivos, +1199 −59 (só o meu trabalho).

## O que entrou
- Contratos e chamadas de `/fichas/{id}/ajustes`; `ajuste` no cálculo, com piso zero.
- Cartão "Ajustes do Mestre" (novo `ficha-ajustes`): o jogador só lê; o Mestre dá, edita e retira.
- "Sorte" por aptidão, só para o Mestre.
- Dado da vantagem na aba Vantagens e cartão "Meus dados" na Sessão.
- Configuração do efeito: nome, faces e "guarda o último e recomeça", com a prévia pela regra do servidor.
- A conta do total (da `fe-peso`) mostra "Glória", "Ajuste do Mestre: …" e "Condição: …", pelo mesmo `parcelas`.

## Checks
- vitest (`um-teste.sh`, specs que mexeram + ficha-detail + casos + voltar do celular): **14 arquivos, 312/312**. Depois do último acerto: prévia e formulário do efeito, 80/80.
- eslint nos `.ts` alterados: **0 erros** (11 avisos).
- `ng build` sozinho: **exit 0** (só o aviso antigo do `quill-delta`).
- A suíte geral não rodei; é sua.
- Os testes foram escritos antes do código, mas **não os rodei vermelhos** antes de implementar.

## Jev
- `classify`: MEDIUM 0,92.
- `jev-gate` v2: a 1ª deu RETRY porque não separou os critérios; com os 7 critérios e os nomes dos testes, **DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum**.
- `jev-decide gate`: a 1ª deu COMPLETE 0,81. Revisei o diff, achei um excesso meu (cor da etiqueta) e desfiz. A 2ª deu **COMPLETE conf=0,97**, scope_creep=0,51, security=0,14.

## Prova no navegador
Servidor meu (jar da `fix/revisao-geral` 30be8746), Postgres descartável e Google falso, em portas minhas. Tudo derrubado e a worktree do back removida.

- Mestre deu −2 em Vigor e Sorte 3 em Acrobacia; os dois gravados no banco.
- A conta do Vigor mostra "Ajuste do Mestre: Veneno da víbora −2".
- Retirar devolve Vigor de 8 para 10, no Mestre e no jogador sem recarregar.
- Jogador vê o cartão sem botões; dados 1D5, 1D4 e 1D3.
- Efeito salvo com nome, faces `3,4,6,8` e reinicia; "3, 4, 1" é recusado.
- O voltar do celular fecha o diálogo e a gaveta sem sair da tela.
- 360, 390 e 1440, claro e escuro, três temas, sem rolagem lateral. A matriz não é completa: cada largura foi vista em parte das combinações.

Prints: `/private/tmp/claude-501/s/713755736772/scratchpad/entregas/prints-cravo/` (33). Os de config e do cartão no desktop são os atuais; o 05 mostra uma mudança feita por fora aparecendo sozinha.

## Onde saí do pacote (decida)
1. **`shared/components/parcelas/parcelas.ts` mudou**, apesar do "não mudar componentes de `shared/`". O item 1 pede os rótulos onde as origens aparecem, e é ali.
2. **Mudei um teste da `fe-peso`** em `parcelas.spec.ts`: ajuste e condição saíam só com o nome; o pacote pede o rótulo.
3. Negativo usa `var(--app-perda)` (PADROES-UI), não `--p-red-500`.
4. `ficha-ajustes` tem um input a mais, `recarregar`, para atualizar quando outra pessoa mexe.
5. A Sorte abre em gaveta (`p-drawer`), não em diálogo: o CSS global deixaria um diálogo pequeno em tela cheia no celular.
6. `VOLTAR_FECHA` no diálogo, na confirmação e na gaveta: a base nova exige.
7. A prévia do dado agora quebra linha (antes cortava no celular com os 7 dados do jogo), e o texto dela deixou de falar em "dado de prospecção".

## Sugestões (não fiz)
- Na linha da aptidão, o ajuste aparece dentro de "outros"; abrir a conta ali como no atributo.
- A ajuda `config.vantagem.dadoUp` e o texto sob "Tipo de efeito" ainda falam em dado de prospecção.
- O `backendUrl` do ambiente de desenvolvimento é fixo em `:8081`; atrapalha provar em outra porta.

## Decisões do Orquestrador (24/12, 22:49)
- As sete saídas do pacote estão aceitas. A penalidade por peso já foi aprovada e integrada (38469c0).
- Sugestões aceitas: a linha da aptidão abre a conta como no atributo; os textos de ajuda deixam de falar em dado de prospecção. Entram depois do parecer.
