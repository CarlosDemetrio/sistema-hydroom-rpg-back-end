# ANÁLISE · Renascimento e ascensão, segunda rodada: o dado de cada etapa
Corrige `ANALISE-RENASCIMENTO-RESULTADO.md` e os pacotes BE-88 a 92 e FE-149 a 151. Nenhum foi construído.

## Palavras do dono (25/12, ditadas; "B46D8" é d4, d6, d8)
> você começa sem prospecção; quando você fecha o primeiro renascimento você ganha a prospecção de um D4, ou seja, quatro prospecções que valem um D4 cada uma, e você decide quando usar ou não. Ao invés de ficar ganhando prospecto quando tira 20, você ganha quatro prospecções, as quais você pode usar por turno ou não, pode ter no d20 sem usar. Eu tenho um documento que explica a tabela pra críticos e afins. Também tem o número da sorte, que geralmente é o número que você define no D20 onde ele de fato é um milagre, enquanto o 20 só usa seus bônus ou danos ao máximo. Aí você passa pro d4, d6, d8, d10 e d12, esses são os renascimentos; cada renascimento o dado de prospecção sobe. Chegou no d12, começa esse processo de novo, que é na ascensão, só que é diferente: você tem o dado em todas as suas jogadas. Na primeira ascensão você sempre joga o d20 e um d4. Só que toda vez que cair um erro crítico você pode usar ali a sua ascensão, a mesma ideia do prospecto, só que você joga o tempo todo, e ela pode somar sempre mais junto com o d20. E vai subindo da mesma forma até o d12.

## O que já dá para afirmar
- 5 renascimentos: d4, d6, d8, d10, d12. Depois, 5 ascensões com a mesma escada.
- Renascimento dá 4 prospecções do dado da etapa. Jogador decide quando usar.
- Ascensão: o dado da etapa é rolado junto com o d20 em toda jogada.
- Número da sorte: cada personagem define um número do d20, que é um milagre. O 20 usa bônus ou dano no máximo.

## Em aberto, sem inventar: deixar configurável e marcado
1. As 4 prospecções voltam a cada turno, a cada sessão, ou acabam?
2. No renascimento seguinte, as 4 antigas viram do dado novo ou se somam?
3. O que a ascensão faz no erro crítico: soma por cima do 1, rola de novo, ou anula?
4. O documento da tabela de críticos ainda não chegou: não criar tabela de críticos.
5. Continuam sem resposta as dúvidas 1 e 2 da primeira análise.

## Entregar
- Análise corrigida e pacotes reescritos ou novos, com a escada configurável pelo Mestre (nada fixo no código), usando `DadoProspeccaoConfig`, a prospecção da ficha e o que já existe de renascimento.
- Como o dado da ascensão e o número da sorte aparecem na tabela do d20 (FE-147, BE-73) e na aba Dados (FE-116), sem parar esses pacotes. Os dados reais mandam: o sistema mostra a conta, não exige rolar nele.
- Parte desligável; jogo novo já vem com a escada pronta; quem nunca renasceu não vê diferença.

## Acréscimo do dono (25/12)
> essa é a lógica da ascensão e das prospecções. Na ascensão o que muda é só a conquista da glória. [...] bota essas alterações de ascensão como prioridade

- **É prioridade.** Separe o que já pode ser construído sem depender das dúvidas (contadores, escada configurável, as 4 prospecções, o dado junto do d20) e entregue esses pacotes primeiro.
- **Glória:** já existe `FichaBonus.gloria`, que soma no bônus, mas não há tela nem rota para anotar. Ligar à ascensão: o Mestre anota a Glória conquistada, por bônus, com motivo. Como ela é conquistada ainda não foi explicado: não inventar.
- O texto escrito do Mestre, com a tabela de críticos, ainda vem.
