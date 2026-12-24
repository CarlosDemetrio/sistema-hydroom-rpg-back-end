# PACOTE TST · Testes e lint leves
Pedido do dono: "só cuidado para não rodar VARIAS instancias de testes, inclusive um só para corrigir a rodagem dos testes pode ser util pq hoje tá uma merda. lints também ter cuidado para não usar recursos demais".
Objetivo: um comando simples roda tudo num processo só, com pouca memória, sem perder nenhum teste.
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md (seção Testes). Tudo pela fila: /Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/um-teste.sh <comando>.
Worktrees: front /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe (branch fix/testes-fe), back /private/tmp/claude-501/s/713755736772/scratchpad/wt-be (branch fix/testes-be).
Não mudar: código de produção, o que cada teste verifica, versões de dependência. Não apagar, pular nem afrouxar teste.

Linha de base: front 1652 testes, 26 falhas conhecidas (são do FE-1; não mexa em src/setup-tests.ts nem nesses specs), cerca de 245 s + 312 s em duas metades simultâneas com a máquina carregada, até 8 GB por processo. Back 923 testes, 0 falhas, soma de 168 s em classes.

Front (vitest.config.ts, scripts do package.json, eslint.config.js, .gitignore):
1. Confira nos tipos do Vitest 4 instalado onde ficam as opções de pool: `forks.maxForks` aninhado parece ignorado. Limite real de no máximo 2 workers por padrão e teto de memória por worker medido, não 8 GB.
2. Ataque o que pesa: transform, setup, import e environment somam muito mais que os testes. Avalie, medindo UM fator por vez num grupo fixo de uns 8 specs: reduzir server.deps.inline ao necessário, cache em disco, optimizer de deps, isolate, happy-dom só se nada mudar de resultado.
3. Scripts: test (tudo, uma vez), test:arquivo, test:alterados, lint (só alterados, com --cache) e lint:tudo (com --cache, um processo). `npm test` hoje usa ng test e outra configuração: deixe um caminho só.
4. Ache specs com vazamento ou lentidão anormal (histórico: ficha-wizard-passo4 com falta de memória; há arquivos pulados) e corrija a causa no spec.
Back (pom.xml, src/test/resources/application-test.properties, classes de teste):
5. Tirar log DEBUG/TRACE de SQL e format_sql dos testes.
6. Surefire: um fork só, memória limitada (preservar o argLine do JaCoCo) e @Nested sempre incluídas. Documentar o comando de uma classe com aninhadas ("Classe,Classe\$*").
7. Contar quantos contextos Spring sobem e unificar configurações que quebram o cache de contexto, sem mudar o que o teste prova.
Não rode a suíte completa: o Orquestrador roda uma vez, no fim de tudo. Meça numa amostra fixa (uns 8 specs no front, umas 6 classes no back, com pelo menos uma com @Nested), a mesma antes e depois.
Pronto quando: a amostra dá os mesmos totais e resultados; a listagem de testes (sem executar) mostra que nenhum arquivo ficou de fora; tabela antes/depois da amostra com tempo e pico de memória (`/usr/bin/time -l`).
Um commit por item, português, semântico, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte.
Entrega: hashes, diff --stat, tabela, veredito do jev-decide gate.
