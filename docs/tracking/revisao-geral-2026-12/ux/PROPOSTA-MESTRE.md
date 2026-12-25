# Proposta: a parte do Mestre
Fechada em 25/12, com a evidência do QA - Vigia (`vigia-1447-ux-mestre.md`; prints em `vigia-ux-mestre/`, citados entre parênteses) e o código no ar (68b0a67). Por decisão do dono, os pacotes vão direto para construção. Os números de "depois" são previsão; o Vigia mede de novo quando estiver pronto.

## 1. O que incomoda, em ordem
| # | Problema | Prova | Tipo | Pacote |
|---|---|---|---|---|
| 1 | **Posso mexer no jogo errado.** Com outra aba em outro jogo, recarregar Vantagens trocou de "Mesa de Sexta" para "Mesa de Domingo", com o mesmo endereço | `f-1280-08` | Defeito | FE-110 |
| 2 | **A volta não volta.** "Voltar ao jogo" leva a Jogo e participantes, não ao Painel de onde saí | tarefa b | Defeito | FE-110 |
| 3 | **O computador fica vazio.** Em 1920 px, 12 telas de configuração usam de 37% a 43% da largura; Regras do jogo rola 1.657 px com 1.008 livres ao lado. Itens usa 98%, mas com 1.283 px vazios no meio da linha | tabela de larguras, print do dono | Organização | FE-97, FE-98 |
| 4 | **O menu das configurações é comprido e sem busca.** São 23 telas em 2.024 px. No celular aparecem 8, e ele reabre sempre no topo | `b-1280-02`, `b-390-05` | Organização | FE-96 |
| 5 | **No celular, a tela não diz que é configuração** nem mostra como sair | `a-390-07` | Organização | FE-96 |
| 6 | **Do número não se chega à regra.** Força abre a conta, sem ligação. Defesa, Esquiva e os outros bônus nem abrem | `e-1280-03`, `e-1280-04` | Defeito + organização | FE-111, FE-99 |
| 7 | **Parte desligada some do menu**, sem dizer onde religar | `d-1280-04` | Defeito | FE-110 |
| 8 | **NPC não aparece no Painel.** O Painel tem um grupo "NPCs", mas a lista que ele lê vem sem NPC | tarefa g | Defeito | FE-94 |
| 9 | **"Retire 3 pontos de atributo"** num NPC recém-criado, que não tem limite de pontos | `e-390-01` | Defeito | FE-111 |
| 10 | Configurações abre em Atributos, não em Regras do jogo | `a-1280-04` | Organização | FE-96 |
| 11 | "Atributo da carga" continua com o peso desligado | `d-1280-05` | Defeito | FE-110 |
| 12 | A raça dá um item que exige nível 5, e só o jogador descobre | tarefa c | Defeito | FE-111 |
| 13 | O aviso cobre o seletor de jogo bem na hora em que ele muda | `a-1280-03` | Defeito | FE-94 |
| 14 | Trocar de jogo mantém a tela em Configurações, mas joga para o Painel em NPCs e em Jogo e participantes | tarefa f | Organização | FE-95 |

## 2. Parte A: defeitos (FE-94, FE-110 e FE-111)
Não mudam a organização. Cada aba do navegador fica no jogo dela; a volta leva para onde a pessoa estava; o que está desligado aparece como desligado.

## 3. Parte B: nova organização
Cinco regras:
1. **Cada aba do navegador fica no jogo dela**, com o nome do jogo à vista (FE-110). Nenhum endereço muda. Pensei em pôr o jogo no endereço, mas, com isso resolvido, o ganho não paga o risco. Limite: um link salvo abre no jogo atual da aba.
2. **Trocar de jogo não tira a pessoa da tela**, quando ela existe nos dois jogos. Ficha e mural vão para o Painel, como hoje: a ficha é de um jogo só, e o mural pode ter texto por salvar.
3. **O ☰ é sempre o menu do jogo.** No celular, Configurações vira uma página com a lista e a busca, e cada tela tem "‹ Configurações" no alto.
4. **O menu segue o que o Mestre faz**, uma linha por tela, em cinco grupos:

| Grupo | Telas, nesta ordem |
|---|---|
| Jogo | Regras do jogo |
| Personagem | Raças, Classes, Atributos, Aptidões, Tipos de aptidão, Gêneros, Índoles, Presenças |
| Evolução | Vantagens, Categorias de vantagem, Pontos de vantagem, Níveis |
| Na mesa | Bônus, Habilidades, Condições, Membros do corpo, Prospecção, Dificuldades de NPC |
| Itens e dinheiro | Catálogo de itens, Tipos de item, Raridades, Moedas |

   São as mesmas 23 telas. O que se mexe mais vem primeiro; as tabelas de apoio, depois.
5. **Espaço serve para mostrar mais**, não para esticar linha (tabela no FE-97). De 1440 px em diante, o detalhe abre ao lado da lista (FE-90); de 1600 em diante, já vem aberto no primeiro registro (FE-98).

### O que muda nas tarefas (toques)
| Tarefa | 1280 hoje | 1280 depois | 390 hoje | 390 depois |
|---|---|---|---|---|
| Mudar o custo de uma vantagem e voltar ao Painel | 9 + 2 rolagens | 8, sem rolar o menu | 13 | 10 |
| Desligar o peso | 3 + rolagem | 2 | 5 a 6 | 4 a 5 |
| Do número à regra dele | 6, de memória | 2 | 7 | 2 |

## 4. Antes e depois

### Vantagens, computador largo (1920 px)
Antes: a lista para em 1.264 px, e o resto fica vazio.
```
┌ menu 288 ───────┬────────────────────────────────────────┬──────────────┐
│ ← Voltar ao jogo│ Vantagens ?                    [+ Nova]│              │
│ Configurações   │ Nome                Sigla  Resumo      │    vazio     │
│ do jogo         │ Contra-Ataque       VCA    custo 7     │   (352 px)   │
│ Regras do jogo  │ Interceptação       VITC   custo 5     │              │
│  O que vale...  │ ...                                    │              │
│ Atributos     7 │                                        │              │
│  Força, Agi...  │                                        │              │
└ rola 2.024 px ──┴────────────────────────────────────────┴──────────────┘
```
Depois:
```
┌ menu 256 ───────┬─────────────────────────────┬─────────────────────────┐
│ ← Voltar ao jogo│ Vantagens ?         [+ Nova]│ Contra-Ataque           │
│                 │ Nome          Sigla  Resumo │ Reação · até nível 1    │
│ Configurações   │▌Contra-Ataque  VCA   custo 7│                         │
│ Mesa de Sexta   │ Interceptação  VITC  custo 5│ O que faz               │
│ [Buscar tela  ] │ ...                         │ ...                     │
│ Jogo            │                             │ Custo                   │
│  Regras do jogo │                             │ 7                       │
│ Personagem      │                             │ Quem já recebe          │
│  Raças        8 │                             │ Povo da Serra         › │
│  Classes     12 │                             ├─────────────────────────┤
│ Desligadas:     │                             │ ‹ 10 de 73 ›   [Editar] │
│ Habilidades     │                             │                         │
└─────────────────┴─────────────────────────────┴─────────────────────────┘
```
Em 1280 px: o mesmo menu; a lista ocupa a área toda, e tocar no nome abre o detalhe em gaveta.
```
┌ menu 256 ───────┬──────────────────────────────────────┐
│ ← Voltar ao jogo│ Vantagens ?                   [+Nova]│
│                 │ Nome           Sigla  Resumo         │
│ Configurações   │ Contra-Ataque ›  VCA    custo 7      │
│ Mesa de Sexta   │ Interceptação ›  VITC   custo 5      │
│ [Buscar tela  ] │ ...                                  │
└─────────────────┴──────────────────────────────────────┘
```

### Regras do jogo
Antes, em 1280 e em 1920 px: uma coluna de 608 px. Depois: 2 colunas em 1280, 3 em 1920.
```
│ Regras do jogo                                                       │
│ Na mesa             │ Personagem          │ Cálculos da ficha        │
│ Essência       [on] │ Aptidões       [on] │ Atributo da vida [Vigor] │
│ Dano por membro[on] │ Habilidades   [off] │ ...                      │
│ Ameaça         [on] │ Itens               │ Custo das vantagens      │
│ Condições      [on] │ Peso e carga   [on] │ (•) O número é o total   │
```

### Celular (390 px)
```
ANTES                          DEPOIS
☰ → Configurações              ☰ → Configurações
┌──────────────────────┐       ┌──────────────────────┐   ┌──────────────────────┐
│ ☰ [Mesa de Sexta ▾]  │       │ ☰ [Mesa de Sexta ▾]  │   │ ☰ [Mesa de Sexta ▾]  │
│ Atributos ?          │       │ ‹ Voltar ao jogo     │   │ ‹ Configurações · M..│
│ Características...   │       │ Configurações        │   │ Vantagens ?          │
│ Força         Ações  │       │ Mesa de Sexta        │ → │ [Buscar vantagens  ] │
│ Agilidade     Ações  │       │ [Buscar tela       ] │   │ Contra-Ataque ›      │
│ ...                  │       │ Regras do jogo     › │   │ Interceptação ›      │
│ (o resto do caminho  │       │ Raças            8 › │   │ ...                  │
│  está atrás do ☰)    │       │ Vantagens       73 › │   │                      │
└──────────────────────┘       └──────────────────────┘   └──────────────────────┘
```

### Do número à regra
```
ANTES                     DEPOIS (só o Mestre vê a seta)
Força                     Defesa
Seus pontos      +1       Atributos (fórmula)  +3  ›  Bônus: Defesa
Raça: Serra      +2       Raça: Serra          +2  ›  Raças: Serra
Total             3       Total                 5
```

## 5. Ordem de construção
1. Em curso: **FE-90, FE-110, FE-111**. **FE-94** pode começar já, ao lado deles.
2. **FE-95**, depois do FE-110.
3. **FE-96**, depois do FE-110. Pode andar junto do FE-95: não dividem arquivo.
4. **FE-91**, depois do FE-90.
5. **FE-97 → FE-98 → FE-99**, nesta ordem, depois de FE-91, FE-96 e FE-111.
6. **FE-102 e FE-92** seguem como estavam: FE-102 e FE-97 mexem em NPCs, um depois do outro. **FE-89 por último**: mexe no menu, que o FE-96 refaz.

## 6. O que não muda, e por quê
- **Criar raça (18 toques):** é a tarefa mais longa, mas refazer aquela janela é obra própria. O FE-90 já mostra, ao tocar no nome, as vantagens e os itens que a raça dá. Medir de novo depois dele.
- **Página da ficha** (larguras, "Bom, Bom" sem rótulo, vida "0/0", ficha de um jogo com o seletor em outro): é a mesma tela do jogador, e fica para a proposta dele. A regra 1 daqui vale lá sem mudança.
- **Mural, Novo jogo e Prospecções vazias** seguem estreitos: texto e formulário esticados ficam piores de ler.
- **Regras gravam no toque**, sem aviso de "salvo": se a gravação falha, a chave volta e o erro aparece.
- Sugestões fora dos pacotes: link de convite; mostrar o efeito antes de aplicar uma condição; buscar um cadastro pelo nome direto no menu (só depois do FE-89, que deixa as listas no aparelho).

## 7. Decidido aqui, sem pergunta em aberto
- Menu nos cinco grupos da seção 3, com Regras do jogo como entrada.
- Endereços ficam como estão.
- De 1600 px em diante a lista já abre com o primeiro registro ao lado. Muda uma linha do FE-90; o FE-98 cuida disso, e o FE-90 segue como está.

## 8. Texto para o PADROES-UI
A tabela "A regra" do FE-97 entra na seção 3, no lugar de "Largura: 1280 px; formulário 608 px", quando o FE-97 for integrado.
