# Lote 11 · Itens que passam de mão e que dão vantagem
Começa quando o lote 10 estiver no ar. Fichas; o Analista confirma no código e escreve os pacotes.

## FICHA BE-119 / FE-192 · Dano por parte do corpo, com o corpo desenhado (PRIMEIRO da fila)
Pedido (dono, 26/12, com print do diálogo de vida no painel do Mestre): "quero que aqui apareça um corpozinho para eu selecionar a parte do corpo. Se ele tem 100 de vida e tomou 100 de dano, ele perdeu o braço, ele perde só a vida correspondente àquele membro. E também precisa de algo que cure no total ou dê dano no total, tipo o cara foi incinerado, ou ganhou uma maldição".
Muda regra: hoje `FichaVidaService` tira o golpe inteiro da vida e soma o golpe inteiro no membro.
1. **Golpe num membro:** desconta, da vida e do membro, no máximo o que resta naquele membro. Vida 100, braço 10%: golpe de 100 tira 10 e o braço é perdido. A resposta diz: "Braço direito perdido. 10 dos 100 entraram."
2. **Membro já perdido:** o golpe não entra, e a tela diz isso e oferece Corpo todo.
3. **Cura num membro:** devolve à vida e ao membro o mesmo tanto, até o que o membro tinha perdido.
4. **Corpo todo:** dano ou cura só na vida total, sem limite de membro (fogo, queda, veneno). É a escolha inicial, no lugar de "Nenhum lugar".
5. Dois atalhos com confirmação: "Curar tudo" (vida e membros; é o RESTAURAR que já existe, conferir o que mais ele mexe) e "Zerar a vida".
6. **Maldição** que baixa a vida máxima já existe como ajuste da ficha: atalho para lá.
7. Regra do jogo: "O dano que passa do membro": se perde (padrão, também nos jogos que já existem, é o pedido) ou continua na vida.
8. Desfazer devolve exatamente o que entrou. Golpes antigos já gravados se desfazem como foram feitos. Fila sem internet: a conta do aparelho igual à do servidor, com casos em `casos-calculo.json`.
9. **O corpo:** silhueta de frente, partes tocáveis (44 px), com nome, vida restante e cor por gravidade, sem depender só da cor; perdida fica riscada. Parte escolhida destacada; a mesma escolha existe em botões, para teclado e leitor de tela.
10. Membros são configuráveis: cada um ganha "Onde fica no corpo" (cabeça, tronco, braços, pernas, mãos, pés, ou fora do desenho), adivinhado pelo nome e editável. Sangue, asas e cauda ficam como botões ao lado.
11. Vale no painel do Mestre, na aba Sessão do jogador e em NPC e companheiro. Dano por membro desligado: só Corpo todo, sem desenho.
Desenho por Opus antes de construir. Conferir com `docs/glossario/03-termos-dominio.md` ("cada membro tem uma porcentagem da vida total").

## FICHA BE-116 / FE-188 · Transferir item
Pedido (dono, 26/12): "tem transferência de itens"; "se o item é de um npc, ele deveria poder ser transferível para outro npc".
1. "Passar para..." no item, com a lista de fichas do jogo (personagem, companheiro, NPC). Lista com busca.
2. Jogador passa o que é dele para personagem ou companheiro do jogo, direto, sem aprovação. Mestre passa de qualquer ficha para qualquer ficha: personagem para NPC, NPC para personagem, NPC para NPC.
3. Jogador não vê na lista NPC que o Mestre não revelou.
4. Parte da quantidade (3 de 10). O item vai com desgaste, notas, raridade e efeitos próprios, e chega desequipado; as duas fichas recalculam.
5. Item que quem recebe não pode usar chega mesmo assim, e a ficha diz o motivo, como hoje.
6. Registro nos dois lados: quem passou, o quê, quando. As duas telas atualizam na hora. Dois pedidos ao mesmo tempo não duplicam o item.
7. Desligável nas Regras do jogo.

## FICHA BE-117 / FE-189 · Item que dá vantagem e condição enquanto equipado
Pedido (dono, 26/12): "um item pode dar uma vantagem apenas com ele equipado, dar buff debuff, bônus e etc. além de vantagem só para aquele item".
Já existe: atributo, aptidão, bônus, vida, essência (positivo ou negativo), fórmula e dado próprio; efeito próprio só naquele exemplar.
1. Efeito novo "Dá vantagem": escolhe a vantagem na lista e o nível. Equipado, a ficha tem a vantagem com todos os efeitos dela; desequipado, removido, transferido ou quebrado, some. Não gasta nem devolve pontos.
2. Quem já tem a vantagem: vale o maior nível, não soma. Ao tirar o item, volta ao nível comprado.
3. Na aba Vantagens aparece com "Pelo item: <nome>", sem comprar nível nem remover por ali.
4. Vantagem exclusiva de item: marca no cadastro da vantagem. Não aparece para comprar na criação nem na ficha; só chega por item (ou pelo Mestre).
5. Efeito novo "Dá condição" (bom ou ruim), com as condições já cadastradas: entra ao equipar, sai ao desequipar. Não mexe na mesma condição posta à mão pelo Mestre.
6. Vantagem vinda de item conta como pré-requisito? Padrão: não, para tirar o item não deixar outra vantagem irregular. Perguntar ao Mestre.
7. Os dois valem no catálogo e no exemplar; exportar, importar e duplicar levam.

8. Efeito novo "Dá habilidade" (dono, 26/12: "itens podem dar TUDO [...] além de poder ter uma habilidade"): escolhe na lista de habilidades do jogo. Equipado, aparece na aba Habilidades com "Pelo item: <nome>", com custo de essência e dano como as outras; sai ao desequipar. Não se edita nem se remove por ali.
9. Habilidade só daquele item: criada no próprio cadastro do item, sem entrar na lista geral de habilidades.
10. Um item leva quantos efeitos quiser, de tipos misturados. No detalhe do item, tudo o que ele dá aparece junto e em frases.

## FICHA FE-190 · Cadastro sem seção travada
Vantagens (efeitos e pré-requisitos), Classes, Raças e imagem do item só abrem depois de salvar. Abrir desde o início, como o item (FE-187).

## BE-118 / FE-191 · Buscar em todas as anotações do jogo (pronto para construir)
Pedido (Mestre da mesa, pelo dono, 26/12): "busca global em todas anotações de todos NPCs. Por exemplo, tal NPC enterrou alguém e o local está na anotação, mas ele esqueceu qual NPC é, e quer buscar".
Não mudar: quem vê o quê hoje. O Mestre já lê toda anotação de toda ficha do jogo; a busca não dá acesso novo a ninguém. Jogador não tem esta busca.

### Contrato
`GET /api/v1/jogos/{jogoId}/anotacoes/busca?texto=&tipo=TODOS|NPC|PERSONAGEM|COMPANHEIRO`, só o Mestre do jogo.
- `texto` de 2 a 100 letras; fora disso, 400 com mensagem. Várias palavras: todas têm de aparecer, em qualquer ordem, somando nome da ficha, título e texto.
- Sem diferença de maiúscula nem de acento ("cemiterio" acha "Cemitério").
- Procura em título e texto das anotações e na descrição da ficha. Ficha, anotação e jogo excluídos ficam fora.
- Resposta: `{ total, resultados: [{ fichaId, fichaNome, tipoFicha, anotacaoId (nulo quando é a descrição), titulo, trecho, pasta, atualizadaEm }] }`, no máximo 50, mais recentes primeiro. `trecho`: até 160 letras em volta do primeiro achado, sem marcação de Markdown.

### BE-118
Comparar sem acento no Java (o PostgreSQL daqui não tem `unaccent`), lendo só os campos usados, sem uma ida ao banco por ficha. O texto procurado não vai para o log. Testes: acento e maiúscula; palavras separadas; descrição; filtro por tipo; jogador, Mestre de outro jogo e Mestre banido recebem 403; excluídos fora.

### FE-191
Item "Buscar anotações" no menu do Mestre, abaixo de NPCs, e um atalho na lista de NPCs. Tela com campo de busca em foco e filtro Todos / NPCs / Personagens / Companheiros, começando em NPCs. Procura ao parar de digitar; a resposta velha não sobrepõe a nova. Cada resultado: nome da ficha, título, trecho com o achado destacado (sem `innerHTML`), pasta e data. Tocar abre a ficha na aba Anotações com aquela anotação à vista; Voltar retorna à busca como estava. Vazio, erro e "mostrando 50 de N" ditos em uma frase. Padrão do PADROES-UI, ajuda inclusa; 390 px, alvos de 44 px.
