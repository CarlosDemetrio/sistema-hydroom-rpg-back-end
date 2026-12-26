# RESULTADO 2 · Renascimento, ascensão e Glória: a escada
Analista - Crisol, 25/12. Lido em `wt-be-nivel` (ca76a4e9), `wt-ajuste` (70bad734) e `wt-pecas-dado`. Nada foi executado: os pacotes não foram construídos nem testados.
Corrige `ANALISE-RENASCIMENTO-RESULTADO.md`. O que ela diz sobre recomeçar o ciclo (nível, XP, pontos) continua valendo e continua esperando resposta.

## 1. Resumo
- **Dá para construir já, sem nenhuma resposta:** Glória (FE-152), a escada (BE-93), anotar a etapa com as 4 prospecções (BE-94), o dado da ascensão na tabela do d20 (FE-153) e as telas (FE-154, FE-155).
- **O que separou uma coisa da outra:** *anotar* que o personagem renasceu não mexe em nível, XP nem pontos. *Recomeçar o ciclo* mexe, e é só isso que espera o dono (BE-88, 89, 90 e FE-150, 151).
- **As três dúvidas novas viraram escolha do Mestre**, com um padrão. Nenhuma resposta obriga a refazer pacote.
- **A Glória já podia ser anotada**, ao contrário do que o registro dizia: é um ajuste do Mestre com tipo "Glória", escondido no último campo. Faltava aparecer.

## 2. O que mudou da primeira análise
| Antes | Agora |
|---|---|
| Limites: 5 renascimentos e **1** ascensão | Duas listas de etapas, 5 e **5**. O limite é o tamanho da lista |
| "Lista livre de etapas" recusada | Aceita: agora cada etapa tem o seu dado. Guardada em Regras do jogo, sem cadastro novo |
| Prospecção não muda ao renascer | 4 prospecções do dado da etapa |
| Ascensão: vantagens e +1 | O dado rola junto do d20 em toda jogada, e a Glória |
| O ato era um só | Anotar (já) e recomeçar o ciclo (depois) |

**Escada padrão**, igual nas duas listas, em todo jogo, novo ou não:
| Etapa | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|
| Dado | d4 | d6 | d8 | d10 | d12 |
| Renascimento | 4 prospecções | 4 | 4 | 4 | 4 |
| Ascensão | junto do d20 | idem | idem | idem | idem |

Usa os dados que o jogo já tem em "Dados de prospecção". O Mestre troca dado, quantidade e número de etapas. Encurtar a escada não tira nada de quem já passou: vale a última etapa.

## 3. As 4 prospecções
Ficam na mesma prospecção da ficha, com a marca de quantas vieram do renascimento. **O que o Mestre deu à mão nunca é tocado.** Usar gasta primeiro a do renascimento; o pedido continua passando pelo Mestre, como hoje.

Exemplo, Kael com 1 d4 dado pelo Mestre:
| | d4 | d6 |
|---|---|---|
| Hoje | 1 | 0 |
| 1º renascimento anotado | 5 (4 do renascimento) | 0 |
| Usa duas | 3 | 0 |
| 2º renascimento anotado | 1 | 4 |
| Usa uma e o Mestre repõe | 1 | 4 |

O Mestre repõe de um personagem ou de todos de uma vez, o que já serve para "a cada sessão".

## 4. Dado da ascensão e número da sorte
**Na mesa vale o dado de verdade.** Na gaveta do bônus, quem ascendeu vê "Quanto saiu no d4?", toca no número, e as 20 casas mostram o total já somado. Sem tocar, a tabela é a de sempre, com o aviso de que falta o d4.

Kael, 1 ascensão, B.B.A +6. Saiu 12 no d20 e 3 no d4:
```
Ache o número do d20. O total está embaixo.
Quanto saiu no d4?   [1] [2] [■3] [4]
Já com os 3 do d4.
  ...  11   12   13  ...
       20   21   22
8 é o número da sorte: um milagre.
```
- **Número da sorte:** cada personagem tem o seu, definido por quem joga ou pelo Mestre, de 1 às faces do dado do jogo. A casa fica marcada. Vale para todos, renascido ou não, porque o dono falou "o número que você define", sem ligar ao renascimento.
- **O 20 e o 1 continuam iguais às outras casas.** O dono disse que o 20 usa bônus ou dano no máximo, mas a tabela de críticos ainda vem: escrever metade dela agora seria refazer depois.
- **Aba Dados:** atalho "d20 + d4 · Kael", só para quem abriu a ficha de quem ascendeu. Rolar na gaveta sorteia os dois (FE-156).

| Pacote em curso | Encaixe |
|---|---|
| FE-147 (Ourives, Escudeiro) | Não muda. O FE-153 entra depois da parte 1 e acrescenta **uma** entrada opcional às peças |
| BE-73 | Não muda. O número da sorte respeita o dado do jogo e some com a parte desligada |
| FE-116, FE-117 | Não mudam. O FE-156 vem depois |
| FE-112, FE-113 | Ao abrir a gaveta, passar `dadoDaFicha(resumo)`; sem isso, só não mostra |

## 5. Glória
`FichaAjuste` com categoria `GLORIA` já soma no bônus, guarda motivo, autor e data, e aparece na conta. O FE-152 dá a ela botão "Anotar Glória" e lista própria. **Não precisa de servidor.** `FichaBonus.gloria` é a coluna antiga: continua somando, e ninguém grava nela.

A ligação com a ascensão é leve de propósito: ao anotar uma ascensão, a tela oferece "Anotar Glória". Nada é dado sozinho, não há valor sugerido, e quem não ascendeu também pode receber. Se o dono disser que ela é só de quem ascendeu, basta esconder o botão dos outros.

## 6. Desligar e quem nunca renasceu
- A parte "Renascimento e ascensão" nasce ligada. Desligada, somem as etapas, as prospecções param de chegar e o dado da ascensão sai da tabela; o +1 já contado fica.
- **Jogador que nunca renasceu não vê diferença**, com uma exceção: a linha "Número da sorte" na parte Personagem, que é de todos. O Mestre vê a mais dois itens de menu: "Anotar Glória" e "Renascimento e ascensão".
- **Um número muda em ficha existente:** quem já tinha renascimento gravado ganha +1 de ameaça por renascimento. O glossário e a ajuda da tela dizem que soma; o código nunca somou.

## 7. Dúvidas para o dono
| # | Pergunta | Padrão | Se a resposta for outra |
|---|---|---|---|
| 1 | As 4 prospecções voltam a cada turno, a cada sessão, ou acabam? | Só quando o Mestre repõe | **Acabam:** ele não repõe. **Sessão:** ele toca em "Repor as de todos", ou liga "quando eu restaurar vida e essência". **Turno:** liga "não gastam", e a mesa conta. Só escolha, sem código |
| 2 | No renascimento seguinte, as antigas viram do dado novo ou somam? | Viram ("o dado sobe") | Troca a escolha. Kael teria 4 d4 **e** 4 d6 |
| 3 | O que a ascensão faz no erro crítico? | Só soma, como em toda jogada | Troca a escolha; muda só a frase embaixo da tabela |
| 4 | A tabela de críticos | Nada criado | Pacote novo quando chegar: 1, 20 e número da sorte |
| 5 | Como se conquista a Glória? | O Mestre anota quando quiser | Pacote pequeno, conforme a regra |
| 6 | Ascender mantém as 4 prospecções de d12? | Mantém | Uma linha no BE-94 |
| 7 | A ascensão soma +1 em vida, essência e ameaça, como o renascimento? | Soma ("o que muda é só a glória") | Tirar o commit 3 do BE-93, menos a ameaça |
| 8 | *(1ª análise, 1)* Ao renascer, os pontos da coluna nível somem? | Somem | BE-92. **Segura BE-88, 89, 90, FE-150 e 151** |
| 9 | *(1ª análise, 2)* Pontos de vantagem e aptidão são ganhos de novo a cada ciclo? | Sim, somam | Idem |

As dúvidas 3 e 5 da primeira análise estão respondidas: são 5 ascensões, depois dos 5 renascimentos, e o que ela dá é o dado e a Glória. A 4 (a partir do nível 31 ou só no 35) segue com o padrão, na tabela de níveis; anotar não olha o nível.

## 8. Ordem
**Agora, em prioridade:**
| | Pacote | O que entrega | Depende de |
|---|---|---|---|
| 1 | **FE-152** | Anotar Glória | nada |
| 1 | **BE-93** | Escada, etapa na ficha, número da sorte | `fix/be-nivel-enche` aprovada |
| 2 | **BE-94** | Anotar etapa, 4 prospecções, repor | BE-93 |
| 2 | **FE-153** | Dado da ascensão e sorte na tabela | FE-147 parte 1 (BE-93 para ter dado) |
| 2 | **FE-154** | Escada em Regras do jogo | BE-93 |
| 3 | **FE-155** | Anotar na ficha, prospecções | BE-94, FE-154 |

**Depois, sem esperar resposta:**
| Pacote | O que entrega | Depende de |
|---|---|---|
| BE-91 | Vantagem que exige renascimento, e as 11 | BE-93, BE-64 |
| FE-149 | A tela disso | BE-91, FE-154 |
| FE-156 | Rolar com a ascensão, aba Dados | FE-153, FE-116 parte 2, FE-117 |

**Só com as dúvidas 8 e 9 respondidas:** BE-88 → BE-89 → BE-90; FE-150 → FE-151; BE-92 se o padrão mudar.

Publicar o BE-93 e o BE-94 antes das telas é seguro: a tela de hoje ignora os campos novos. O contrário também: sem os campos, as telas novas ficam como as de hoje.

## 9. Sugestões, sem pacote
- Glória como origem de títulos, já que os dois são prêmio por feito.
- Até o BE-89, quem renasce de verdade acerta o nível na mão, corrigindo o XP. Avisar o Mestre ao publicar.
