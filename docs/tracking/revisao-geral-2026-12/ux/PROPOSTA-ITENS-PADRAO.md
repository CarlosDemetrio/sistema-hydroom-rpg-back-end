# Proposta: itens padrão e kits de aventureiro

Mascate, 25/12/2026. Ficha: `fichas/ITENS-PADRAO.md`. Aguarda o ok do dono na lista e nos preços; nada foi construído.

**Em resumo:** 150 itens no lugar dos 40 atuais, preços em pratas com âncoras claras, 13 kits que se abrem em peças soltas na mochila e um ícone por item, com cerca de 260 kB no total. Vale para jogos novos. Num jogo que já existe, só entra o que o Mestre pedir.

## 1. O que está errado hoje

| Problema | Onde aparece |
|---|---|
| **Nada pode custar menos de 1 ouro.** O preço é um número inteiro na moeda marcada, que é o Ouro. | Vinte flechas e uma lança custam o mesmo: 1 ouro, ou 100 pratas. |
| **Preços sem proporção.** | O mesmo +1 em B.B.A custa 500 ouros; a Meia Placa, 750; a Adaga, 2. Não há renda nem refeição para comparar. |
| **Itens sem efeito.** | As três poções não têm efeito nem dado cadastrado. O texto promete "recupera 5", mas "Usar" só baixa a quantidade. As armas comuns também não mostram dado de dano. |
| **Peso alto demais.** | Guerreiro: Couro Batido 11,3 + Espada Longa 1,36 + Escudo 2,72 + Kit 12 = **27,38 kg**. Com Força 2, o limite é 16 kg, e acima de 150% ele perde 5 de Agilidade. |
| **Kit que não se gasta.** | O Kit de Aventureiro é um item único de 12 kg: não dá para comer uma ração. |
| **Raridade incoerente.** | A Placa Completa é Rara com Defesa +6, e a faixa do Raro vai até +2. |
| **Falta por classe.** | Monge sem arma de punho, Feiticeiro sem varinha, Necromante sem foice, Sacerdote sem símbolo sagrado, Negociante sem balança. Existe virote, mas não existe besta. |
| **Texto e nomes.** | Nenhum item tem descrição. "Elvenkind" e "Bullseye" são nomes do SRD em inglês; saem. |

## 2. Escala de preços

A moeda não muda: 100 bronzes = 1 prata, 100 pratas = 1 ouro, 1000 ouros = 1 joia. O que muda, **só em jogo novo**, é a moeda do preço do catálogo: de Ouro para **Prata**. A tela mostra o valor já dividido, como "12 ouros e 50 pratas".

| Âncora | Preço | Em dias de trabalho |
|---|---:|---:|
| Dia de trabalho comum | 10 pratas | 1 |
| Refeição simples de taverna (referência, fora do catálogo) | 2 pratas | 1/5 |
| Ração de um dia | 3 pratas | 1/3 |
| Adaga | 60 pratas | 6 |
| Espada Longa | 5 ouros | 50 |
| Couro Batido | 7 ouros | 70 |
| Cota de Malha | 50 ouros | 500 |
| Placa Completa | 120 ouros | 1.200 |
| Mágico incomum | 80 a 110 ouros | 2 a 3 anos |
| Mágico raro | 400 a 850 ouros | fortuna de família |
| Mágico muito raro | 3,6 a 4,5 joias | preço de um castelo |
| Mágico épico | 15 a 20 joias | tesouro de reino |
| Mágico lendário | 100 a 125 joias | não se compra; o preço é só referência |

**Preço de item mágico** = peça comum equivalente + pontos do encanto × valor do ponto: 20 ouros no Incomum, 80 no Raro, 300 no Muito Raro, 1 joia no Épico, 5 joias no Lendário. O Mestre pode usar a mesma conta nos itens dele.

## 3. Como o equilíbrio foi feito

O personagem ganha **3 pontos de atributo por nível**. A conta mede cada bônus de item em pontos de atributo:

| Bônus | Fórmula do jogo | Vale |
|---|---|---:|
| B.B.A ou B.B.M +1 | soma de dois atributos ÷ 3 | 3 |
| Defesa, Esquiva ou Iniciativa +1 | atributo ÷ 5 | 5 |
| Bloqueio, Reflexo, Percepção ou Raciocínio +1 | atributo ÷ 3 | 3 |
| Essência +1 | (Vigor + Sabedoria) ÷ 2 | 2 |
| Vida, atributo ou aptidão +1 | direto | 1 |
| Dado extra | critério meu, pois não muda número da ficha | 1D3 ou 1D4 = 1; 1D6 = 2; 1D8 ou 1D10 = 3; 2D8 = 5 |

Cada raridade tem um teto: Incomum 5, Raro 10, Muito Raro 15, Épico 20, Lendário 25. O encanto também respeita a faixa por bônus que o jogo já cadastra em cada raridade (+1, +2, +3, +4 e +5).

### Conta dos mais fortes

| Item | Conta | Pontos | Teto |
|---|---|---:|---:|
| Ceifadora Pálida (Muito Raro) | B.B.A +2 × 3 = 6 + B.B.M +2 × 3 = 6 + 1D4 = 1 | 13 | 15 |
| Fúria do Vulcão (Muito Raro) | B.B.A +3 × 3 = 9 + 1D8 = 3 | 12 | 15 |
| Varinha do Relâmpago Preso (Muito Raro) | B.B.M +3 × 3 = 9 + 1D8 = 3 | 12 | 15 |
| Cetro da Aurora (Muito Raro) | B.B.M +2 × 3 = 6 + Defesa +1 × 5 = 5 + Vida +4 = 4 | 15 | 15 |
| Égide do Leão (Muito Raro) | Bloqueio +3 × 3 = 9 + Defesa +1 × 5 = 5 | 14 | 15 |
| Manto da Noite Funda (Muito Raro) | Esquiva +2 × 5 = 10 + Furtividade +5 = 5 | 15 | 15 |
| Selo do Grande Mercador (Muito Raro) | Raciocínio +2 × 3 = 6 + Percepção +2 × 3 = 6 + Diplomacia +3 = 3 | 15 | 15 |
| Juramento de Ferro (Épico) | Defesa +3 × 5 = 15 + Vida +5 = 5 | 20 | 20 |
| Arco da Última Estrela (Épico) | B.B.A +4 × 3 = 12 + 1D10 = 3 | 15 | 20 |
| Punhos da Montanha (Épico) | B.B.A +3 × 3 = 9 + Reflexo +1 × 3 = 3 + 1D10 = 3 | 15 | 20 |
| Coração da Tempestade (Épico) | B.B.M +3 × 3 = 9 + Essência +3 × 2 = 6 + Iniciativa +1 × 5 = 5 | 20 | 20 |
| Alvorada, a Espada Sem Dono (Lendário) | B.B.A +5 × 3 = 15 + 2D8 = 5 | 20 | 25 |
| Cajado da Primeira Palavra (Lendário) | B.B.M +5 × 3 = 15 + Essência +5 × 2 = 10 | 25 | 25 |
| Passo Entre Mundos (Lendário) | Esquiva +4 × 5 = 20 + Agilidade +5 = 5 | 25 | 25 |


**Exemplo no nível 20.** São 60 pontos. Um Guerreiro com Força 20, Agilidade 20 e Vigor 20 tem B.B.A 13 e Defesa 4. Com o Juramento de Ferro, a Defesa vai a 13, igual ao ataque de um rival parecido. Protege muito, mas não o torna intocável.

**Pior caso, somando o melhor de cada lugar do corpo** (uma arma, um escudo, uma armadura, um elmo, uma capa, botas, um anel, um amuleto e um foco): Defesa +14, B.B.M +11, Bloqueio +8, Esquiva +7, B.B.A +5. Tudo abaixo do limite de **20 de bônus de equipamento** das regras originais. **O sistema não aplica esse limite nem conta quantas peças estão equipadas**: dois anéis iguais somam duas vezes. Ver a pergunta 4.

**Armas começam baixas de propósito**, entre 1D3 e 1D10: no nível 1, o personagem tem de 1 a 4 de vida, sem contar equipamento.

### Como ler as tabelas

- **O sistema calcula:** entra na ficha com o item equipado e inteiro. Item comum pode ter bônus negativo, como Furtividade −3 na Placa.
- **O sistema só mostra:** o dado de arma ou de item equipado aparece na aba Sessão para rolar, sem mudar vida nem essência. O dado de poção, flecha e outros consumíveis aparece no detalhe do item.
- **Consumível:** "Usar" baixa 1 da quantidade. A cura é somada à mão, e a descrição avisa isso.
- **"exige Força N":** o sistema não deixa equipar sem o atributo.

## 4. Catálogo (150 itens)

101 comuns, 21 incomuns, 14 raros, 7 muito raros, 4 épicos e 3 lendários. A raridade "Único" fica vazia, para o Mestre. Os itens usam 32 tipos: os 20 atuais e 12 novos (Martelo Grande, Arma de Haste, Arma de Punho, Besta, Arma de Arremesso, Elmo, Botas, Luvas, Capa, Foco, Ferramenta e Provisão).

### Armas de perto (21)

| Item | Tipo | Raridade · nível | Peso (kg) | Preço | Dur. | O sistema calcula | O sistema só mostra (dado e texto) | Descrição | Para quem |
|---|---|---|---:|---|---:|---|---|---|---|
| **Adaga** | Adaga | Comum · 1 | 0,4 | 60 pratas | 20 | — | 1D4 de perfuração. Cabe na bota ou na manga. | Lâmina curta de dois gumes, a primeira arma de quase todo mundo e a última de muita gente. | Assassino, Ladrão, Mago |
| **Punhal de Misericórdia** | Adaga | Comum · 1 | 0,3 | 1 ouro e 20 pratas | 20 | — | 1D4 de perfuração. Passa por frestas de armadura; o Mestre pode ignorar parte da Defesa de um alvo caído ou imobilizado. | Fino como uma agulha de sapateiro. Foi feito para encerrar brigas que já acabaram. | Assassino, Necromante |
| **Espada Curta** | Espada Curta | Comum · 1 | 0,8 | 2 ouros e 50 pratas | 20 | Aparar +1 | 1D4 de corte | Boa em corredor, beco e taverna cheia, onde espada grande só atrapalha. | Ladrão, Arqueiro, Assassino |
| **Espada Longa** | Espada Longa | Comum · 1 | 1,4 | 5 ouros | 20 | — | 1D6 de corte. Com as duas mãos, a mesa pode rolar 1D8 no lugar de 1D6. | O fio é simples e o equilíbrio é bom. Quem carrega uma avisa que sabe usar. | Guerreiro, Fauno |
| **Montante (exige Força 5)** | Espada Dupla | Comum · 2 | 3 | 12 ouros | 20 | — | 1D10 de corte | Quase da altura de quem empunha. Abre espaço no meio de um grupo sem pedir licença. | Guerreiro, Berserker |
| **Machadinha** | Machado de Batalha | Comum · 1 | 0,9 | 90 pratas | 20 | — | 1D4 de corte. Também racha lenha e abre porta fina. | Ferramenta de acampamento que aprendeu a brigar. | Berserker |
| **Machado de Batalha** | Machado de Batalha | Comum · 1 | 1,8 | 4 ouros e 50 pratas | 20 | — | 1D6 de corte. Com as duas mãos, a mesa pode rolar 1D8 no lugar de 1D6. | Cabeça larga, cabo de freixo e nenhuma sutileza. | Berserker, Guerreiro |
| **Machado Grande (exige Força 6)** | Machado Grande | Comum · 2 | 3,2 | 10 ouros | 20 | — | 1D10 de corte | Pede ombro, chão firme e distância dos amigos. | Berserker |
| **Maça** | Martelo de Guerra | Comum · 1 | 1,5 | 3 ouros | 25 | — | 1D6 de contusão | Não precisa de fio nem de pedra de amolar. Amassa tão bem no primeiro dia quanto no centésimo. | Sacerdote, Guerreiro |
| **Mangual** | Martelo de Guerra | Comum · 2 | 2 | 4 ouros e 50 pratas | 20 | — | 1D6 de contusão. A corrente contorna escudos; o Mestre pode dar vantagem contra quem bloqueia. | Uma esfera de ferro com opinião própria. Treine longe dos outros. | Sacerdote, Berserker |
| **Martelo de Guerra** | Martelo de Guerra | Comum · 1 | 2,3 | 5 ouros | 25 | — | 1D6 de contusão. Com as duas mãos, a mesa pode rolar 1D8 no lugar de 1D6. | De um lado achata, do outro perfura. Placa nenhuma gosta dele. | Guerreiro, Sacerdote |
| **Malho (exige Força 6)** | Martelo Grande | Comum · 2 | 4,5 | 9 ouros | 25 | — | 1D10 de contusão. Derruba porta e muro fraco. | Um tronco com cinta de ferro. A ideia é antiga e continua funcionando. | Berserker, Atlas |
| **Porrete** | Martelo de Guerra | Comum · 1 | 1,2 | 5 pratas | 10 | — | 1D3 de contusão | Um galho bom, descascado e lixado. Custa quase nada e resolve muita conversa. | Monge, qualquer um |
| **Lança** | Lança | Comum · 1 | 1,2 | 80 pratas | 15 | — | 1D6 de perfuração. Alcança um passo além da espada. | A arma mais antiga do mundo, e ainda a mais barata para manter o perigo longe. | Monge, Fauno, Guerreiro |
| **Tridente** | Lança | Comum · 1 | 1,8 | 3 ouros | 20 | Natação +1 | 1D6 de perfuração | Prende peixe, rede e braço de espadachim com a mesma facilidade. | Fauno, Guerreiro |
| **Alabarda (exige Força 4)** | Arma de Haste | Comum · 2 | 2,8 | 9 ouros | 20 | Guarda +1 | 1D8 de corte. Acerta um passo além das outras armas e puxa cavaleiro da sela. | Machado, gancho e ponta no mesmo cabo. Quem guarda portão conhece bem. | Guerreiro |
| **Foice de Guerra** | Arma de Haste | Comum · 1 | 2 | 5 ouros | 15 | — | 1D8 de corte | Já cortou trigo. O ferreiro virou a lâmina e o campo ficou para trás. | Necromante, Berserker |
| **Cajado de Madeira** | Cajado | Comum · 1 | 1,2 | 40 pratas | 15 | Aparar +1 | 1D4 de contusão | Serve de bengala, de arma e de lugar para apoiar o queixo enquanto se pensa. | Mago, Monge, Feiticeiro |
| **Faixas de Combate** | Arma de Punho | Comum · 1 | 0,2 | 30 pratas | 10 | Acrobacia +1 | 1D3 de contusão | Tiras de linho grosso para firmar punho e tornozelo. As manchas contam a história do treino. | Monge |
| **Soqueira de Ferro** | Arma de Punho | Comum · 1 | 0,4 | 1 ouro | 25 | — | 1D4 de contusão. Fácil de esconder no bolso. | Quatro anéis de ferro numa peça só. Argumento curto, mas claro. | Monge, Ladrão |
| **Chicote** | Arma de Punho | Comum · 1 | 0,8 | 1 ouro e 50 pratas | 10 | Prestidigitação +1 | 1D3 de corte. Pode agarrar um objeto ou enrolar um tornozelo, com teste. | Couro trançado que fala alto antes de tocar em alguém. | Ladrão, Fauno |

### Armas de longe e munição (12)

| Item | Tipo | Raridade · nível | Peso (kg) | Preço | Dur. | O sistema calcula | O sistema só mostra (dado e texto) | Descrição | Para quem |
|---|---|---|---:|---|---:|---|---|---|---|
| **Arco Curto** | Arco Curto | Comum · 1 | 0,9 | 4 ouros | 15 | — | 1D6 de perfuração | Cabe no mato fechado e em cima de um cavalo. | Arqueiro, Ladrão |
| **Arco Longo (exige Força 4)** | Arco Longo | Comum · 2 | 1,4 | 10 ouros | 15 | Observação +1 | 1D8 de perfuração | Tão alto quanto o arqueiro. A corda canta antes de o alvo ouvir a flecha. | Arqueiro |
| **Besta Leve** | Besta | Comum · 1 | 2,5 | 7 ouros | 20 | — | 1D8 de perfuração. Armar gasta tempo; combine com o Mestre se cabe um tiro por rodada. | Um mês de treino basta, e é por isso que os nobres não gostam dela. | Negociante, Sacerdote |
| **Besta de Mão** | Besta | Comum · 2 | 1 | 12 ouros | 15 | Prestidigitação +1 | 1D4 de perfuração | Cabe sob a capa. Seu dono costuma dizer que é só para defesa. | Assassino, Negociante |
| **Funda** | Arma de Arremesso | Comum · 1 | 0,1 | 10 pratas | 10 | — | 1D3 de contusão. Pedra de rio também serve. | Uma tira de couro e um bom giro de pulso. Pastor de cabra acerta lobo com isto. | Feiticeiro, Fauno |
| **Boleadeira** | Arma de Arremesso | Comum · 1 | 0,8 | 80 pratas | 15 | — | 1D3 de contusão. Se acertar as pernas, o Mestre pode deixar o alvo preso até ele se soltar. | Três pesos e três cordas. Derruba bicho correndo sem estragar o couro. | Arqueiro, Fauno |
| **Dardo** | Arma de Arremesso | Comum · 1 | 0,2 | 15 pratas | 5 | — | 1D3 de perfuração | Pequeno, equilibrado e fácil de levar aos punhados. | Monge, Assassino, Mago |
| **Flecha** | Munição | Comum · 1 | 0,02 | 1 prata | — | — | Depois da briga, dá para recuperar parte delas se o Mestre deixar. | Haste de bétula, pena de ganso e ponta de ferro. | Arqueiro |
| **Virote** | Munição | Comum · 1 | 0,02 | 1 prata | — | — | Depois da briga, dá para recuperar parte deles se o Mestre deixar. | Mais curto e mais grosso que a flecha, feito para sair com força. | Negociante |
| **Pedra de Funda** | Munição | Comum · 1 | 0,03 | 1 prata | — | — | — | Barro cozido e chumbo, redonda para voar reto. | Feiticeiro, Fauno |
| **Flecha Incendiária** | Munição | Comum · 1 | 0,08 | 12 pratas | — | — | 1D4 de fogo. Precisa de chama para acender; apaga na chuva. | A ponta leva estopa com resina. Queima por pouco tempo, mas à noite todo mundo vê. | Arqueiro |
| **Flecha de Prata** | Munição | Incomum · 1 | 0,05 | 60 pratas | — | — | 1D4 contra o sobrenatural. O dado extra só vale contra criaturas que a prata fere. | Ninguém gasta prata em coelho. | Arqueiro, Sacerdote |

### Armaduras, escudos e elmo (14)

| Item | Tipo | Raridade · nível | Peso (kg) | Preço | Dur. | O sistema calcula | O sistema só mostra (dado e texto) | Descrição | Para quem |
|---|---|---|---:|---|---:|---|---|---|---|
| **Túnica Acolchoada** | Armadura Leve | Comum · 1 | 1,5 | 1 ouro e 20 pratas | 10 | Defesa +1 | — | Camadas de linho costuradas. Quente no verão, abençoada no inverno. | Mago, Sacerdote, Monge |
| **Gibão de Couro** | Armadura Leve | Comum · 1 | 2,2 | 2 ouros e 50 pratas | 15 | Defesa +1; Vida +1 | — | Couro endurecido em cera, moldado no corpo de alguém parecido com você. | Arqueiro, Ladrão, Assassino |
| **Couro Batido** | Armadura Leve | Comum · 1 | 5 | 7 ouros | 15 | Defesa +2 | — | Rebites de metal onde a lâmina costuma escorregar. | Guerreiro, Arqueiro, Berserker |
| **Gibão de Peles** | Armadura Média | Comum · 1 | 5 | 5 ouros | 15 | Defesa +2; Sobrevivência +1 | Ajuda contra o frio. | Pele de fera sobre couro. Cheira mal, e no gelo ninguém reclama. | Berserker, Fauno |
| **Camisão de Malha (exige Força 3)** | Armadura Média | Comum · 2 | 9 | 15 ouros | 20 | Defesa +3 | — | Até o meio da coxa, sob a túnica, sem anunciar demais. | Guerreiro, Sacerdote |
| **Peitoral de Aço (exige Força 4)** | Armadura Média | Comum · 2 | 10 | 25 ouros | 25 | Defesa +3; Bloqueio +1 | — | Uma peça só, polida na frente e amassada onde salvou alguém. | Guerreiro, Negociante |
| **Cota de Escamas (exige Força 5)** | Armadura Média | Comum · 3 | 14 | 30 ouros | 20 | Defesa +4; Furtividade -1 | — | Escama sobre escama, como um peixe que resolveu ir à guerra. | Guerreiro, Berserker |
| **Cota de Malha (exige Força 6)** | Armadura Pesada | Comum · 3 | 18 | 50 ouros | 25 | Defesa +5; Furtividade -2 | — | Quarenta mil anéis e um ferreiro sem paciência para reclamação. | Guerreiro |
| **Placa Completa (exige Força 10)** | Armadura Pesada | Comum · 5 | 25 | 120 ouros | 35 | Defesa +6; Bloqueio +2; Furtividade -3; Esquiva -1 | Vestir sozinho leva tempo; peça ajuda. | Meses de forja e uma prova de roupa por semana. Quem tem uma tem também um nome a zelar. | Guerreiro |
| **Broquel** | Escudo | Comum · 1 | 1 | 80 pratas | 15 | Bloqueio +1; Aparar +1 | — | Do tamanho de um prato. Não cobre nada, mas desvia tudo. | Ladrão, Monge, Fauno |
| **Escudo de Madeira** | Escudo | Comum · 1 | 2,5 | 1 ouro e 20 pratas | 10 | Bloqueio +1 | — | Tábua, couro e uma pintura que já foi bonita. | Sacerdote, Berserker |
| **Escudo de Aço** | Escudo | Comum · 1 | 3 | 4 ouros | 25 | Bloqueio +2 | — | Pesa no braço no fim do dia, mas o braço continua lá. | Guerreiro, Sacerdote |
| **Escudo de Corpo (exige Força 7)** | Escudo | Comum · 3 | 7 | 12 ouros | 25 | Bloqueio +3; Furtividade -1 | Fincado no chão, serve de cobertura contra flechas. | Uma porta com alça. Atrás dele cabem você e o seu medo. | Guerreiro |
| **Elmo de Ferro** | Elmo | Comum · 1 | 1,8 | 3 ouros e 50 pratas | 20 | Defesa +1; Observação -1 | Protege a cabeça em ataque localizado. | Fecha o mundo numa fresta, e a fresta costuma bastar. | Guerreiro, Berserker |

### Viagem e exploração (21)

| Item | Tipo | Raridade · nível | Peso (kg) | Preço | Dur. | O sistema calcula | O sistema só mostra (dado e texto) | Descrição | Para quem |
|---|---|---|---:|---|---:|---|---|---|---|
| **Mochila** | Equipamento de Aventura | Comum · 1 | 0,6 | 25 pratas | — | — | — | Lona encerada, duas alças e um bolso onde tudo se perde. | todos |
| **Saco de Dormir** | Equipamento de Aventura | Comum · 1 | 0,9 | 20 pratas | — | — | Dormir no chão sem ele pode custar um descanso ruim, à escolha do Mestre. | Lã por dentro, lona por fora. A pedra embaixo é brinde. | todos |
| **Barraca** | Equipamento de Aventura | Comum · 1 | 2 | 60 pratas | — | — | Abriga do vento e da chuva. | Lona, duas varas e quatro estacas. Sempre sobra uma estaca ou falta uma corda. | todos |
| **Barraca de Campanha** | Equipamento de Aventura | Comum · 1 | 9 | 2 ouros e 20 pratas | — | — | Abriga o grupo inteiro; montar leva meia hora. | Mastro no meio, abas altas e espaço para a mesa do mapa. | grupo |
| **Pederneira** | Equipamento de Aventura | Comum · 1 | 0,1 | 5 pratas | — | — | Acende fogueira ou tocha com material seco. | Pedra, aço e uma pitada de paciência. | todos |
| **Cantil** | Equipamento de Aventura | Comum · 1 | 1 | 8 pratas | — | — | Água para um dia. | Couro curado que dá gosto na água. A gente se acostuma. | todos |
| **Panela e Talheres** | Equipamento de Aventura | Comum · 1 | 0,6 | 15 pratas | — | — | Permite cozinhar o que se caça. | Panela, caneca, colher e uma faquinha que ninguém devolve. | todos |
| **Cobertor de Lã** | Equipamento de Aventura | Comum · 1 | 1 | 12 pratas | — | — | Ajuda em noite fria. | Áspero, pesado e melhor que qualquer discurso de coragem. | todos |
| **Roupa de Frio** | Capa | Comum · 1 | 1,5 | 1 ouro | — | Resistência +1 | A mesa pode ampliar o bônus contra frio. | Capuz de pele, luvas presas por um cordão e um cachecol comprido demais. | todos |
| **Corda (15 m)** | Equipamento de Aventura | Comum · 1 | 1,3 | 20 pratas | — | — | Aguenta duas pessoas. | Cânhamo trançado. Quem sai sem corda volta para buscar. | todos |
| **Arpéu** | Equipamento de Aventura | Comum · 1 | 0,8 | 30 pratas | — | — | Preso à corda, engancha em muro e galho. | Quatro garras e um olhal. O barulho ao cair do outro lado é sempre alto demais. | Ladrão, Assassino |
| **Pitão de Ferro** | Equipamento de Aventura | Comum · 1 | 0,1 | 2 pratas | — | — | Crava na rocha para segurar corda ou travar porta. | Um prego que levou a vida a sério. | todos |
| **Pé de Cabra** | Ferramenta | Comum · 1 | 1,5 | 25 pratas | — | Operação de Mecanismos +1 | A mesa pode limitar o bônus a forçar portas e tampas. | A chave de quem não tem chave. | Ladrão, Berserker |
| **Lanterna** | Equipamento de Aventura | Comum · 1 | 0,9 | 40 pratas | — | — | Ilumina 9 m ao redor; um frasco de óleo dura seis horas. | Vidro, lata e uma alça que range na pior hora. | todos |
| **Lanterna de Foco** | Equipamento de Aventura | Comum · 1 | 0,9 | 1 ouro | — | Observação +1 | Facho de 18 m só para a frente; fecha com uma tampa. | Tem uma portinhola na frente. Meia luz para você, nenhuma para os outros. | Mago, Negociante, Ladrão |
| **Luneta** | Ferramenta | Comum · 1 | 0,5 | 15 ouros | — | Percepção +1 | Aproxima o que está longe. | Três tubos de latão e duas lentes raras. O horizonte fica a um braço. | Arqueiro, Negociante |
| **Bússola** | Ferramenta | Comum · 1 | 0,1 | 6 ouros | — | Sobrevivência +1 | Aponta o norte. | A agulha treme, pensa e decide. Já salvou mais gente do que muita espada. | Arqueiro, Negociante |
| **Espelho de Aço** | Equipamento de Aventura | Comum · 1 | 0,2 | 50 pratas | — | — | Olha atrás da esquina e faz sinal de luz. | Bom para a barba e para esquinas. | Ladrão, Assassino |
| **Apito de Osso** | Equipamento de Aventura | Comum · 1 | 0,02 | 3 pratas | — | — | Ouve-se a uns 500 m em campo aberto. | Um sopro é "venham", dois é "corram". | todos |
| **Armadilha de Caça** | Ferramenta | Comum · 1 | 2 | 1 ouro | 10 | — | 1D6 de perfuração. Precisa ser armada e escondida; quem pisa fica preso até abrir. | Paciente, silenciosa e sem preferência entre lobo e bota. | Arqueiro, Fauno |
| **Abrolho** | Provisão | Comum · 1 | 0,05 | 3 pratas | — | — | 1D3 de perfuração. Espalhado no chão, atrasa quem corre atrás de você. | Quatro pontas: caia como cair, uma sempre olha para cima. | Ladrão, Assassino |

### Provisões (gasta-se uma por vez) (8)

| Item | Tipo | Raridade · nível | Peso (kg) | Preço | Dur. | O sistema calcula | O sistema só mostra (dado e texto) | Descrição | Para quem |
|---|---|---|---:|---|---:|---|---|---|---|
| **Ração de Viagem** | Provisão | Comum · 1 | 0,4 | 3 pratas | — | — | Alimenta uma pessoa por um dia. | Pão duro, carne seca, queijo e fruta passada. Ninguém repete por gosto. | todos |
| **Tocha** | Provisão | Comum · 1 | 0,2 | 1 prata | — | — | Ilumina 6 m por uma hora. | Estopa e resina num pedaço de pau. Solta fumaça e coragem. | todos |
| **Frasco de Óleo** | Provisão | Comum · 1 | 0,4 | 5 pratas | — | — | Enche uma lanterna por seis horas; derramado, pega fogo. | Óleo de peixe. A lanterna agradece, o nariz não. | todos |
| **Vela** | Provisão | Comum · 1 | 0,05 | 1 prata | — | — | Ilumina uma página por quatro horas. | Sebo barato e luz honesta. | Mago, Sacerdote |
| **Bandagem** | Provisão | Comum · 1 | 0,02 | 5 pratas | — | — | 1D3 de vida recuperada. Uma por ferimento, com alguns minutos de calma. Some a vida na aba Sessão. | Linho fervido e bem enrolado. | Sacerdote, todos |
| **Erva Curativa** | Provisão | Comum · 1 | 0,05 | 8 pratas | — | — | 1D4 de vida recuperada. Em chá, durante um descanso. Some a vida na aba Sessão. | Folha miúda de beira de rio. Amarga o suficiente para parecer remédio. | Fauno, Sacerdote |
| **Giz** | Provisão | Comum · 1 | 0,02 | 1 prata | — | — | Marca parede e chão por alguns dias. | Um pedaço no bolso evita três voltas no mesmo corredor. | Mago, Ladrão |
| **Incenso Ritual** | Provisão | Comum · 1 | 0,05 | 10 pratas | — | — | Usado em preces e rituais. | Resina, casca de laranja e um silêncio que chega antes da fumaça. | Sacerdote, Necromante |

### Ferramentas, instrumentos e focos (17)

| Item | Tipo | Raridade · nível | Peso (kg) | Preço | Dur. | O sistema calcula | O sistema só mostra (dado e texto) | Descrição | Para quem |
|---|---|---|---:|---|---:|---|---|---|---|
| **Ferramentas de Ladrão** | Ferramenta | Comum · 1 | 0,4 | 3 ouros | 15 | Operação de Mecanismos +2 | — | Doze peças finas num rolo de couro. Diga que são de relojoeiro. | Ladrão, Assassino |
| **Estojo de Curandeiro** | Ferramenta | Comum · 1 | 0,6 | 2 ouros e 50 pratas | 10 | Sobrevivência +1; Resistência +1 | Cada atendimento gasta 1 de durabilidade; o Mestre anota. | Agulha, linha, pinça e uma tira de couro para morder. | Sacerdote |
| **Estojo de Disfarce** | Ferramenta | Comum · 1 | 1,2 | 2 ouros e 50 pratas | 10 | Atuação +2 | — | Bigodes, pós, cera e três sotaques de ouvido. | Ladrão, Assassino, Negociante |
| **Ferramentas de Artesão** | Ferramenta | Comum · 1 | 2,5 | 3 ouros | 20 | Operação de Mecanismos +1; Investigar +1 | Serve para o ofício que o personagem conhece. | Cada cabo tem a marca da mão do dono anterior. | Negociante, Monge |
| **Almofariz de Herborista** | Ferramenta | Comum · 1 | 1 | 1 ouro e 50 pratas | — | Sobrevivência +2 | Permite preparar ervas e venenos simples com o Mestre. | Pedra que já moeu remédio e veneno e não guarda rancor. | Fauno, Feiticeiro, Necromante |
| **Sela e Arreios** | Ferramenta | Comum · 1 | 8 | 4 ouros | 20 | Conduzir +2 | Fica na montaria: não conte o peso na mochila enquanto montado. | Couro amaciado por muitas léguas. | Guerreiro, Fauno |
| **Vara e Linha de Pesca** | Ferramenta | Comum · 1 | 0,8 | 20 pratas | 10 | Sobrevivência +1 | Com uma hora e sorte, garante a refeição. | Vara, linha, anzol e muita conversa fiada. | Fauno, todos |
| **Alaúde** | Ferramenta | Comum · 1 | 1,2 | 3 ouros e 50 pratas | 15 | Atuação +2 | — | Abre porta de taverna e, às vezes, coração de guarda. | Negociante, Fauno |
| **Balança de Mercador** | Ferramenta | Comum · 1 | 0,8 | 2 ouros | 20 | Diplomacia +1; Investigar +1 | Revela moeda raspada e joia falsa. | Pratos de latão, pesos de chumbo e zero confiança. | Negociante |
| **Escrivaninha de Viagem** | Ferramenta | Comum · 1 | 1 | 80 pratas | — | — | Dá para uns vinte bilhetes ou mapas. | Papel, pena, tinta e um tampo que cabe no joelho. | Mago, Negociante |
| **Traje de Corte** | Ferramenta | Comum · 1 | 2 | 9 ouros | 10 | Diplomacia +2 | Só ajuda onde a roupa importa. | Veludo, botão de prata e postura incluída no preço. | Negociante |
| **Anel de Sinete** | Anel | Comum · 1 | 0,01 | 5 ouros | — | Diplomacia +1 | Lacra carta e prova quem a mandou. | Um brasão pequeno que pesa mais que o ouro dele. | Negociante |
| **Tomo Arcano** | Foco | Comum · 1 | 1 | 4 ouros | 15 | Investigar +1; Idiomas +1 | — | Metade é teoria, metade é rabisco na margem. A margem é a parte boa. | Mago, Necromante |
| **Varinha de Aveleira** | Foco | Comum · 1 | 0,2 | 3 ouros | 10 | — | 1D4 de energia. O dado vale para um ataque mágico simples, combinado com o Mestre. | Um palmo de galho cortado em noite certa. Ainda tem uma folha teimosa. | Feiticeiro, Mago |
| **Símbolo Sagrado** | Foco | Comum · 1 | 0,1 | 2 ouros | — | Auto Controle +1; Diplomacia +1 | — | Madeira, prata ou osso: o material importa menos que a mão que segura. | Sacerdote |
| **Contas de Oração** | Foco | Comum · 1 | 0,1 | 60 pratas | — | Auto Controle +1 | — | Cento e oito contas gastas no mesmo lugar pelo mesmo polegar. | Monge, Sacerdote |
| **Caveira Entalhada** | Foco | Comum · 1 | 0,7 | 2 ouros e 50 pratas | 15 | Falsificar +1; Prontidão +1 | — | Alguém entalhou runas com cuidado. Alguém sorriu sem querer. | Necromante |

### Poções e preparados (15)

| Item | Tipo | Raridade · nível | Peso (kg) | Preço | Dur. | O sistema calcula | O sistema só mostra (dado e texto) | Descrição | Para quem |
|---|---|---|---:|---|---:|---|---|---|---|
| **Poção de Cura Menor** | Poção | Comum · 1 | 0,2 | 50 pratas | — | — | 1D4 de vida recuperada. Some a vida na aba Sessão. | Vermelha e rala. Tem gosto de cobre e de pressa. | todos |
| **Poção de Cura** | Poção | Comum · 1 | 0,2 | 2 ouros | — | — | 2D6 de vida recuperada. Some a vida na aba Sessão. | Vermelho de vinho, morna mesmo no inverno. | todos |
| **Poção de Cura Superior** | Poção | Incomum · 5 | 0,2 | 10 ouros | — | — | 4D8 de vida recuperada. Some a vida na aba Sessão. | Brilha um pouco no escuro. A ferida fecha antes de o frasco cair. | todos |
| **Poção de Cura Suprema** | Poção | Raro · 12 | 0,2 | 60 ouros | — | — | 6D12 de vida recuperada. Some a vida na aba Sessão. | Um gole, um clarão atrás dos olhos e a lembrança de nunca ter caído. | todos |
| **Tônico de Essência Menor** | Poção | Comum · 1 | 0,2 | 80 pratas | — | — | 1D4 de essência recuperada. Some a essência na aba Sessão. | Azul e gelado. Formiga na ponta dos dedos. | Mago, Feiticeiro, Sacerdote |
| **Tônico de Essência** | Poção | Comum · 1 | 0,2 | 3 ouros | — | — | 2D6 de essência recuperada. Some a essência na aba Sessão. | Azul fundo, com um fio de luz que nunca para de girar. | Mago, Feiticeiro, Necromante |
| **Tônico de Essência Superior** | Poção | Incomum · 5 | 0,2 | 15 ouros | — | — | 4D8 de essência recuperada. Some a essência na aba Sessão. | Quem bebe ouve, por um instante, uma música que ninguém tocou. | Mago, Feiticeiro, Necromante |
| **Antídoto** | Poção | Comum · 1 | 0,1 | 1 ouro e 20 pratas | — | — | Corta venenos comuns; o Mestre encerra a condição. | Verde, espesso e pior que alguns venenos. | todos |
| **Elixir do Urso** | Poção | Incomum · 3 | 0,2 | 6 ouros | — | — | O Mestre lança +3 de Força como ajuste por uma cena. | Mel escuro e pelo que não deveria estar ali. | Berserker, Guerreiro |
| **Elixir do Gato** | Poção | Incomum · 3 | 0,2 | 6 ouros | — | — | O Mestre lança +3 de Agilidade como ajuste por uma cena. | Depois do primeiro gole, toda queda parece opcional. | Ladrão, Monge, Arqueiro |
| **Poção de Sombra** | Poção | Raro · 7 | 0,2 | 30 ouros | — | — | Quem bebe some da vista até atacar; o Mestre decide quem percebe. | O frasco parece vazio. É assim que se sabe que é verdadeira. | Assassino, Ladrão |
| **Veneno de Lâmina** | Poção | Comum · 1 | 0,1 | 2 ouros e 50 pratas | — | — | 1D6 de veneno. Vale para o próximo golpe que ferir. | Vendido com o rótulo "para ratos", com piscadela inclusa. | Assassino |
| **Bomba de Fumaça** | Poção | Comum · 1 | 0,3 | 90 pratas | — | — | Cobre uns 3 m por duas rodadas. | Um estalo, uma nuvem e uma conversa que não precisa terminar. | Ladrão, Assassino |
| **Frasco Incendiário** | Poção | Comum · 1 | 0,4 | 1 ouro e 50 pratas | — | — | 1D8 de fogo. Queima quem está no ponto do impacto e o que for seco em volta. | Não sacuda. Não cheire. Não guarde perto da vela. | Berserker, Feiticeiro |
| **Água Consagrada** | Poção | Comum · 1 | 0,3 | 1 ouro | — | — | 1D6 contra mortos-vivos. O dado só vale contra mortos-vivos e afins. | Água de fonte, três noites de prece e uma pitada de sal. | Sacerdote |

### Mágicos incomuns (16)

| Item | Tipo | Raridade · nível | Peso (kg) | Preço | Dur. | O sistema calcula | O sistema só mostra (dado e texto) | Descrição | Para quem |
|---|---|---|---:|---|---:|---|---|---|---|
| **Lâmina do Vigia** | Espada Longa | Incomum · 3 | 1,4 | 85 ouros | 25 | B.B.A +1 | 1D6 de corte; 1D3 de luz | Acende um fio pálido quando alguém mal-intencionado cruza a porta. Ou quando venta. | Guerreiro, Fauno |
| **Machado do Uivo** | Machado de Batalha | Incomum · 3 | 1,8 | 84 ouros e 50 pratas | 25 | B.B.A +1 | 1D6 de corte; 1D3 de trovão | No giro, o ar entra num furo do cabo e o bando inteiro responde. | Berserker |
| **Martelo do Juramento** | Martelo de Guerra | Incomum · 3 | 2,3 | 105 ouros | 30 | B.B.A +1; Auto Controle +2 | 1D6 de contusão | Há uma promessa gravada na cabeça. Cada dono acrescenta uma linha. | Sacerdote, Guerreiro |
| **Adaga Sussurrante** | Adaga | Incomum · 3 | 0,4 | 100 ouros e 60 pratas | 25 | B.B.A +1; Furtividade +2 | 1D4 de perfuração | Não faz barulho ao sair da bainha. Nem ao voltar. | Assassino, Ladrão |
| **Arco da Garça (exige Força 4)** | Arco Longo | Incomum · 3 | 1,4 | 110 ouros | 20 | B.B.A +1; Observação +2 | 1D8 de perfuração | Branco, fino e paciente como o bicho que lhe deu o nome. | Arqueiro |
| **Cajado Desperto** | Cajado | Incomum · 3 | 1,2 | 100 ouros e 40 pratas | 20 | B.B.M +1; Essência +1 | 1D4 de contusão | Brotou uma folha no topo, e ela muda de cor com o humor do dono. | Mago, Feiticeiro |
| **Bandagens do Mestre Quieto** | Arma de Punho | Incomum · 3 | 0,2 | 80 ouros e 30 pratas | 20 | B.B.A +1 | 1D3 de contusão; 1D3 de impacto | Nunca mancham. O velho monge dizia que era só lavar direito. | Monge |
| **Couro da Raposa** | Armadura Leve | Incomum · 3 | 2,2 | 102 ouros e 50 pratas | 25 | Defesa +1; Vida +1; Reflexo +1; Furtividade +2 | — | Couro ruivo que se ajeita sozinho antes do salto. | Ladrão, Assassino, Arqueiro |
| **Manto do Aprendiz** | Capa | Incomum · 3 | 0,8 | 101 ouros | 20 | Defesa +1 | — | As estrelas bordadas mudam de lugar quando ninguém olha. | Mago, Feiticeiro, Necromante |
| **Escudo do Carvalho** | Escudo | Incomum · 3 | 2,5 | 101 ouros e 20 pratas | 25 | Bloqueio +2; Vida +2 | — | A madeira ainda está viva. Regue de vez em quando. | Sacerdote, Fauno |
| **Botas da Estrada** | Botas | Incomum · 3 | 0,8 | 81 ouros e 50 pratas | 25 | Perseguição +2; Resistência +2 | — | Já sabem o caminho e só pedem que você acompanhe. | Arqueiro, todos |
| **Luvas do Arrombador** | Luvas | Incomum · 3 | 0,1 | 100 ouros e 80 pratas | 20 | Prestidigitação +2; Operação de Mecanismos +3 | — | Dedos finos, sem costura, e uma leve antipatia por cadeados. | Ladrão |
| **Capa das Folhas Mudas** | Capa | Incomum · 3 | 0,5 | 81 ouros | 20 | Furtividade +4 | — | Imóvel, some no mato. Em movimento, parece vento. | Arqueiro, Ladrão, Fauno |
| **Amuleto de Saúde** | Amuleto | Incomum · 3 | 0,05 | 101 ouros | — | Vida +5 | — | Uma gota vermelha presa em vidro. Pulsa junto com você. | todos |
| **Amuleto da Essência** | Amuleto | Incomum · 3 | 0,05 | 81 ouros | — | Essência +2 | — | Uma gota azul presa em vidro. Pulsa um pouco antes de você. | Mago, Feiticeiro, Sacerdote |
| **Anel do Trapaceiro** | Anel | Incomum · 3 | 0,01 | 101 ouros | — | Blefar +3; Atuação +2 | — | Esquenta quando alguém mente. Em quem usa, vive quente. | Negociante, Ladrão |

### Mágicos raros (12)

| Item | Tipo | Raridade · nível | Peso (kg) | Preço | Dur. | O sistema calcula | O sistema só mostra (dado e texto) | Descrição | Para quem |
|---|---|---|---:|---|---:|---|---|---|---|
| **Anel da Força** | Anel | Raro · 7 | 0,01 | 401 ouros | — | Força +2; Atletismo +3 | — | Largo, de ferro escuro. Ajusta-se ao dedo com um aperto de mão firme demais. | Berserker, Guerreiro |
| **Anel de Proteção** | Anel | Raro · 7 | 0,01 | 641 ouros | — | Defesa +1; Bloqueio +1 | — | Uma pedra leitosa que racha no lugar do dono e se refaz ao amanhecer. | todos |
| **Lâmina da Maré** | Espada Longa | Raro · 7 | 1,4 | 645 ouros | 30 | B.B.A +2 | 1D6 de corte; 1D6 de frio | Pinga água salgada mesmo no deserto. | Guerreiro, Fauno |
| **Quebra-Muralha (exige Força 8)** | Martelo Grande | Raro · 7 | 4,5 | 649 ouros | 35 | B.B.A +2 | 1D10 de contusão; 1D6 de trovão | Tem nove riscos no cabo, um por portão. Há espaço para mais. | Berserker, Guerreiro |
| **Presa da Víbora** | Adaga | Raro · 7 | 0,4 | 641 ouros e 20 pratas | 30 | B.B.A +2 | 1D4 de perfuração; 1D6 de veneno | O veneno volta a brotar do canal da lâmina a cada noite. | Assassino |
| **Arco do Horizonte (exige Força 4)** | Arco Longo | Raro · 7 | 1,4 | 730 ouros | 30 | B.B.A +2; Percepção +1 | 1D8 de perfuração | Quem olha pela corda enxerga um pouco além do que devia. | Arqueiro |
| **Cajado das Quatro Luas** | Cajado | Raro · 7 | 1,6 | 800 ouros e 40 pratas | 30 | B.B.M +2; Essência +2 | 1D4 de contusão | Quatro discos de prata giram no topo. O quarto só aparece para quem usa. | Mago, Sacerdote |
| **Grimório da Cripta** | Foco | Raro · 7 | 1 | 804 ouros | 30 | Investigar +1; Idiomas +1; B.B.M +1; Raciocínio +1; Essência +2 | — | As páginas viram sozinhas e sempre param no capítulo que você queria evitar. | Necromante |
| **Cota do Vigia Noturno (exige Força 6)** | Armadura Pesada | Raro · 7 | 18 | 850 ouros | 40 | Defesa +6; Furtividade -2; Vida +5 | — | Os anéis esquentam minutos antes de um ataque. O dono dorme melhor assim. | Guerreiro |
| **Vestes do Rio Calmo** | Armadura Leve | Raro · 7 | 1,5 | 801 ouros e 20 pratas | 30 | Defesa +1; Esquiva +1; Reflexo +1; Acrobacia +2 | — | O tecido escorre do golpe como água de pedra. | Monge, Mago |
| **Botas do Vento** | Botas | Raro · 7 | 0,6 | 801 ouros e 50 pratas | 30 | Esquiva +1; Agilidade +2; Acrobacia +3 | — | Na lama, deixam pegada nenhuma. No gelo, deixam inveja. | Monge, Ladrão |
| **Diadema do Estrategista** | Elmo | Raro · 7 | 0,3 | 802 ouros | — | Raciocínio +2; Prontidão +4 | — | Aperta de leve quando você está prestes a dizer uma bobagem. | Negociante, Mago, Sacerdote |

### Mágicos muito raros (7)

| Item | Tipo | Raridade · nível | Peso (kg) | Preço | Dur. | O sistema calcula | O sistema só mostra (dado e texto) | Descrição | Para quem |
|---|---|---|---:|---|---:|---|---|---|---|
| **Ceifadora Pálida** | Arma de Haste | Muito Raro · 12 | 2 | 3 joias e 905 ouros | 40 | B.B.A +2; B.B.M +2 | 1D8 de corte; 1D4 de essência sombria | Não projeta sombra. A sombra é que projeta a foice. | Necromante |
| **Fúria do Vulcão (exige Força 10)** | Machado Grande | Muito Raro · 12 | 3,2 | 3 joias e 610 ouros | 40 | B.B.A +3 | 1D10 de corte; 1D8 de fogo | O fio nunca esfria. Serve para acender a fogueira depois. | Berserker |
| **Varinha do Relâmpago Preso** | Foco | Muito Raro · 12 | 0,2 | 3 joias e 603 ouros | 40 | B.B.M +3 | 1D4 de energia; 1D8 de raio | Há uma tempestade ali dentro, e ela conta os dias. | Feiticeiro, Mago |
| **Cetro da Aurora** | Martelo de Guerra | Muito Raro · 12 | 1,5 | 4 joias e 503 ouros | 40 | B.B.M +2; Defesa +1; Vida +4 | 1D6 de contusão | Ao nascer do sol, esquenta. Mesmo debaixo da terra. | Sacerdote |
| **Égide do Leão** | Escudo | Muito Raro · 12 | 3 | 4 joias e 204 ouros | 45 | Bloqueio +5; Defesa +1 | — | A cabeça de bronze ruge quando apara um golpe mortal. Só ruge, mas ajuda. | Guerreiro, Sacerdote |
| **Manto da Noite Funda** | Capa | Muito Raro · 12 | 0,5 | 4 joias e 501 ouros | 40 | Esquiva +2; Furtividade +5 | — | Forrado de céu sem lua. Coisas guardadas no bolso às vezes demoram a voltar. | Assassino, Ladrão |
| **Selo do Grande Mercador** | Anel | Muito Raro · 12 | 0,02 | 4 joias e 505 ouros | — | Raciocínio +2; Percepção +2; Diplomacia +3 | — | Todo contrato lacrado com ele é lembrado palavra por palavra pelos dois lados. | Negociante |

### Mágicos épicos (4)

| Item | Tipo | Raridade · nível | Peso (kg) | Preço | Dur. | O sistema calcula | O sistema só mostra (dado e texto) | Descrição | Para quem |
|---|---|---|---:|---|---:|---|---|---|---|
| **Juramento de Ferro (exige Força 12)** | Armadura Pesada | Épico · 20 | 25 | 20 joias e 120 ouros | 50 | Defesa +9; Bloqueio +2; Furtividade -3; Esquiva -1; Vida +5 | — | Forjada com as espadas de um exército que se rendeu inteiro no mesmo dia. | Guerreiro |
| **Arco da Última Estrela (exige Força 6)** | Arco Longo | Épico · 20 | 1,4 | 15 joias e 10 ouros | 50 | B.B.A +4 | 1D8 de perfuração; 1D10 de luz | A corda é um fio de luz antiga. A estrela de onde veio já não está lá. | Arqueiro |
| **Punhos da Montanha** | Arma de Punho | Épico · 20 | 0,8 | 15 joias e 1 ouro | 50 | B.B.A +3; Reflexo +1 | 1D4 de contusão; 1D10 de impacto | Pedra viva moldada em luva. Move-se devagar até o último palmo. | Monge |
| **Coração da Tempestade** | Amuleto | Épico · 20 | 0,1 | 20 joias e 1 ouro | — | B.B.M +3; Essência +3; Iniciativa +1 | — | Uma pedra que troveja baixinho quando o dono se irrita. | Feiticeiro, Mago |

### Mágicos lendários (3)

| Item | Tipo | Raridade · nível | Peso (kg) | Preço | Dur. | O sistema calcula | O sistema só mostra (dado e texto) | Descrição | Para quem |
|---|---|---|---:|---|---:|---|---|---|---|
| **Alvorada, a Espada Sem Dono (exige Força 15)** | Espada Dupla | Lendário · 28 | 2,5 | 100 joias e 12 ouros | — | B.B.A +5 | 1D10 de corte; 2D8 de luz | Já foi enterrada com quatro reis e saiu de quatro tumbas. Escolhe a mão que quer. | Guerreiro, Berserker |
| **Cajado da Primeira Palavra** | Cajado | Lendário · 28 | 1,8 | 125 joias e 40 pratas | — | B.B.M +5; Essência +5 | 1D4 de contusão | Dizem que o mundo começou com uma palavra. A última sílaba ainda ecoa na madeira. | Mago, Sacerdote, Feiticeiro |
| **Passo Entre Mundos** | Botas | Lendário · 28 | 0,5 | 125 joias e 1 ouro e 50 pratas | — | Esquiva +4; Agilidade +5 | — | Quem calça chega um instante antes de ter saído. | Ladrão, Assassino, Monge |

## 5. Kits de aventureiro

### 5.1 A lista (13 kits)

| Kit | Peças | Ração | Peso | Preço | Para quem |
|---|---|---:|---:|---|---|
| **Kit de Aventureiro**: O mínimo para dormir fora e voltar. É o que todo personagem recebe ao começar. | Mochila, Saco de Dormir, Pederneira, Cantil, 3× Ração de Viagem, 2× Tocha | 3 | 4,2 kg | 69 pratas | todos |
| **Kit do Viajante**: Uma semana de estrada com teto próprio. | Mochila, Saco de Dormir, Barraca, Pederneira, Cantil, 7× Ração de Viagem, Panela e Talheres | 7 | 8 kg | 1 ouro e 54 pratas | quem viaja entre cidades |
| **Kit do Explorador de Masmorra**: Para descer, enxergar, marcar o caminho e subir de novo. | Mochila, Corda (15 m), Arpéu, 6× Pitão de Ferro, Lanterna, 2× Frasco de Óleo, 3× Giz, Pederneira, Cantil, 3× Ração de Viagem | 3 | 7,36 kg | 1 ouro e 62 pratas | grupo que entra em ruína |
| **Kit do Caçador**: Vive do que encontra e leva pouca comida de casa. | Mochila, Saco de Dormir, Armadilha de Caça, Vara e Linha de Pesca, Pederneira, Cantil, 3× Ração de Viagem | 3 | 6,6 kg | 1 ouro e 87 pratas | Arqueiro, Fauno |
| **Kit do Curandeiro**: Dez curativos, ervas e remédio para o azar. | Estojo de Curandeiro, 10× Bandagem, 3× Erva Curativa, Poção de Cura Menor, Antídoto | — | 1,25 kg | 4 ouros e 94 pratas | Sacerdote |
| **Kit do Infiltrador**: Entrar, olhar, sair. De preferência sem ninguém saber da primeira parte. | Ferramentas de Ladrão, Corda (15 m), Arpéu, Espelho de Aço, Bomba de Fumaça, 10× Abrolho | — | 3,5 kg | 5 ouros e 20 pratas | Ladrão, Assassino |
| **Kit do Estudioso**: Luz para ler, papel para anotar e giz para o círculo. | Mochila, Escrivaninha de Viagem, 5× Vela, 3× Giz, Pederneira, Cantil, 3× Ração de Viagem | 3 | 4,21 kg | 1 ouro e 35 pratas | Mago, Feiticeiro, Necromante |
| **Kit do Peregrino**: Para quem caminha por fé e dorme onde o deixarem. | Mochila, Cobertor de Lã, Contas de Oração, 3× Incenso Ritual, 3× Vela, Pederneira, Cantil, 5× Ração de Viagem | 5 | 5,1 kg | 1 ouro e 58 pratas | Sacerdote, Monge |
| **Kit do Mercador**: Pesar, anotar e lacrar antes que mudem de ideia. | Mochila, Balança de Mercador, Escrivaninha de Viagem, Pederneira, Cantil, 3× Ração de Viagem | 3 | 4,7 kg | 3 ouros e 27 pratas | Negociante |
| **Kit do Nobre**: Para ser recebido pela porta da frente. | Traje de Corte, Anel de Sinete, Escrivaninha de Viagem, Espelho de Aço | — | 3,21 kg | 15 ouros e 30 pratas | Negociante, personagem de linhagem |
| **Kit da Montanha Gelada**: Para passo de neve e parede de pedra. | Mochila, Roupa de Frio, Cobertor de Lã, Corda (15 m), 5× Pitão de Ferro, Pederneira, Cantil, 5× Ração de Viagem | 5 | 8 kg | 1 ouro e 95 pratas | grupo em região fria |
| **Acampamento do Grupo**: Carga da montaria ou dividida: abrigo e comida de quatro pessoas por três dias. | Barraca de Campanha, 2× Panela e Talheres, Pederneira, Lanterna, 2× Frasco de Óleo, 4× Cobertor de Lã, 12× Ração de Viagem | 12 | 20,8 kg | 3 ouros e 89 pratas | grupo de quatro |
| **Reabastecimento da Semana**: Sem repetir a mochila: só o que acabou. | 7× Ração de Viagem, 3× Tocha, Frasco de Óleo, 3× Bandagem | 7 | 3,86 kg | 44 pratas | quem já tem o equipamento |

O preço é a **soma exata das peças, sem desconto**. Assim o preço do kit nunca fica velho quando o Mestre muda o de uma peça, e ninguém lucra comprando o kit para revender solto. Toda peça existe avulsa no catálogo e é comum.

### 5.2 Como o sistema deve tratar o kit

**Recomendo abrir em itens separados na mochila**, com o Mestre criando e editando os kits.

- **Já existe metade disso.** O equipamento inicial de classe e de raça guarda linhas de item e quantidade e entrega uma linha na mochila para cada peça. Só funciona na criação da ficha e pertence à classe ou à raça.
- **O que falta** é um cadastro "Kits" do jogo, com nome, descrição e peças, e um botão na mochila para adicionar o kit.
- **Por que não um item único:** não daria para gastar uma ração, o peso não cairia com o uso e a barraca não poderia ser vendida sozinha.
- **Provisões somam** com as que o personagem já tem: 3 rações + kit com 7 = uma linha com 10. As outras peças entram em linhas próprias.
- **O kit é só um atalho.** Depois de aberto, a mochila não guarda vínculo com ele. Mudar o kit não mexe em ficha nenhuma.
- **Permissão igual à de hoje:** o jogador só abre um kit se todas as peças tiverem raridade que ele pode adicionar.

### 5.3 Peso para personagem fraco

O limite é Força × 8 kg. **Força 1 = 8 kg**, e bater exatamente no limite não penaliza. Com Força 0, o sistema não aplica limite.

- Doze dos 13 kits cabem sozinhos em Força 1. O do Viajante e o da Montanha Gelada usam os 8 kg inteiros: com arma e armadura, pedem Força 2.
- O **Acampamento do Grupo** (20,8 kg) é carga de montaria ou para dividir: dá 5,2 kg por pessoa em quatro.
- Os pesos são mais leves que os reais, de propósito, para caber na regra de 8 kg.

### 5.4 Equipamento inicial das classes

O Kit de Aventureiro passa a ser entregue em peças soltas para **todas** as classes. Hoje Sacerdote e Ladrão não o recebem.

| Classe | Sempre recebe | Escolhe | Peso com o Kit de Aventureiro | Força para não pesar |
|---|---|---|---:|---:|
| Guerreiro | Couro Batido | Espada Longa ou Machado de Batalha ou Martelo de Guerra · e · Escudo de Aço ou Lança | 11,8 a 14,5 kg | 2 |
| Arqueiro | Arco Curto, 20× Flecha, Gibão de Couro | Adaga ou Espada Curta | 8,1 a 8,5 kg | 2 |
| Monge | Faixas de Combate, Túnica Acolchoada, 2× Poção de Cura Menor | Cajado de Madeira ou Lança | 7,5 kg | 1 |
| Berserker | Gibão de Peles | Machado de Batalha ou 2× Machadinha | 11 kg | 2 |
| Assassino | 2× Adaga, Gibão de Couro | Espada Curta ou Punhal de Misericórdia | 7,5 a 8 kg | 1 |
| Fauno (Herdeiro) | Gibão de Couro, Funda, 10× Pedra de Funda | Lança ou Espada Curta | 7,6 a 8 kg | 1 |
| Mago | Cajado de Madeira, Tomo Arcano | Adaga ou Lanterna de Foco | 6,8 a 7,3 kg | 1 |
| Feiticeiro | Varinha de Aveleira, Tônico de Essência Menor | Cajado de Madeira ou Adaga | 5 a 5,8 kg | 1 |
| Necromante | Tomo Arcano, Caveira Entalhada | Foice de Guerra ou Punhal de Misericórdia | 6,2 a 7,9 kg | 1 |
| Sacerdote | Símbolo Sagrado, Túnica Acolchoada, Estojo de Curandeiro, 5× Bandagem | Maça ou Cajado de Madeira | 7,7 a 8 kg | 1 |
| Ladrão | Ferramentas de Ladrão, Gibão de Couro | 2× Adaga ou Espada Curta | 7,6 kg | 1 |
| Negociante | Adaga, Balança de Mercador, Lanterna de Foco | Poção de Cura ou Espada Curta | 6,5 a 7,1 kg | 1 |

O Guerreiro cai de 27,38 kg para no máximo 14,5 kg. Nove das 12 classes cabem em Força 1. Nenhum item inicial exige atributo ou nível.

## 6. Imagens

Licenças conferidas em 25/12/2026 nas páginas oficiais. Nada foi baixado.

| Fonte | Licença | Crédito | Serve? |
|---|---|---|---|
| **[game-icons.net](https://game-icons.net/about.html)** | CC BY 3.0 | Obrigatório, por autor | **Recomendada.** Mais de 4 mil ícones no mesmo traço, vetoriais, e aceitam a cor do tema. |
| [496 ícones de RPG medieval, no OpenGameArt](https://opengameart.org/content/496-pixel-art-icons-for-medievalfantasy-rpg) | CC0 | Não exige | Reserva. Coloridos, em pixel art: outro estilo, e borram quando ampliados. |
| [Kenney, Generic Items](https://kenney.nl/assets/generic-items) | CC0 | Não exige | Só complemento: 160 peças, quase todas domésticas. |

**Recomendo o game-icons.net, guardado junto das telas.**

- **Tamanho:** 156 ícones somam cerca de 260 kB; o maior tem 5 kB. Cada um só é baixado quando aparece, e fica 30 dias no aparelho. O pacote inicial do aplicativo não cresce.
- **Por que não no R2:** lá cada jogo guardaria a própria cópia, e cada imagem passaria pelo servidor. O R2 continua para a foto que o Mestre envia, e **a foto do Mestre sempre vence o ícone**.
- **Crédito:** arquivo de licença na pasta dos ícones e uma linha visível em "Créditos": *Ícones de Delapouite, Lorc, Willdabeast, Sbed, Caro Asercion, Carl Olsen, DarkZaitzev e Lucas, de game-icons.net, licença CC BY 3.0. Cor alterada.*
- A lista está em `pacotes/FE-165-icones.txt`, e todos os 156 existem no repositório oficial.

**Textos:** nomes, descrições, pesos e preços foram escritos para este jogo. Não há trecho do SRD nem de livro, então o crédito do SRD não é necessário.

## 7. Itens novos num jogo que já existe

Nada entra sozinho. O Mestre abre "Trazer itens do padrão", vê a lista do que falta e marca o que quer.

- Item com nome já existente fica como está, mesmo que o Mestre o tenha editado.
- Item que ele apagou aparece desmarcado, com o aviso "você apagou este".
- O preço é convertido para a moeda daquele jogo. Num jogo com preço em Ouro, 44 itens custam menos de 1 ouro e entrariam por 1 ouro; a tela avisa antes.
- Efeito que aponta para um bônus ou uma aptidão que o jogo não tem fica de fora, com aviso.
- Fichas, kits das classes e itens antigos não mudam.

## 8. Pacotes de construção

| Pacote | O que entrega | Depende de |
|---|---|---|
| BE-99 | Catálogo, equipamento das classes, preço em Prata, campo de ícone | ok do dono |
| BE-100 | Trazer itens para jogo existente | BE-99 |
| BE-101 | Cadastro de kits e os 13 do padrão | BE-99 |
| BE-102 | Abrir kit na mochila | BE-101 |
| FE-165 | Ícones, preço dividido, lista com mais de 200 itens, créditos | BE-99 |
| FE-166 | Tela "Trazer itens do padrão" | BE-100, FE-165 |
| FE-167 | Tela do Mestre para kits | BE-101, FE-165 |
| FE-168 | "Adicionar kit" na mochila | BE-102, FE-165 |

O catálogo (BE-99 e FE-165) pode ser publicado sem esperar os kits. Até lá, o Kit de Aventureiro já chega em peças soltas pelo equipamento das classes.

## 9. Perguntas para o dono

1. **A lista e os preços estão aprovados?** Se algo destoar, basta dizer o item.
2. **O preço do catálogo passa a Prata nos jogos novos?** Recomendo que sim: sem isso, 44 itens custariam pelo menos 1 ouro.
3. **Nos jogos antigos, a tela pode mostrar "5 Joia" onde hoje aparece "5000 Ouro"?** O valor é o mesmo; muda a leitura. Recomendo que sim.
4. **Quer que o sistema limite peças equipadas** (um elmo, dois anéis) **ou os 20 de bônus de equipamento?** Hoje não há limite, e a proposta não cria um.
5. **Armadura pesada é comum, e o jogador pode adicionar item comum sozinho, sem pagar.** Requisitos de Força e nível impedem equipar cedo. Basta, ou o Mestre deve liberar?
6. **Poção deve curar sozinha ao usar?** Hoje não cura, e a proposta mantém assim.
