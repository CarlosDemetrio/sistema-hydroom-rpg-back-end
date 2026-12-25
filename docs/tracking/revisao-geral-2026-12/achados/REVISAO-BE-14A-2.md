# BE-14A · reconferência: APROVADO

`92f2ff9d..b258460c`. Os três ajustes e a regra da cópia estão resolvidos. O diff de produção só tem esses quatro itens; o merge `5fe0344e` trouxe só documentos.

| Ponto | Resultado |
|---|---|
| Equipar x trocar escolha (PostgreSQL 16, 25 rodadas) | 0 fichas com dois itens no grupo; antes eram 24. Quem chega atrasado recebe "não encontrado" |
| Remover (25), desequipar (15) e durabilidade (15) x trocar escolha | 0 erros |
| Duas fichas em ordem cruzada | sem impasse. Cada ação trava só a ficha da rota; item de outra ficha dá 403 sem travar a segunda. 120 pedidos: 80 ok e os 40 cruzados com 403 |
| Regras do jogo + equipar em 4 fichas + duplicar, juntos | 48 pedidos, todos ok |
| Item quebrado | PUT devolve `equipado=false`, `podeEquipar=false`, "Item quebrado" |
| Fixo que vira opção | a escolha do jogador fica; `escolhidoId` igual no GET e no salvar, inclusive depois de trocar a escolha |
| Cópia de concluída e cópia da cópia (jogador e NPC) | mesmos itens e equipados, sem kit nem pendência; salvar e trocar de classe não mexem neles |
| Cópia de rascunho; cópia de NPC com kit pulado | rascunho segue com kit normal; pulado continua pulado |
| Exportar e duplicar jogo | não levam fichas, então `kit_fechado` não entra no arquivo; o kit da raça segue indo e voltando certo |

## Observações (não bloqueiam)
1. **NPC copiado de concluído:** o GET devolve `temKit=false` mas `podePular=true` (`KitInicialFichaService.java:125`). Sem efeito na tela prevista: o FE-29 já tira a etapa Equipamentos quando `temKit=false`. Nada a fazer agora.
2. **`escolhidoId` com linha do kit repetida na ficha:** o GET usa o item mais antigo da chave (`KitInicialService.java:112`, `entregues`) e o salvar usa o mais novo (`maisRecentes`). Só divergiu quando inseri a repetição direto no banco; pela API não consegui criar repetição. Usar o mesmo mapa nos dois elimina a diferença.

## O que rodei
- Na `b258460c`, pela fila: 15 sondas (12 em H2, 3 em PostgreSQL próprio, já removido) e 6 classes do projeto: `KitInicialIntegrationTest`, `KitInicialContratoIntegrationTest`, `KitInicialConcorrenciaTest`, `FichaItemServiceIntegrationTest`, `FichaDuplicacaoIntegrationTest`, `ForaDoJogoIntegrationTest`. São 63 testes, 0 falhas.
- O log de `ForaDoJogoIntegrationTest` traz 16 avisos "Origens não fecham". Rodei a mesma classe na base `547bf938`: os mesmos 16, não vêm deste pacote.
- Não rodei a suíte geral nem a subida sobre banco povoado. Como `ForaDoJogoIntegrationTest` ficou vermelho de `38ebb68c` até `b258460c`, e eu não o tinha rodado na primeira revisão, rode a suíte antes de integrar.
