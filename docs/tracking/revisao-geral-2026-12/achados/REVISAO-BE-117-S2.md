# Revisão BE-117 S2 · 3fefa1a6..c3d8dbd4

**NÃO APROVADO por um ajuste pequeno (achado 1).** O 2 e o 3 pedem decisão do dono. Do 4 ao 7, gravidade baixa: podem ficar para depois.
Não achei vazamento de segredo, permissão furada, nem efeito perdido ao passar, duplicar, copiar, exportar ou importar.

Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador/`. "Provado" = feito por HTTP, em PostgreSQL 18.7, salvo quando digo teste.

## Achados

### 1. Média · Proposta da IA que marca "só por item" numa vantagem existente não pode ser desfeita (provado com teste)
`service/ia/RetratoDoJogo.java:110-118`
- Vantagem criada sem a marca fica com `soDeItem` nulo, e é assim que ficam todas as que já existem. A IA propõe `soDeItem: true`, o Mestre aplica e depois pede para desfazer. Resposta: "Não dá para desfazer esta proposta. Este campo não pode ficar vazio".
- A recusa é da proposta inteira: as outras mudanças dela também ficam sem desfazer.
- **Causa:** `normalizar` troca nulo por valor em `permiteEscolhaJogador` e `pontosDevolvidos`, mas não em `soDeItem`.
- **Conserto:** o mesmo ali, com `false`. Teste: criar vantagem sem a marca, marcar pela IA, desfazer.

### 2. Média, já existia, decisão do dono · O jogador multiplica o anel duplicando a própria ficha (provado)
`service/FichaService.java:691` e `:1712`
- O Mestre deu um item com Insólitus a um personagem. O jogador duplicou a ficha (201), completou a cópia e passou o anel da cópia para o personagem de **outro** jogador (204). O original continuou com o dele: dois anéis, e o segundo jogador passou a ter o Insólitus.
- Para item raro o caminho é o mesmo de antes (só lido). Mas ele contorna a regra nova "só o Mestre entrega este item". Com a S2, vale também para a dádiva de "um só exemplar".
- **Sugestão:** na duplicação feita por jogador, não copiar item com `soOMestreEntrega` nem dádiva de Insólitus ou de vantagem só por item. Ou aceitar e registrar. Perguntar ao dono.

### 3. Baixa, decisão do dono · Na criação, o jogador escolhe o item que dá Insólitus se ele for opção do kit da classe (provado)
`service/KitInicialService.java:142`
- Classe com escolha entre "Pedra Lisa" e "Anel do Segredo": o jogador escolheu o anel, equipou e ficou com o Insólitus no rascunho.
- Foi o Mestre quem pôs a opção ali, e a raridade também não é conferida nesse ponto. Pode ser o desejado. Se não for, avisar o Mestre no cadastro do kit da classe ou da raça.

### 4. Baixa · NPC excluído impede a vantagem de virar Título, com um conselho impossível (provado)
`repository/FichaItemDadivaRepository.java:10`
- NPC com item que dá a vantagem, NPC excluído. Mudar para Título responde 409: "é dada por um item: tire do item antes". O item não aparece em lugar nenhum. Excluir a vantagem, no mesmo estado, é aceito.
- **Conserto:** `join i.ficha f` na consulta, para a ficha excluída não contar.

### 5. Baixa · Importação aceita o que o cadastro recusa (provado)
`service/ConfigExportImportService.java:2172` e `:2205`
- Entram com 204: nível nulo, -3 ou 999, e Título como vantagem dada. O cálculo se protege (entre 1 e o máximo; Título não vale, lido). O texto do item, porém, sai do valor gravado ("nível -3"), e o item diz que dá um Título que não dá.
- Só acontece com arquivo editado à mão ou com nome igual ao de um Título do jogo.
- **Conserto:** ajustar o nível para a faixa e tratar Título como alvo ausente, com o aviso que já existe.

### 6. Baixa · A ordem das dádivas muda entre leituras (provado)
`model/FichaItem.java:97` (sem `@OrderBy`)
- O mesmo item respondeu as dádivas 4, 5 e, depois, 5, 4. É o achado 6 da S1, na coleção nova.
- `ItemEfeitoRepository.java:16`, usado na exportação, também não pede ordem: um item saiu com dois efeitos trocados em relação à versão antiga. Isso já existia.
- **Conserto:** `@OrderBy("id")` em `dadivas`.

### 7. Baixa, quase inalcançável · A troca do kit antigo apaga o item com dádiva (provado)
`service/KitAntigoService.java:226-228` e `:327`
- Os dois lugares olham só os efeitos próprios. Um "Kit de Aventureiro" de fábrica com dádiva foi apagado, com a dádiva, ao subir o servidor.
- Só roda em jogo ainda sem a marca de troca. Todos os 6 jogos do teste nasceram marcados, e tive de tirar a marca à mão.
- **Conserto:** incluir `getDadivas()` nas duas condições.

## Conferido, sem achado
- **Rotas de dádiva:** sem login 401. Jogador dono, outro jogador, dono do companheiro e Mestre (e ADMIN) de outro jogo: 403. Alvo de outro jogo, item de outra ficha e dádiva por outro item: 404. Com 24 pedidos ao mesmo tempo, entraram 20 e 4 foram recusados.
- **Segredo:** com a dádiva só no NPC, nenhum jogador viu nome nem sigla em 12 leituras. Na ficha de um, só ele viu. Quem passou o item inteiro deixou de ver; quem recebeu passou a ver.
- **Mensagens:** "em uso" cita fichas e NPC, mas só o Mestre chega lá. Os avisos ao vivo dizem "mudou o que Pedra Lisa dá", sem citar a vantagem. O de NPC não chegou a nenhum jogador.
- **Portas do jogador:** item direto e kit respondem 403 sem dizer o motivo. Passar item de NPC, duplicar NPC e criar item próprio: 403.
- **Passar e duplicar:** parte da pilha e pilha inteira levam as dádivas, com linhas próprias. Tirar da cópia não mexe na original. Gastar e desfazer devolve o efeito.
- **Jogo:** copiar, importar em jogo com nomes iguais (duas vezes) e em jogo sem itens, vantagens, condições e habilidades deram os mesmos efeitos. Na cópia, nada aponta para outro jogo. Arquivo da versão antiga: 302 itens e 742 efeitos, todos.
- **IA (teste):** trocar os efeitos e desfazer, excluir item e vantagem e desfazer, e mudar só a descrição: nada se perde.
- **Ajustes da S1:** nível máximo recalcula, Título é recusado com item dando, comprar com o item equipado responde o nível que vale. A ordem dos efeitos do catálogo não variou nas leituras comparadas. Consertar item e habilidades em lote: só lidos.

## PostgreSQL 18
Esquema da 7fa2ff68 com dados e a c3d8dbd4 por cima. Entraram sozinhos a tabela `ficha_item_dadivas`, as 8 colunas de `item_efeitos`, `so_de_item` e os três tipos ("1 alterada, 0 com falha"). A SQL do segredo funcionou. Nenhuma linha de nível ERROR nas duas subidas. A palavra aparece só no pedido que forcei, com nome de 140 letras na importação, respondido com 400.

## Jogo sem nada disso
414 leituras comparadas entre as duas versões (295 com conteúdo, 119 recusas 403 iguais). Só campos a mais, a hora e a troca de ordem do achado 6.

Tempo em ms (mediana), jogo com 302 itens, 82 vantagens, 314 habilidades e 40 fichas; pedidos alternados, 25 por rota (12 no pacote refeito):

| Leitura | 7fa2ff68 | c3d8dbd4 |
|---|---|---|
| Ficha | 7,6 | 7,8 |
| Resumo da ficha | 19,4 | 23,6 |
| Itens da ficha | 13,4 | 16,2 |
| Vantagens da ficha | 8,2 | 9,9 |
| Estado da Sessão | 12,0 | 14,2 |
| Painel do Mestre | 5,3 | 5,5 |
| Condições de todos | 7,2 | 8,6 |
| Pacote de regras, pronto | 9,5 | 9,8 |
| Pacote de regras, refeito (Mestre) | 31,1 | 36,4 |
| Pacote de regras, refeito (jogador) | 29,7 | 33,7 |

## Testes pela fila
`CarcaraRevisaoTest` (4, escrito por mim, fora do repositório), `PropostaCompostosIntegrationTest` e `FichaItemDadivaIntegrationTest`: 30 testes, 1 erro, que é o achado 1. Os 26 da entrega passaram.

## Não conferi
- O resto da suíte: os verdes são os da entrega.
- Tempo com muitos itens que dão algo; só medi jogo sem eles.
- Quebrar, renascer e requisito com dádiva de exemplar (na S1 foram vistos com o item do catálogo).
- Dois pedidos cruzados de passar o mesmo item, e as telas.

Apaguei meu contêiner, meus processos e minhas cópias do código. A worktree ficou intacta.
