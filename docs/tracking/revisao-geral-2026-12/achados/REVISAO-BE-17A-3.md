# Goniômetro · reconferência do BE-17A (bd8e7896): AJUSTES, um só e pequeno

Os 4 ajustes e a cópia sempre cheia estão certos. Falta um texto errado no aviso da mesa, que já existia em 9180e275 e eu não vi na primeira revisão.

## Ajuste
**O aviso diz um dano que não aconteceu.** `FichaVidaService.java`, método `retrato`: compara a vida e a essência gravadas, não as mostradas.
Vida 11/11, penalidade −5, dano de 1: a mesa recebe "deu **6** de dano". Reproduzido em teste. Pela mesma conta, desfazer esse dano avisa "curou 6", e essência tem o mesmo erro.
Conserto: em `retrato`, usar `mostrado(atual, total)` para vida e essência. Restaurar continua avisando, porque o contador de restaurações muda. Acrescentar um teste do texto.
Com isso e o teste verde, para mim está APROVADO; basta conferir o diff desse método.

## Os quatro pontos da entrega
1. **`max(teto, total)` não infla no uso normal.** Só o recálculo grava total e teto, sempre juntos (`FichaCalculationService.java:193-194` e `:242-243`). Testei subir de nível, perder 10 de vida, descer de nível e pôr e tirar penalidade: o teto acompanhou em todos. Teto nulo, subir de nível e restaurar: enche exato. A perda de vida foi simulada no campo `outros`; retirar vantagem passa pelo mesmo recálculo, por leitura.
   Único caminho para um teto velho e alto: voltar para a versão anterior e depois publicar esta de novo. Restaurar antes de um recálculo encheria acima do total, e o recálculo seguinte cortaria; em rascunho, a diferença viraria ferimento. Se houver essa volta, recalcular as fichas.
2. **Desfazer fora de ordem: certo.** 10 sequências sorteadas de dano, gasto e penalidades entrando e saindo voltaram exatas: só com dano, em qualquer ordem; com cura no meio, da última para a primeira. Efeito 0 na resposta quando a tela não muda está correto.
   Limite que já existia sem penalidade: ferir, curar e desfazer o ferimento antes da cura para no total, e desfazer a cura depois tira essa cura.
3. **Testes antigos mexidos: certo.** O auxiliar grava o teto junto porque simula um recálculo; o teste da cópia ferida cobrava a regra abandonada.
4. **Removidos: certo.** Um depende do dono, o outro é do BE-32.

## Testes
- Do autor e vizinhos: 10 classes, 133 testes, 0 falhas, incluindo as minhas sondas dos 4 ajustes, que ele adotou, e a concorrência em H2.
- Meus novos: 4, 3 passam e 1 falha (o aviso). Para aproveitar: `/private/tmp/claude-501/s/713755736772/scratchpad/entregas/goniometro-RevisaoGoniometro2Test.java.txt`
- Não repeti o PostgreSQL nem rodei a suíte geral. Nada editado nas worktrees do autor.

## Ainda com o dono
Dano com penalidade ativa sai do valor mostrado (11/11, −5, dano de 1, termina em 5). Mantido como está, não trava.
