# Lote 11 · Itens que passam de mão e que dão vantagem
Começa quando o lote 10 estiver no ar. Fichas; o Analista confirma no código e escreve os pacotes.

## FICHA BE-122 / FE-195 · Criação livre, Finalizar e progressão das vantagens (PRIMEIRO)
Ver `BE-122.md` e `FE-195-PEDIDO.md`. Em construção antes do resto do lote.

## FICHA BE-119 / FE-192 · Dano por parte do corpo, com o corpo desenhado (segundo da fila)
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

## FICHA BE-120 / FE-193 · NPC em cena e grupos de NPC (logo depois do BE-119)
Pedido (dono, 26/12): "não preciso que TODOS NPCs apareçam ali no resumo do Mestre, tem que ser só quais ele quer. E preciso de uma forma de agrupar NPCs: num conflito da mesa contra 5 grupos de 3 disputando algo, para não se perder eles devem estar agrupados e fáceis de acessar."
1. O painel do Mestre mostra só os NPCs **em cena**. Pôr e tirar de cena no painel (busca, vários de uma vez), na lista de NPCs e na ficha. Tirar de cena não apaga nem muda a ficha.
2. Jogos que já existem: a cena começa vazia, com aviso e o botão "Escolher NPCs". Nada some da lista de NPCs.
3. **Grupo**: nome, cor e NPCs. Um NPC pode estar em mais de um grupo. Grupo inteiro entra e sai de cena num toque. Separado das tags, que continuam servindo para busca.
4. No painel, cada grupo é uma faixa que abre e fecha, com quantos estão de pé e a vida somada; atalhos para pular entre grupos, no celular também. NPC em dois grupos em cena aparece nos dois, com a mesma vida.
5. Marcar o grupo inteiro para dano, cura, condição ou XP, reaproveitando a seleção que já existe.
6. Só o Mestre vê grupos e cena. Apagar grupo não apaga NPC.

## FICHA BE-121 / FE-194 · Conflito entre grupos fora da mesa (depois do BE-120)
Pedido (dono, 26/12): "fora da visão da mesa, pode ter 2 grupos se enfrentando, seria interessante botar eles em conflito e ter o resultado daquela luta, considerando as fichas deles e os dados. Lembrando que 1 é erro fatal e 20 é super sucesso."
1. O Mestre escolhe dois grupos (ou monta os lados na hora), vê a prévia dos lados e aperta Lutar.
2. A conta roda no servidor, com d20 por ação; 1 natural é erro fatal, 20 natural é super sucesso. Usa os valores já calculados da ficha.
3. Resultado: quem venceu, quem caiu, vida que sobrou em cada um, rodadas e o relato golpe a golpe (recolhido).
4. **Nada muda nas fichas sozinho** (regra do dono: dado do aplicativo não muda ficha). Botões: "Aplicar nas fichas" (com desfazer), "Rolar de novo", "Descartar".
5. Limite de rodadas; sem vencedor até lá, termina em empate. Regras do conflito editáveis e desligáveis pelo Mestre.
6. Os bônus são configuráveis: o Mestre aponta quais servem de iniciativa, ataque, defesa e redução. Jogo padrão vem preenchido (INI, BBA/BBM, maior entre BLO/REF/ESQ, DEF). Bônus apagado: a tela pede outro, não assume zero.
7. A luta usa vida total, sem parte do corpo, na primeira versão. Habilidades entram depois.
**Regras (dono, 26/12: "é tudo do sistema, você decide, porque ele só vai ver o resultado"). O Mestre só escolhe os lados e aperta Lutar; nada a preencher.**
- Ordem: d20 + Iniciativa, uma vez por luta. Alvo: sorteado entre os inimigos de pé.
- Acerto: d20 + ataque contra d20 + defesa; empate é de quem defende. Ataque: o maior entre B.B.A e B.B.M. Defesa: o maior entre Bloqueio e Reflexo.
- Dano: dado da arma equipada (lido de `propriedades`; sem arma ou sem dado legível, 1D3) + a diferença entre as duas somas, menos a redução do alvo (ímpeto do Vigor no físico, da Sabedoria no mágico). Acertou, tira no mínimo 1. A diferença entra porque só o dado não acompanha a vida em nível alto.
- 20 no ataque: acerta sempre, dano todo em dobro. 20 na defesa contra ataque comum: defende sempre.
- 1 em qualquer lado: quem tirou toma três vezes o dano do adversário naquele lance (dado dele + diferença, sem sinal). 1 dos dois lados: os dois tomam.
- Vida 0: caído, fora da luta (não "morto"). Usa a vida atual; quem já está caído não entra.
- O lado vence com qualquer número de pé, inclusive um só; o resultado destaca os sobreviventes e a vida de cada um. Os últimos dos dois lados caindo no mesmo lance: ninguém sobrou, empate.
- Acaba quando um lado cai, ou em 100 rodadas: ganha quem tem maior parte da vida; igual, empate.
- Limites da primeira versão, ditos na tela: não usa habilidade, essência, condição nem parte do corpo.
- Antes de fechar: simular 1.000 lutas entre grupos iguais (perto de 50% para cada lado) e entre níveis 5, 15 e 35, conferindo que terminam em 3 a 15 rodadas; ajustar a conta com o Orquestrador se não.
- **Histórico (dono, 26/12: "vai ter um histórico desse conflito? Isso tem que ser pela parte do servidor, o Mestre vê só o histórico e o resultado").** A luta inteira roda no servidor, com o sorteio dele; a tela manda só os dois lados e recebe o resultado pronto. Toda luta fica gravada: data, lados, vencedor, rodadas, quem caiu, vida antes e depois de cada um e o relato golpe a golpe com os dados. Guarda nome e números do momento, para continuar legível se o NPC mudar ou sair. Marca se foi aplicada nas fichas, por quem, e se foi desfeita. "Rolar de novo" cria outra luta e a anterior continua no histórico.
- Tela Conflitos: lista do mais novo ao mais antigo, com busca por grupo ou NPC, detalhar e ajuda (PADROES-UI); o relato vem só ao abrir a luta, em páginas. Só o Mestre do jogo lê (403 para jogador, inclusive pela conexão de IA). Apagar uma luta do histórico é do Mestre, com confirmação, e não mexe nas fichas.
- Relato em um JSON por luta (teto 100 rodadas), fora da lista; entra no jogo que é excluído e não vai na exportação de configuração.
- O item 5 e o 6 acima valem como regra avançada nas Regras do jogo, já preenchida; nunca pedida antes da luta.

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

## FICHA BE-123 · Custo por nível e textos padrão das vantagens
A) **Decisão do dono pendente:** jogo novo nasce cobrando cada nível (POR_NIVEL)? Hoje nasce em TOTAL e 32 vantagens de custo fixo saem de graça do nível 2 em diante. Jogos atuais não mudam sozinhos: aviso ao Mestre com botão.
B) Corrigir no padrão (só jogo novo), depois de confirmar cada um no texto do Mestre:

### Errado nos textos e efeitos padrão (servidor, sem pacote)
Tudo em `DefaultVantagensProvider.java`. Mudar aqui só vale para jogo novo.
- **"1 dado por nível"** (`:416, :419, :431, :578`): o efeito é um dado só, que sobe de tipo.
- **Bônus de situação que soma sempre:** Armas Improvisadas (`:265`), Combate Alado (`:301-303`) e Armas Naturais (`:332-333`) entram no B.B.A de qualquer ataque.
- **Combate Alado** (`:649-651`): vai até o nível 3, mas é Insólitus, e a tela não deixa subir Insólitus. Fica no 1.
- **Limite diferente do texto:** Herança tem 1 nível e descreve 5 (`:537-539`); Riqueza 3 e descreve 10 (`:540-542`); Vínculo 3 e descreve 10 (`:552-554`); Capangas 5 e descreve 10 (`:555-557`).
- **Capangas:** o efeito diz "+1 por nível", a tabela dá 5 no nível 4 e 8 no 5.
- **Concentração** (`:219, :519`): fala em "Animus"; a ficha chama de Essência.
- **"Requer Vigor 3+", "Raciocínio 5+"** e parecidos (`:436-529`): só texto; não estão cadastrados como requisito, e o servidor deixa comprar.

## FICHA FE-197 · Sobras do QA do lote 10 (Vigia, 26/12)
1. "Usar na habilidade" (Badalares) copia a **contramedida** para o texto que o jogador lê. Não copiar; o Mestre a consulta no cadastro.
2. Busca de Badalares exige acento (ryusei não acha Ryūsei): ignorar acento, como nas outras.
3. Já renasceu antes: dizer que "Outros" já inclui raça, itens e efeitos.
4. Anotação aberta pela busca: voltar do navegador precisa de dois toques.
5. 390: campo "Atributo" dos pontos para Outros cortado. 1440: botão ao lado de Vida e Essência cortado.
6. Aviso de subida de nível mostra "24 → 24": só o que mudou.
7. Botão "Trazer os Badalares prontos" abaixo do título.
8. Exportar e importar configuração do jogo não tem botão em nenhuma tela (só a rota). Pôr em Jogos ou Configurações; é o caminho de levar vantagens novas a um jogo existente.
9. Conferir se "Renascimento e ascensão" some do menu depois de renascer.
10. Ao subir desvantagem de classe ou raça, a confirmação da gaveta diz "Devolve mais N pontos", e não devolve (fazer sobre `feat/fe-criacao-livre`, na junção).

## FICHA BE-125 / FE-198 · Itens prontos com bônus e efeito especial por raridade
Pedido (dono, 26/12): "já configura esses bônus nos itens também. esses de atributo ou efeito especial, só de incomum pra cima, pode fazer algo que caracterize melhor os efeitos e as raridades".
Hoje (`itens-padrao.json`, 150): Comum 101, Incomum 21, Raro 14, Muito Raro 7, Épico 4, Lendário 3. Só 3 itens dão atributo; não há efeito especial com nome.
1. **Comum:** nunca dá atributo nem efeito especial. Fica só o básico da peça (dado, Defesa da armadura, aptidão de ferramenta).
2. **De Incomum para cima, cada raridade tem uma cara**, igual em todos os itens e escrita na descrição da raridade:
   - Incomum: um bônus pequeno (atributo ou outro).
   - Raro: bônus de atributo e um efeito especial simples.
   - Muito Raro: dois bônus e um efeito especial mais forte.
   - Épico: bônus altos, efeito especial forte e um preço (algo negativo ou uma exigência).
   - Lendário: vários bônus, um poder único que muda a luta, e história.
   Fixar a faixa de cada bônus por raridade e nível mínimo, conferindo contra os atributos típicos do nível. Item mágico segue a regra "magia mais forte": cajado e foco ajudam B.B.M e essência.
3. **Efeito especial:** nome próprio e uma frase com número, como "Fio Faminto: ao derrubar um inimigo, recupera 1d6 de vida". Tem de caber no que o item é. Onde o sistema já calcula, vira efeito de verdade (atributo, bônus, vida, essência, aptidão, dado); o resto fica escrito para a mesa, com indicação se depois vira vantagem, condição ou habilidade (BE-117).
4. **Consumível** (poção, munição): o especial é o que ele faz ao usar; sem bônus de atributo permanente.
5. **Mais itens** nas raridades altas, para nenhuma classe ficar sem: arma, armadura ou foco, e acessório por classe em Raro, Muito Raro e Épico. Nome e texto próprios, sem copiar livro. Preço na faixa da raridade.
6. **Jogo novo** nasce assim. **Jogo que já existe:** ação do Mestre "Atualizar itens prontos", com prévia do que muda. Só mexe em item pronto que ele não alterou; nunca muda preço nem item criado por ele; item já na ficha do personagem recalcula. Nada muda sozinho.
7. **Tela:** no catálogo e no detalhe, o efeito especial aparece destacado com o nome, e a cor da raridade continua legível no claro e no escuro.


## FICHA FE-199 · Glória à vista na ficha
Pedido (dono, 26/12): "e a glória? ficou feito? não vi na ficha".
Hoje: `ficha-ajustes` no fim da aba Resumo; o cartão só existe com `mostrarGloria()` (depois da primeira anotação); "Anotar Glória" fica dentro de "Ajustes do Mestre".
1. No alto da ficha, junto de nível e XP: "Glória 7 de 10" (`resumo.gloria`), também com 0. Jogador e Mestre veem. Companheiro não tem. NPC como a ficha já trata.
2. Some só se o jogo não usa renascimento/ascensão, pela regra que já existe.
3. Tocar abre a lista dos feitos do ciclo (quanto, em que bônus, quando) e, para o Mestre, "Anotar Glória" ali mesmo, reusando o diálogo de `ficha-ajustes`.
4. Ciclo completo: diz "completa", sem depender só de cor. 390 px: não empurra vida e essência para fora da primeira tela.
Só telas; o servidor já entrega tudo.

## FICHA FE-200 · Imprimir a ficha e salvar em PDF
Pedido (dono, 26/12): "criar um pdf ou algo para impressão de ficha, para poder exportar ela já preenchida, deixe ela bonita, no tema que a pessoa usa e funcional e fácil de usar".
1. Botão "Imprimir ou salvar em PDF" nas ações da ficha, para quem pode vê-la inteira: dono, Mestre, NPC e companheiro.
2. Abre uma prévia em folha A4, já preenchida, nas cores e fontes do tema da pessoa. Papel sempre claro: no tema escuro usa o par claro dele. Opção "Economizar tinta" (preto e branco, sem fundos).
3. A mesa usa dado físico: a primeira folha tem o que se consulta jogando (atributos com ímpeto, todos os bônus, vida com partes do corpo, essência, defesa, armas com dado). Vida, essência, munição e dinheiro têm espaço para anotar a lápis.
4. Folhas seguintes: aptidões, vantagens com o efeito, habilidades com custo e texto, itens com peso, títulos, aparência, história e anotações. A pessoa escolhe quais partes entram; a escolha fica guardada no aparelho.
5. Parte desligada no jogo não aparece. Campo vazio não vira buraco. Nada cortado entre folhas; tabela longa repete o cabeçalho; nome e número da folha no rodapé.
6. O jogador não imprime o que não vê na tela (anotação do Mestre, dado escondido).
7. No celular: funciona no iPhone (Safari e aplicativo instalado) e no Android; onde a impressão do sistema não abrir, dizer o que fazer.
8. Sem biblioteca nova, se a impressão do navegador bastar.

### FE-200, acrescentado (dono, 26/12): modelo de ficha vazia
Palavras dele: "quero também com ficha vazia para preencher manualmente"; depois, corrigindo a primeira interpretação: "quero um template de ficha vazia para o usuário preencher do zero".
1. Um **modelo pronto, todo em branco**, igual para todo mundo: não parte de um personagem nem da configuração de um jogo, e não pede escolha nenhuma. Um toque: "Baixar ficha vazia".
2. Mesmo desenho da preenchida, no tema da pessoa, com "Economizar tinta". Só os títulos e rótulos do sistema padrão (os 7 atributos, os bônus padrão, partes do corpo, vida, essência, moedas); todo valor vazio. Sem fórmula e sem texto explicativo.
3. Espaço de verdade para caneta: linhas de 8 mm ou mais; nome, jogador, raça, classe, nível, XP, título, aparência; atributos com total e ímpeto; armas, aptidões (nome e valor em branco), vantagens, habilidades, itens com peso, dinheiro, história e anotações.
4. 4 folhas no máximo, a primeira é a de jogar.
5. Onde: na tela de personagens do jogador e do Mestre, ao lado de criar personagem, e na prévia de impressão.

### FE-200, as duas vazias (dono, 26/12: "mas pode ter essa a mais vazia também")
Ficam as duas, com o mesmo desenho:
- **Ficha vazia** (acima): modelo pronto, todo em branco, um toque.
- **Ficha vazia do jogo:** com os nomes que o jogo cadastrou (atributos, bônus com a fórmula, partes do corpo, aptidões, moedas) e valores em branco; parte desligada não aparece. Fica dentro do jogo, para jogador e Mestre, sem precisar de personagem.
Ordem de construção: preenchida, vazia, vazia do jogo.

## FICHA BE-126 / FE-201 · Três classes exclusivas para cada raça
Pedido (dono, 26/12): "com base nas descrições das raças crie classes e habilidades exclusivas para cada uma delas, quero 3 classes exclusivas para cada com uma progressão clara até o level 35 e todas habilidades até lá. quero bem feito tem a descrição de cada raça então dá para fazer algo exclusivo".
**Conteúdo:** 6 raças (Humano, Karzarcryer, Ikarúz, Hankráz, Atlas, Anakarys) × 3 classes = 18, cada uma com 13 habilidades = 234. Lotes de 2 raças.
1. Nasce da descrição da raça e das vantagens raciais (escamas e fogo; asas e corpo pequeno; planos e piercings; quatro braços; garras e instinto; adaptação e legado). Teste: se a classe servir para outra raça trocando o nome, está errada.
2. As 3 da mesma raça jogam diferente entre si (ataque, proteção ou apoio, truque ou magia) e uma delas vai contra o óbvio da raça. Nenhuma repete as 12 comuns.
3. Cada classe completa como as 12: descrição, bônus por nível, aptidões, pontos por nível, vantagens iniciais, equipamento inicial, na mesma força total das comuns.
4. Habilidades no molde de `habilidades-por-classe.json`: 3 linhas de 4 degraus (níveis 1/8/17/26, 3/11/20/29, 5/14/23/32) e final no 35. Magia mais forte que arma, de grande porte com preparo. Cada linha tem uma ideia que cresce, e a final junta as três.
5. Mais fortes que as comuns? Não: diferentes. Mesmo custo e mesmos tetos.
**Sistema:** a classe ganha "Só para as raças" (vazio = todas). A regra de hoje é o contrário (a raça lista as classes que pode) e, vazia, libera tudo: uma classe de Atlas ficaria aberta a todos. Criação: as exclusivas da raça aparecem primeiro, com destaque; as de outras raças não aparecem. Mestre pode liberar. Jogo novo nasce com as 30 classes; jogo existente ganha por ação do Mestre, com prévia.

## FICHA BE-127 · Conteúdo novo entra sozinho nos jogos existentes
Pedido (dono, 26/12): "e já pode subir nos jogos existentes essas habilidades e classes".
1. Ao subir o servidor, cada jogo que ainda não recebeu ganha as habilidades prontas das classes dele (`padraoQueFalta`). Uma vez só por jogo e por conteúdo: fica marcado no jogo (coluna opcional), para o que o Mestre apagar depois não voltar.
2. Só acrescenta. Nada do que existe muda; nome igual fica o do jogo. Nenhuma ficha ganha habilidade nem muda número.
3. Um jogo por transação; falha em um não derruba o servidor nem os outros, fica no log e tenta na próxima subida. Soma a versão das regras do jogo.
4. Jogo novo já nasce marcado. Reiniciar não repete. Servidor subindo duas vezes ao mesmo tempo não duplica.
5. O mesmo caminho serve depois às classes por raça (BE-126), com marca própria.
Fora daqui: "Atualizar itens prontos" (BE-125) continua por botão, porque muda item que já existe.

### BE-126, direção do dono (26/12) — vale sobre o texto acima
Palavras dele: "quero bem descrito cada uma delas, faz uma raca por vez, direitinho tudo bonitinho, umas classes que são perfeitas contras as outras e counter de outras. isso para dar histórias para as racas, tipo atlas especializados em magias de nuvem para abater ikarus. e um detalhe importante, os atlas vem da referencia do ATLAS tita da mitologia, eles são baseados nos titas mesmo. e na história e lendas, os ikarus são aliados dos 12 deuses, mas se afastaram."
1. **Uma raça por vez**, não duas: uma entrega por raça. Ordem: Atlas, Ikarúz, Karzarcryer, Hankráz, Anakarys, Humano.
2. **Antes da primeira, o mapa das rivalidades** (1 página): as 6 raças, quem é forte contra quem e por quê na história, com as 18 classes em uma linha. Toda classe tem ao menos uma presa e um algoz; nenhuma raça ganha de todas. O mapa pode ser ajustado conforme as raças saem.
3. **Lendas dadas pelo dono:** os Atlas descendem dos titãs (o Atlas que sustenta o céu). Os Ikarúz foram aliados dos 12 deuses e se afastaram. Exemplo dele: classe de Atlas com magia de nuvem para derrubar Ikarúz. O que mais for criado (por que se afastaram, etc.) é proposta: marque "proposta" na entrega, para o dono e o Mestre decidirem, e não contradiga a descrição atual das raças.
4. **Vantagem na mecânica, não só no texto.** O contraponto funciona pelo que o alvo faz (voar, usar fogo, sumir entre planos, lutar com vários braços, depender de garra ou faro), nunca por "+dano contra a raça X": assim serve contra qualquer inimigo parecido e não estraga a mesa. É vantagem, não vitória automática: o alvo sempre tem uma saída (teste, alcance, tempo).
5. **Bem descrito:** cada classe com história (quem são, de onde vieram, o que os outros contam deles), como joga, ponto forte, ponto fraco, "forte contra" e "cuidado com". Cada habilidade com efeito claro e uma frase com sabor. O texto que o jogador lê cabe no limite do campo de descrição.

### BE-126, Punho Titânico (dono, 26/12)
Palavras dele: "tanto que uma das habilidades finais dos atlas é o que se chama PUNHO TITANICO que só os level 35 e com sangue real tem acesso".
1. **Punho Titânico** é a habilidade final (nível 35) de uma das classes de Atlas, e só aprende quem tem **Sangue Real**.
2. **Sangue Real** é um Insólitus, só o Mestre concede (já existe esse tipo: sem custo, revogável). Quem não tem vê a habilidade com cadeado e o motivo: "Pede Sangue Real. Só o Mestre concede."
3. Sistema: a habilidade do cadastro ganha "Exige a vantagem" (opcional, uma vantagem do jogo). O servidor recusa ao jogador sem ela; o Mestre pode entregar assim mesmo. Entra em exportar, importar, duplicar e na carga dos jogos existentes. Perder a vantagem não apaga a habilidade: ela aparece bloqueada.
4. Sem Sangue Real, a classe não fica sem final: há outra habilidade de nível 35 para todos, e o Punho Titânico é uma a mais, mais forte. Se couber na história, outras raças podem ter o seu legado raro, no máximo um por raça; marque como proposta.

### BE-126, Hankráz e Ikarúz (dono, 26/12)
Palavras dele: "e os hankráz são os irmãos do "mau" o primordial do ikaru e dos hankrz eram irmãos e tomaram caminhos diferentes".
- O primordial dos Ikarúz e o primordial dos Hankráz eram **irmãos** e tomaram caminhos diferentes. Os Hankráz são vistos como os irmãos "do mau", entre aspas do dono: é a fama deles, não uma regra de que todo Hankráz é mau.
- É a rivalidade mais íntima do mapa: as classes das duas raças se espelham (mesma origem, uso oposto) e cada uma sabe ferir a outra. Uma classe de cada lado pode lembrar que já foram uma família só.
- O nome dos primordiais e o motivo da separação o dono não deu: proponha e marque "proposta".

### BE-126, Sangue Real (dono, 26/12) — completa o "Punho Titânico"
Palavras dele: "esse insólitus de sangue real vem com uma classe, habilidades e mais pontos de atributo. é um insolitus realmente "roubado"".
1. Conceder Sangue Real a um Atlas dá, de uma vez: uma **classe própria** do sangue real, as **habilidades** dela (13, até o 35, terminando no Punho Titânico) e **pontos de atributo a mais** para distribuir.
2. Leitura do Maestro, a confirmar com o dono: a classe do sangue real **soma** à classe que o personagem já tem (não troca) e é uma quarta classe, além das 3 dos Atlas. Por isso o final comum das outras 3 continua existindo.
3. É forte de propósito: pode passar dos tetos das classes comuns. Mostre quanto passa (dano, bônus e pontos nos níveis 1, 17 e 35, contra um Atlas sem o sangue), para o Mestre saber o que está dando. Quantidade de pontos: proposta sua, editável pelo Mestre.
4. Sistema: um Insólitus passa a poder dar "classe extra" e "pontos de atributo", configurável pelo Mestre em qualquer Insólitus, não só neste. Ao conceder, avisar tudo o que vem junto; ao revogar, dizer o que sai, e o que já foi distribuído fica para o Mestre acertar, sem número negativo. Veja o que o modelo de ficha e os efeitos de vantagem já suportam e separe esta parte num pacote próprio (BE-128 / FE-202), para não atrasar as classes.

### BE-126, Sangue Real sai desta rodada (dono, 26/12) — vale sobre as duas seções anteriores do Sangue Real
Palavras dele: "seria uma classe a mais. como terá de mexer, vamos fazer isso em uma rodada diferente criando o sangue real para cada uma das racas".
- **Rodada atual (BE-126 / FE-201):** só as 3 classes por raça, 18 no total, com final de nível 35 aberto a todos. Sem Sangue Real, sem Punho Titânico, sem "Exige a vantagem". As lendas podem citar as linhagens reais, como gancho.
- **Rodada seguinte (BE-128 / FE-202):** Sangue Real **para cada uma das 6 raças**. Confirmado: a classe é **a mais**, soma à que o personagem tem. Cada um dá classe própria, 13 habilidades e pontos de atributo; só o Mestre concede. O dos Atlas termina no Punho Titânico. Conteúdo: 6 classes e 78 habilidades. Ficha própria quando a rodada atual fechar.
