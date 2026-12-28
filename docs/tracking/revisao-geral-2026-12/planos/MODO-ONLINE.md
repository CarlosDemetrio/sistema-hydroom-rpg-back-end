# Plano: mesa online
28/12/2026. Só planejamento, sem código nem pacote. A construção começa depois da estabilidade das telas.

Pedidos do dono:
> "eu também quero começar a planejar o modo jogo online. mas essa terá de ser bem pensada, principalmente porque no geral as jogadas dos players são mostradas para todos. pensei até em algum esquema que o player monte seu bonequinho para ficar ao redor da 'mesa'"
>
> "por enquanto, jogo online será exceção, não será sempre e temos de pensar direito nos protocolos, jogadas de dados e etc."

## Decidido pelo dono (28/12): o Mestre comanda
> "no geral, o mestre que vai comandar tudo, se foi dano em alguém, quando cada jogador vai jogar dado e assim por diante"

Vale sobre qualquer trecho abaixo que diga outra coisa:
- **Quem joga e quando é o Mestre que diz.** Ele chama um ou vários ("Furtividade: Bia e Duda") e o botão de rolar acende para eles. O jogador pode tocar em "Quero rolar", que só avisa o Mestre. Rolagem livre do jogador é uma opção do Mestre, desligada de fábrica.
- **Acerto e dano são do Mestre.** O sistema mostra os totais; ele diz se acertou, quanto foi e em quem, e aplica com um toque, com desfazer. Nada entra na ficha sozinho.
- O pedido do Mestre, que estava na etapa 2, **passa para a etapa 1**. Aplicar dano a partir da mesa também.
- Responde às perguntas 1 (nada sozinho; o Mestre aplica) e 4 (o Mestre decide). Restam 2, 3 e 5.

## Bonequinho: preferência do dono (28/12)
> "eu pensei em personagens meio chibi 3d. com várias opções de roupinha e personagem" · "pensei em usar o studio.tripo3d.ai para gerar isso"

Substitui a recomendação do medalhão como destino final; o medalhão continua sendo o reserva de quem não montar. Arte livre a comparar: KayKit Adventurers (CC0, chibi) e Quaternius Modular Outfits (CC0, 62 peças). O 3D só carrega na tela de montar; na mesa entra uma foto do boneco. `three` já é dependência das telas.

**Tripo:** o dono não se importa que os modelos fiquem públicos; começa no plano grátis. O boneco fica parado, então não precisa de esqueleto. Roupa: 3 a 5 versões vestidas por raça, mais acessórios soltos e cores. Teste: um Humano e um Atlas, em GLB. Conferir nos termos oficiais o que o plano grátis permite.

## Ordem (dono, 28/12)
> "vamos deixar essa parte dos bonequinhos por último, o foco é no online e nas outras correções"

Bonequinho sai das etapas 1 a 3: até lá, imagem do personagem, foto da conta ou iniciais.

## Voz: Discord (dono, 28/12)
> "não teremos voz no nosso sistema, usaremos discord para isso"

Decisão final. Por isso não há UDP nem WebRTC: continua o SSE, sobre TCP. Medido em 28/12, daqui: respostas entre 0,2 e 0,7 s.

## Aonde isto chega (dono, 28/12)
> "quero como se fosse realmente uma mesa de RPG que todos veem e estão ao redor. por isso futuramente irei ver os bonequinhos que todos terão"
> "pode manter para terceira etapa. só quero que isso fique claro"

O destino é uma **mesa de verdade na tela**: todos ao redor, cada um no seu lugar, e o dado caindo no meio, à vista de todos. **Continua na etapa 3**, no celular e no computador; os bonequinhos ocupam os lugares depois. As etapas 1 e 2 não antecipam o desenho, mas nada nelas pode atrapalhá-lo.

## Em resumo
- **O presencial continua sendo o normal.** O Mestre abre a mesa online quando precisa e encerra quando acaba. Fechada, nada muda.
- **O servidor sorteia o dado**, e todos recebem o mesmo resultado. Ninguém rola de novo escondido.
- **O resultado vale como jogada, mas não mexe na ficha.** Dano, prospecção e o resto continuam no toque de quem joga.
- **Tempo real:** o canal de avisos que o sistema já tem (SSE). Não precisa de nada novo no servidor.
- **Voz:** continua no Discord ou no que o grupo já usa.
- **Bonequinho:** começa como um medalhão com a imagem do personagem, sem custo de arte. O boneco de papel vem depois, se a mesa gostar.
- **Primeira etapa:** abrir a mesa, rolar à vista de todos, jogada escondida do Mestre e registro.

## O que já existe e se aproveita
| Peça | Uso na mesa online | O que falta |
|---|---|---|
| Canal de avisos (`CanalEventos`, `Eventos`) | Avisar que saiu jogada | Um tipo novo de aviso |
| Dados 3D (`app-mesa-de-dados`) | Animar um resultado já sorteado: ela já funciona assim | Receber o número do servidor |
| Gaveta do bônus, com "Rolar" e o dado da ascensão | Rolar de onde o bônus já está | Mandar a jogada para a mesa |
| Sorteio seguro no servidor (`DadoDoConflito`) | Sortear | Nada |
| Bônus e aptidões calculados e gravados no servidor | Conferir o bônus | Nada |
| Ação da Sessão que vale uma vez só (`FichaAcaoSessao`) | Modelo contra jogada repetida | Aplicar às jogadas |
| Lista de participantes com foto ou iniciais | Quem está em volta | Nome e imagem do personagem dos colegas |
| NPC escondido (`NpcEscondido`) | Modelo para segredos do Mestre | Aplicar às jogadas |
| Cenas | Etapa futura: mesa por cena | O jogador não pode saber das outras cenas |
| Conflitos (NPC contra NPC) | Fica como está, só do Mestre | Mostrar aos jogadores está fora do plano |
| Partes do jogo que se ligam e desligam | Interruptor da mesa online | Uma parte nova, que nasce desligada |

**Hoje um jogador não vê nada da ficha dos colegas**, nem a imagem. A mesa vai mostrar só nome, imagem e jogadas. O resto continua fechado.

---

## 1. O que é a mesa online

### Quem está em volta
O Mestre e os jogadores aprovados que entraram na mesa. NPC só aparece se o Mestre já o mostrou.

| | Jogador | Mestre |
|---|---|---|
| Quem está na mesa | Sim | Sim |
| Jogadas abertas | Sim | Sim |
| Jogadas escondidas | **Não, nem que existiram** | Sim, com "Mostrar a todos" |
| De onde vem o bônus de um colega | Não, só o total | Sim |
| Vida, itens e vantagens dos colegas | Não | Sim, no Painel, como hoje |
| Dificuldade de um teste | Só se o Mestre contar | Sim |

### Celular do jogador (390 px)
A ficha continua sendo a tela principal. Com a mesa aberta, ganha uma linha no topo:
```
┌────────────────────────────────┐
│ Kael                        ⋮  │
│ Bia tirou 23 em Furtividade  › │  ← última jogada; tocar abre a mesa
├────────────────────────────────┤
│  (a ficha de sempre)           │
└────────────────────────────────┘
```
Ao tocar na linha:
```
┌────────────────────────────────┐
│ ‹ Mesa                         │
│ (M)  (Ka) (Bi) (Du) (Li)     › │  ← quem está; apagado = fora agora
├────────────────────────────────┤
│ Bia · Furtividade           23 │
│ d20 17 + 6                     │
├────────────────────────────────┤
│ Duda · B.B.A                12 │
│ d20 4 + 8 · dado físico        │
├────────────────────────────────┤
│ Mestre · livre              47 │
│ d100                           │
├────────────────────────────────┤
│ [           Rolar            ] │
└────────────────────────────────┘
```
- A jogada mais nova fica em cima. O total é o maior número da linha.
- "Rolar" abre as opções: aptidão, bônus ou dados livres.
- O dado 3D cai no aparelho de **todos** (dono, 28/12: "quero que TODOS vejam o dado cair"), nas mesmas faces, e o total só aparece quando ele para.

### Computador (1440 px)
```
┌──────────────────────────────────────────┬─────────────────────┐
│              (Mestre)                    │ Jogadas             │
│                                          │ Bia · Furtividade 23│
│    (Bia)   ╭────────────────╮   (Duda)   │ d20 17 + 6          │
│            │     17 + 6     │            │ ─────────────────── │
│            │       23       │            │ Duda · B.B.A     12 │
│    (Kael)  ╰────────────────╯   (Lia)    │ d20 4 + 8 · físico  │
│                                          │ ─────────────────── │
│   [ Rolar ]                              │ Mestre · livre   47 │
└──────────────────────────────────────────┴─────────────────────┘
```
- A mesa desenhada entra na etapa 3. Antes, o computador mostra a mesma lista do celular.
- O Mestre não troca de tela: no Painel, as jogadas viram uma coluna ao lado dos personagens.
- Nada de mapa, boneco andando, barra de vida flutuando ou pontuação. É uma mesa, não um videogame.

### Ligar, encerrar e mesa mista
**Dois passos.** Em Regras do jogo, "Mesa online" nasce **desligada**. Ligada, o Painel do Mestre ganha "Abrir mesa online".

| Momento | O que acontece |
|---|---|
| **Fechada** | Telas, regras e pedidos ao servidor iguais aos de hoje. O código da mesa nem é baixado |
| **Abrir, até no meio da sessão** | Aparece "O Mestre abriu a mesa online · Entrar". Ninguém é tirado do que está fazendo. O que foi rolado antes não entra |
| **Encerrar** | A linha some, os pedidos sem resposta são cancelados e o registro fica só para leitura |
| **Jogada que chega depois de encerrada** | Recusada, com aviso. Se já estava gravada, o aparelho recebe o resultado dela |
| **Mestre esqueceu aberta** | Depois de 12 horas sem jogada, conta como encerrada |

**Encerrar a mesa não encerra a sessão das prospecções.** Hoje "Encerrar sessão" apaga as prospecções que sobraram. São botões separados, para ninguém perder dado sem querer.

**Mesa mista:** quem está na sala usa o dado físico e digita o número, ou o Mestre digita por ele. Também pode só falar em voz alta: a mesa não obriga ninguém a registrar.

---

## 2. Jogadas para todos

### Quem sorteia
**O servidor.** Se o aparelho sorteasse, alguém poderia rolar até gostar, trocar o número antes de mandar ou dizer que a internet caiu. No servidor, o número nasce gravado e a animação só para nele.

A aba "Dados" continua como brincadeira, sorteada no aparelho e fora da mesa.

### O protocolo, passo a passo
| # | Passo | Regra |
|---|---|---|
| 1 | **Quem começa** | O jogador rola por conta própria ou responde a um pedido do Mestre ("Furtividade, para Bia e Duda"). Ninguém fica preso a um pedido: dá para dizer "agora não" |
| 2 | **O que o aparelho manda** | Chave única da jogada, ficha, o que está testando, ajuste de situação (ex.: −2) e quem pode ver. **Não manda bônus nem total** |
| 3 | **Quem confere** | O servidor: a mesa está aberta, a ficha é da pessoa e a parte está ligada no jogo |
| 4 | **De onde vem o bônus** | O servidor lê a ficha gravada, já com vantagens, itens e condições. O ajuste aparece separado, para todos verem |
| 5 | **Sorteio** | O servidor sorteia tudo de uma vez e grava dados, bônus e total. Mudar a ficha depois não muda a jogada |
| 6 | **O que todos recebem** | Quem, o quê, cada dado, bônus total, ajuste, total, hora e se foi dado físico |
| 7 | **O que só Mestre e dono recebem** | De onde vem cada parte do bônus. Vantagem de nome escondido continua escondida |
| 8 | **O que só o Mestre recebe** | Jogadas escondidas e a dificuldade do teste |
| 9 | **Ordem** | A de chegada ao servidor, igual para todos |
| 10 | **Registro** | Fica guardado, separado por mesa aberta |

**Desfazer e repetir.** Nenhuma jogada se apaga. O Mestre pode **anular**: ela fica riscada, com o motivo. Rolar de novo cria outra linha e a primeira continua à vista.

**Internet caiu no meio.** O aparelho repete o pedido com a **mesma chave** e o servidor devolve o **mesmo resultado**. Desligar a internet não dá outra chance. Se a pessoa recarregar e rolar de novo, as duas jogadas aparecem.

**Sem internet não há jogada na mesa.** O aparelho avisa. O caminho é o dado físico, digitado quando a conexão voltar.

**Dado físico digitado.**
- A pessoa informa o número de cada dado. O servidor confere se ele existe naquele dado e soma o bônus.
- A linha sai marcada "dado físico", para todos. Ninguém prova que o número é verdadeiro: é a confiança da mesa, como hoje.
- Com "Rolar dados no aplicativo" desligado nas Regras, a mesa aceita **só** dado físico. Essa regra já existe.

### Cada tipo de jogada
| Jogada | Como funciona |
|---|---|
| **Teste de aptidão ou de bônus** | Dado de teste do jogo (d20 por padrão) + total da ficha |
| **d20 livre e outros dados** | Mesmos limites da aba Dados: até 30 dados e soma fixa |
| **d100** | Dois d10, dezena e unidade: 40 e 7 são 47; 00 e 0 são 100 |
| **d1000** | Três d10, centena, dezena e unidade: 300, 40 e 7 são 347; 000 é 1000 |
| **Dano** | No começo, dados livres com o nome "dano" (ex.: 1d10 + 3). Depois, o dado da arma vem da ficha. **Nunca tira vida sozinho** |
| **Ataque contra defesa** | Quem ataca escolhe o alvo e rola. O alvo recebe o pedido de defesa e escolhe com o que defende. A mesa mostra os dois totais lado a lado |
| **Ascensão** | O dado da ascensão rola junto do d20, no mesmo pedido, e cada dado aparece com o seu nome |
| **1 natural de quem ascendeu** | O dado da ascensão soma. O erro só se anula se a pessoa **tocar** para gastar uma prospecção que tenha |
| **20 natural** | A linha marca o 20. "Tirei 20" continua no toque da pessoa |
| **Número da sorte** | O servidor compara com o d20 e escreve "Número da sorte!" |

- **Ataque contra NPC escondido:** o jogador vê só a própria jogada. O Mestre vê as duas.
- **Quem diz se acertou:** no começo, o Mestre. A regra fechada em 26/12 (maior total acerta, empate defende, metade da diferença entra no dano) foi feita para luta entre NPCs. Usá-la com jogadores é decisão do dono (pergunta 4).
- **Tabela de críticos:** ainda não chegou, então nada é inventado aqui.

### Jogada escondida do Mestre
Ao rolar, o Mestre escolhe:
1. **Só eu.** Ninguém recebe nada. Depois ele pode tocar em "Mostrar a todos", e a jogada entra na hora em que foi mostrada.
2. **Só o total.** Todos veem "Mestre: 27", sem dado nem bônus, para não entregar a força do NPC.
3. **À vista.** Como a de qualquer jogador.

NPC que os jogadores não conhecem aparece como "Mestre", nunca pelo nome.

### Quem chega atrasado
Vê quem está na mesa e as últimas 30 jogadas abertas, sem animação, com "Ver mais antigas". Não fica sabendo que houve jogada escondida.

### O resultado vale na ficha?
**Recomendo que não.** O número vale como jogada, porque o Mestre decide com ele, mas nada muda sozinho na ficha. Motivos:
- É a regra de hoje, e presencial e online continuam iguais.
- Quem decide se um golpe acertou e quanto tirou é o Mestre.
- Um dano errado aplicado sozinho dá mais trabalho do que um toque.

Mais tarde pode haver **atalhos com um toque**: "Aplicar 12 de dano em Bram" para o Mestre, "Tirei 20" para o jogador. Sempre com confirmação e desfazer.

---

## 3. Bonequinho

| | **A. Medalhão** | **B. Boneco de papel** | **C. Boneco montável** |
|---|---|---|---|
| O que é | Peça redonda com a imagem do personagem, cor da borda e um símbolo | Figura recortada em pé numa base, como as de mesa: silhueta da raça, cor, objeto na mão e emblema | Corpo, pele, cabelo, roupa e arma, peça por peça |
| Arte nova | Nenhuma | 7 silhuetas: as 6 raças e uma neutra | Perto de 150 peças (estimativa abaixo) |
| De onde vem | Imagem que a pessoa já enviou e ícones do game-icons.net, já usados no sistema | Silhuetas desenhadas por nós ou encomendadas; objetos do game-icons.net | Encomenda. Não achei coleção livre que sirva |
| Trabalho | Pequeno: 1 ou 2 pacotes | Médio: 3 ou 4 pacotes, mais a arte | Grande: editor próprio e manutenção a cada raça nova |
| Dinheiro | Zero | Zero, se desenhado por nós; encomendar ou gastar crédito só com o seu ok | Precisa de orçamento; não levantei preço |

**Recomendo A agora e B depois**, se a mesa gostar. B combina mais com RPG de mesa do que C, que puxa para videogame e custa muito para um modo de exceção.

*Conta das 150 peças:* 6 raças × 2 corpos × (6 cabelos ou cristas + 4 rostos + 1 corpo) = 132, mais uns 20 objetos. Roupas que sirvam em cada corpo aumentam o número.

### Raças que não são humanas
| Raça | O que a silhueta precisa mostrar |
|---|---|
| Humano | Forma comum |
| Karzarcryer | Cristas e escamas de dragão |
| Ikarúz | Baixo, com asas grandes |
| Hankráz | Esguio, com piercings |
| Atlas | Gigante de quatro braços |
| Anakarys | Garras e postura de predador |

- **No medalhão, qualquer raça funciona**, porque a imagem é da própria pessoa.
- No boneco de papel, raça criada pelo Mestre usa a silhueta neutra, ou ele escolhe a mais parecida.
- A raça só sugere a silhueta. A pessoa pode trocar.

### Licenças
- **game-icons.net:** CC BY 3.0. Pode usar citando os autores, o que o sistema já faz em Termos e no menu.
- **DiceBear** (gerador de avatares): 50 estilos são CC0, entre eles Open Peeps, Lorelei e Notionists. Os que têm gente são de rosto humano comum, sem asas, escamas ou quatro braços, por isso não servem de base.
- **Pacotes de retratos de fantasia:** os que achei são imagens prontas, não peças para montar, e cada um tem a sua licença. Um deles proíbe redistribuir.

### Quem não quiser montar
Aparece, nesta ordem: imagem do personagem, foto da conta, iniciais. Ninguém é obrigado a escolher nada para jogar.

---

## 4. Voz e vídeo
**Recomendo continuar com o que o grupo já usa** (Discord ou outro), sem construir nada.

- Voz ruim estraga a sessão, e fazer uma boa exige outro servidor, ajuste de eco e suporte a cada celular.
- No celular, a chamada continua em segundo plano e a ficha fica na tela.
- O sistema pode guardar o **endereço da chamada**: o Mestre cola e todos veem "Entrar na chamada". Entra na etapa 2. Antes disso, dá para colar no mural.

**Cuidado:** se o Mestre compartilhar a tela na chamada, mostra os segredos do Painel. A ajuda da mesa vai avisar.

---

## 5. Técnica

### O servidor aguenta?
**Para uma mesa de 6 a 10 pessoas, sim, com folga, pela conta abaixo.** Nada foi testado com carga.

| Dado | Valor | Origem |
|---|---|---|
| Processador | 6 núcleos, carga perto de 3 | Medido em 24/12 |
| Resposta do Java, sem banco | 9 ms na metade dos pedidos | Medido em 24/12 |
| Ida e volta do Brasil até o servidor, na Europa | Cerca de 310 ms | Medido em 24/12 |
| Pedidos com 10 pessoas e 6 jogadas por minuto | 66 por minuto: 6 jogadas + 60 leituras | Conta |
| Limite por endereço de internet | 1.500 por minuto | Configuração atual |
| Memória livre do servidor | **Não sei** | Conferir antes da etapa 1 |

Quem rola deve ver o número em cerca de 0,3 s, e os outros em cerca de 1 s. É estimativa: o que pesa é a distância, não o servidor.

### Caminho do tempo real
| | Releitura (perguntar a cada 2 s) | **SSE (o canal que já existe)** | WebSocket |
|---|---|---|---|
| Como é | O aparelho pergunta sem parar | O servidor avisa e o aparelho busca | Conversa aberta nos dois sentidos |
| Custo com a mesa fechada | Zero, se só ligar com ela | **Zero a mais: o canal já fica aberto hoje** | Outra conexão, ou trocar a atual |
| Custo em uso, 10 pessoas | 300 pedidos por minuto, mesmo sem ninguém rolar | Cerca de 66 por minuto, só quando há jogada | Menor de todos |
| Atraso | Até 2 s, mais a viagem | Cerca de 1 s | Um pouco menor |
| Se a internet cai | Volta sozinho na próxima pergunta | Já reconecta e relê sozinho | Reconexão e pulso escritos do zero |
| O que se perde na queda | Nada | Nada: o aviso perdido é coberto pela releitura | O que passou, se não houver releitura também |
| Trabalho novo | Pequeno | **Pequeno: um tipo de aviso** | Grande: biblioteca, segurança e testes novos |

**Recomendo o SSE.** Jogada é gravação seguida de aviso, e isso ele já faz. WebSocket só compensaria com algo contínuo, como peças arrastadas ao vivo, que está fora do plano.

**Um limite:** o canal vive na memória de um servidor só. Hoje é um só, então serve.

### Queda de internet
- O aparelho tenta reabrir em 2, 5, 15 e 30 segundos. Isso já existe.
- Ao voltar, relê as últimas 30 jogadas e junta com as que já tinha, sem repetir.
- Com o canal fora, a mesa relê a cada 30 segundos, como a aba Sessão.
- Tela escondida por mais de 30 segundos fecha o canal, para poupar bateria. Por isso "fora agora" só aparece depois de 2 minutos.
- Publicar versão nova derruba todos os canais. **Não publicar com mesa aberta.**

### Segredo do Mestre
Regra única: **o que é segredo não sai do servidor.** Esconder na tela não basta, porque quem abre as ferramentas do navegador vê tudo o que chegou.

1. O filtro fica na busca ao banco. Jogada escondida nem é carregada para o jogador.
2. A resposta do jogador é um formato próprio, que **não tem** os campos secretos. Nem vazios.
3. O aviso de jogada escondida vai só para o Mestre.
4. **Nada de número em sequência visível.** Se o jogador visse a jogada 14 e depois a 16, saberia que houve uma escondida. Cada jogada usa a chave aleatória.
5. O aviso leva só "saiu jogada", sem nome nem número, como os avisos de hoje.
6. Perguntar por uma jogada escondida responde o mesmo que perguntar por uma que não existe.
7. Quem saiu ou foi banido não lê mais nada.

**Teste obrigatório:** duas contas ao mesmo tempo, conferindo tudo o que chega ao aparelho do jogador enquanto o Mestre rola escondido.

---

## 6. Etapas

### Etapa 0 · Conferir o terreno (sem código)
Dois celulares em redes diferentes, no site de verdade: o Mestre muda a vida e o outro vê. Medir o atraso, deixar 45 minutos aberto e olhar a memória do servidor. O canal foi testado no ambiente de teste (0,4 a 1,3 s); não achei medição dele no site.

### Etapa 1 · Jogadas à vista de todos
Já serve para uma sessão inteira com o Discord ao lado.

- **Entra:**
  - abrir e encerrar a mesa;
  - quem está na mesa, com foto ou iniciais e nome do personagem;
  - teste de aptidão e de bônus, com ascensão;
  - dados livres, com d100 e d1000;
  - dado físico digitado;
  - jogada do Mestre escondida, só o total ou à vista, e "Mostrar a todos";
  - anular jogada;
  - registro e entrada atrasada.
- **Fica fora:** pedido do Mestre, ataque contra defesa ligados, mesa desenhada, bonequinho e qualquer mudança na ficha.
- **Tamanho:** 2 pacotes no servidor e 2 nas telas, mais revisão e teste com duas contas.

### Etapa 2 · Conversa entre Mestre e jogadores
- **Entra:** o Mestre pede teste a um ou a vários, dificuldade secreta, ataque contra defesa, dano com o dado da arma e endereço da chamada.
- **Fica fora:** aplicar dano sozinho.

### Etapa 3 · A mesa desenhada
- **Entra:** a mesa no computador, o medalhão (opção A) com a imagem do personagem visível aos colegas, e o último resultado no centro.
- **Fica fora:** boneco de papel.

### Etapa 4 · Só se a mesa usar e pedir
Boneco de papel, atalhos de um toque para a ficha, mesa por cena e ordem de iniciativa.

### Fora do plano
Voz e vídeo próprios, mapa com peças, bate-papo escrito, boneco animado, espectadores de fora do jogo e dois Mestres ao mesmo tempo.

---

## 7. Riscos
| Risco | Como lidar |
|---|---|
| Segredo do Mestre vazar | As sete regras da parte 5 e o teste com duas contas, em todas as etapas |
| Fazer muito para um modo de exceção | Parar na etapa 1 e só seguir depois de usar em sessão de verdade |
| Atraso pela distância do servidor | Etapa 0 mede antes. A animação do dado cobre parte da espera de quem rola |
| Canal instável no site | Releitura a cada 30 segundos já cobre. Se a etapa 0 reprovar, resolver isso primeiro |
| Desconfiança do sorteio | Resultado gravado, nada se apaga e dado físico marcado |
| Presencial piorar | Mesa desligada de fábrica e teste que compara as telas com ela fechada |
| Bônus diferente do que está na tela, por mudança ainda não enviada | Vale o do servidor, que aparece na jogada. O Mestre anula se for preciso |
| Servidor fora do ar no meio da sessão | Voltar ao dado físico e à voz. A mesa não pode ser obrigatória para jogar |

**Decidido por padrão, sem perguntar** (dá para mudar): dado físico digitado é aceito e marcado; o registro fica guardado e os jogadores releem as jogadas abertas; a mesa nasce desligada; o SSE continua; a voz fica fora.

## Perguntas ao dono
1. **O número rolado na mesa online muda alguma coisa na ficha?**
   - a) Não. Vale como jogada, e a ficha muda no toque de cada um. **(recomendada)**
   - b) Não sozinho, mas já com atalhos de um toque na primeira versão.
   - c) Sim, aplica direto.
2. **Quando o Mestre rola, o que os jogadores veem, se ele não escolher nada?**
   - a) Nada. Ele mostra se quiser. **(recomendada)**
   - b) Só o total.
   - c) Tudo, como a jogada de um jogador.
3. **Além das jogadas, o que um jogador vê dos colegas?**
   - a) Só nome e imagem. **(recomendada)**
   - b) Também raça e classe.
   - c) Também a vida, sem os números.
4. **No ataque contra defesa, quem diz se acertou?**
   - a) O Mestre. O sistema só mostra os dois totais. **(recomendada para começar)**
   - b) O sistema diz se acertou, com a regra da luta entre NPCs.
   - c) O sistema diz se acertou e calcula o dano, sem aplicar.
5. **Qual bonequinho?**
   - a) Medalhão primeiro, boneco de papel depois se a mesa gostar. **(recomendada)**
   - b) Direto no boneco de papel.
   - c) Boneco montável, com orçamento de arte antes.

## Fontes
- **Código:** servidor em `ensaio-13` (c3d012b2) e telas em `fix/fe-juncao-13` (e1851d4e). Só leitura; nada foi executado.
- **Medições:** `achados/LENTIDAO-POS-VIRADA.md` e `achados/QA-TEMPO-REAL.md`.
- **Regras de dado:** `pacotes/ANALISE-RENASCIMENTO-3.md`, `pacotes/BE-121.md`, `pacotes/FE-163.md` e `ux/PROPOSTA-DADOS.md`.
- **Licenças, vistas em 28/12:** [DiceBear](https://www.dicebear.com/licenses/), [game-icons](https://github.com/game-icons/icons/blob/master/license.txt), [pacote de orcs que não pode ser redistribuído](https://coraxdigitalart.itch.io/200-free-realistic-orc-hero-fantasy-character-portrait).
- **SSE pelo túnel:** a Cloudflare repassa na hora respostas do tipo `text/event-stream`, que é o do nosso canal ([documentação](https://developers.cloudflare.com/cloudflare-one/troubleshooting/tunnel/)).
