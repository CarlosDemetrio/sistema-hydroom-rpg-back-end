# Revisão BE-117 S1 · 7fa2ff68..3fefa1a6

**NÃO APROVADO: dois ajustes antes de integrar (1 e 2).** O 3 pede decisão do dono. Do 4 ao 6, gravidade baixa.
Não achei nível emprestado gravado como comprado, nem vazamento de segredo para quem não tem o item.

Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador/`. "Provado" = feito por HTTP no servidor, em PostgreSQL 18.

## Achados

### 1. Média-alta · Mudar o nível máximo ou o tipo da vantagem deixa a ficha com número errado (provado)
`service/configuracao/VantagemConfiguracaoService.java:441-451` (não sobrescreve `atualizacaoAfetaCalculo`; o padrão, em `AbstractConfiguracaoService`, é `false`)
- Item dá a vantagem no nível 4 (+1 B.B.A por nível), equipado: B.B.A foi de 3 para 7. O Mestre baixa o máximo de 5 para 2: a lista e a prévia mostram nível 2, mas o B.B.A gravado **continua 7** (certo: 5). Só acerta no próximo recálculo; ao reequipar, foi a 5.
- Mudar o tipo para Título é aceito com o item dando: a vantagem some da lista e o bônus **fica** na ficha (5, quando sem o item seria 3). O cadastro do item segue dizendo que dá.
- Antes da S1 isso não aparecia, porque o nível gravado não dependia do máximo. O pacote (S1, itens 3 e 12) manda valer o máximo novo e recalcular. O teste existente só cobre mudança no *efeito* da vantagem.
- **Conserto:** sobrescrever `atualizacaoAfetaCalculo` para `true` quando `nivelMaximo` ou `tipoVantagem` mudar. Recusar virar Título enquanto algum item a der, como já se faz com vantagem em ficha (linhas 155-162). Teste com os dois casos, sem chamar o recálculo à mão.

### 2. Média · Comprar, subir ou baixar com o item equipado responde o nível errado (provado)
`controller/FichaController.java:381` (usado em 413, 424 e 461; 438 é o do Insólitus)
- Item no nível 3. O jogador compra o nível 1: a resposta traz `nivelAtual: 1, pelosItens: []`; o GET logo depois traz `nivelAtual: 3, nivelComprado: 1, pelosItens: ["ItemElev"]`. Subir para 2: a resposta diz 2, o GET diz 3.
- Contraria o contrato do item 5 ("`nivelAtual` é o que vale"). Se a tela usar a resposta para atualizar a linha, falha o critério 3 da T2 ("Subir compra o 2 e continua mostrando 3").
- No banco está certo: 1 e depois 2, custo 2 e depois 4, e saldo de 8 para 6 na compra.
- **Conserto:** no `responder(FichaVantagem)` de uma só, passar por `itensQueDao.valendo(fichaId, List.of(fv))` e pegar a linha com o mesmo id. Não gravar a cópia.

### 3. Média, decisão do dono · Jogador pega sozinho o item Comum que dá Insólitus (provado)
`service/FichaItemService.java:145` e `:194` (kit; este só lido)
- O Mestre cria um item Comum que dá um Insólitus secreto. Nas raridades padrão, Comum o jogador põe sozinho: ele adiciona (201), passa a ver nome e sigla do segredo, equipa e fica com o Insólitus. Pela mesma porta passa a vantagem "só por item".
- Segue a letra do pacote (pergunta 3: pode em Comum; quem tem o item conhece), mas anula o "só o Mestre concede".
- **Sugestão:** recusar ao jogador adicionar item ou kit que dê Insólitus ou vantagem `soDeItem`, qualquer que seja a raridade. Ou avisar o Mestre no cadastro. Perguntar ao dono.

### 4. Baixa · Pôr habilidades em lote devolve a lista final sem as do item (provado)
`service/FichaHabilidadeService.java:126`
- Com o item equipado, `POST /habilidades/lote` devolve 3 linhas, todas com `pelosItens` vazio; o GET devolve 4. Se a tela trocar a lista pela resposta, a habilidade do item some até reler.
- O builder avisou como sugestão. **Conserto:** `return itensQueDao.habilidades(fichaId, depois)`.

### 5. Baixa, já existia · Consertar item equipado não recalcula (provado)
`service/FichaItemService.java:411`
- Desgaste desligado, item com durabilidade 0 equipado; liga o desgaste (bônus sai, certo); o Mestre restaura a durabilidade: a vantagem volta à lista e o bônus **não volta** (0, esperado +6).
- O bônus direto do item já sofria disso. Agora a lista e o número se contradizem.
- **Conserto:** recalcular também quando a durabilidade sai de 0 com o item equipado.

### 6. Baixa, já existia · A ordem dos efeitos do item não é garantida
`model/ItemConfig.java:79` (coleção sem `@OrderBy`)
- Duas leituras seguidas da versão nova trouxeram os textos dos efeitos em ordem trocada em 2 itens. A versão antiga não variou em 3 leituras, e a segunda leitura da nova ficou igual a ela. Causa provável: a consulta não pede ordem e o plano do PostgreSQL variou. As três subconsultas novas do filtro podem favorecer isso; não provei.
- **Conserto:** `@OrderBy("id")`.

## Conferido, sem achado
- **Gravação e pontos:** nada gravado em `ficha_vantagens` ao equipar; nível comprado e custo intactos ao tirar. Compra, requisito, renascimento, título, pontos e duplicação leem só o repositório (lido no código).
- **Segredo:** com o item só no catálogo ou no NPC, o jogador não recebeu nome nem sigla em 52 leituras: item, efeitos, regras, vantagens, siglas, mesa, fichas, inventário, kit, sessão, resumo e prévia. Comprar o segredo responde igual a um id que não existe. Outro jogador nada vê, mesmo com o item equipado por um colega. Apagado o item, volta a ser segredo. O cache das regras é por segredo da pessoa (lido).
- **Permissão:** ficha alheia e NPC dão 403. Com id negativo, subir, baixar, revogar, editar, remover e retirar dão 400 com a frase do pacote. As demais rotas testadas que recebem id de vantagem, habilidade ou condição dão 404 ou 422. Nenhuma deu 500.
- **Ficha sem item desse tipo:** 81 respostas comparadas entre a versão antiga e a nova, no mesmo banco. Só campos acrescentados, hora e a ordem do achado 6. Consultas a mais são fixas por leitura, não por linha (lido, não medido).
- **Recálculo:** equipar, desequipar, quebrar, mudar condição, ligar e desligar ITENS_QUE_DAO, CONDICOES, HABILIDADES e DURABILIDADE.
- **Condição:** não soma com a posta à mão; retirar a da mão deixa a do item; a rodada só avisa o dano.
- **Só por item:** some da loja do jogador, que não compra nem sobe; o Mestre dá e sobe de graça. Editar sem mandar o campo mantém a marca.

## PostgreSQL
- **O `rpg-qa-postgres` é 16.13, não 18.** Para cumprir o 18, subi um contêiner próprio (`postgres:18-alpine`, 18.7).
- **No 18:** esquema criado pela 7fa2ff68, com dados, e depois a 3fefa1a6 por cima. Entraram sozinhos as 8 colunas de `item_efeitos`, `vantagem_config.so_de_item` e os três tipos na lista aceita ("1 alterada, 0 com falha"). A SQL nativa do segredo funcionou. Nenhum ERROR no registro da versão nova durante os testes.
- **No 16** (banco temporário no `rpg-qa-postgres`): só a troca de versão com o banco vazio, também certa. Não testei o segredo ali.
- Removi o meu contêiner, o meu banco e os meus processos. A worktree ficou intacta.

## Não conferi
- Testes pela fila: não rodei nenhum. Os resultados verdes são os da entrega do builder.
- Pelo servidor: passar, gastar, companheiro, renascimento, duplicar ficha e o conteúdo dos avisos ao vivo.
- Dois pedidos ao mesmo tempo, usar habilidade de item de outro jogo (só lido: a busca é pela ficha) e tempo com muitas fichas.
- Exportar, importar, copiar jogo e IA, que são da S2. **A S1 não pode ir ao ar sozinha:** copiar o jogo cria o efeito vazio.
