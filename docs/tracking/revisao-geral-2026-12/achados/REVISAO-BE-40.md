# BE-40 · recálculo em massa (`0bf74a3a`) — APROVADO

## Números idênticos em PostgreSQL
Mesma sequência de 26 passos por HTTP no código antigo (`2f3b2842`) e no novo, cada um em banco limpo, estragando os totais antes de cada passo. Comparei as 16 tabelas de ficha depois de cada um, e a resposta de cada chamada: **nenhuma diferença**. 22 passos recalcularam as fichas:
- regras (desligar, ligar, dano no membro) e faixas de carga;
- atributo e bônus: criar, editar, excluir;
- efeito e peso de item; bônus de raça e de classe; efeito de vantagem;
- excluir nível (refaz o nível pelo XP), editar membro;
- importar arquivo com 3 atributos e 3 bônus novos.

Dos outros 4, dois foram recusados igual nos dois lados (excluir atributo em uso, 409; editar nível com XP fora da faixa, 422) e dois não recalculam. Assim, **editar nível com sucesso não foi exercitado**; excluir nível usa o mesmo método.

Limite: 4 fichas (3 de jogador, 1 NPC). Não refiz a medição de tempo do autor.

## Nada do chamador solto
As respostas saíram completas e iguais. Os 3 testes do autor, que só tinham rodado em H2, passam em PostgreSQL: o contexto não cresce, o que o chamador tinha continua nele e a falha na última ficha desfaz tudo.

## Com o BE-16A (efeitos próprios em `FichaItem`)
O BE-16A já tem commits (`d5993ba0`), então testei a junção: entra sem conflito e, com dois efeitos próprios por item, a mesma sequência dá **os mesmos números** com e sem o BE-40. `FichaItemEfeito` começa com "Ficha" e sai do contexto junto com o item. Cada ficha recebeu os seus.

Dois cuidados:
1. **O comentário de `daFicha` fica falso** ("Nenhuma delas tem cascata nem coleção"). Corrigir na junção: `FichaItem` tem coleção, sem cascata.
2. **A escolha é pelo nome da classe.** Entidade nova de ficha que não comece com "Ficha" fica no contexto: o número continua certo, mas a lentidão volta sem aviso. E se alguém puser cascata em `efeitosProprios`, repetir este teste. Hoje nenhum chamador do recálculo em massa segura um `FichaItem`.

## Achado à parte (já existia)
**A ordem no `/resumo` pode mudar depois de um recálculo.** `findByFichaIdWithConfig`, de atributos e de bônus, não tem `ORDER BY`, e o PostgreSQL devolve na ordem física. No fim da sequência, Força foi do 1º para o 7º lugar, com os mesmos valores. A aba Resumo desenha na ordem recebida (`ficha-resumo-tab.component.ts:351`), então o jogador pode ver os atributos trocarem de lugar. Sugiro uma tarefa curta para ordenar por `ordemExibicao`.

Sonda: `pendulo-PenduloRecalculoTest.java.txt`.
