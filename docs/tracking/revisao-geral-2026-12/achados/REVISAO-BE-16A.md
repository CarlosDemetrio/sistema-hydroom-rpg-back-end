# BE-16A · parecer 3a (Cântaro) — AJUSTES (2)

`fix/be-itens-uso`, 9bfb5b5b..d5993ba0, provado já junto com 0bf74a3a, em PostgreSQL 16 próprio, pelos endpoints.

## Ajustes
1. **Ficha duplicada nasce com os totais sem os efeitos próprios.** `service/FichaService.java:1258` (laço de `copiarSubRegistros`).
   Os efeitos são gravados, mas não entram em `novo.getEfeitosProprios()`; o `recalcular(copia)` logo em seguida usa o item
   que está na memória, com a lista vazia. O pacote pedia a coleção em dia antes do recálculo.
   Provado com +4 num bônus, +7 e -1 em vida e -3 em ameaça:
   | | vida | ameaça | 1º bônus |
   |---|---|---|---|
   | original | 22 | 3 | 10 |
   | cópia ao nascer | **15** | **6** | **6** |
   | cópia depois de outro recálculo | 22 | 3 | 10 |

   Correção: pôr cada efeito novo na lista do item novo. Teste: o de duplicar só conta linhas
   (`FichaItemEfeitoIntegrationTest`, `regrasDoEfeito`); comparar também os totais da cópia com os do original.
2. **Fórmula de item que soma em Força não vale para a penalidade de peso, mas vale para o limite mostrado.**
   `service/FichaCalculationService.java`: `peloTotal.apply(atributos)` roda antes de `aplicarFormulasDeItens`; a tela
   (`CargaService.situacao`) usa a Força já com a fórmula. Provado: 120 kg, item com `nivel * 50` em FOR →
   a tela diz limite 480, nenhuma faixa, e a vida continua com -1 de "Excesso de peso", mesmo recalculando.
   Fórmula negativa deve dar o inverso (tela acusa excesso, conta não tira nada; não rodei).
   Com efeito próprio em Força está certo.
   O pacote pôs a fórmula "entre o 6 e o 7" sem falar do peso: **a ordem é decisão do Orquestrador**. Sugiro o peso
   enxergar a Força com as fórmulas de atributo. Falta teste.

## Provado, certo
- **Totais e origens** fecham em todos os números com efeito próprio, fórmula (atributo, bônus, vida, essência, aptidão) e
  dois itens iguais; resumo relido do banco = prévia. **Ameaça** no nível 6: -1 → 5, -50 → 0 (com "Mínimo zero"), +7 → 13;
  recalcular de novo dá o mesmo. Só `ficha_ameaca.itens` tem CHECK >= 0 entre as colunas que os efeitos usam.
- **Dois aparelhos**, 15 rodadas com peso penalizando: mesmo id junto baixa 1; 6 usos juntos sobre 4 → 0, dois "Acabou";
  desfazer junto devolve 1 vez. Nunca negativo, sem travamento.
- **Usar × Mestre**, 25 rodadas: dois usos + equipar + efeito próprio juntos não perdem nada; usar × retirar deu 24 usos e
  1 "não está mais na mochila", item sempre retirado e totais fechando.
- **Acesso:** jogador em ficha alheia 403; dono criar/editar/apagar efeito 403; Mestre de outro jogo 403 (usar e efeito);
  sem login 401; alvo de outro jogo 422 (catálogo: 404); item ou efeito de outra ficha 404; ação com item de outra ficha
  recusada, sem mexer nele.
- **Requisito:** 422 "Precisa de Força 10"; atendendo, equipa; baixada a Força, segue equipado e com o bônus, com o motivo;
  equipar de novo não dá erro.
- **Exportar/importar, arquivo antigo (204) e duplicar jogo** levam os quatro efeitos, inclusive os incompletos. Duplicar
  ficha leva as linhas (totais: ajuste 1).
- **Consultas** com 3 e 40 itens: listar 28/28, estado 20/20, resumo 28/28, recalcular 37/37, catálogo 2/2.
  Duplicar ficha 126/241: cresce porque grava uma linha por item e por efeito.
  Detalhe de um item do catálogo faz uma consulta por fórmula (12 fórmulas, 17 consultas); só sugestão.

## Junção com 0bf74a3a
Junta sem conflito e **a coleção nova continua certa**: 3 fichas, 6 itens, 12 efeitos; os totais em massa são iguais aos de
ficha por ficha, nenhum efeito some, e mudar a fórmula do catálogo refaz as fichas. Se o chamador já tinha o `FichaItem` sem
ter lido a lista, os efeitos dela ficam soltos do contexto; continuam legíveis e o item grava. Nenhum chamador atual que vi
faz isso. O comentário de `RecalculoFichasService` "Nenhuma delas tem cascata nem coleção" deixa de ser verdade: corrigir na junção.

## Observação (não bloqueia)
Na prévia, `ameaca.itens` vem 0 com efeito negativo, embora total e origens estejam certos: a tela não deve somar os campos.

## Testes existentes (cópia com a junção, um por vez)
PENDENTE: ExcessoDePeso e ConfigExportImport ainda na fila (suíte do integrador na frente).

## BE-44 (1c44aedb)
PENDENTE: comparação dos totais antes e depois ainda na fila.


## Decisões do Orquestrador (24/12, 23:55)
- Ajuste 1: corrigir como sugerido, comparando os totais da cópia com os do original.
- Ajuste 2: o excesso de peso enxerga a Força já com as fórmulas de atributo dos itens, o mesmo número que a tela mostra. As fórmulas de atributo usam os totais de antes da penalidade; a penalidade entra depois delas e antes dos demais alvos. Nada disso pode depender da ordem dos itens nem mudar entre dois recálculos seguidos.
- Correções na `fix/be-total-cortado` (1c44aedb), que já contém o BE-16A e o BE-44.
