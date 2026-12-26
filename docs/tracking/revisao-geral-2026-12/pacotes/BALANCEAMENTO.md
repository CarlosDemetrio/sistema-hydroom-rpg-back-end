# FICHA AN-BAL · Balanceamento do sistema (só análise e proposta)
Pedido (dono, 26/12): "olha a progressão do sistema, as vantagens, as raças, classes e etc. vamos tentar ver e balancear algumas coisas, deixar algumas mais fortes, enfraquecer outras [...] humano realmente é mais fraco que o resto, pela diversidade e possibilidades, então faz sentido algumas coisas serem mais fracas que outras".
Não mudar nada: nem código, nem conteúdo, nem banco. A saída é proposta para o dono escolher.

Fontes: /private/tmp/claude-501/s/713755736772/scratchpad/wt-be-juncao/src/main/resources/defaults (26 classes, 314 habilidades, 302 itens; outro agente está terminando, só leia), Default*Provider (raças, vantagens, níveis, pontos, bônus), FichaCalculationService, docs/glossario, /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/pacotes (BE-134-1, CONTEUDO-NO-JOGO, classes por raça), docs do nível de ameaça, renascimento e ascensão.

Regras do dono que valem:
- Desequilíbrio proposital não é defeito: Humano é mais fraco no início pela diversidade e pelas possibilidades (as 6 classes dele, contando 2 insólitas). Separe "fraco de propósito" de "fraco sem compensação".
- Magia causa mais que arma; de grande porte, a tempo, elimina um grupo; o contrapeso é o preparo.
- Insólitas (só o Mestre concede) podem ser mais fortes, mas não obrigatórias.
- Item especial só de Raro para cima, sem bônus de atributo. Só RPG de mesa, nada de videogame.
- A mesa atual está com 5 renascimentos e 4 ascensões: as contas têm de valer lá também, não só no nível 1.

O que medir, com script e números reproduzíveis, nos níveis 1, 5, 10, 15, 20, 25, 30, 35 e no ponto da mesa atual:
1. Raças: soma de bônus, limites, pontos e vantagens; o que cada uma ganha e perde.
2. Classes: ataque (B.B.A/B.B.M), defesa, vida, dano por rodada sustentado e em pico, custo de essência contra a essência disponível, controle e utilidade. Comparar por papel (maga, combate, apoio), não tudo numa fila só.
3. Combinações raça + classe: as melhores e as piores, e por quê.
4. Vantagens: efeito por ponto gasto; as que ninguém compraria e as que todos comprariam; combinações que quebram a conta.
5. Progressão: pontos por nível, XP, saltos e platôs; quando o bônus de classe por nível passa a mandar mais que os atributos ou que o dado; renascimento e ascensão.
6. Itens por raridade: se o salto entre raridades cabe na conta.

Entrega: /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/BALANCEAMENTO.md (sem commit), em português simples para o dono, com:
- resumo em até 10 linhas;
- tabela de propostas por prioridade: o quê · número de hoje · número proposto · por quê · quem é afetado (inclusive fichas atuais) · risco. No máximo 20, do que mais pesa para o que menos pesa;
- lista "fraco ou forte de propósito, deixar assim";
- perguntas de regra que só o dono responde, no máximo 5;
- limites da análise: o que é conta e o que é estimativa.
Scripts em /private/tmp/claude-501/s/713755736772/scratchpad/balanco/. Aviso em /private/tmp/claude-501/s/713755736772/scratchpad/entregas/<codinome>-<HHMM>-balanco.md, com o resumo e as 5 propostas principais. Não use subagentes nem rode testes do projeto.

## Prioridade do dono (26/12, vale sobre a ordem acima)
"na análise o que me preocupa principalmente é a progressão das classes e também a parte da ascensão". Comece por estas duas, e só depois o resto:
A. **Progressão das classes**, do nível 1 ao 35, classe por classe: o que ela ganha em cada nível (bônus por nível, vantagens, pontos, habilidades); níveis vazios e saltos; quando cada classe dispara ou fica para trás das outras do mesmo papel; se a habilidade nova vale mais que a anterior e se a essência do nível paga o custo dela; se os graus acompanham; o que sobra para ganhar depois do 35.
B. **Ascensão**: o que cada renascimento e cada ascensão dá de fato na ficha (número a número, pelo código), o custo e os requisitos (inclusive 10 de Glória), o tamanho do salto em relação ao personagem que não ascendeu, se os saltos somam ou multiplicam, da 1ª à última ascensão; se o bônus de classe por nível continua pesando depois; se os NPCs e o nível de ameaça acompanham; se a ascensão deixa alguma classe ou raça para trás. Simular a mesa atual (5 renascimentos, 4 ascensões) e a próxima ascensão. Diferença entre a regra dos documentos e o que o código faz: apontar.
Cada uma com uma tabela de evolução e as propostas próprias, no começo do documento.
