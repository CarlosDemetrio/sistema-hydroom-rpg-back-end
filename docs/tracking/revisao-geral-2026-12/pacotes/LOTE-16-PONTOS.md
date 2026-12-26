# LOTE 16 · Pontos claros e com trava, vantagem sempre paga, requisito de item
Pedido do dono: "não está claro quanta vantagem foi gasta, e nem quais podem upar"; "essa de upar lvl gratis NAO EXISTE, sempre custa pelo menos 1"; "está confuso a parte de itens que não pode equipar mesmo tendo vários renascimentos ou ascensões"; "era para ficar mais claro o gasto e impedir de por vantagens ou QUALQUER atributo a mais".

## Causas lidas no código
- Subir grátis: `FormulaEvaluatorService.custoDoProximoNivel` no modo TOTAL cobra a diferença; fórmula fixa (4, 5, 10) dá 0 do nível 2 em diante. Os dois jogos estão com `modoCustoVantagem` nulo, que vale TOTAL.
- Sem trava: `Ficha.semSaldoDePontos()` devolve true para NPC e companheiro, e a tela usa `semLimite = ehNpc()`. Ficha de jogador já é travada.
- Item: `AvaliadorRequisitosItem.exigirNivel` compara só com o nível atual, que volta a 1 no renascimento.

## Servidor (BE-135) · wt-be-pontos, branch feat/be-pontos-com-trava
1. Padrão do custo passa a POR_NIVEL (nulo vale POR_NIVEL, em PartesDoJogoService, PartesDoJogo e exportação). Quem gravou TOTAL de propósito continua em TOTAL.
2. Nos dois modos, comprar ou subir vantagem do tipo VANTAGEM custa no mínimo 1. Título, desvantagem e insólita ficam como estão. Fórmula que dê 0 em VANTAGEM também cobra 1.
3. Não cobrar o passado: `custoPago` de quem já tem não muda. Baixar de nível nunca aumenta o pago nem devolve mais do que foi pago: `min(pago, custoAte)`. Teste com nível 4 pago 4 (pago no modo antigo): baixar para 3 e subir de novo.
4. Campo novo opcional na ficha `semLimiteDePontos` (Boolean). `semSaldoDePontos()`: jogador sempre false; NPC e companheiro só quando o campo for true. Nulo em NPC/companheiro vale false, MENOS: NPC criado pela tabela de dificuldade nasce com true; na subida, uma vez, NPC ou companheiro que já passa dos pontos fica com true (nenhuma ficha quebra). Só o Mestre muda, pelo PUT da ficha; devolver no detalhe da ficha. Conferir cada um dos usos de `semSaldoDePontos()`, inclusive XpDoNivel e o cálculo da pontuação do NPC com renascimentos.
5. Ficha que já passa do total (dívida): pode tirar, nunca pôr. A recusa diz o número: "Faltam 3 pontos de atributo."
6. Resumo de pontos na resposta que a tela já lê, para atributo, aptidão e vantagem: `{total, gastos, saldo}`, com saldo negativo quando passou. Se já existe em parte, completar, sem rota nova.
7. Requisito de nível do item: ficha com renascimento cumpre pelo maior nível já alcançado (`max(nível atual, maior nivelAntes dos renascimentos ativos)`; renascimentos anteriores lançados pelo Mestre: o nível dos ciclos). Desfeito o renascimento, volta. Regra do jogo `renascidoCumpreNivelDoItem`, ligada por padrão, desligável, com exportação e duplicação.
8. Motivo com o valor da ficha: "Precisa do nível 20. Você está no 15."; "Precisa de Força 42. Você tem 30."; classe e raça: "Só para a classe Arqueiro. Você é Batedor." Continua escondendo a vantagem secreta.

## Tela (FE-206) · wt-fe-pontos, branch feat/fe-pontos-com-trava
Vale na criação (passos Atributos, Aptidões, Vantagens), na ficha e no subir de nível.
1. Um placar só, o mesmo em todo lugar: "Gastos 44 de 60 · Sobram 16". Passou: "3 a mais", na cor de perda, e diz o que fazer. Fica visível ao rolar no celular.
2. Botão de mais desligado quando não há ponto, com o motivo escrito. Digitar valor maior que o possível para no máximo e avisa. Vale para NPC e companheiro também; `semLimite` passa a ler `semLimiteDePontos` da ficha.
3. Em NPC e companheiro, o Mestre tem o interruptor "Sem limite de pontos", com ajuda.
4. Vantagens da ficha: cada linha mostra nível atual e máximo, quanto já gastou e o próximo: "Subir custa 4", "Faltam 2 pontos", "Falta: Força 10" ou "Nível máximo". Filtros: Todas, Posso subir agora, No máximo. "Posso subir agora" traz a contagem. Vantagem dada pelo Mestre ou pela classe diz que não gastou ponto.
5. Tirar "grátis" de vantagem comum. Espelhar a conta nova em `core/calculo` (mínimo 1, padrão POR_NIVEL, baixar) com os mesmos casos do servidor.
6. Equipamentos: item que não pode ser usado mostra cada requisito com o que falta e o que a ficha tem, e filtro "Posso usar". Nas Regras: o interruptor do item 7 do servidor, com ajuda.
7. Textos de ajuda atualizados. Sem mudar mais nada da tela.

## Vale para os dois
- Ler PADROES-UI. Celular 390 px primeiro; claro e escuro; PrimeNG no padrão. Colunas opcionais, sem Flyway. Rota ou gravação nova entra em VersaoDasRegrasTest e nas listas ForaDoJogo.
- O contrato dos itens 4, 6, 7 e 8 é combinado entre os dois: o servidor grava os nomes dos campos em `$S/contrato-lote16.md` antes de codar; a tela começa pelo que não depende dele.
- Teste primeiro, só as classes e specs tocadas, pela fila (`scripts/qa/testar.sh`, uma chamada com todas). BE-134 passa na frente.
- Commits semânticos em português, sem coautoria nem nome de modelo; git add por caminho; sem push. Não editar worktree dos outros. Nenhum teste em banco de demonstração.
- Entrega em `$S/entregas/<codinome>-<HHMM>-lote16.md`, até 15 linhas: hashes, diff --stat, testes, o que ficou de fora. Dúvida de regra: PARE e pergunte por lá.

`$S` = /private/tmp/claude-501/s/713755736772/scratchpad

## Acréscimo do dono: quanto o NPC tem A MAIS
"precisa explicar quantos pontos A MAIS aquele npc tem na hora de fazer a ficha de npc pro mestre ter noção."
- Servidor (item 9): no resumo de pontos de NPC e companheiro, por atributo, aptidão e vantagem, mandar também `doJogador` (o que um jogador com o mesmo nível, raça, classe, renascimentos e ascensões teria) e `aMais` (gastos menos doJogador; negativo quando tem menos). Vale também com `semLimiteDePontos` ligado. Pontos em bônus que a dificuldade dá entram à parte, com a origem (dificuldade, renascimentos).
- A prévia de criar NPC pela dificuldade devolve os mesmos números antes de salvar, usando a mesma conta.
- Tela (item 8): ao criar e ao editar NPC, um quadro curto junto do placar: "Um jogador de nível 15 teria 300 pontos de atributo. Este NPC tem 353: 53 a mais." Uma linha por tipo de ponto, muda na hora em que o Mestre mexe em nível, dificuldade, renascimentos ou pontos. Ajuda explica de onde vem o a mais. O jogador nunca recebe nem vê isso.
