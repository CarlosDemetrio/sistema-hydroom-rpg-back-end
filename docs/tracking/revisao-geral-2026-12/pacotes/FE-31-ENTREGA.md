# FE-31 · Moedas no lado do Mestre — pronto para revisão

Worktree wt-fe-moedas, branch fix/fe-moedas-config, sobre 3900f67. Sem push.

## Commits
ecc67fd feat(moedas): tela de Moedas nas configurações do jogo
8880a92 feat(itens): o preço do catálogo leva o nome da moeda do jogo
053f611 feat(dinheiro): dinheiro inicial nas telas de classe e raça

19 arquivos, +1049 −17 (git diff 3900f67..HEAD). Os trechos do pacote tinham mudado só de linha.

## Checks (no código commitado)
- um-teste.sh npx vitest run (moedas-config, dinheiro-inicial, itens-config, classes-config, racas-config, config-sidebar.spec): 13 arquivos, 307/307.
- tsc -p tsconfig.app.json: 0. ng build: 0 (um aviso NG8113 em StepAtributosComponent, arquivo que não toquei).
- eslint nos alterados: 0 erros, 58 avisos.
- tsc -p tsconfig.spec.json: tem erros em specs, inclusive dois em itens-config.component.spec.ts (linhas 641 e 656, mocks de confirm que não alterei).
- Teste vermelho antes: 6 arquivos falhando (specs novos sem componente, 4 testes de itens e sidebar).

## Prova na tela
Jar meu de cópia da fix/be-dinheiro, banco próprio; 390, 360 e 1440, claro e escuro. Sem rolagem lateral; único erro de console é o 409 da recusa.
Prints: /private/tmp/claude-501/s/713755736772/scratchpad/entregas/erario-0159-prints/ (folha1.png e folha2.png juntam os principais). Tudo derrubado (4373, 8173, 8174, 5873).

## Decisões minhas, para o revisor conferir
- Aviso ao fechar com só dinheiro pendente: "Não foi salvo / Você não salvou: Dinheiro inicial". Os outros casos ficam como eram.
- inputmode="numeric" via [pt] do PrimeNG: o p-inputnumber fixa "decimal" e ignora o atributo no componente.
- Na tabela, o campo de "Vale" chama resumo para o celular não repetir o rótulo; "Preço dos itens" fica nessa célula.
- A seção Dinheiro inicial carrega ao abrir o diálogo e fica montada recolhida, para não perder o digitado.

## Observado, não mudei
- Jogo novo já nasce com as quatro moedas; o estado vazio só aparece se o Mestre apagar todas.
- Preço no catálogo sem separador de milhar ("2000 Ouro"), como era com "po".
- Outros p-inputnumber do app com inputmode="numeric" no componente continuam abrindo o teclado decimal (itens, faixas de carga, sessão).

Gate: jev-decide classify MEDIUM conf=0.95; gate COMPLETE conf=0.93 scope_creep=0.44 security=0.13. Não rodei o jev-gate v2.
