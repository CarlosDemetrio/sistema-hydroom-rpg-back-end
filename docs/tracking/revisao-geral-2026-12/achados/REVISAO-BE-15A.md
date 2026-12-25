# Revisão BE-15A · dinheiro no servidor (0c4cdc48..070f3fcc)

**APROVADO. Nada no código do dinheiro impede publicar.** Para integrar, é preciso resolver um conflito e acertar dois testes (seção 1). Os ajustes da seção 2 podem ir depois; faria 2.1 e 2.2 primeiro, porque são pequenos e mexem com saldo.

## 1. Para integrar (sem isto a junção não compila ou a suíte fica vermelha)
1. **Conflito com `fix/be-titulos` (a458094e), `FichaService.duplicar`:** ficam as duas linhas, em qualquer ordem, antes do `recalcular(copia)`. Os dois campos novos do construtor também ficam (juntam sozinhos).
   ```java
   copiarSubRegistros(fichaId, copia);
   carteiraLancamentos.copiar(fichaId, copia.getId());
   fichaTituloService.copiar(original, copia);
   recalcular(copia);
   ```
   `ConfigExportImportService` junta sozinho. Com a `fix/revisao-geral` o dinheiro não conflita.
2. **`DinheiroContratoIntegrationTest.acessoEFichaEncerrada` (linhas 251 e 252-253):** as duas respostas do jogador em NPC escondido passam de 403 para 404, por causa da regra de NPC escondido que já está na `fix/revisao-geral`. O sistema está certo; muda só o esperado.
3. **É dos títulos, não do dinheiro:** `ForaDoJogoIntegrationTest` falha (5) porque falta um registro de `titulos` em `criarFilhos`. Os títulos também conflitam com a `fix/revisao-geral` em `FichaController` e `FichaResponse` (solução na REVISAO-BE-20B). Na lista `listar`, não esquecer o `.comTitulo(...)`: sem ele o título some da lista do Mestre.

## 2. Não impedem publicar
1. **Duplicar a ficha enquanto a classe dela muda pode perder o dinheiro inicial na cópia.** Em 36 cópias simultâneas, 1 saiu com Prata 0 e extrato dizendo que recebeu 10; o kit não repõe. Causa: `FichaService.duplicar` lê sem travar. Correção: `findByIdParaAlterar` no lugar de `findById` (linha 505 em 070f3fcc).
2. **Excluir uma moeda no mesmo instante em que alguém a ganha.** Em 19 de 20 pedidos disparados juntos, a exclusão passou e o saldo ficou numa moeda invisível. Pelo código, recriar a moeda com o mesmo nome traz o saldo de volta (não testei). Correção: travar a linha da moeda na exclusão e no lançamento.
3. **Mudar a ordem e desfazer não devolve o valor.** Prata antes do Bronze e de volta: a Prata fica valendo 1, não 100, e a Joia cai de 10.000.000 para 100.000. No meio, 5 Bronze viraram 5 Prata. As quantidades não mudam. É o texto do pacote ("relação gravada como 1", `MoedaConfigService:105`). Sugestão: calcular a primeira como 1 sem apagar a relação guardada; até lá, a tela deve avisar.
4. **Importar moedas próprias em jogo que já tem as padrão mistura as duas listas.** Com Cobre e Tostão (10), a ordem ficou Bronze, Cobre, Prata, Tostão, Ouro, Joia, e Ouro e Joia passaram a valer 10 vezes mais. Moeda de mesmo nome mantém a relação do destino. Todo jogo novo nasce com as padrão, então isso ocorre no uso normal. Se passar do teto, a importação inteira é recusada (422) e nada muda. Decidir a regra; o Mestre consegue corrigir na tela.
5. **Dívida no rascunho.** O personagem gasta os 10 iniciais e troca para classe sem dinheiro. O Mestre dá 7, e o próximo salvamento (até renomear) tira os 7. Fica no extrato como "Dinheiro inicial". É o pacote ao pé da letra, mas parece dinheiro sumindo: decisão sua.
6. **Miúdos:**
   - `id` repetido com corpo diferente responde 200 sem aplicar (está no pacote); a tela precisa gerar um id por ação.
   - Valor `1.5` é aceito como 1.
   - 8 gravações juntas do dinheiro inicial da mesma classe: 1 vale e 7 dão 500; o dado fica certo.
   - Extrato com `page=2147483647` dá 500.
   - Importar moeda com cor ou nome inválido dá 409 genérico.

## 3. O que provei em PostgreSQL 16
Junção de 070f3fcc + `fix/revisao-geral` (d3109dc1) + a458094e, numa cópia minha.

| Caso | Resultado |
|---|---|
| Mesmo id 10x junto (ganho e troca) | conta um |
| 20 gastos sobre 3; 10 trocas sobre 200 | 3 e 2 valem; nunca negativo; saldo = soma do extrato |
| Mesmo id em duas fichas, juntas ou não | só uma recebe; a outra 422 ou 409 |
| Limites do Long, teto de 10^12, resto, moeda sem valor, moeda repetida | recusados, saldo intacto |
| Ficha alheia, Mestre de fora, banido | 403 |
| NPC escondido / NPC visível | 404 igual ao de ficha inexistente / 403 |
| Morta e abandonada, inclusive pelo Mestre | 422 |
| Trocar de classe 3 vezes ida e volta; kit e edição juntos | dinheiro inicial uma vez só |
| NPC com kit pulado, e a cópia dele | 0, continua 0 |
| Cópia de ficha ativa que troca de classe | não recebe de novo |
| Exportar, reimportar, arquivo sem moedas, duplicar jogo | corretos; o dinheiro aponta para as moedas do jogo novo |
| Tabelas criadas por jar anterior, sem moeda | as 4 tabelas novas nascem; jogo sem moeda abre, salva e exporta; "padrão" 4x junto cria uma vez |

As mensagens não trazem nome, saldo nem dado de outra ficha ou jogo; só o id que o próprio pedido enviou.

**Testes:**
- 1ª rodada, 12 classes do projeto: 142 testes, 7 falhas. São a 1.2 (1), a 1.3 (5) e o título fora da lista (1), que era falta na minha junção.
- Depois de acertar na minha cópia: dinheiro 15/15 e títulos 11/11. O `ForaDoJogo` não foi acertado nem repetido.
- Minhas sondas: as 9 foram até o fim, em rodadas separadas. Duas paradas foram erro de montagem meu.

**Limites:**
- No banco antigo só a estrutura era antiga: o jogo sem moeda foi simulado apagando as moedas. A ficha criada de verdade pelo jar antigo é prova do autor, que não refiz.
- As sondas rodam em perfil de teste, que não executa o `ConstraintMigrationRunner`; tirei à mão, no meu banco, a restrição de tipo de vantagem que ele remove ao subir.
- Não rodei o `KitInicialConcorrenciaTest` (fixo em H2) nem a suíte geral.

## Decisões do Orquestrador (25/12, 01:27)
Pacote [BE-52](../pacotes/BE-52.md): entram 2.1 a 2.6. Dívida do rascunho só desconta de outro dinheiro inicial.
