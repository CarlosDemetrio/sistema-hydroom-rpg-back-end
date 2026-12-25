# Proposta: a parte do jogador
Fechada em 25/12, com a evidência do QA - Vigia (`vigia-1449-ux-jogador.md`; prints em `vigia-ux-jogador/`, citados entre parênteses) e o código em 6504d7b, já com o que o FE-111 mudou até agora. Celular (390 px) primeiro. Os números de "depois" são previsão; o Vigia mede de novo quando estiver pronto.

## 1. O que incomoda, em ordem
| # | Problema | Prova | Pacote |
|---|---|---|---|
| 1 | Bônus não dizem de onde vêm | tarefa d | FE-111, em curso |
| 2 | O seletor mostra um jogo e a ficha é de outro | `i-390-08` | FE-110, em curso |
| 3 | Vida e membros "0 / 0" sem motivo | `c-390-09` | FE-111, em curso |
| 4 | **Testar aptidão é longe:** aba Ficha, cerca de 1.840 px de rolagem, abrir a lista. A aba tem 2.420 px fechada e 4.549 aberta | `c-390-07b` | FE-120 |
| 5 | **Quem o personagem é vem antes dos números.** Altura e olhos aparecem antes de Defesa e Força | `c-390-07b` | FE-120 |
| 6 | **O primeiro passo da criação tem 1.732 px**, e o obrigatório (altura, idade, olhos, cabelo) fica abaixo da dobra | `b-390-02b`, `b-390-17` | FE-122 |
| 7 | **Raça e classe se escolhem no escuro:** a lista só tem nomes | `b-390-03`, `b-390-05` | FE-122 |
| 8 | Trocar de raça só conta no fim o que saiu | `b-390-15` | FE-111, em curso |
| 9 | **O personagem sai da criação com tudo na mochila**, sem nada equipado | `b-390-11b` | FE-123 |
| 10 | **Na Sessão, "Para rolar" vem depois de quatro blocos**, e sete membros sem ferimento ocupam meia tela | `c-390-01b` | FE-121 |
| 11 | A vida aparece duas vezes na mesma tela, no cartão e no rodapé | `c-390-01` | FE-121 |
| 12 | Condição: o "?" não fala do Envenenado, e nada diz por que o jogador não pode retirá-la | `c-390-10` | FE-121 |
| 13 | Ao subir de nível, os passos ficam cortados ("3 Va"), e a busca antiga diz "Nenhuma vantagem encontrada" logo depois da compra | `e-390-05`, `e-390-07` | FE-124 |
| 14 | "Distribuir pontos (20)" soma três tipos de ponto | `e-390-01` | FE-120 |
| 15 | A vida atual não sobe com o nível, e ninguém avisa ("1 de 8") | tarefa e | FE-124 |
| 16 | Vantagem "da classe ou raça" não diz de qual | `f-390-01` | FE-124 |
| 17 | Avisos cobrem o nome do personagem e o título da lista | `a-390-04`, `h-390-01` | FE-125 |
| 18 | O nome do jogo é cortado no seletor ("Mesa de Do...") | `i-390-08` | FE-125 |
| 19 | O escudo tem um botão "Usar", que gasta 1 unidade | `f-390-03` | FE-125 |

## 2. Quatro regras
1. **Primeiro o que se usa na mesa.** Vida, essência e o que se rola à vista; quem o personagem é fica a um toque.
2. **Uma linha por número.** A conta aparece ao tocar nele, igual em atributo, bônus e aptidão.
3. **Quem escolhe sabe o que ganha antes de escolher.**
4. **A tela diz onde parou.** Nada fica escondido abaixo da dobra se for obrigatório, e nada some sem dizer para onde foi.

As cinco abas de baixo (Sessão, Ficha, Vantagens, Mochila, Diário) ficam como estão.

## 3. Antes e depois

### Aba Ficha (390 px)
```
ANTES: uma tira de 2.420 px        DEPOIS: três partes, até 1.150 px em Números
┌──────────────────────┐           ┌──────────────────────┐ ┌──────────────────────┐
│ ← Nara          3 Nív│           │ ← Nara          3 Nív│ │ ← Nara          3 Nív│
│ ⚠ 6 pontos de vant.  │           │ ⚠ 6 pontos de vant.  │ │ ⚠ 6 pontos de vant.  │
│ Atlas · Guerreiro    │           │[Números|Aptid.|Pers.]│ │[Números|Aptid.|Pers.]│
│ Nível, XP, histórico │           │ Vida 3  Ess. 2  Am. 1│ │ [Buscar aptidão    ] │
│ Vida · Essência · Am.│           │ Bônus                │ │ Física               │
│ Quem é (altura, ...) │           │ B.B.A  B.B.M  Defesa │ │ Acrobacia          3 │
│ [Editar aparência]   │           │  +6     −1     +1    │ │ Guarda             3 │
│ Bônus                │           │ Atributos            │ │ Aparar             3 │
│ Atributos            │           │ Força   ímpeto 80  10│ │ Atletismo          2 │
│  base 2 · nível 0 ...│           │ Vigor   ímpeto 0,2  2│ │ ...                  │
│ [Ver as 24 aptidões] │           │ ...                  │ │                      │
│ Habilidades          │           ├──────────────────────┤ ├──────────────────────┤
└──────────────────────┘           │ [Distribuir pontos]  │ │ [Distribuir pontos]  │
                                   └──────────────────────┘ └──────────────────────┘
```
**Personagem** guarda o resto: raça, classe, índole e presença; nível, XP e histórico; títulos; quem é; habilidades; ajustes do Mestre. Nada sai da ficha.

### Aba Ficha (1280 px)
```
ANTES: uma coluna esticada         DEPOIS: duas colunas
│ Vida 8 ............ (?) │        │ Vida 8  Ess. 5  Am. 3 │ [Aptidões | Personagem] │
│ Quem é                  │        │ Bônus                 │ [Buscar aptidão       ] │
│ Bônus (rolar)           │        │ B.B.A  B.B.M  Defesa  │ Acrobacia             3 │
│ Atributos (rolar)       │        │ Atributos             │ Guarda                3 │
```

### Sessão (390 px)
```
ANTES                              DEPOIS
Condições: Envenenado              Condições: Envenenado
  Vigor −5                           Vigor −5 · Só o Mestre retira.
Vida    −5 −1 +1 +5                  o texto que o Mestre escreveu
Essência −5 −1 +1 +5               Vida    −5 −1 +1 +5
Meus dados                         Essência −5 −1 +1 +5
Habilidades, Consumíveis           Para rolar   ← lugar do bônus + dado
Para rolar                         Meus dados, Habilidades, Consumíveis
Membros (7 linhas)                 Membros: Braço Direito 1 / 3
Prospecção                           [Ver os 7 membros]
[♥3/3 ⚡2/2] Curar | Dano | Mais    [Tudo salvo] Curar | Dano | Mais
```
O rodapé volta a mostrar vida e essência assim que os cartões saem da vista.

### Criação, passo 1 (390 px)
```
ANTES: 1.732 px                    DEPOIS: até 1.100 px
Criar personagem                   Criar personagem
Mesa de Sexta                      Passo 1 de 6: Quem é ▾ ▬▬───
Passo 1 de 5: Quem é ▾             Nome
Nome                               Raça  ▾
Raça  ▾  (só nomes)                  Atlas
Classe ▾ (só nomes)                  +8 Força · −3 Inteligência
Gênero ▾                           Classe ▾
Índole ▾                             Guerreiro
Presença ▾                           +2 Bloqueio por nível · mais 6
──── dobra ────                    Masculino · Índole Bom · Presença Bom  [Mudar]
Altura *                           Aparência      [Preencher pela raça]
Idade *                            Altura *      | Idade *
Peso                               Olhos *       | Cabelo *
Olhos *                            + Peso, pele e origem (opcional)
Cabelo *                           + Descrição e história (opcional)
Pele, Origem, Descrição
```

### Criação, equipamentos
Antes: uma chave por item, e todas começam desligadas. Depois: **[Equipar tudo o que dá (3)]** no alto. As chaves continuam, e a Revisão avisa "Nada começa equipado" quando for o caso.

## 4. O que muda nas tarefas
| Tarefa (390 px) | Hoje | Depois |
|---|---|---|
| Testar aptidão | 2 toques + cerca de 1.840 px | 2 toques, sem rolar até a lista |
| Ver a Defesa na aba Ficha | 1 toque + rolagem | 1 toque |
| Criar o personagem | cerca de 25 toques e 3 campos, sem nada equipado | cerca de 21 toques e 1 campo, já equipado |
| Altura do passo 1 | 1.732 px | até 1.100 px |
| Subir de nível e gastar tudo | cerca de 22 toques | igual: é um toque por ponto. Muda a clareza |

O ganho da criação está mais em não rolar nem voltar do que em toques. O resto são escolhas de verdade.

## 5. Lugar do bônus + dado (Analista - Búzio)
Não desenhei a peça. Três lugares ficam prontos para ela:
1. **Sessão:** "Para rolar" logo depois da Essência.
2. **Ficha, Números:** os bônus no alto.
3. **Ficha, Aptidões:** linha de um número só, com o meio livre entre o nome e o total.

Os números continuam abrindo a conta ao toque. Se a proposta dele mudar o conteúdo de "Para rolar", vale a dele; aqui só muda a posição.

## 6. Ordem de construção
1. **FE-110 e FE-111** terminam antes: mexem nos mesmos arquivos.
2. **FE-120** e **FE-121**, que podem andar juntos.
3. **FE-122 → FE-123**, um depois do outro. Podem andar ao lado dos dois de cima.
4. **FE-124**, a qualquer momento depois do FE-111.
5. **FE-125**, depois do FE-110 e do FE-100, que mexem no cabeçalho.
6. O pacote de tela do bônus + dado (FE-112 em diante) entra depois do FE-120 e do FE-121. Se ele sair antes, os dois se adaptam a ele.

O **FE-99** (do número à regra) mexe na mesma página: ele e o FE-120 vão um depois do outro.

## 7. O que não muda, e por quê
- **Regras do jogo e contas.** A vida atual continua sem subir com o nível: só passa a ser dito. Mudar isso é decisão da mesa.
- **Mural dentro do Diário:** também está no menu ☰, com o número de avisos novos.
- **Um toque por ponto** em atributos e aptidões: o campo do meio aceita digitar, e "Mais" já divide por igual.
- **Categorias de vantagem fechadas:** com 33 disponíveis, abertas dariam uma tira enorme. A busca já abre o que acha.
- **"Adicionar condição"** continua só com as condições que o Mestre liberou ao jogador.
- **Ficha impressa** e **NPC visto pelo jogador** ficam iguais.

## 8. Decidido aqui, sem pergunta em aberto
- A aba Ficha abre em **Números**, e o endereço guarda a parte (`?aba=ficha&parte=aptidoes`).
- O Mestre vê a ficha do mesmo jeito. "Conceder XP" e "Dar ajuste" ficam em Personagem, um toque a mais no celular; "Conceder XP" segue também no ⋮.
- "Preencher pela raça" sorteia dentro da faixa e das cores da raça, só no que está vazio. Raça sem faixa não mostra o botão.
- Itens continuam começando **sem** equipar: quem decide é a pessoa, agora em um toque.

## 9. Sugestões fora dos pacotes
Abrir direto a ficha de quem só tem uma; dizer "+8 de Vigor na vida atual" como opção da mesa ao subir de nível; testar recarregar a página sem rede, que ninguém testou ainda.
