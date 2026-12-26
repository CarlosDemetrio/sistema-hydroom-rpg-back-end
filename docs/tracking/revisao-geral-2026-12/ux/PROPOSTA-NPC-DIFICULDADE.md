# Proposta: valores de NPC por nível, etapa e dificuldade

## Para o dono
1. Hoje a dificuldade preenche os mesmos atributos em qualquer nível. Um "Médio" tem Força 5 no nível 1 e no nível 35.
2. Passa a ser assim: você escolhe nível, etapa (sem renascimento, 1º ao 5º, 1ª à 5ª ascensão) e dificuldade, e os campos do NPC se preenchem.
3. Os números vêm de uma tabela por nível e etapa, que já vem pronta. Você muda a célula que quiser e pode voltar ao padrão.
4. O sistema não cria o NPC. Você confere, aumenta ou diminui, e salva como hoje. O que você mexeu à mão não some sem aviso.
5. NPC que já existe não muda. Dificuldade que você personalizou também não.

**Duas perguntas da mesa.** Dá para construir sem as respostas: elas só mudam os números de fábrica.
1. Quando o personagem renasce, os pontos de atributo que ganhou por nível somem ou continuam somados? *(Usei: somem, e fica só o ponto do nível 1.)*
2. Quanta Glória um personagem costuma ganhar em cada renascimento, de 0 a 10? *(Usei 5. Em cada ascensão usei 10, que é o exigido para avançar.)*

## 1. Como é hoje
Medido no motor, com um NPC Humano Guerreiro, em jogo novo. BBA é o bônus base de ataque.

| Dificuldade | Atributos do foco / demais | Nível 1 | Nível 10 | Nível 20 | Nível 35 |
|---|---|---|---|---|---|
| Fácil | 3 / 2 | vida 4, BBA 5 | 13, 23 | 23, 43 | 38, 73 |
| Médio | 5 / 3 | vida 6, BBA 6 | 15, 24 | 25, 44 | 40, 74 |
| Chefe | 10 / 6 | vida 11, BBA 10 | 20, 28 | 30, 48 | 45, 78 |

- O que cresce vem do nível e da classe. A dificuldade em si não cresce: entre Fácil e Chefe são sempre 7 de vida e 5 de BBA.
- Cada renascimento ou ascensão soma só 1 em vida, essência e ameaça. Os bônus ficam iguais: no nível 35, o Médio tem BBA 74 sem renascimento e também na 3ª ascensão.
- O formulário nem pergunta nível ou etapa. Todo NPC nasce no nível 1.

## 2. Quanto um personagem tem
**Pontos que o motor dá**, somando nível, classe e raça (Humano):

| Classe | Nível 1 | Nível 10 | Nível 20 | Nível 35 |
|---|---|---|---|---|
| Guerreiro: atributo / vantagem | 4 / 7 | 40 / 22 | 80 / 37 | 140 / 61 |
| Arqueiro | 3 / 7 | 32 / 22 | 64 / 37 | 112 / 61 |
| Mago | 3 / 8 | 30 / 32 | 60 / 57 | 105 / 96 |

O motor dá os mesmos pontos sem renascimento e na 5ª ascensão. A Glória também não entra sozinha: o Mestre a distribui. Por isso as colunas de renascimento dependem das duas perguntas acima.

**Ficha medida**: Guerreiro com os pontos da tabela da seção 3, foco físico, sem comprar vantagens que somam número.

| Etapa | Nível 1: vida / essência / BBA / Glória | Nível 10 | Nível 20 | Nível 35 |
|---|---|---|---|---|
| Sem renascimento | 2 / 1 / 3 / 0 | 16 / 14 / 26 / 1 | 31 / 29 / 49 / 3 | 54 / 50 / 85 / 5 |
| 1º renascimento | 3 / 3 / 4 / 5 | 17 / 16 / 26 / 6 | 32 / 30 / 50 / 8 | 56 / 52 / 86 / 10 |
| 3º renascimento | 6 / 6 / 6 / 15 | 20 / 19 / 28 / 16 | 36 / 33 / 52 / 18 | 59 / 55 / 88 / 20 |
| 5º renascimento | 9 / 8 / 8 / 25 | 23 / 21 / 30 / 26 | 39 / 36 / 54 / 28 | 62 / 58 / 90 / 30 |
| 1ª ascensão | 11 / 10 / 10 / 30 | 25 / 23 / 31 / 33 | 40 / 37 / 54 / 36 | 64 / 59 / 91 / 40 |
| 3ª ascensão | 14 / 13 / 12 / 50 | 28 / 26 / 34 / 53 | 44 / 40 / 59 / 56 | 67 / 62 / 94 / 60 |
| 5ª ascensão | 17 / 16 / 15 / 70 | 31 / 29 / 37 / 73 | 46 / 43 / 61 / 76 | 70 / 65 / 97 / 80 |

**Vantagens.** As que somam número têm teto. Com as oito principais no máximo, a ficha ganha 20 de vida, 20 de essência, 9 de BBA e 15 de BBM em qualquer nível. O NPC não as recebe na conta: quem quiser, acrescenta na ficha dele.

## 3. A conta
**Numa frase: a tabela diz quantos pontos tem um personagem daquele nível e etapa, e a dificuldade diz a porcentagem disso e como os pontos se dividem.**

| Dificuldade | Fácil | Médio | Difícil | Elite | Chefe |
|---|---|---|---|---|---|
| Porcentagem | 70% | 100% | 130% | 160% | 200% |

Cada atributo começa no mínimo dele (1) e recebe a sua parte. A divisão segue os números que a dificuldade já tem: no Médio físico, 5 partes para Força, Agilidade e Vigor e 3 para cada um dos outros. A Glória se divide igualmente entre os bônus.

**Tabela de fábrica: pontos de atributo / Glória** (R = renascimento, A = ascensão)

| Nível | Sem | 1º R | 2º R | 3º R | 4º R | 5º R | 1ª A | 2ª A | 3ª A | 4ª A | 5ª A |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | 3/0 | 6/5 | 9/10 | 12/15 | 15/20 | 18/25 | 21/30 | 24/40 | 27/50 | 30/60 | 33/70 |
| 5 | 15/1 | 18/6 | 21/11 | 24/16 | 27/21 | 30/26 | 33/31 | 36/41 | 39/51 | 42/61 | 45/71 |
| 10 | 30/1 | 33/6 | 36/11 | 39/16 | 42/21 | 45/26 | 48/33 | 51/43 | 54/53 | 57/63 | 60/73 |
| 20 | 60/3 | 63/8 | 66/13 | 69/18 | 72/23 | 75/28 | 78/36 | 81/46 | 84/56 | 87/66 | 90/76 |
| 35 | 105/5 | 108/10 | 111/15 | 114/20 | 117/25 | 120/30 | 123/40 | 126/50 | 129/60 | 132/70 | 135/80 |

**O NPC que sai**, medido no motor (vida / BBA / Esquiva):

| Escolha | Fácil | Médio | Chefe |
|---|---|---|---|
| Nível 1, sem renascimento | 2 / 4 / 0 | 3 / 4 / 0 | 3 / 4 / 0 |
| Nível 10, sem renascimento | 15 / 25 / 1 | 17 / 27 / 1 | 22 / 30 / 2 |
| Nível 20, 3º renascimento | 32 / 49 / 4 | 37 / 52 / 5 | 50 / 63 / 9 |
| Nível 20, 3ª ascensão | 39 / 54 / 6 | 45 / 59 / 9 | 60 / 75 / 19 |
| Nível 35, sem renascimento | 49 / 81 / 4 | 55 / 85 / 5 | 75 / 100 / 9 |
| Nível 35, 3ª ascensão | 60 / 87 / 8 | 68 / 95 / 12 | 92 / 118 / 23 |

**Limites que convém saber**
- **No nível 1 quase não há diferença**, porque o personagem só tem 3 pontos para multiplicar. O Chefe de hoje tem 11 de vida ali; o novo teria 3. Para começo de campanha, suba a célula do nível 1 ou ajuste no formulário.
- O Médio fica 1 ponto de vida acima do personagem medido, porque parte do mínimo 1.
- Guerreiro e Berserker ganham 1 ponto a mais por nível. No nível 35 o jogador tem 140, e a tabela diz 105. Se o grupo for desses, use uma dificuldade acima ou aumente a linha.

## 4. Configurar e desligar
- **Tabela:** em Configurações, Dificuldades de NPC. O sistema calcula tudo e guarda só o que você mudou. Dá para mudar uma célula, somar ou tirar da linha inteira, e voltar ao padrão na célula, na linha ou em tudo.
- **Mudou a tabela de níveis do jogo?** As células que você não mexeu acompanham.
- **Desligar:** cada dificuldade tem "Segue a tabela". Desligada, usa valores fixos, como hoje.
- **Jogos que já existem:** as dificuldades de fábrica que ninguém mexeu passam a seguir a tabela. As personalizadas continuam com valores fixos até você ligar.
- **Renascimento desligado no jogo:** some a escolha da etapa e a Glória.

## 5. Telas
**Novo NPC, 390** (em 1440, os três lado a lado e os atributos na coluna da direita, como hoje)
```
Nível                    [−] 20 [+]
Etapa                    [3ª ascensão    v]
Dificuldade              [Médio (Físico) v]
Vida 45 · Ameaça 28
Antes de vantagens e itens.

> Atributos · FOR 17 AGI 17 VIG 17 ...
> Glória · 56 nos bônus

[Cancelar]                     [Criar NPC]
```
Se você mexeu num valor e trocou a escolha: "Você mudou alguns valores. Trocar pelos da tabela?" **Manter os meus** / **Trocar os valores**.

**Tabela, 390** (em 1440, a grade inteira, nível x etapa)
```
Tabela por nível e etapa
Etapa  [3ª ascensão                      v]
Nível      Atributos      Glória
 19        [ 81 ]         [ 55 ]        ...
 20        [ 90 ] mudou   [ 56 ]        ...
[Voltar tudo ao padrão]
```

## 6. O que espera a resposta da mesa
Só dois números de fábrica: os pontos guardados por renascimento (pergunta 1) e a Glória por renascimento (pergunta 2). Se os pontos continuarem somados, cada renascimento vale 105 pontos a mais em vez de 3, e a tabela muda muito. Cada um fica num lugar só do código. O que o Mestre já tiver editado não muda.

## 7. Pacotes
**BE-107** (tabela e valores) e depois **FE-179** (formulário e configuração).

*Medição de 26/12 com o motor de cálculo, em teste temporário numa cópia do repositório (commit d01890d7). Cada NPC foi criado pelo mesmo caminho que a tela vai usar: criar, XP, etapa, atributos, Glória, concluir. O banco de QA não foi usado.*
