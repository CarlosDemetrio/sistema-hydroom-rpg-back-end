# FE-76 · escolher como a vantagem cobra

**Branch:** fix/fe-custo (sobre e853d62), sem push.

- 17154c5 fix(calculo): custo do próximo nível igual ao do servidor
- 5ac96ce feat(regras): o Mestre escolhe como as vantagens cobram
- 8301980 feat(vantagem): o cadastro mostra o custo conforme o modo do jogo
- 417d3ab fix(vantagem): a ajuda de custo do jogador acompanha o modo do jogo

16 arquivos, +179 -19.

**Checks**
- Vermelho antes: 4 casos do servidor (conta) e 1 teste novo em cada um dos 5 specs de tela/serviço.
- Fim, numa execução (specs alterados, regras-jogo e voltar-fecha.cobertura, com CASOS_CALCULO do wt-be-req): 10 arquivos, 328/328.
- casos-calculo.json: 61 casos, 8 de custoProximoNivel, todos verdes.
- ficha-wizard e level-up (usam o mesmo passo de vantagens) rodados antes dos commits, verdes.
- tsc app sem erro; eslint 0 erros nos alterados (avisos apenas); ng build ok.

**Navegador** (qa-56.jar, Postgres e portas próprios, tudo derrubado)
- Regras a 390 e 1440, claro e escuro: sem rolagem lateral; escolher mandou {"modoCustoVantagem":"POR_NIVEL"}.
- Cadastro a 390: resumo "custo por nível 4, 4, 4…" e a ajuda nova.
- Jogador a 390: comprou por 2 ("Restam 5"), subiu por 2 ("Restam 3"), custoPago 4; ajuda "Cada nível é pago à parte".

**Criação do personagem e aviso de saldo:** o custo, os motivos e o "Restam N" vêm do servidor; nada era calculado na tela. O passo de vantagens da criação é o mesmo componente da compra na ficha; o assistente de criação em si não foi aberto no navegador. Só a ajuda "Custo" estava errada no modo por nível.

**Para o revisor**
- custoProximoNivel e custoVantagem não são usados por nenhuma tela: o item 3 ("passar às contas locais") não tinha onde ligar. O modo ficou tipado no pacote de regras e guardado no PartesJogoService, que é quem as telas consultam.
- No modo total o cadastro segue "custo 2, 4, 6"; no por nível, "custo por nível 2, 4, 6".
- A seção em Regras só aparece se o servidor mandar o modo.
- Chave de ajuda nova: config.vantagem.formulaCusto.porNivel.
