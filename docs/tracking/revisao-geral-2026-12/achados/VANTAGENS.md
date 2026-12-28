# Vantagens: revisão de custo, efeito e buracos

Data: 28/12/2026. Só análise e desenho; nada mudou no código nem no jogo.
Contas feitas em cima do balanceamento que espera o Mestre. O que muda sem ele está em cada parte.

## O que importa
1. **No começo os pontos são curtos e a escolha existe. Na mesa atual ela acabou.** Com 5 renascimentos e 4 ascensões, um personagem recebe de 709 a 1.200 pontos, e comprar tudo custa 814.
2. **Ataque Adicional é a compra mais barata do jogo.** Rende de 3 a 7 vezes o que rende o treinamento. Sem o balanceamento, até 18 vezes.
3. **20 vantagens dizem "requer..." e o sistema não cobra.** Qualquer um compra.
4. **43 das 56 vantagens compráveis são só texto.** Isso é normal numa mesa, mas a ficha não avisa. Duas prometem um número e não somam nada: Manipulação e Nyck.
5. **Defasados, com prova:** lutadores leves na defesa; magos no tempo em pé, no dano em um alvo e nas opções de compra; curandeiros na cura.
6. **A lista abaixo tem 20 vantagens gerais e 6 específicas**, só com efeitos que já existem. São 284 pontos a mais para gastar.

**Sobre o "108".** Não encontrei 108 vantagens. O site tem 65 num jogo e 73 nos outros três. O padrão novo tem 82: as 73 e mais 9 de renascimento. A tabela cobre as 82: 56 que se compram, 18 de raça, 5 desvantagens e 3 títulos.

---

## 1. Orçamento

### Quantos pontos se tem
Metade das 26 classes prontas ganha 1 ponto de vantagem por nível; a outra metade ganha atributo. Quatro raças ganham 1 ponto em cada marco.

| Personagem | Nv 1 | 5 | 10 | 15 | 20 | 25 | 30 | 35 | Mesa, nv 1 | Mesa, nv 35 |
|---|---|---|---|---|---|---|---|---|---|---|
| Classe de atributo, raça sem marco | 6 | 9 | 19 | 22 | 32 | 42 | 57 | 67 | 709 | 770 |
| Classe de atributo, raça com marco | 7 | 11 | 22 | 26 | 37 | 48 | 64 | 75 | 782 | 850 |
| Classe de vantagem, raça sem marco | 7 | 14 | 29 | 37 | 52 | 67 | 87 | 102 | 1.025 | 1.120 |
| Classe de vantagem, raça com marco | 8 | 16 | 32 | 41 | 57 | 73 | 94 | 110 | 1.098 | 1.200 |

"Mesa" é 5 renascimentos e 4 ascensões: 9 ciclos completos, mais 20 pontos por renascimento.

**Sem o balanceamento**, os níveis 25 e 35 dão 3 pontos em vez de 10. O nível 35 cai 14 pontos (53, 61, 88 e 96), e a mesa no nível 35 fica entre 630 e 1.060.

### Quanto custa o que se quer
| Compra | Custo | Quando cabe |
|---|---|---|
| Saúde de Ferro inteira | 12 | nível 5 a 10 |
| Ataque Adicional | 10 | nível 5 a 10 |
| Força Máxima com Domínio inteiro | 18 | nível 10 |
| Um treinamento de ataque inteiro | 40 | nível 15 a 25 |
| Kit de lutador: Ofensivo, Evasivo, Ataque Adicional e Saúde | 82 | só classe de vantagem no primeiro ciclo |
| Kit de mago: Mágico, Concentração, Saúde e Gamaiel | 73 | nível 25 a 35, ou no renascimento |
| As 36 sem renascimento | 505 | mesa atual |
| Todas as 56 | 814 | mesa atual, com sobra em 5 dos 8 casos acima |

**Leitura.** No primeiro ciclo o orçamento está bom: dá para um caminho, não para dois. Na mesa atual, preço não segura mais nada. Subir preço não resolve isso; opções novas ajudam: a soma vai de 814 para até 1.098.

O `BALANCEAMENTO.md` fala em 480 para comprar tudo. Somando nível por nível no código, dá 505 sem as de renascimento e 814 com elas.

---

## 2. Tabela das 82

**Vereditos:** CERTA 19 · BARATA 2 · CARA 5 · REPETIDA 2 · SEM EFEITO 54.
**SEM EFEITO** quer dizer que a ficha não muda; o Mestre aplica o texto na mesa. "Preço certo" ao lado significa que a vantagem vale o que custa mesmo assim.
**Defeito** é o sistema fazer diferente do que o texto promete. **Opinião** é minha leitura de preço.

| Vantagem | Níveis × custo | O que faz de verdade | Veredito | Ajuste |
|---|---|---|---|---|
| Treinamento em Combate Ofensivo | 10 × 4 | +1 B.B.A e dado de dano. 10 pontos rendem 2,3 a 3 de dano por rodada | CERTA | nenhum |
| Treinamento em Combate Defensivo | 10 × 4 | +2 Bloqueio e dado de redução. 2 pontos por +1, e o dado vem junto | CERTA | nenhum; sem o balanceamento volta a +1 e fica CARA |
| Treinamento em Combate Evasivo | 10 × 2 | +2 Reflexo, sem dado. 1 ponto por +1 | CERTA | nenhum |
| Treinamento Mágico | 10 × 4 | +1 B.B.M e dado mágico. 10 pontos rendem 1,7 a 2,2 de dano | CERTA | nenhum |
| Treinamento em Percepção Mágica | 10 × 2 | +2 Percepção. 1 ponto por +1 | CERTA | nenhum |
| Treinamento Lógico | 5 × 4 | +1 B.B.M sem dado: metade do Treinamento Mágico pelo mesmo preço | REPETIDA | defeito: custo 4 → 2 |
| Treinamento em Manipulação | 3 × 3 | o texto promete +2 nas 12 aptidões mentais e a ficha não soma nada | SEM EFEITO | defeito: ligar o efeito: +2 por nível em cada aptidão mental. Preço fica |
| Ataque Adicional | 1 × 10 | 1 ataque a mais. 10 pontos rendem 6,6 a 15,8 de dano: 3 a 7 vezes o treinamento | BARATA | opinião: exigir nível 5 já (defeito D1); custo 10 → 15 só se a mesa confirmar |
| Ataque Sentai | 1 × 10 | só texto. Preço de Ataque Adicional, mas exige 2 pessoas gastando a vez | SEM EFEITO | opinião: custo 10 → 5 |
| Contra-Ataque | 1 × 5 | só texto. 1 ataque como reação, mais difícil | SEM EFEITO | preço certo |
| Interceptação | 1 × 5 | só texto. Interrompe uma ação | SEM EFEITO | preço certo |
| Reflexos Especiais | 3 × 5 | só texto. Habilidade como reação | SEM EFEITO | preço certo |
| Instinto Heroico | 1 × 5 | só texto. Gasta a ação para salvar um aliado | SEM EFEITO | preço certo |
| Deflexão Heroica | 1 × 5 | só texto. Salva você e outro, mais difícil | SEM EFEITO | preço certo |
| Instinto de Sobrevivência | 3 × 3 | só texto. 3 pontos por -1 na dificuldade contra vários | SEM EFEITO | preço certo |
| Reflexos Aprimorados | 3 × 3 | só texto. 3 pontos por -1 na dificuldade de reduzir à metade | SEM EFEITO | preço certo |
| Capacidade de Força Máxima | 1 × 6 | dado D3 "Força máxima"; é a porta do Domínio | CERTA | nenhum |
| Domínio de Força | 6 × 2 | sobe o dado até D9. Com a porta: 18 pontos por 5 de dano médio | CERTA | nenhum |
| Tenacidade | 1 × 6 | dado D3 de redução contra contusão | CERTA | nenhum |
| Domínio de Vigor | 2 × 2 | sobe o dado até D5 | CERTA | nenhum |
| Destreza Felina | 1 × 5 | só texto. -1 na penalidade de terreno | SEM EFEITO | preço certo |
| Sabedoria de Gamaiel | 3 × 3 | só texto. 1 aspecto da magia por nível | SEM EFEITO | preço certo; a melhor compra de mago |
| Sentidos Aguçados | 5 × 3 | só texto: +2 de Percepção em 1 sentido. A ficha não sabe qual sentido | SEM EFEITO | preço certo; dizer "o Mestre aplica" |
| Inteligência de Nyck | 3 × 2 | promete meio multiplicador de Raciocínio por nível e não soma nada | SEM EFEITO | defeito: ligar a fórmula `floor(INT / 6) * nivel_vantagem` no Raciocínio |
| Saúde de Ferro | 4 × 3 | +5 de vida. 1 ponto por 1,7. Os 4 níveis são 69% da vida no nível 5 e 19% no 35 | CERTA | nenhum |
| Concentração | 4 × 3 | +5 de essência. 1 ponto por 1,7 | CERTA | nenhum |
| Saque Rápido | 2 × 3 | só texto. Sacar sem gastar ação | SEM EFEITO | preço certo |
| Ambidestria | 1 × 5 | só texto. Usa as duas mãos sem penalidade | SEM EFEITO | preço certo |
| Memória Fotográfica | 1 × 10 | só texto. Lembra o que viu; a Memória Eidética faz mais pelo mesmo preço | CARA | opinião: custo 10 → 5 |
| Herança | 1 × 5 | só texto. O texto descreve 5 níveis, mas só existe 1 | SEM EFEITO | defeito: cortar o texto para 1 nível |
| Riqueza | 3 × 5, 10, 15 | só texto. O texto descreve 10 níveis, mas existem 3 | SEM EFEITO | defeito: cortar o texto para 3 níveis |
| Índole Aplicada | 5 × 2 | só texto | SEM EFEITO | preço certo |
| Ofícios | 2 × 2 | só texto. 1 ofício por nível | SEM EFEITO | preço certo |
| Treino de Ofício | 10 × 4 | só texto. 4 pontos por +1 em ofício; Percepção custa 1 por +1 | CARA | opinião: custo 4 → 2 |
| Vínculo com Organização | 3 × 7 | só texto. O texto descreve 10 níveis, mas existem 3 | SEM EFEITO | defeito: cortar o texto para 3 níveis |
| Capangas | 5 × 5 | só texto. O texto descreve 10 níveis (de 1 a 100 seguidores), mas existem 5 | SEM EFEITO | defeito: cortar o texto para 5 níveis |
| Controle de Dano | 1 × 5 | só texto. Escolhe quanto do dano aplicar | SEM EFEITO | preço certo |
| Último Sigilo | 1 × 5 | só texto. Esconde a magia | SEM EFEITO | preço certo |
| Escaramuça | 3 × 3 | só texto. Fintas e manobras | SEM EFEITO | preço certo |
| Previsão em Combate | 3 × 15 | só texto. Diz +1 por 15 pontos; no livro, cada nível abre uma forma de previsão | CARA | opinião: trocar o texto: "por nível, 1 forma: defensiva, reativa ou ofensiva". Aí o preço fica certo |
| Armas Improvisadas | 10 × 4 | o texto diz "com armas improvisadas", mas a ficha soma +1 B.B.A sempre. É um segundo Treinamento Ofensivo. O dado também não tem nome nem faces | REPETIDA | defeito: tirar o +1 fixo; dado "Dano improvisado" de D3 a D10; custo 4 → 3 |
| Dano Não Letal | 1 × 5 | só texto. Derruba sem matar | SEM EFEITO | preço certo |
| Ação em Cadeia | 1 × 10 | só texto. Age e ataca no ataque extra | SEM EFEITO | preço certo |
| Atenção Difusa | 10 × 5 | só texto. 5 pontos por 1 metro de atenção | CARA | opinião: custo 5 → 2 |
| Senso Numérico | 1 × 10 | só texto. Conta exata de cabeça | CARA | opinião: custo 10 → 4 |
| Pensamento Bifurcado | 1 × 10 | só texto. Duas ações na mesma vez | SEM EFEITO | preço certo |
| Memória Eidética | 1 × 10 | só texto. Memória de todos os sentidos | SEM EFEITO | preço certo |
| Consciência de Combate | 5 × 5 | só texto. Estima o bônus do alvo | SEM EFEITO | preço certo |
| Ameaça Ofensiva | 1 × 5 | só texto. Parte da Ameaça entra no ataque percebido | SEM EFEITO | preço certo |
| Instintos de Guerra | 3 × 5 | só texto. Troca de ação | SEM EFEITO | preço certo |
| Propriocepção Física | 1 × 5 | só texto. Estanca o próprio sangue | SEM EFEITO | preço certo |
| Foco Lendário | 3 × 5 | só texto. Soma aptidão ao bônus, contra "aptidão só serve para teste" | SEM EFEITO | opinião: decisão 5 |
| Herdeiro de Adônis | 3 × 5 | igual ao Foco, nos bônus físicos | SEM EFEITO | opinião: decisão 5 |
| Herdeiro de Sísifo | 3 × 5 | igual ao Foco, nos bônus mentais | SEM EFEITO | opinião: decisão 5 |
| Instinto Anti-Heroico | 1 × 5 | só texto. Ataca para salvar um aliado | SEM EFEITO | preço certo |
| Corpo Forjado | 1 × 10 | só texto. Muda o tipo do dano de contusão | SEM EFEITO | preço certo |
| Elemento Natural: Fogo | não se compra | raça: só texto | SEM EFEITO | nenhum |
| Imunidade Elemental: Fogo | não se compra | raça: só texto | SEM EFEITO | nenhum |
| Estômago de Dragão | não se compra | raça: só texto | SEM EFEITO | nenhum |
| Membro Adicional: Asas | não se compra | raça: só texto (voo) | SEM EFEITO | nenhum |
| Adaptação Atmosférica | não se compra | raça: só texto | SEM EFEITO | nenhum |
| Combate Alado | não se compra | raça: +1 B.B.A e +1 Esquiva sempre, e o texto diz "com as asas" | CERTA | defeito: trocar o texto para "vale sempre" |
| Piercings Raciais | não se compra | raça: só texto | SEM EFEITO | nenhum |
| Corpo Esguio | não se compra | raça: só texto | SEM EFEITO | nenhum |
| Vagante entre Mundos | não se compra | raça: só texto | SEM EFEITO | nenhum |
| Adaptabilidade Humana | não se compra | raça: promete +2 em 1 aptidão e não soma | SEM EFEITO | defeito: o Mestre lança o +2 na aptidão escolhida; dizer isso no texto |
| Resiliência Humana | não se compra | raça: só texto | SEM EFEITO | nenhum |
| Versatilidade Humana | não se compra | raça: "sem restrição racial", mas nenhuma vantagem tem essa restrição. Não faz nada nem na mesa | SEM EFEITO | defeito: trocar o texto pelo que a raça já dá: +1 ponto de vantagem em cada marco |
| Espírito Inabalável | não se compra | raça: +5 contra efeito mental, só texto | SEM EFEITO | nenhum |
| Legado de Civilização | não se compra | raça: +3 em testes sociais, só texto | SEM EFEITO | nenhum |
| Armas Naturais Aprimoradas | não se compra | raça: +3 B.B.A sempre, e o texto diz "garras e presas" | CERTA | defeito: trocar o texto para "vale sempre" |
| Deslocamento Especial | não se compra | raça: só texto | SEM EFEITO | nenhum |
| Ataque Adicional Racial | não se compra | raça: só texto | SEM EFEITO | nenhum |
| Membros Adicionais: Braços | não se compra | raça: só texto | SEM EFEITO | nenhum |
| Corpo Fraco | não se compra | -2 Vigor, não devolve ponto (decisão sua) | CERTA | nenhum |
| Desajeitado | não se compra | -2 Agilidade | CERTA | nenhum |
| Saúde Frágil | não se compra | -5 de vida por nível | CERTA | nenhum |
| Sangue Pesado | não se compra | +3 Força e -1 Agilidade, de graça: a desvantagem dá lucro | BARATA | opinião: Agilidade -1 → -3 |
| Maldição do Vazio | não se compra | -5 de essência por nível, só o Mestre dá | CERTA | nenhum |
| o Matador de Dragões | não se compra | título: +1 B.B.A | CERTA | nenhum |
| o Andarilho | não se compra | título: só nome | SEM EFEITO | nenhum |
| o Perjuro | não se compra | título: -1 Reflexo | CERTA | nenhum |

### Defeito D1: 20 requisitos que ninguém cobra
O sistema cobra atributo, aptidão, nível, classe, raça, outra vantagem, renascimento e ascensão. **Não cobra bônus** ("B.B.A 15+"). Por isso a conversão:

| Vantagem | O texto pede | Cobrar assim |
|---|---|---|
| Força Máxima; Tenacidade; Destreza Felina; Gamaiel | 10 no atributo | Força 10; Vigor 10; Agilidade 10; Sabedoria 10 (igual ao texto) |
| Saúde de Ferro; Sentidos Aguçados; Saque Rápido | 3 ou 10 no atributo | Vigor 3; Sabedoria 3; Agilidade 10 (igual ao texto) |
| Lógico; Sentai | Raciocínio 5 | Inteligência 15 |
| Nyck | Raciocínio 7 | Inteligência 21 |
| Memória Fotográfica | Raciocínio 10 | Inteligência 30 |
| Manipulação | B.B.M 8 | nível 3 |
| Ataque Adicional; Contra-Ataque | ataque 15 ou 18 | nível 5 |
| Instinto Heroico; Deflexão; Sobrevivência; Reflexos Aprimorados; Reflexos Especiais | bônus 7 ou 10 | nível 3 |
| Interceptação | Reflexo ou Percepção 30 | nível 10 |

- Quem já tem continua com a vantagem. Para **subir** de nível, porém, o requisito é conferido.
- Nível volta a 1 no renascimento. Quem renasceu espera chegar ao nível pedido para comprar ou subir.
- Cobrar o bônus de verdade **precisa de regra nova**.
- Em dois jogos do site, as vantagens de renascimento também não cobram renascimento. O botão que corrige isso já existe.

### Achado de código
Toda vantagem com dado também grava um "dado disponível" nas prospecções da ficha. Não achei tela nem conta que use esse valor. Conferir antes de criar mais vantagens com dado.

### Sem o balanceamento
- **Ataque Adicional** passa de 6,6 a 15,8 para **10,9 a 45,9** de dano por 10 pontos. Aí o custo 15 é urgente.
- **Treinamento Defensivo** volta a +1 e fica CARO: 4 pontos por +1, contra 2 pontos por +2 no Evasivo.
- Os outros vereditos não mudam.

---

## 3. Buracos

### Estilos defasados, com número
Média das classes de cada tipo, com o balanceamento e os pontos gastos num caminho comum.

**a) Lutador leve na defesa.** Caçador, Dialteruz, Lonart, Artista Marcial, Venumbra e Tryfler têm Esquiva, Percepção ou Defesa como bônus de classe, e nenhuma delas entra na luta. Só Bloqueio e Reflexo defendem.

| Nível | Defesa deles | Defesa dos outros lutadores | São acertados | Os outros |
|---|---|---|---|---|
| 5 | 10 | 17 | 83% | 62% |
| 10 | 21 | 33 | 83% | 60% |
| 20 | 47 | 70 | 84% | 56% |
| 35 | 88 | 124 | 84% | 41% |
| Mesa, nv 1 | 110 | 111 | 39% | 37% |
| Mesa, nv 35 | 176 | 212 | 84% | 50% |

**b) Mago no tempo em pé.** Rodadas até cair, contra um lutador médio que use Ataque Adicional:

| Nível | 5 | 10 | 20 | 35 | Mesa, nv 1 | Mesa, nv 35 |
|---|---|---|---|---|---|---|
| Lutador | 2,2 | 2,9 | 4,1 | 5,9 | 5,7 | 6,9 |
| Mago | 1,3 | 1,7 | 1,7 | 2,1 | 4,9 | 2,7 |

**c) Mago no dano em um alvo.** No nível 35, depois do balanceamento, o lutador médio causa 70 por rodada e a maga média, 33 (`BALANCEAMENTO.md`). Isso contraria "magia causa mais que arma".

**d) Mago nas opções.** Só de luta com arma há 13 vantagens, que somam 163 pontos. Só de magia há 6, que somam 101.

**e) Cura.** A cura média devolve 19% do que um lutador causa numa rodada no nível 5, 18% no 20 e 32% no 35. Curar quase nunca vale a vez.

### Outros buracos
- **Exploração e sobrevivência:** Destreza Felina e Sentidos Aguçados, e mais nada no primeiro ciclo.
- **Social:** só dinheiro, contatos e Manipulação. Nada que se use no meio de uma conversa.
- **Apoio:** duas reações para salvar alguém. Nada para curar, comandar ou ceder recurso.
- **Ofício:** o ofício existe, mas não faz nada em viagem.
- **Humano:** duas das vantagens de raça não fazem o que dizem. O começo fraco é decisão sua e fica.
- **Ascensão:** nenhuma vantagem pede ascensão, e é onde a mesa está.

### Defasagem que uma vantagem não resolve
Warlock, Lignus, Hydroarcanis e Enirah causam de 18 a 25 por rodada no nível 35, contra 49 dos magos de dano. São classes de controle e de cura. O conserto está nas habilidades delas, não aqui.

---

## 4. Amostra

### As 20 gerais
Qualquer classe compra. Todas usam só o que o sistema já tem. Somam 204 pontos.

**1. Ler o Adversário** (`VLAD`) · Combate · Ação · 3 níveis × 3
- **Quando se usa:** Você encara alguém que nunca enfrentou e quer saber como bater.
- **Por que ela, e não mais um bônus:** um +1 não diz onde bater; ela poupa golpes do grupo inteiro.
- **Efeito:** 1 vez por inimigo, gaste a ação Independente e teste Observação contra Blefar. Passou: o Mestre conta 1 coisa por nível. 1: qual defesa dele é a pior. 2: a que ele resiste. 3: se já perdeu metade da vida.
- **Requisito:** nenhum. **Para quem:** quem ataca ou comanda.
- **Contrapeso:** gasta a ação; falhou, não tenta de novo naquele inimigo.
- **Quem aplica:** Mestre.

**2. Trocar de Lugar** (`VTDL`) · Combate · Reação · 1 nível × 5
- **Quando se usa:** O mago ficou cercado e você está ao lado.
- **Por que ela, e não mais um bônus:** muda quem apanha, coisa que nenhum bônus faz.
- **Efeito:** 1 vez por rodada, antes de qualquer dado, troque de lugar com alguém a 1 passo que aceite. Ninguém reage à troca.
- **Requisito:** nenhum. **Para quem:** todos; salva quem é frágil.
- **Contrapeso:** quem entra no lugar passa a ser o alvo.
- **Quem aplica:** Mestre.

**3. Briga Suja** (`VBSJ`) · Combate · Ação · 3 níveis × 4
- **Quando se usa:** O golpe não vai matar, mas o inimigo não pode continuar em pé.
- **Por que ela, e não mais um bônus:** tira a vez ou a arma de um inimigo que você não derrubaria agora.
- **Efeito:** Ao acertar, troque o dano por um truque. 1: Caído. 2: derruba o que ele tem na mão. 3: Cego por 1 rodada. Cada truque, 1 vez por inimigo.
- **Requisito:** nenhum. **Para quem:** lutador sem magia e ladrão.
- **Contrapeso:** você abre mão de todo o dano daquele golpe.
- **Quem aplica:** Mestre.

**4. Escudo Vivo** (`VESV`) · Defesa · Reação · 2 níveis × 5
- **Quando se usa:** O golpe vai derrubar um amigo e você aguenta.
- **Por que ela, e não mais um bônus:** protege outra pessoa; o seu Bloqueio só protege você.
- **Efeito:** 1 vez por rodada, receba no lugar de alguém a 1 passo o golpe que já o acertou. No nível 2, o golpe perde 1D6.
- **Requisito:** Vigor 5. **Para quem:** quem tem vida e defesa.
- **Contrapeso:** o dano é seu e você não reage até a sua próxima vez. Diferente do Instinto Heroico, não gasta ação.
- **Quem aplica:** Mestre.

**5. Não Cair Ainda** (`VNCA`) · Defesa · Vantagem Geral · 1 nível × 8
- **Quando se usa:** A vida acabou e falta uma ação para salvar todos.
- **Por que ela, e não mais um bônus:** garante a última ação, que vale mais do que alguns pontos de vida.
- **Efeito:** 1 vez por descanso, ao chegar a 0 de vida, fique em pé até o fim da sua próxima vez. Depois você cai.
- **Requisito:** nível 5. **Para quem:** quem fica na frente.
- **Contrapeso:** não recupera vida: só adia a queda. Quem cair assim recebe metade da primeira cura.
- **Quem aplica:** Mestre.

**6. Cabeça Dura** (`VCDU`) · Defesa · Vantagem Geral · 3 níveis × 3
- **Quando se usa:** Pancada na cabeça, porta fechada, taverna em briga.
- **Por que ela, e não mais um bônus:** perder a vez custa mais que um ponto de ataque.
- **Efeito:** +5 de vida na Cabeça por nível. E 1 vez por combate, por nível, ignore Atordoado.
- **Requisito:** nenhum. **Para quem:** quem luta de perto; mago que não pode perder a vez.
- **Contrapeso:** protege um membro só; não soma na vida total.
- **Quem aplica:** Sistema (vida da Cabeça) e Mestre (Atordoado).

**7. Mapa na Cabeça** (`VMCA`) · Exploração · Vantagem Geral · 2 níveis × 3
- **Quando se usa:** O túnel desabou e ninguém sabe voltar.
- **Por que ela, e não mais um bônus:** nenhum teste perdido faz o grupo andar em círculos.
- **Efeito:** 1: você sempre refaz um caminho por onde passou. 2: 1 vez por viagem, encontra um atalho; o Mestre diz o que há nele.
- **Requisito:** nenhum. **Para quem:** batedor, voador, quem guia o grupo.
- **Contrapeso:** o atalho tem sempre um problema.
- **Quem aplica:** Mestre.

**8. Olho para Armadilha** (`VOAR`) · Exploração · Vantagem Geral · 3 níveis × 3
- **Quando se usa:** O corredor está quieto demais.
- **Por que ela, e não mais um bônus:** avisa antes do dano, quando ainda dá para escolher.
- **Efeito:** Ao entrar num lugar, pergunte "tem algo errado aqui?". O Mestre responde sim ou não. 1 pergunta por nível, por descanso.
- **Requisito:** nenhum. **Para quem:** quem vai na frente.
- **Contrapeso:** a resposta não diz o quê nem onde.
- **Quem aplica:** Mestre.

**9. Rosto Conhecido** (`VRCO`) · Social · Vantagem Histórica · 3 níveis × 4
- **Quando se usa:** Chegaram a uma cidade sem dinheiro e sem amigos.
- **Por que ela, e não mais um bônus:** abre uma porta que dinheiro e dado não abrem.
- **Efeito:** 1 vez por nível, por aventura, diga que conhece alguém ali. O Mestre cria a pessoa, e ela ajuda com 1 favor.
- **Requisito:** nenhum. **Para quem:** negociante, nobre, ladrão, qualquer um com passado.
- **Contrapeso:** cada favor vira uma dívida. O Vínculo é com uma organização só; este é com gente solta.
- **Quem aplica:** Mestre.

**10. Palavra que Pesa** (`VPQP`) · Social · Vantagem Geral · 2 níveis × 4
- **Quando se usa:** A conversa deu errado e as espadas vão sair.
- **Por que ela, e não mais um bônus:** dá uma segunda chance quando a cena já estava perdida.
- **Efeito:** 1 vez por sessão, por nível, repita um teste seu de Diplomacia, Blefar ou Atuação que falhou, com um argumento novo.
- **Requisito:** nenhum. **Para quem:** quem fala pelo grupo.
- **Contrapeso:** falhou de novo, o outro lado fica hostil e não negocia mais hoje.
- **Quem aplica:** Mestre.

**11. Sono Leve** (`VSLV`) · Sobrevivência · Vantagem Geral · 1 nível × 4
- **Quando se usa:** O ataque vem no meio da noite.
- **Por que ela, e não mais um bônus:** o inimigo não ganha a primeira rodada contra você.
- **Efeito:** Dormindo, você nunca é surpreendido e acorda já com uma arma ou objeto na mão.
- **Requisito:** nenhum. **Para quem:** todos; vale na estrada e na masmorra.
- **Contrapeso:** só vale para você; os outros continuam dormindo.
- **Quem aplica:** Mestre.

**12. Vida na Estrada** (`VVES`) · Sobrevivência · Vantagem Geral · 3 níveis × 3
- **Quando se usa:** Três dias de caminho e a comida acabou.
- **Por que ela, e não mais um bônus:** o grupo chega inteiro, sem gastar poção nem dia.
- **Efeito:** Por nível, 2 pessoas comem e descansam bem mesmo em lugar ruim, sem teste. No nível 3, também contra frio e calor.
- **Requisito:** nenhum. **Para quem:** caçador, batedor, grupo sem cidade por perto.
- **Contrapeso:** exige 2 horas de trabalho e um lugar com vida.
- **Quem aplica:** Mestre.

**13. Conserto de Campanha** (`VCCA`) · Ofício · Vantagem Histórica · 3 níveis × 4
- **Quando se usa:** A armadura rachou longe de qualquer ferreiro.
- **Por que ela, e não mais um bônus:** a armadura volta a valer no meio da viagem.
- **Efeito:** Num descanso, recupere 1D4 de durabilidade em 1 item por nível, sem oficina.
- **Requisito:** Ofícios nível 1. **Para quem:** ferreiro, artesão, lutador que gasta equipamento.
- **Contrapeso:** não conserta item já destruído nem mágico.
- **Quem aplica:** Mestre; a durabilidade se muda na ficha.

**14. Feito sob Medida** (`VFSM`) · Ofício · Vantagem Histórica · 3 níveis × 5
- **Quando se usa:** Você quer entrar no baile com uma lâmina.
- **Por que ela, e não mais um bônus:** resolve o problema com uma ideia, não com um teste.
- **Efeito:** Por nível, 1 item seu ganha uma função a mais: esconder algo, desmontar, boiar, servir de corda. Troca-se num descanso.
- **Requisito:** Ofícios nível 1. **Para quem:** inventor, ladrão, negociante.
- **Contrapeso:** não aumenta ataque, defesa nem dano.
- **Quem aplica:** Mestre.

**15. Primeiros Socorros** (`VPSC`) · Apoio · Vantagem Geral · 3 níveis × 4
- **Quando se usa:** O curandeiro caiu primeiro.
- **Por que ela, e não mais um bônus:** qualquer um segura o grupo quando a cura falta.
- **Efeito:** Gaste a ação em alguém ao lado: ele deixa de Sangrar e recupera o dado "Socorro": D4, D6 ou D8, pelo nível. Cada pessoa, 1 vez por descanso.
- **Requisito:** nenhum. **Para quem:** todos; o grupo sem curandeiro mais ainda.
- **Contrapeso:** gasta a sua ação, e não reergue quem já morreu.
- **Quem aplica:** Sistema (mostra o dado) e Mestre.

**16. Voz de Comando** (`VVCM`) · Apoio · Ação · 2 níveis × 5
- **Quando se usa:** O inimigo abriu a guarda e o melhor golpe é o do outro.
- **Por que ela, e não mais um bônus:** usa o golpe do mais forte do grupo no momento certo.
- **Efeito:** 1 vez por combate, gaste a sua ação Padrão: 1 aliado que o ouça age logo depois de você. No nível 2, são 2 aliados.
- **Requisito:** nível 5. **Para quem:** líder, estrategista, mago sem essência.
- **Contrapeso:** você não ataca naquela vez, e eles não agem de novo na mesma rodada.
- **Quem aplica:** Mestre.

**17. Emprestar Essência** (`VEES`) · Magia · Vantagem Geral · 3 níveis × 3
- **Quando se usa:** A maga secou e você nunca usa a sua essência.
- **Por que ela, e não mais um bônus:** transforma um recurso parado na magia de outra pessoa.
- **Efeito:** Tocando alguém, passe até 5 de essência por nível. 1 vez por rodada.
- **Requisito:** nenhum. **Para quem:** lutador, que chega ao nível 35 com 58 de essência e pouco uso.
- **Contrapeso:** você perde o que passou; não passa do máximo do outro.
- **Quem aplica:** Mestre; cada um muda a essência na ficha.

**18. Ritual sem Pressa** (`VRSP`) · Magia · Vantagem Geral · 2 níveis × 5
- **Quando se usa:** Fora da luta, o tempo vale menos que a essência.
- **Por que ela, e não mais um bônus:** permite usar habilidade fora da luta sem chegar vazio nela.
- **Efeito:** Fora de combate, gaste 10 minutos por nível da vantagem: uma habilidade sua custa metade da essência, com mínimo de 1. O nível 2 vale também para as que custam 10 ou mais.
- **Requisito:** nenhum. **Para quem:** quem usa habilidade para explorar, criar ou curar.
- **Contrapeso:** barulho, luz e tempo: qualquer interrupção perde tudo.
- **Quem aplica:** Mestre; o jogador lança a essência.

**19. Lembrança de Outra Vida** (`VLOV`) · Renascimento · Vantagem de Renascimento · 3 níveis × 5
- **Quando se usa:** Ninguém ali sabe ler aquele símbolo. Você já soube.
- **Por que ela, e não mais um bônus:** faz o passado do personagem entrar na história.
- **Efeito:** 1 vez por nível, por sessão, declare que viveu algo parecido em outra vida. O Mestre conta 1 fato verdadeiro sobre o lugar, a pessoa ou a coisa.
- **Requisito:** 1 renascimento. **Para quem:** quem já renasceu; ótima na mesa atual.
- **Contrapeso:** o Mestre escolhe o fato, e às vezes ele dói.
- **Quem aplica:** Mestre.

**20. Marca da Ascensão** (`VMAS`) · Renascimento · Vantagem de Renascimento · 2 níveis × 10
- **Quando se usa:** Vinte guardas cercam o grupo e a cena não merece uma batalha.
- **Por que ela, e não mais um bônus:** encerra uma cena inteira sem rolar dano.
- **Efeito:** 1 vez por descanso, mostre quem você é. 1: quem tem menos da metade da sua Ameaça fica Amedrontado. 2: os que falharem em Auto Controle fogem ou se rendem.
- **Requisito:** 1 ascensão. **Para quem:** personagem ascendido.
- **Contrapeso:** todos ao redor passam a saber quem você é.
- **Quem aplica:** Mestre.

### As 6 específicas
Só para os estilos com defasagem provada. Somam 80 pontos.

**Passo Leve** (`VPLE`) · Reação · 2 níveis × 6
- **Efeito:** `floor(nivel * 0.5 * nivel_vantagem)` no Reflexo. No nível 20, +20; no 35, +35.
- **Requisito:** classe: Caçador, Dialteruz, Lonart, Artista Marcial, Venumbra ou Tryfler.
- **Contrapeso:** não reduz dano, e até o nível 10 rende menos que o Treinamento Evasivo.
- **Quem aplica:** Sistema.

**Manto de Essência** (`VMAN`) · Treinamento Mental · 3 níveis × 4
- **Efeito:** Ao levar dano, gaste essência: 1 de essência tira 1 de dano, até 5 por nível da vantagem e sem passar do seu nível. 1 vez por rodada.
- **Requisito:** Sabedoria 5 ou Inteligência 5.
- **Contrapeso:** gasta a mesma essência que faria dano.
- **Quem aplica:** Mestre; o jogador lança a essência.

**Preparo Profundo** (`VPRP`) · Treinamento Mental · 2 níveis × 8
- **Efeito:** Habilidade com preparo causa mais dados: +1 a cada 4 no nível 1 (8d10 vira 10d10), +1 a cada 2 no nível 2 (12d10).
- **Requisito:** nível 17 e classe: Tyler, Shusai, O Coletor, Noel ou Hydroarcanis.
- **Contrapeso:** continua perdendo a vez do preparo, e a magia ainda pode ser interrompida.
- **Quem aplica:** Mestre.

**Mãos que Curam** (`VMQC`) · Treinamento Mental · 5 níveis × 3
- **Efeito:** Cada cura sua soma o dado "Cura": D4, D6, D8, D10 e D12, pelo nível.
- **Requisito:** classe: Kyrie, Hydroarcanis, Enirah, Noel ou Ceifador Sombrio.
- **Contrapeso:** 1 vez por rodada, em 1 pessoa.
- **Quem aplica:** Sistema (mostra o dado) e Mestre.

**Segurar a Magia** (`VSMG`) · Reação · 2 níveis × 5
- **Efeito:** Deixe uma magia pronta, já paga, e solte como reação até o fim da rodada seguinte. No nível 2, segura por 3 rodadas.
- **Requisito:** Sabedoria 10 ou Inteligência 10.
- **Contrapeso:** se sofrer dano antes, d20 + B.B.M contra 10 + o dano, ou perde a magia e a essência.
- **Quem aplica:** Mestre.

**Desfazer Magia** (`VDSM`) · Reação · 3 níveis × 5
- **Efeito:** Quando alguém a até 9 m solta uma magia, gaste a mesma essência e dispute B.B.M contra B.B.M. Venceu: ela não acontece. 1 vez por combate, por nível.
- **Requisito:** Sabedoria 10 ou Inteligência 10.
- **Contrapeso:** você paga mesmo se perder a disputa.
- **Quem aplica:** Mestre.

### Quanto cada específica recupera
| Específica | Defasagem | Antes → depois | Recupera |
|---|---|---|---|
| Passo Leve | defesa do lutador leve, contra a dos outros | nv 5: 10 → 12 de 17 · nv 10: 21 → 26 de 33 · nv 20: 47 → 67 de 70 · nv 35: 88 → 123 de 124 · mesa 35: 176 → 211 de 212 | 30%, 41%, 90%, 98%, 98% |
| Manto de Essência | rodadas em pé | nv 5: 1,3 → 1,5 de 2,2 · nv 20: 1,7 → 2,5 de 4,1 · nv 35: 2,1 → 3,0 de 5,9 · mesa 35: 2,7 → 3,8 de 6,9 | 29%, 33%, 24%, 27% |
| Preparo Profundo | dano em um alvo | nv 17: 25 → 36 · nv 26: 37 → 54 · nv 35: 49 → 60, contra 70 do lutador | cerca de metade no 35 |
| Mãos que Curam | cura, em parte do dano de uma rodada | nv 5: 19% → 42% · nv 20: 18% → 35% · nv 35: 32% → 46% | não havia média para comparar; a cura segue abaixo do dano |
| Segurar a Magia, Desfazer Magia | opções de compra | com as outras de magia: 6 → 12 opções, 101 → 173 pontos, contra 13 e 163 da arma | iguala |

- Nenhuma passa a média dos outros. A soma de pontos da magia passa em 10, mas isso é preço, não poder.
- **Passo Leve** só recupera pouco até o nível 10. Nessa fase, o Treinamento Evasivo rende mais por ponto.
- **Preparo Profundo** compara meus magos de dano com o lutador do `BALANCEAMENTO.md`. São duas simulações; trate como estimativa. Como pede nível 17, quem renasceu espera voltar a ele.
- As classes comuns do padrão (Arqueiro, Monge e outras) não têm habilidades prontas, e por isso ficaram fora da média.
- **Sem o balanceamento**, o Passo Leve quase não ajuda: todos são acertados em 95% das vezes a partir do nível 15.

### Cinco compras para cada classe, em cada fase
**Começo:** níveis 1 a 10. **Meio:** 11 a 35. **Mesa:** depois de renascer, incluindo a ascensão d10. O primeiro nível das 5 do começo custa no máximo 21 pontos, e o nível 10 dá de 19 a 32. Quem já ganha a vantagem da classe sobe o nível dela.

| Classe | Começo | Meio | Mesa |
|---|---|---|---|
| Caçador | Ler o Adversário, Sentidos Aguçados, Olho para Armadilha, Mapa na Cabeça, Sono Leve | Passo Leve, Ataque Adicional, Destreza Felina, Saque Rápido, Vida na Estrada | Controle de Dano, Atenção Difusa, Previsão em Combate, Lembrança de Outra Vida, Ameaça Ofensiva |
| Guerreiro Atlas | Saúde de Ferro, Treinamento em Combate Defensivo, Briga Suja, Escudo Vivo, Cabeça Dura | Ataque Adicional, Não Cair Ainda, Capacidade de Força Máxima, Contra-Ataque, Tenacidade | Corpo Forjado, Instintos de Guerra, Marca da Ascensão, Consciência de Combate, Lembrança de Outra Vida |
| Liberun | Saúde de Ferro, Treinamento em Combate Defensivo, Briga Suja, Escudo Vivo, Cabeça Dura | Ataque Adicional, Não Cair Ainda, Capacidade de Força Máxima, Contra-Ataque, Capangas | Corpo Forjado, Instintos de Guerra, Marca da Ascensão, Consciência de Combate, Lembrança de Outra Vida |
| Batedor | Saúde de Ferro, Treinamento em Combate Defensivo, Vida na Estrada, Escudo Vivo, Cabeça Dura | Ataque Adicional, Não Cair Ainda, Capacidade de Força Máxima, Contra-Ataque, Tenacidade | Corpo Forjado, Instintos de Guerra, Marca da Ascensão, Consciência de Combate, Lembrança de Outra Vida |
| Phaedrus | Ofícios, Conserto de Campanha, Treinamento Mágico, Rosto Conhecido, Ler o Adversário | Feito sob Medida, Treino de Ofício, Voz de Comando, Ritual sem Pressa, Vínculo com Organização | Senso Numérico, Memória Eidética, Pensamento Bifurcado, Lembrança de Outra Vida, Foco Lendário |
| Tyler | Treinamento Mágico, Concentração, Manto de Essência, Ritual sem Pressa, Trocar de Lugar | Sabedoria de Gamaiel, Preparo Profundo, Segurar a Magia, Desfazer Magia, Reflexos Especiais | Último Sigilo, Pensamento Bifurcado, Memória Eidética, Lembrança de Outra Vida, Marca da Ascensão |
| Dialteruz | Treinamento em Combate Evasivo, Trocar de Lugar, Saque Rápido, Briga Suja, Sono Leve | Passo Leve, Ataque Adicional, Contra-Ataque, Não Cair Ainda, Instinto de Sobrevivência | Escaramuça, Ação em Cadeia, Instintos de Guerra, Lembrança de Outra Vida, Marca da Ascensão |
| Kaymer | Ler o Adversário, Sentidos Aguçados, Olho para Armadilha, Mapa na Cabeça, Sono Leve | Ataque Adicional, Treinamento em Combate Evasivo, Não Cair Ainda, Saque Rápido, Vida na Estrada | Controle de Dano, Atenção Difusa, Previsão em Combate, Lembrança de Outra Vida, Ameaça Ofensiva |
| Shusai | Treinamento Mágico, Concentração, Manto de Essência, Ritual sem Pressa, Trocar de Lugar | Sabedoria de Gamaiel, Preparo Profundo, Segurar a Magia, Desfazer Magia, Reflexos Especiais | Último Sigilo, Pensamento Bifurcado, Memória Eidética, Lembrança de Outra Vida, Marca da Ascensão |
| Yliako | Treinamento em Combate Evasivo, Trocar de Lugar, Saque Rápido, Briga Suja, Sono Leve | Ataque Adicional, Contra-Ataque, Destreza Felina, Instinto de Sobrevivência, Ambidestria | Escaramuça, Ação em Cadeia, Instintos de Guerra, Lembrança de Outra Vida, Marca da Ascensão |
| O Coletor | Treinamento Mágico, Concentração, Manto de Essência, Ritual sem Pressa, Trocar de Lugar | Sabedoria de Gamaiel, Preparo Profundo, Segurar a Magia, Desfazer Magia, Reflexos Especiais | Último Sigilo, Pensamento Bifurcado, Senso Numérico, Lembrança de Outra Vida, Marca da Ascensão |
| Noel | Treinamento Mágico, Concentração, Manto de Essência, Ritual sem Pressa, Treinamento em Manipulação | Sabedoria de Gamaiel, Preparo Profundo, Segurar a Magia, Desfazer Magia, Reflexos Especiais | Último Sigilo, Pensamento Bifurcado, Memória Eidética, Lembrança de Outra Vida, Marca da Ascensão |
| Tenart | Ofícios, Conserto de Campanha, Primeiros Socorros, Rosto Conhecido, Ler o Adversário | Feito sob Medida, Treino de Ofício, Voz de Comando, Ritual sem Pressa, Vínculo com Organização | Senso Numérico, Memória Eidética, Pensamento Bifurcado, Lembrança de Outra Vida, Foco Lendário |
| Espadart | Treinamento em Combate Evasivo, Trocar de Lugar, Saque Rápido, Briga Suja, Sono Leve | Ataque Adicional, Não Cair Ainda, Destreza Felina, Instinto de Sobrevivência, Ambidestria | Escaramuça, Ação em Cadeia, Instintos de Guerra, Lembrança de Outra Vida, Marca da Ascensão |
| Lonart | Ler o Adversário, Sentidos Aguçados, Olho para Armadilha, Mapa na Cabeça, Sono Leve | Passo Leve, Ataque Adicional, Destreza Felina, Saque Rápido, Vida na Estrada | Controle de Dano, Atenção Difusa, Previsão em Combate, Lembrança de Outra Vida, Ameaça Ofensiva |
| Artista Marcial | Treinamento em Combate Evasivo, Trocar de Lugar, Saque Rápido, Briga Suja, Sono Leve | Passo Leve, Ataque Adicional, Contra-Ataque, Não Cair Ainda, Instinto de Sobrevivência | Escaramuça, Ação em Cadeia, Instintos de Guerra, Lembrança de Outra Vida, Marca da Ascensão |
| Tecnomancer | Cabeça Dura, Conserto de Campanha, Manto de Essência, Rosto Conhecido, Ler o Adversário | Feito sob Medida, Treino de Ofício, Voz de Comando, Ritual sem Pressa, Vínculo com Organização | Senso Numérico, Memória Eidética, Pensamento Bifurcado, Lembrança de Outra Vida, Foco Lendário |
| Samurai | Treinamento em Combate Evasivo, Trocar de Lugar, Saque Rápido, Briga Suja, Sono Leve | Ataque Adicional, Não Cair Ainda, Destreza Felina, Instinto de Sobrevivência, Ambidestria | Escaramuça, Ação em Cadeia, Instintos de Guerra, Lembrança de Outra Vida, Marca da Ascensão |
| Enirah | Treinamento Mágico, Concentração, Mãos que Curam, Primeiros Socorros, Manto de Essência | Sabedoria de Gamaiel, Segurar a Magia, Desfazer Magia, Voz de Comando, Ritual sem Pressa | Pensamento Bifurcado, Último Sigilo, Lembrança de Outra Vida, Instinto Anti-Heroico, Marca da Ascensão |
| Lignus | Treinamento Mágico, Concentração, Manto de Essência, Ritual sem Pressa, Treinamento em Percepção Mágica | Sabedoria de Gamaiel, Segurar a Magia, Desfazer Magia, Reflexos Especiais, Voz de Comando | Último Sigilo, Pensamento Bifurcado, Memória Eidética, Lembrança de Outra Vida, Marca da Ascensão |
| Venumbra | Treinamento em Combate Evasivo, Trocar de Lugar, Saque Rápido, Briga Suja, Sono Leve | Passo Leve, Ataque Adicional, Contra-Ataque, Não Cair Ainda, Instinto de Sobrevivência | Escaramuça, Ação em Cadeia, Instintos de Guerra, Lembrança de Outra Vida, Marca da Ascensão |
| Warlock | Treinamento Mágico, Concentração, Manto de Essência, Ritual sem Pressa, Treinamento em Percepção Mágica | Sabedoria de Gamaiel, Segurar a Magia, Desfazer Magia, Reflexos Especiais, Voz de Comando | Último Sigilo, Pensamento Bifurcado, Memória Eidética, Lembrança de Outra Vida, Marca da Ascensão |
| Hydroarcanis | Treinamento Mágico, Concentração, Mãos que Curam, Primeiros Socorros, Manto de Essência | Sabedoria de Gamaiel, Segurar a Magia, Desfazer Magia, Voz de Comando, Preparo Profundo | Pensamento Bifurcado, Último Sigilo, Lembrança de Outra Vida, Instinto Anti-Heroico, Marca da Ascensão |
| Kyrie | Treinamento em Combate Defensivo, Mãos que Curam, Primeiros Socorros, Escudo Vivo, Cabeça Dura | Não Cair Ainda, Voz de Comando, Emprestar Essência, Instinto Heroico, Segurar a Magia | Instinto Anti-Heroico, Instintos de Guerra, Propriocepção Física, Lembrança de Outra Vida, Marca da Ascensão |
| Tryfler | Treinamento em Combate Evasivo, Trocar de Lugar, Saque Rápido, Briga Suja, Sono Leve | Passo Leve, Ataque Adicional, Contra-Ataque, Treinamento em Combate Ofensivo, Instinto de Sobrevivência | Escaramuça, Ação em Cadeia, Instintos de Guerra, Lembrança de Outra Vida, Marca da Ascensão |
| Ceifador Sombrio | Treinamento Mágico, Concentração, Mãos que Curam, Primeiros Socorros, Manto de Essência | Sabedoria de Gamaiel, Segurar a Magia, Desfazer Magia, Voz de Comando, Ritual sem Pressa | Pensamento Bifurcado, Último Sigilo, Lembrança de Outra Vida, Instinto Anti-Heroico, Marca da Ascensão |
| Guerreiro | Saúde de Ferro, Treinamento em Combate Defensivo, Briga Suja, Escudo Vivo, Cabeça Dura | Ataque Adicional, Não Cair Ainda, Capacidade de Força Máxima, Contra-Ataque, Tenacidade | Corpo Forjado, Instintos de Guerra, Marca da Ascensão, Consciência de Combate, Lembrança de Outra Vida |
| Arqueiro | Ler o Adversário, Sentidos Aguçados, Olho para Armadilha, Mapa na Cabeça, Sono Leve | Ataque Adicional, Treinamento em Combate Evasivo, Destreza Felina, Saque Rápido, Vida na Estrada | Controle de Dano, Atenção Difusa, Previsão em Combate, Lembrança de Outra Vida, Ameaça Ofensiva |
| Monge | Treinamento em Combate Evasivo, Trocar de Lugar, Saque Rápido, Briga Suja, Sono Leve | Ataque Adicional, Contra-Ataque, Destreza Felina, Instinto de Sobrevivência, Ambidestria | Escaramuça, Ação em Cadeia, Instintos de Guerra, Lembrança de Outra Vida, Marca da Ascensão |
| Berserker | Saúde de Ferro, Treinamento em Combate Defensivo, Briga Suja, Escudo Vivo, Cabeça Dura | Ataque Adicional, Não Cair Ainda, Capacidade de Força Máxima, Contra-Ataque, Tenacidade | Corpo Forjado, Instintos de Guerra, Marca da Ascensão, Consciência de Combate, Lembrança de Outra Vida |
| Assassino | Treinamento em Combate Evasivo, Briga Suja, Olho para Armadilha, Saque Rápido, Sono Leve | Ataque Adicional, Destreza Felina, Ambidestria, Feito sob Medida, Rosto Conhecido | Escaramuça, Controle de Dano, Atenção Difusa, Lembrança de Outra Vida, Ameaça Ofensiva |
| Fauno (Herdeiro) | Palavra que Pesa, Rosto Conhecido, Treinamento em Manipulação, Ler o Adversário, Sono Leve | Vínculo com Organização, Capangas, Riqueza, Voz de Comando, Trocar de Lugar | Marca da Ascensão, Lembrança de Outra Vida, Memória Eidética, Senso Numérico, Consciência de Combate |
| Mago | Treinamento Mágico, Concentração, Manto de Essência, Ritual sem Pressa, Treinamento em Percepção Mágica | Sabedoria de Gamaiel, Segurar a Magia, Desfazer Magia, Reflexos Especiais, Voz de Comando | Último Sigilo, Pensamento Bifurcado, Memória Eidética, Lembrança de Outra Vida, Marca da Ascensão |
| Feiticeiro | Treinamento Mágico, Concentração, Manto de Essência, Ritual sem Pressa, Treinamento em Percepção Mágica | Sabedoria de Gamaiel, Segurar a Magia, Desfazer Magia, Reflexos Especiais, Voz de Comando | Último Sigilo, Pensamento Bifurcado, Memória Eidética, Lembrança de Outra Vida, Marca da Ascensão |
| Necromante | Treinamento Mágico, Concentração, Manto de Essência, Ritual sem Pressa, Treinamento em Percepção Mágica | Sabedoria de Gamaiel, Segurar a Magia, Desfazer Magia, Reflexos Especiais, Voz de Comando | Último Sigilo, Pensamento Bifurcado, Memória Eidética, Lembrança de Outra Vida, Marca da Ascensão |
| Sacerdote | Treinamento Mágico, Concentração, Primeiros Socorros, Manto de Essência, Palavra que Pesa | Sabedoria de Gamaiel, Segurar a Magia, Desfazer Magia, Voz de Comando, Ritual sem Pressa | Pensamento Bifurcado, Último Sigilo, Lembrança de Outra Vida, Instinto Anti-Heroico, Marca da Ascensão |
| Ladrão | Treinamento em Combate Evasivo, Briga Suja, Olho para Armadilha, Saque Rápido, Sono Leve | Ataque Adicional, Destreza Felina, Ambidestria, Feito sob Medida, Rosto Conhecido | Escaramuça, Controle de Dano, Atenção Difusa, Lembrança de Outra Vida, Ameaça Ofensiva |
| Negociante | Palavra que Pesa, Rosto Conhecido, Treinamento em Manipulação, Ler o Adversário, Sono Leve | Vínculo com Organização, Capangas, Riqueza, Voz de Comando, Trocar de Lugar | Marca da Ascensão, Lembrança de Outra Vida, Memória Eidética, Senso Numérico, Consciência de Combate |

### As 60 que viriam depois
Só nome e ideia. Cada uma passa pela mesma conta antes de virar proposta.

**Quem luta de perto**
- Agarrar e Não Soltar: segura um inimigo, e os dois ficam presos.
- Quebrar o Escudo: golpe que mira o equipamento, não a pessoa.
- Porta de Um Só: em passagem estreita, só um inimigo o alcança.
- Dor de Amigo: 1 golpe imediato em quem derrubou um aliado.
- Duelo Aceito: desafia 1 inimigo; os dois só atacam um ao outro.
- Arma Batizada: uma arma sua que ninguém mais empunha bem.
- Peso do Corpo: empurra 3 m quem você acertar.
- Levantar Lutando: sai de Caído sem perder a vez.

**Quem luta de longe**
- Paciência: 1 rodada mirando; o próximo tiro ignora cobertura.
- Tiro de Aviso: prende o inimigo onde está sem feri-lo.
- Recolher a Munição: recupera metade do que atirou.
- Ninho: escolhe um ponto alto e ninguém chega sem ser visto.
- Corda na Flecha: cria travessia ou prende algo.
- Olho no Vento: atira na chuva e no escuro sem penalidade.

**Quem usa magia**
- Magia Discreta: sem voz ou sem gesto.
- Assinatura: reconhece quem fez uma magia.
- Componente Trocado: usa o que há à mão no lugar do material.
- Magia a Quatro Mãos: dois juntam a essência numa magia só.
- Eco: a magia deixa um rastro que só você lê.
- Sangue por Essência: paga com vida quando a essência acaba.
- Círculo Seguro: desenha um lugar onde o preparo não se perde.
- Guardar no Objeto: 1 magia pequena espera dentro de um item.
- Leitura de Runa: entende para que serve uma escrita mágica.

**Quem cuida do grupo**
- Última Palavra: quem caiu pode dizer algo ou agir 1 vez.
- Dividir a Dor: metade do dano de 1 aliado vem para você.
- Mãos Firmes: trata Envenenado sem remédio.
- Moral da Tropa: tira Amedrontado de quem o ouve.
- Sopa Quente: um descanso curto vale mais com você.
- Sinal Combinado: o grupo se entende sem falar.
- Carregar nas Costas: leva um caído sem perder velocidade.

**Quem fala e negocia**
- Passar por Outro: disfarce pronto em 5 minutos.
- Mentira Bem Contada: prepara uma história que resiste a 3 perguntas.
- Barganha: sempre há um segundo preço.
- Ler a Sala: descobre quem manda ali de verdade.
- Boato: espalha uma notícia que chega na frente.
- Palavra de Honra: promessa sua vale como garantia.
- Hóspede: sempre há um teto para o grupo.
- Bode Expiatório: a culpa cai em outro, por um tempo.

**Quem explora e sobrevive**
- Criado no Mato: +2 em Sobrevivência e Natação por nível, e lê rastros.
- Criado na Rua: +2 em Furtividade e Prestidigitação por nível, e acha o submundo.
- Pés de Gato: anda em telhado e corda sem teste.
- Fôlego Longo: o dobro de tempo debaixo da água.
- Bicho Manso: animal comum não o ataca primeiro.
- Rastro Apagado: ninguém segue o grupo.
- Tempo que Vem: sabe o clima de amanhã.
- Abrigo em Qualquer Lugar: monta defesa simples antes de dormir.

**Quem cria e estuda**
- Criado entre Livros: +2 em Idiomas e Investigar por nível, e sabe onde procurar.
- Gambiarra: conserto que dura 1 cena.
- Avaliar: diz o valor e a origem de um item.
- Desmontar: tira 1 peça útil do que quebrou.
- Receita Própria: 1 poção ou óleo que só você faz.
- Armar Armadilha: 1 armadilha simples por descanso.
- Assinatura do Mestre: sua obra é reconhecida e abre portas.

**Quem já renasceu**
- Velho Rancor: reconhece um inimigo de outra vida.
- Corpo que Lembra: troca o ofício conhecido num descanso.
- Testamento: deixa algo escondido para a próxima vida.
- Nome Antigo: um lugar do mundo ainda conta a sua história.
- Desapego: resiste a quem tenta controlar sua mente.
- Discípulo: ensina 1 vantagem barata a um aliado por 1 dia.
- Olhos de Quem Morreu: vê o que está entre a vida e a morte.

---

## 5. Quem já comprou

| Ajuste | A ficha | Caminho sem perda |
|---|---|---|
| Cobrar os 20 requisitos | igual | quem tem, fica; só a próxima compra ou subida confere |
| Lógico 4 → 2 | ganha 2 pontos por nível comprado | baixar também o valor pago guardado na ficha; sem isso o ponto não volta |
| Fotográfica 10 → 5, Sentai 10 → 5, Ofício 4 → 2, Atenção 5 → 2, Senso 10 → 4 | ganha a diferença | igual ao de cima |
| Manipulação e Nyck passam a somar | ganha o que o texto já prometia | só recalcular |
| Armas Improvisadas perde o +1 fixo | **perde 1 B.B.A por nível** | trocar por Treinamento Ofensivo no mesmo nível, que dá o mesmo +1 e custa o mesmo; se passar do nível 10 ou o jogador não quiser, devolver tudo que pagou |
| Lonart, que recebe Improvisadas da classe | perde 1 B.B.A | a classe passa a dar 1 nível a mais de Treinamento Ofensivo |
| Ataque Adicional 10 → 15, se vier | igual | quem comprou pagou 10 e fica assim |
| Sangue Pesado: Agilidade -1 → -3 | perderia 2 de Agilidade | nenhuma ficha do site tem |
| Textos de Herança, Riqueza, Vínculo, Capangas, Previsão e raças | igual | só texto |
| Vantagens novas | igual | entram como opção; cada jogo pode desligar |

**Entrega.** Uma vez por jogo, no molde do balanceamento: só muda o valor que ainda for igual ao de fábrica. O que o Mestre editou fica.

---

## 6. Decisões

1. **Cobrar os 20 requisitos que já estão no texto? (dono)** Recomendo **sim**, com a conversão da parte 2. Ninguém perde o que tem.
2. **Armas Improvisadas deixa de somar sempre? (Mestre)** Recomendo **sim**, com a troca por Treinamento Ofensivo.
3. **Baixar os 6 preços: Lógico, Fotográfica, Sentai, Ofício, Atenção Difusa e Senso Numérico? (dono)** Recomendo **sim**, devolvendo a diferença.
4. **Ataque Adicional de 10 para 15? (Mestre)** Recomendo **esperar** a mesa jogar com o balanceamento. Se ele não for aprovado, recomendo **15 já**.
5. **Foco Lendário e os dois Herdeiros somam aptidão ao bônus, e a regra diz que aptidão só serve para teste. (dono)** Recomendo trocar por: "por nível, escolha 1 aptidão; 1 vez por descanso, repita um teste dela". Nenhum jogo do site tem essas três ainda.
6. **Quais das 20 gerais e das 6 específicas entram? (dono e Mestre)** Recomendo **todas as 26** num jogo de teste antes das 60. Se for para começar menor, as 6 específicas e mais Primeiros Socorros, Emprestar Essência, Trocar de Lugar, Rosto Conhecido e Marca da Ascensão.

---

## Como foi conferido
- Efeitos, custos e requisitos lidos no código do servidor, na branch do balanceamento, e comparados com os jogos do site e com o PDF original.
- Contas por script, em menos de 1 segundo: pontos por fase, custo, as 26 classes prontas em 7 momentos, e todas as 400 combinações dos dois d20.
- O script também confere sigla e nome sem repetir, tamanho dos textos, e que nenhuma classe recebe sugestão que não pode comprar.
- **Limites:** o modelo gasta os pontos num caminho comum, soma metade do dado dos renascimentos e não usa as habilidades dos lutadores. Nada foi testado na mesa nem na tela.
