# 3a do BE-30 (desempenho) · 40952b9f..49d17740 · Alicate

**AJUSTES: um só, pequeno.** O ganho é real, nenhum papel mudou e não apareceu dado de outro jogo. Mudou a ordem de duas listas do pacote de regras, o que o pacote de construção pedia para manter.

## Bloqueia
**Ordem de `classeVantagens` e `racaVantagens` no pacote de regras.**
Quando a mesma classe ou raça tem mais de uma vantagem no mesmo nível, elas saem em outra ordem. Isso já acontece com a configuração padrão, em que há 12 empates desses em raças, somando dois jogos.
- Classe 1, nível igual: antes `[1, 2]`, depois `[2, 1]`.
- Raça 5: antes `[18, 16, 17, 15]`, depois `[15, 16, 17, 18]`.
- Causa: `ORDER BY nivel` sem desempate, em `ClasseVantagemPreDefinidaRepository.java:17` e `RacaVantagemPreDefinidaRepository.java:17`. A ordem antiga também não era garantida, mas se repetiu igual em duas leituras do código antigo.
- Conserto: desempatar por id (`...InOrderByNivelAscIdAsc`), com um teste de duas vantagens no mesmo nível. Nas classes isso devolve a ordem de antes. Nas raças não devolve a ordem antiga exata, que era acidental, mas passa a ser sempre a mesma.
- O teste do autor (`ordemDasSubListas`) não pega o caso: usa uma vantagem por nível.
- Se você aceitar ordem livre dentro do mesmo nível, o resto está aprovado como está.

## Conferido
**Respostas.** Mesmo banco PostgreSQL 18, copiado para cada versão: 1.032 leituras como Mestre e Jogador em dois jogos, mais quatro pessoas na lista de jogos. O código antigo foi lido duas vezes para separar o que já variava sozinho.
- Todos os códigos de resposta são iguais. No conteúdo, fora o item acima, só mudou o que já muda entre duas leituras do código antigo: a ordem de `bonusConfig`, `aptidaoBonus` e `bonusAtributos`, a ordem das chaves no resumo da ficha e o `nomeMestre` de `/jogos/publicos` em jogo com dois Mestres.

**Papel e status na lista de jogos.** Iguais para Mestre e Jogador em pendente, aprovado, rejeitado e banido; para conta admin; para dois papéis no mesmo jogo, nas duas ordens de criação e com um ou os dois removidos; e para jogo excluído. O filtro é o mesmo de `getMeuRole`: não olha status, só removido, e Mestre prevalece.

**Outro jogo.** Configurações e pacote de regras só trouxeram `jogoId` do jogo pedido.

**Fora da transação.** Nenhum erro de carregamento tardio nas duas versões.

**Consultas, contadas por mim (Mestre):**

| Pedido | Antes | Depois |
|---|---|---|
| vantagens | 147 | 6 |
| classes | 33 | 4 |
| raças | 20 | 5 |
| pacote de regras | 199 | 29 |
| lista com 2 jogos | 8 | 6 |
| lista com 17 jogos | 39 | 6 |

Os quatro primeiros batem com a entrega. Nenhum pedido ficou com mais consultas que antes.

**Pool 10.** Cabe no limite padrão do PostgreSQL 18 (100, lido no banco). Não conferi o limite do servidor de verdade.

**Testes do projeto (H2).** 7 classes, 73 testes, 0 falhas. Suíte geral não rodada. A junção com `fix/revisao-geral` e com o OPS-3 (fb91df99) não dá conflito.

## Não coberto
Pacote de regras com configuração excluída: ao excluir uma linha de cada tipo direto no banco, ele deu 500 **nas duas versões**, então não comparei o conteúdo nesse caso.

## Sugestões e aviso (não bloqueiam)
- `application-prod.properties:18`: o comentário ainda fala do Neon.
- Já existia, não é do BE-30: com bônus, categoria ou tipo de aptidão excluído e ainda em uso, `/classes`, `/vantagens`, `/aptidoes` e o pacote de regras dão 500. Provoquei direto no banco; não conferi se a tela permite chegar nisso.
