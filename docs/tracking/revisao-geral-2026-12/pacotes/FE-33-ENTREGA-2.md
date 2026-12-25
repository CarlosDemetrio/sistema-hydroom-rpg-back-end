# FE-33 · aparência e origem na tela (Pátina, 24/12 21:57)

**Pronta para entrar junto com o servidor `fix/be-aparencia` fc49db6e.** Falta a sua suíte geral e a revisão.

Branch `fix/fe-aparencia`, HEAD `941e555`, árvore limpa, sem push.

## Commits desta passada
- 20a16e2 merge da `fix/fe-juncao-3` (criação final com 50b5d51, partes desligadas, tempo real, três temas)
- e3a8038 rótulos "Peso mínimo / máximo" (diziam "mínima / máxima")
- 941e555 o campo de cor digitável do Mestre saía em Arial; agora usa a letra do tema (`styles.css`, só `font-family`)

No merge:
- Partida do rascunho: ficou a de 50b5d51 mais a aparência; saiu a condição extra sobre `passo1Salvo` vazio.
- A ficha não relia a aparência quando outra pessoa mexia (tempo real). Corrigido dentro do próprio merge, teste vermelho antes.

## Checks
- Specs: execução final com 464 testes em 31 arquivos, 0 falhas (inclui os 15 specs que o FE-33 toca).
- eslint nos arquivos do FE-33: 0 erros, 42 avisos. `ng build` ok.
- `git diff --stat fix/fe-juncao-3 HEAD`: 31 arquivos, +1782 −20.
- **Sem querer rodei a suíte inteira uma vez** (a lista de arquivos saiu vazia): 3136 passam, 3 falhavam. 2 eram minhas (faltava `getAparencia` no dublê de `ficha-detail.tempo-real.spec`), corrigidas. A 3ª é `calculo-ficha.casos.spec`: não acha `casos-calculo.json` a partir desta worktree (pede `CASOS_CALCULO`).
- tsc dos specs acusa erros em `ficha-business.service.spec`, `habilidades-config` e `step-identificacao.component.spec:318`; não conferi se já vinham assim.

## Veredito dos gates: NÃO deu COMPLETE
- `jev-decide gate`: COMPLETE conf=0.52, scope_creep=0.37, security=0.09 (abaixo de 0,90: revisar o diff).
- `jev-gate`: DECISAO=RETRY REVISAO=SONNET RISCOS=nenhum. Critérios 3, 4, 5 e 8 ficaram abaixo de 0,6 de prova, com `testes_falharam=0.61`. Os testes existem e passam (3 e 4 em `aparencia-campos.component.spec.ts`; 5 em `ficha-wizard.component.spec.ts`; 8 em `racas-config.component.spec.ts`); o log enviado tinha os nomes cortados.

## Visto no navegador (servidor meu em fc49db6e)
- Criação "Quem é": 3 temas × claro/escuro × 360x800, 390x844, 1440. Sem rolagem na página; campos 44 px e fonte 16 px (inclusive os `p-select`, medidos pela caixa de fora).
- Revisão e "Concluir" no claro: cobra o que falta; em 360 volta a "Quem é" com foco na idade. Em 1440 só vi a revisão (meu roteiro não achou o botão para clicar).
- Raça do Mestre: 390 escuro e claro, 360, 1440. Cor nova entra com Enter, vírgula, sair do campo e tocando em Salvar. **Teclado real de celular não testado**: foi emulação do Chrome.
- Exceção do Mestre: chave com linha de 44 px, grava, e a ficha mostra "(liberado pelo Mestre)".
- Troca de raça: valores ficam, lista o que deixou de valer.
- NPC: sem asteriscos, sem cobrança, concluiu (ATIVA).
- Ficha "Quem é": 390 claro e escuro, 360, 1440; "Editar aparência" com 44 px abre o passo 1.

Os dois textos novos do servidor ("Olhos não podem ser apagados…", "Cabelo não pode ser apagado…") não são repetidos no front: a tela mostra o que o servidor mandar. Não provoquei essas duas recusas na tela.

## Para decidir (não mexi)
1. **O "x" que tira uma cor mede 16×16 px**, abaixo dos 44 do PADROES-UI. É o desenho padrão do PrimeNG; aumentar pede CSS por cima, contra o "PrimeNG no padrão".
2. Cor repetida no `p-autocomplete`: o texto fica no campo e o que se digitar depois cola nele ("turquesa" + "cobre" vira "turquesacobre"). Comportamento do PrimeNG.
3. Na revisão em 360, o "Mais" da barra quebra para a segunda linha. Barra do assistente, fora do FE-33.
4. A seção da raça repete o título "Aparência" (legenda e cabeçalho).
5. `docs/.../achados/AJUDA.md`: incluir `criacao.aparencia` e `config.raca.aparencia`.

## Prints
`entregas/prints-patina/` (ao lado deste arquivo). Principais: `quem-e-<tema>-<light|dark>-<largura>.png`, `mestre-raca-*.png`, `mestre-excecao-390.png`, `troca-humano-390.png`, `npc-quem-e-390.png`, `ficha-*.png`, `revisao-*-claro.png`, `concluir-volta-360-claro.png`.

## Ambiente
Usei 8590, 4590 e 8599, já derrubados; banco `patina_qa` (no `rpg-qa-postgres`) apagado. Não toquei em 4211, 8080, 8081, 8091, 8099, `.claude/` ou `.mcp.json`; a `wt-be20a` só foi lida.
