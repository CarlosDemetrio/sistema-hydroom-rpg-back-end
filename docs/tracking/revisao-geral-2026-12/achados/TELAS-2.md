# TELAS-2 · Ficha e sessão no celular, listas do jogador, painel e configuração do Mestre

Analista - Nanquim · 2026-12-24 · só leitura de código, prints, API e PrimeNG instalado. Nada executado.

Valem as **regras visuais (parte 0)** e o **modelo de diálogo e formulário (parte 5)** da [TELAS.md](TELAS.md): só tokens do tema, linhas de 56 px com borda inferior, alvo de 44 px, campo de 16 px, nada de `#hex`, sem Tailwind, textos com "você" e acento. Onde este desenho divergir da FLUXO-UX, da MOBILE ou do texto antigo de um pacote, vale este.
`JD/` = `features/jogador/pages/ficha-detail/`.

Partes: [1. Ficha aberta](#1-ficha-aberta-e-navegação) · [2. Modo sessão](#2-modo-sessão) · [3. Vantagens, mochila, dados e imagens](#3-vantagens-mochila-dados-e-imagens) · [8. Pacotes](#8-pacotes-e-ordem) · [9. Decisões](#9-decisões) · [4. Listas do jogador](#4-jogador-entrar-achar-a-ficha-e-o-perfil) · [5. Painel da sessão](#5-mestre-painel-da-sessão-mestredashboard) · [6. Jogo e participantes](#6-mestre-detalhe-do-jogo-e-participantes) · [7. Configurar](#7-mestre-configurar-sem-cansar)

---

## 1. Ficha aberta e navegação

### 1.1 Objetivo

Abrir a ficha e mexer na vida sem tocar em nada; chegar a qualquer outra coisa com o polegar, em um toque.

### 1.2 As 9 abas viram 5, numa barra embaixo

| Aba | `?aba=` | Junta | Ícone |
|---|---|---|---|
| **Sessão** | `sessao` | Sessão + Prospecção | `pi-heart` |
| **Ficha** | `ficha` | Resumo + Atributos + Aptidões | `pi-id-card` |
| **Vantagens** | `vantagens` | Vantagens | `pi-star` |
| **Mochila** | `mochila` | Equipamentos | `pi-briefcase` |
| **Diário** | `diario` | Anotações + Galeria | `pi-book` |

- Abre em **Sessão** quando a ficha está Ativa; em **Ficha** quando é Rascunho, Morta ou Abandonada.
- A aba vai para a URL (`?aba=`, com `replaceUrl`), para o voltar do aparelho sair da ficha e um F5 não perder o lugar.
- NPC visto por jogador: sem barra, só o resumo (DP-2).

### 1.3 Esboço

390 px:

```
┌──────────────────────────────────────┐
│ ☰            (cabeçalho do app)      │
│ ←  Aria                  Nv 2    ⋮   │  preso, 1 linha
│ ♥ 14/18 ▓▓▓▓▓░  ⚡ 3/4 ▓▓▓▓░░        │  só fora da aba Sessão; tocar abre Sessão
├──────────────────────────────────────┤
│           conteúdo da aba            │
├──────────────────────────────────────┤  preso embaixo
│  ♥       ▤       ★        ▣       ▥  │
│ Sessão  Ficha  Vantagens Mochila Diário│
└──────────────────────────────────────┘
```

1440 px: mesmas 5 abas em cima (`p-tablist` normal), conteúdo em `max-width: 75rem` centralizado. NPC visto pelo Mestre: visibilidade em coluna `lg:col-4`, como hoje.

### 1.4 Componentes

| Parte | Componente |
|---|---|
| Abas | `p-tabs [value] [lazy]="true"`, cinco `p-tab`, conteúdo de cada `p-tabpanel` em `<ng-template #content>` (MB-31). Abaixo de 768 px o CSS do componente fixa o `.p-tablist` embaixo (`position: fixed; bottom: 0; left: 0; right: 0`, `padding-bottom: env(safe-area-inset-bottom)`), cada aba com `flex: 1`, ícone em cima e rótulo de `0.75rem`, altura mínima de 56 px. O conteúdo ganha `padding-bottom` da altura da barra |
| Cabeçalho | `ficha-header` compacto: `p-button` voltar (`pi-arrow-left`, `aria-label="Voltar para as fichas"`), nome (1 linha, reticências), `p-tag` do nível, `p-tag` de status só quando não for Ativa, `p-tag` "NPC", botão `⋮` (`p-menu [popup]="true"`). Sem avatar no celular. Altura máxima com as barras: 104 px |
| Menu `⋮` | "Editar", "Duplicar"; só Mestre: "Conceder XP", "Visibilidade do NPC", "Marcar como morta", "Marcar como abandonada", "Excluir ficha". Cada item só aparece quando a ação é permitida, como hoje; as destrutivas depois de um separador, com confirmação |
| Raça, classe, índole, presença, XP, ameaça | saem do cabeçalho e vão para o topo da aba Ficha |
| Membro perdido | fora da aba Sessão, a linha de barras ganha `p-tag severity="danger"` "1 membro perdido" |
| Pontos a distribuir | `p-message severity="warn"` acima do conteúdo, em qualquer aba: "Você tem 3 pontos de atributo, 3 de aptidão e 2 de vantagem." + `p-button` "Distribuir" (abre o diálogo de subir de nível) |

**Aba Ficha** (uma rolagem, sem sub-abas):

```
Humano · Guerreiro · Bom · Presença boa
Nível 2 · 3.500 XP   ▓▓▓░░░  Faltam 2.500 XP para o nível 3
Ameaça 2
ATRIBUTOS
Força (FOR)                      total 4
base 3 · nível 1 · outros 0 · ímpeto 2,0
…
BÔNUS        B.B.A +6   Defesa +2   …      (grade col-4)
▸ Aptidões (25)                            p-accordion, recolhido
    [🔎 Buscar]  Atletismo … total 3
```

Atributos e aptidões em linhas (nunca tabela). `ficha-resumo-tab` passa a mostrar identificação, XP, ameaça e bônus; os atributos ficam só em `ficha-atributos-tab` (não repetir).

### 1.5 Estados

| Estado | O que aparece |
|---|---|
| Carregando | `p-skeleton`: uma linha de cabeçalho e três blocos; a barra de abas já aparece |
| Erro ao abrir | `p-message severity="error"` "Não foi possível abrir a ficha. Confira sua conexão." + "Tentar novamente" |
| Não existe / sem acesso | "Esta ficha não existe ou você não tem acesso." + "Voltar para as fichas" |
| Erro numa aba | o erro fica dentro da aba, com "Tentar novamente"; as outras seguem |
| Morta / Abandonada | `p-message severity="secondary"` "Este personagem está marcado como morto." A aba Sessão fica só de leitura para o jogador |
| Rascunho | faixa "Rascunho." + "Continuar no assistente" (também para o dono, não só o Mestre em NPC) |

**Toques:** vida −1/−5: **0 para chegar, 1 para agir**. Outra aba: 1. Subir de nível: 1 ("Distribuir").

### 1.6 Aceite (390x844, 360x800, 1440; claro e escuro)

1. Cinco abas visíveis sem rolar, cada uma com área de toque ≥ 56×64 px.
2. Ficha Ativa abre em Sessão; `?aba=mochila` abre a Mochila.
3. Ao abrir, só são pedidos ficha, resumo e o que a aba Sessão usa; anotações, itens, imagens e vantagens só ao tocar na aba.
4. Cabeçalho da ficha ≤ 104 px; nome de 60 caracteres não quebra o layout.
5. `scrollWidth <= clientWidth` em todas as abas.
6. O último item de cada aba não fica escondido atrás da barra.

---

## 2. Modo sessão

### 2.1 Objetivo

Anotar dano, cura e essência com o polegar, sem pensar em salvar, mesmo com o sinal caindo.

### 2.2 Esboço (390 px)

```
┌ VIDA ────────────────────────────────┐
│ 9 / 18                      [Outro…] │  número de 2.5rem
│ ▓▓▓▓▓▓▓▓▓░░░░░░░░░                  │
│ ✖ Perdido: Braço direito             │  só quando há membro perdido
│ [ −5 ]  [ −1 ]   [ +1 ]  [ +5 ]      │  dano e cura gerais, sem membro
└──────────────────────────────────────┘
┌ ESSÊNCIA ────────────────────────────┐
│ 3 / 4                       [Outro…] │
│ [ −5 ]  [ −1 ]   [ +1 ]  [ +5 ]      │
└──────────────────────────────────────┘
 ✓ Salvo às 21:14   [↶ Desfazer 9 no braço]        preso acima das abas
MEMBROS DO CORPO
 Cabeça            12 / 12                      ›
▌Braço direito      0 / 9   [✖ PERDIDO]         ›
 Perna esquerda     7 / 9   · dano 2            ›
DADOS DE PROSPECÇÃO                                (parte 3.3)
▸ Números de combate   BBA +6 · Defesa +2 · ímpeto por atributo
[Restaurar tudo]  (só Mestre)
```

Gaveta do membro (toque na linha):

```
Braço direito                  4 / 9
Vida total                    14 / 18
[ Dano 1 ]  [ Dano 5 ]  [ Outro… ]
[ Curar 1 ] [ Curar 5 ] [ Curar o membro ]
Dano aqui também sai da vida total.
```

1440 px: `col-12 lg:col-6` para vida/essência à esquerda e membros + dados à direita.

| Parte | Componente |
|---|---|
| Número e barra | texto grande + `p-progressbar [showValue]="false"` |
| −5 −1 +1 +5 | `p-button severity="secondary"` em `grid` de `col-3`; `touch-action: manipulation` (sem zoom por toque duplo); `aria-label="Perder 5 de vida"` |
| Outro… (vida) | `p-dialog` (modelo P): `p-inputnumber inputmode="numeric" [min]="1"`; `p-select` **"Onde?"** com "Geral (só a vida)" já escolhido e os membros; botões no `#footer` "Dano" / "Cura" |
| Outro… (essência) | o mesmo, sem "Onde?": "Gastar" / "Recuperar" |
| Membro | linha inteira tocável; abre `p-drawer position="bottom"` (acima). Os dois números da gaveta mudam na hora |
| Membro perdido | borda esquerda de 4 px `var(--p-red-500)`, `p-tag severity="danger" icon="pi pi-times-circle" value="Perdido"`, e o nome repetido no cartão de vida. Nunca só pela cor |
| Barra de salvamento | linha presa acima das abas, `aria-live="polite"`, com "Desfazer" à direita |
| Restaurar tudo | só Mestre, `p-confirmDialog`: "Restaurar vida, essência e membros de Aria ao máximo?" |

**Regras do dano (dono, 24/12)**

- Dano num membro, numa ação só, soma no membro **e** sai da vida total. Curar o membro devolve à vida total o mesmo tanto, sem passar do total.
- Dano geral (botões do cartão de vida, ou "Onde?: Geral") tira só da vida total.
- **Perdido** = dano do membro igual ou maior que a vida dele (`perdido` vem da API, BE-2; a tela também calcula na hora). No momento em que acontece, a barra diz "Braço direito perdido." ao lado do "Desfazer". Curar abaixo do limite tira o destaque. Não pede confirmação.
- O dano inteiro sai da vida total, mesmo o que passa da vida do membro.
- Membros vêm de `estado-combate` (nome, vida, dano, restante), não do `ConfigStore` (resolve J06 e QA-65).

**Opções do jogo** (`GET /jogos/{id}/regras`, BE-6; sem o endpoint ou com erro, as duas ligadas)

| Regra | Na sessão |
|---|---|
| `danoMembroAfetaVidaTotal` desligada | dano no membro muda só o membro; a gaveta não mostra a vida total e diz "Neste jogo, dano no membro não sai da vida total." "Perdido" continua |
| `usaDanoPorMembro` desligada | somem a seção de membros, o "Onde?" e o "Perdido"; só vida total |

**Sessão sem dano por membro** (`usaDanoPorMembro` desligada), 390 px:

```
┌ VIDA ────────────────────────────────┐
│ 9 / 18                      [Outro…] │
│ ▓▓▓▓▓▓▓▓▓░░░░░░░░░                  │
│ [ −5 ]  [ −1 ]   [ +1 ]  [ +5 ]      │
└──────────────────────────────────────┘
┌ ESSÊNCIA ────────────────────────────┐
│ 3 / 4                       [Outro…] │
│ [ −5 ]  [ −1 ]   [ +1 ]  [ +5 ]      │
└──────────────────────────────────────┘
 ✓ Salvo às 21:14        [↶ Desfazer −5 vida]
DADOS DE PROSPECÇÃO
▸ Números de combate
```

- Não há seção de membros, gaveta, "Onde?", "Perdido" nem aviso de membros não cadastrados, também para o Mestre. A tela não fala em membros.
- "Outro…" pede só o valor. "Restaurar tudo" pergunta "Restaurar vida e essência de Aria ao máximo?".
- O `PUT /vida` vai sem `membros`. O dano já anotado fica guardado; a vida total continua como está.
- Desligada com a ficha aberta: a próxima leitura tira a seção e fecha a gaveta; o que estava na fila grava a vida (o back ignora os membros) e o desfazer passa a devolver só a vida. Religada, os membros voltam como estavam.
- Fora da sessão: o painel do Mestre fica sem "Onde?" e sem etiquetas de membro, o cabeçalho sem "membro perdido", o menu de configuração sem "Membros do corpo" (FE-15) e o efeito de vantagem não oferece "vida de membro" (os já gravados ficam, com "sem efeito: dano por membro desligado").

**Contrato do `PUT /vida`** (proposta ao Orquestrador, porque o BE-2 pede): `vidaAtual` e `essenciaAtual` passam a ser opcionais. **Presente**, é o valor final e o back não desconta nada por cima. **Ausente**, o back desconta a diferença do dano dos membros. A sessão sempre manda o valor final, já descontado: um único `PUT`, reenviar não desconta duas vezes e o desfazer volta exato.

- Limites: vida e essência entre 0 e o total; dano de membro a partir de 0. Em 0 de vida aparece `p-tag severity="danger"` "Sem vida"; nada muda de status sozinho.
- "Salvar estado" deixa de existir (pedido do dono: salvar sozinho).

### 2.3 Salvar sozinho, sem conexão e sem somar duas vezes

Cada toque é uma **ação** com todos os seus efeitos (dano de 5 no braço = membro +5 e vida −5), aplicada na tela na hora e guardada numa fila em `localStorage` (`sessao:<fichaId>`). Toda a fila fica num serviço próprio (`fila-sessao.service.ts`).

1. 800 ms depois do último toque, **lê** `GET /estado-combate`, soma as variações pendentes ao que está no servidor, limita a 0..total e **grava** `PUT /vida` (só os membros que mudaram). Assim o dano que o Mestre aplicou no meio tempo não é apagado.
2. Antes do `PUT`, a fila guarda `{ base, alvo }`. Se a resposta se perder, na nova tentativa lê o servidor:
   - igual ao `alvo`: já gravou, limpa a fila;
   - igual à `base`: grava o `alvo`;
   - outro valor: não adivinha. `p-message severity="warn"` "A vida mudou no servidor: agora é 12. Sua mudança de −5 ainda não foi confirmada." com **[Aplicar −5]** e **[Descartar]**.
3. Um envio por vez; toque durante o envio entra na próxima leva.
4. Sem rede ou erro 5xx: tenta de novo em 2, 5, 15 e depois 30 s, e na hora em `online` e `visibilitychange`. Erro 4xx: para, mostra a mensagem do servidor e oferece "Descartar".
5. Sair da ficha ou fechar o navegador não perde nada: a fila é enviada na próxima abertura.

| Situação | Texto na barra |
|---|---|
| Tudo gravado | "✓ Salvo às 21:14" |
| Enviando | "Salvando…" |
| Sem rede | "Sem conexão. 3 mudanças guardadas neste aparelho." (ícone `pi-wifi`, `severity="warn"`) |
| Falhou | "Não salvou." + "Tentar agora" |
| Mudou no servidor, sem pendência | toast discreto "O Mestre mudou sua vida: 18 → 12." |

**Desfazer:** pilha das últimas 20 ações deste aparelho; o botão diz o que volta ("Desfazer −5 vida") e aplica a variação inversa (a efetiva: 10 de dano com 4 de vida desfaz 4). Vale para vida, essência e membros; desfazer um dano em membro devolve **os dois**. **Não** vale para dado de prospecção nem "Restaurar tudo", que pedem confirmação antes.

Ler o servidor: ao abrir, a cada 30 s com a tela visível, ao voltar para o app e ao voltar a rede (MB-40 a 42). O ciclo lê `estado-combate` (vida, essência e membros). Depois de gravar ou de ler valor novo, emitir `estadoAlterado` para o cabeçalho.

### 2.4 Estados

| Estado | O que aparece |
|---|---|
| Carregando | dois blocos `p-skeleton` e três linhas |
| Erro ao carregar sem nada guardado | "Não foi possível carregar vida e essência." + "Tentar novamente". Nunca mostrar 0 |
| Abriu sem rede com fila guardada | mostra os últimos valores conhecidos, com "Última leitura às 21:02" |
| Total 0 (jogo sem o atributo de vida) | "A vida deste jogo está em 0. Avise o Mestre." Mestre: link "Ajustar regras do jogo" (`/mestre/config/regras`, FE-15) |
| Jogo sem membros cadastrados | a seção não aparece para o jogador; Mestre: "Este jogo não tem membros do corpo." + "Cadastrar" |
| Só leitura (NPC alheio, morta) | números sem botões |

**Toques:** dano de 1 ou 5: **1**. Dano de 12: "Outro…" → digitar → "Dano" = **2 + digitação**. Dano de 1 ou 5 num membro: **2**. Outro valor num membro: "Outro…" → valor → "Onde?" → "Dano" = **4 + digitação**, ou pela gaveta, 3. Desfazer: **1**. Salvar: **0**.

### 2.5 Aceite

1. Em 390x844 vida e essência, com os oito botões, aparecem sem rolar.
2. Dez toques em −1 em 2 s geram um `PUT`, e o valor cai 10.
3. Com o Mestre baixando a vida de 18 para 12 e o jogador com −5 pendente, o resultado é 7.
4. `PUT` com resposta perdida e nova tentativa: o dano é aplicado uma única vez.
5. Em modo avião, três toques mostram "3 mudanças guardadas"; recarregar mantém; ao voltar a rede, grava.
6. "Desfazer" volta exatamente o último toque, inclusive depois de gravado.
7. 5 de dano no braço (9 de vida) com vida 14/18: braço 4/9 e vida 9/18 na mesma hora, com um `PUT`; reenviar não desconta de novo.
10. Somando 9 no braço, aparece "Perdido" na linha e no cartão de vida; "Desfazer" tira o destaque e devolve a vida e o braço.
11. Dano geral não muda nenhum membro.
12. Com o desconto desligado, a vida total não muda; com o dano por membro desligado, a sessão mostra só vida e essência, sem a palavra "membro" na tela, e o `PUT` não leva `membros`.
8. Cancelar "Restaurar tudo" não chama a API.
9. Nenhum botão "Salvar estado"; nenhum toast por toque.

---

## 3. Vantagens, mochila, dados e imagens

### 3.1 Vantagens

**Objetivo:** lembrar o que cada vantagem faz e gastar ponto sem sair da ficha.

```
Pontos de vantagem: 2                [+ Comprar vantagem]
[🔎 Buscar]                                  (só com mais de 8)
TREINAMENTO FÍSICO
Combate Ofensivo                nível 1 de 5   ›
+1 B.B.A e 1 dado de dano por nível          (2 linhas)
INSÓLITUS
Visão no escuro           [Dado pelo Mestre]   ›
```

- Linha tocável abre `p-drawer position="bottom"`: descrição inteira, o que dá, nível atual/máximo, pontos gastos, origem; botão **"Subir para o nível 2 (2 pts)"** (custo de `vantagens/disponiveis`, BE-2) ou o motivo em texto; Mestre: "Revogar" com `p-confirmDialog` "Revogar Combate Ofensivo de Aria?".
- "Comprar vantagem" abre `p-dialog` (tela cheia no celular) com o `step-vantagens` do FE-5B.
- Subir nível confirma: "Subir Combate Ofensivo por 2 pontos? Restam 0 depois. Só o Mestre pode desfazer."
- Mestre: "Conceder Insólitus" abre diálogo M: busca, linhas com `p-radiobutton`, "Conceder" no rodapé. Sem nenhum: "Nenhum Insólitus cadastrado." + link.
- Descrição e efeitos vêm da configuração de vantagens do jogo, carregada ao abrir a aba. Vantagem excluída da configuração: "(excluído)", sem subir nível.

**Estados:** 3 `p-skeleton`; vazio "Nenhuma vantagem ainda." + "Comprar vantagem" quando houver saldo; erro com "Tentar novamente"; comprando com `[loading]` só naquele botão.
**Toques:** ler: 1. Subir nível: 3. Comprar: 3 ou 4.
**Aceite:** nenhum motivo só em tooltip; "Subir" mostra o custo do próximo nível (não o já pago); revogar pede confirmação; 40 vantagens roláveis sem lateral.

### 3.2 Mochila

```
Carga  12,4 de 30 kg  ▓▓▓▓▓░░░░░
EQUIPADOS (2)
Espada longa   [Rara]            [Tirar]
1,5 kg · 1x
NA MOCHILA (3)
Corda (15 m)   [Comum]           [Equipar]
2 kg · 1x
                        [+ Adicionar item]   preso acima das abas
```

| Parte | Componente |
|---|---|
| Carga | `p-progressbar`; acima de 100%: `p-message severity="warn"` "Você está carregando mais que o limite." Limite 0: só "Peso: 12,4 kg". Não escrever fórmula fixa ("FOR x 3" sai) |
| Listas | duas seções na mesma rolagem (saem as sub-abas Equipado/Inventário) |
| Linha | nome, `p-tag` de raridade (texto, com a cor só como ponto ao lado), peso, quantidade; botão "Equipar"/"Tirar" de 44 px; tocar no resto abre o detalhe |
| Detalhe | `p-drawer position="bottom"` no celular, `right` no computador: durabilidade, notas, quem adicionou; "Remover" com confirmação; durabilidade só Mestre, como hoje |
| Adicionar | diálogo G, tela cheia no celular: busca, `p-select` de tipo, linhas (nome, raridade, peso). Ao escolher, a lista some e fica só o item, quantidade (`p-inputnumber` horizontal), notas e **"Adicionar à mochila"** no `#footer`; "← Outro item" volta (MB-50) |
| Item próprio (Mestre) | link "Criar item só para esta ficha" no topo do diálogo |

Item com durabilidade 0: `p-tag severity="danger"` "Quebrado", "Equipar" desabilitado com o texto "Item quebrado" embaixo.
**Estados:** 3 `p-skeleton`; vazio "Sua mochila está vazia." + "Adicionar item"; catálogo vazio "Este jogo não tem itens cadastrados." (Mestre: link); erro com "Tentar novamente"; sem rede, os botões avisam "Sem conexão" e a lista continua visível.
**Toques:** equipar: 1. Adicionar: 3 (Adicionar, item, confirmar).
**Aceite:** capacidade acompanha o que a API devolve; nenhum texto cortado em 360; confirmar sempre visível; remover pede confirmação.

### 3.3 Dados de prospecção (dentro da aba Sessão)

```
DADOS DE PROSPECÇÃO                    [+ Conceder]  (Mestre)
d6 · Dado de sorte      2 disponíveis      [Usar]
d20                     0 disponíveis
▸ Histórico (3)
   d6 · [Aguardando o Mestre] · 24/12 21:10
      (Mestre) [Confirmar] [Reverter]
```

- Uma linha por dado, com a quantidade de `GET /fichas/{id}/prospeccao` (BE-1, item 10). Jogador não vê linha zerada se houver outra com saldo; sem nenhum: "Você não tem dados. O Mestre concede durante a sessão."
- "Usar": `p-confirmDialog` "Usar 1 d6? Só o Mestre pode devolver." Depois: toast "d6 usado. Aguardando o Mestre." e a linha cai.
- Sem rede o botão fica desabilitado com "Sem conexão" embaixo (não entra na fila: o servidor confere o saldo).
- Histórico em linhas (`p-fieldset [toggleable]`, recolhido; aberto para o Mestre quando há pendente), nunca tabela. Estados escritos: "Aguardando o Mestre", "Confirmado", "Devolvido".
- "Conceder": diálogo P com `p-select` do dado e quantidade 1 a 99. Jogo sem dados: "Este jogo não tem dados de prospecção." + "Cadastrar".
- Atualiza junto com o ciclo de 30 s da sessão (entrada `recarregar`).

**Toques:** usar: 2. Confirmar (Mestre): 1. Conceder: 3.
**Aceite:** conceder muda a quantidade na tela sem reabrir; usar reduz em 1; o Mestre vê o nome do dado e a data em 390 px.

### 3.4 Diário: anotações e imagens

No topo, `p-selectbutton` **[Anotações | Imagens]** (`[allowEmpty]="false"`, `[fluid]="true"`). Anotações: desenho da TELAS parte 2, sem mudança. Imagens:

```
3 de 20 imagens                 [+ Adicionar]
┌ retrato ─────────────┐   (avatar, col-12, max 280px)
└──────────────────────┘
┌──────────┐ ┌──────────┐   col-6 md:col-4 lg:col-3
│          │ │          │
└──────────┘ └──────────┘
 Título        Título
```

- "Adicionar" abre diálogo M: `p-fileupload mode="basic"` ("Escolher foto"), prévia do arquivo, "Título (opcional)", tipo (`p-selectbutton` Avatar/Galeria), **"Enviar"** no `#footer` com `[loading]`.
- Tocar na imagem abre em tela cheia com título, "Editar título" e "Excluir" (só quem pode), com confirmação. Sem botões sobrepostos que dependam de passar o mouse.
- Miniaturas pela transformação do Cloudinary (MB-55).

**Estados:** 4 `p-skeleton` em grade; vazio "Nenhuma imagem ainda. Coloque o retrato do seu personagem." + "Adicionar"; 20 de 20 "Limite de 20 imagens. Exclua uma para enviar outra."; arquivo acima de 10 MB "A imagem passa de 10 MB. Escolha outra."; falha no envio mantém o diálogo com o arquivo e "Tentar novamente".
**Toques:** enviar: 3 mais a escolha do arquivo.
**Aceite:** prévia antes de enviar; excluir confirma; 2 colunas em 360 sem rolagem lateral.

---

## 4. Jogador: entrar, achar a ficha e o perfil

### 4.1 Home (`/dashboard`)

Ponto de passagem. Com jogo atual, vai direto: Jogador para `/jogador/fichas`, Mestre para `/mestre/dashboard`. Sem jogo, uma tela só:

```
Olá, Ana.
Você ainda não está em um jogo.
[ Entrar em um jogo ]     (p-button [fluid])
[ Criar meu jogo ]        (p-button [outlined] [fluid])
```

Estados: `p-skeleton` enquanto carrega os jogos (nunca piscar a tela vazia); erro com "Tentar novamente"; com pedido pendente, "Seu pedido em Klayrah aguarda o Mestre." + "Ver pedidos". **Toques:** 1.

### 4.2 Jogos (`/jogador/jogos`)

```
Jogos                                    ↻
MEUS JOGOS
Klayrah                    [Jogando aqui]
Mestre Bruno · 3 jogadores       [Entrar]
Vigia            [Aguardando o Mestre]
                        [Cancelar pedido]
JOGOS ABERTOS
[🔎 Buscar jogo]            (só com mais de 8)
Campanha do Norte
Mestre Rita · 2 jogadores  [Pedir para entrar]
```

Linhas (não `p-card` com altura fixa); 1440 px: duas colunas (`col-12 lg:col-6`). Botão em largura total abaixo de 576 px. "Pedir para entrar" não pede confirmação (dá para cancelar); vira "Aguardando o Mestre" na hora e o toast diz "Pedido enviado ao Mestre Rita." Cancelar pedido confirma. Recusado: "Pedido recusado" + "Pedir de novo". Banido: texto, sem botão. Relê ao voltar o foco (FX-11).

Estados: 3 `p-skeleton`; sem jogos meus: "Você ainda não participa de nenhum jogo."; sem abertos: "Nenhum jogo aberto. Peça ao Mestre para criar um."; erro com "Tentar novamente"; sem rede, botões desabilitados com "Sem conexão".
**Toques:** entrar num jogo aprovado: 1. Pedir entrada: 1.
**Aceite:** nenhum jogo marcado como "Mestre" para quem não é; aprovado aparece sem F5; nomes de 60 caracteres quebram em 2 linhas.

### 4.3 Lista de fichas (`/jogador/fichas`)

```
Minhas fichas · Klayrah
Aria                               Nv 2   ⋮
Humano · Guerreiro
3.500 XP
──────────────────────────────────────
Borin          [Rascunho]
Falta concluir              [Continuar]
──────────────────────────────────────
                      [+ Nova ficha]      preso embaixo
```

A linha inteira abre a ficha; `⋮` = "Editar", "Duplicar" (o que hoje existir). Rascunho tem "Continuar" visível. Busca só com mais de 6. Fichas mortas ou abandonadas vão para o fim, com etiqueta. 1440 px: `col-12 md:col-6 xl:col-4`.
Estados: 3 `p-skeleton`; vazio "Crie seu primeiro personagem. Leva poucos minutos." + "Criar personagem"; sem jogo "Escolha um jogo para ver suas fichas." + "Ver jogos"; jogo ainda não pronto (FE-15): "O Mestre ainda está preparando este jogo."; erro com "Tentar novamente".
**Toques:** abrir ficha: 1. Continuar rascunho: 1. Nova: 1.

### 4.4 Perfil

Uma coluna, `max-width: 30rem`: avatar e "Foto gerenciada pelo Google"; linhas "Nome" (valor + lápis; editando: campo com `autocomplete="name"`, "Salvar" e "Cancelar" em largura total), "E-mail" (quebra em vez de estourar), "Tipo de conta", "Situação". Mesmo conteúdo de hoje, sem cartão com moldura no celular. Erro ao salvar mantém o texto digitado.
**Aceite:** e-mail de 60 caracteres sem rolagem lateral em 360.

---

## 5. Mestre: painel da sessão (`/mestre/dashboard`)

### 5.1 Objetivo

Conduzir a mesa numa tela: resolver pedidos, ver o grupo, dar XP e aplicar dano sem abrir ficha.

### 5.2 Esboço

390 px:

```
Sessão · Klayrah                             ↻
ESPERANDO VOCÊ (2)
Ana quer entrar            [Aprovar] [Recusar]
Aria usou 1 d6         [Confirmar] [Devolver]
──────────────────────────────────────────────
PERSONAGENS (4)                 ☐ Todos
☐ Aria · Nv 2                             ›
  ♥ 14/18 ▓▓▓▓░   ⚡ 3/4 ▓▓▓░
  [Dano / cura]                        [+ XP]
…
▸ NPCs (6)
──────────────────────────────────────────────
[ Dar XP ao grupo ]      preso embaixo ("Dar XP a 3" com seleção)
```

1440 px: coluna `col-lg-8` com os personagens em linhas de uma altura (seleção, nome e jogador, nível, vida, essência, ações) e `col-lg-4` com "Esperando você" e os avisos do jogo (FE-15). Classes: `col-12 lg:col-8` e `col-12 lg:col-4`.

| Parte | Componente |
|---|---|
| Esperando você | linhas com botões com texto; some quando não há nada. Recusar confirma |
| Personagem | `p-checkbox`, linha própria (não tabela), `p-progressbar`; tocar no nome abre a ficha; membro ferido aparece como `p-tag` "Braço direito 4/9" e o perdido como `p-tag severity="danger"` "Braço direito perdido" |
| XP | diálogo P: `p-inputnumber inputmode="numeric" [min]="1"`, "Motivo (opcional)" (`maxlength="500"`), lista dos nomes que vão receber; vem com o último valor usado; "Dar XP" |
| Dano / cura | diálogo P: `p-selectbutton` [Vida \| Essência], quantidade, "Dano"/"Cura" (ou "Gastar"/"Recuperar"), e, na vida, o `p-select` "Onde?" ("Geral" já escolhido), com as mesmas regras da parte 2.2. Usa o mesmo caminho de ler, somar e gravar da sessão (parte 2.3) |
| Atualização | ao abrir, ao voltar o foco, a cada 30 s com a tela visível e no botão |

- XP para vários: uma chamada por personagem, em sequência, com "Enviando 2 de 4…". No fim, "XP entregue a 4 personagens." Falhou algum: os que falharam ficam marcados, com o nome. **XP soma**: antes de reenviar, reler o resumo e, se o XP já subiu, não repetir.
- Quem subiu de nível ganha `p-tag` "Subiu para o nível 3". O diálogo de distribuir **não** abre para o Mestre (quem distribui é o jogador; em NPC, o Mestre, pela ficha).
- Mortas e abandonadas não entram em "Todos" (grupo recolhido "Fora de jogo").

**Estados:** 3 `p-skeleton`; sem jogo "Escolha um jogo."; sem personagens "Nenhum personagem ainda. Os jogadores entram pela lista de jogos e criam as fichas deles."; resumo de um falhou: a linha mostra "Não carregou" + "Tentar de novo" sem derrubar as outras; sem rede, ações avisam e nada some.
**Toques:** XP ao grupo: **2** mais a digitação (hoje ≈ 35). Dano: **2**. Aprovar: **1**.

### 5.3 Aceite

1. Dar 500 XP a 4 personagens sem sair da tela.
2. Falha no terceiro não repete os dois primeiros.
3. Dano aplicado pelo Mestre e pendente do jogador se somam.
4. Aprovar e recusar visíveis em 390 sem rolar para o lado.
5. 12 personagens com nomes longos: sem rolagem lateral, botão de XP sempre visível.

---

## 6. Mestre: detalhe do jogo e participantes

```
← Klayrah                                  ⋮
3 jogadores · 1 pedido
[ Configurar ]                 (ação principal)
⚠ 2 itens impedem criar fichas          [ver]
PEDIDOS
Ana · 24/12             [Aprovar] [Recusar]
[ Participantes | Fichas | Sobre ]
[Situação: Aprovados ⌄]
Bruno                       [Aprovado]     ⋮
```

| Parte | Componente |
|---|---|
| Cabeçalho | `app-page-header` com o nome (quebra em 2 linhas); `⋮`: "Usar como atual" (some se já é), "Editar", "Duplicar jogo" (FE-17), separador, "Excluir" |
| Pedidos | fora das abas, só quando houver |
| Abas | `p-tabs` com `?aba=`; abre em Participantes |
| Filtro | `p-select` no celular, `p-selectbutton` de 768 px para cima |
| Participante | linha com nome, `p-tag` e `p-menu`: aprovado → "Banir", "Remover"; banido → "Desbanir"; recusado → "Aprovar", se a API aceitar; o Mestre não aparece na lista de jogadores |
| Confirmações | "Recusar o pedido de Ana?", "Banir Bruno? Ele não poderá pedir de novo até ser desbanido.", "Remover Bruno do jogo? Ele pode pedir para entrar de novo." |
| Jogo novo | bloco "Próximos passos" até haver jogador aprovado: 1 conferir a configuração · 2 avisar os jogadores para pedirem entrada em "Jogos" · 3 aprovar |
| Fichas | linhas (nome, jogador, nível) que abrem a ficha |

**Estados:** carregando; "Ninguém pediu para entrar ainda. Peça aos jogadores para abrirem Jogos e tocarem em Pedir para entrar."; filtro vazio "Ninguém nesta situação."; erro com "Tentar novamente"; jogo inexistente com "Voltar aos jogos".
**Toques:** aprovar: 1. Banir: 3. Configurar: 1.
**Aceite:** contagem sem o Mestre, com singular; todos os botões com texto ou `aria-label`; nada de `pTooltip` como única explicação.

---

## 7. Mestre: configurar sem cansar

### 7.1 Menu

1440 px: coluna fixa de 18rem; 390 px: `p-drawer` aberto por um botão que mostra o nome da tela atual ("☰ Atributos ⌄").

```
← Voltar ao jogo          Klayrah ⌄
[🔎 Buscar configuração]
⚠ 2 itens impedem criar fichas
REGRAS DO JOGO
BASE            Atributos 7 · Tipos de aptidão 3 · Aptidões 25 · Bônus 9 · Membros 7
PERSONAGEM      Gêneros 3 · Índoles 3 · Presenças 4 · Classes 12 · Raças 0 ⚠
PROGRESSÃO      Níveis 36 · Pontos de vantagem · Categorias · Vantagens 64
SESSÃO          Prospecção · Habilidades
EQUIPAMENTOS    Raridades · Tipos de item · Itens
NPCS            Dificuldades
```

Grupos e ordem são do FE-1 (FLUXO 4.4). Acrescenta-se: busca (acento ignorado), `p-badge` com contagem, `severity="warn"` onde o diagnóstico (BE-6) aponta problema. Sem contagem carregada, nada de "0" falso.

### 7.2 Lista

Já entregue pelo FE-2: tabela no computador, cartões e subir/descer no celular. Regras para as telas:

- No máximo 3 informações por linha além do nome: sigla e **um resumo legível** ("+1 Força · 2 classes", "custo 4 por nível", "XP 3.000 · 3 atributos"). Descrição não vira coluna.
- Referência excluída aparece como "(excluído)"; item incompleto ganha `p-tag severity="warn"` "Sem fórmula".
- Vazio: o que é, para que serve, "Novo X" e, quando depende de outra, o link para ela. Com o padrão disponível (BE-8): "Completar com o padrão".

### 7.3 Formulário

```
Nova raça                                    ✕
Nome *            [ Elfo______________ ]
Descrição         [___________________]
▸ Bônus em atributos (0)
▸ Classes permitidas (0): todas
▸ Pontos por nível (0)
▸ Mais opções            (ordem de exibição)
[Cancelar]      [Salvar e criar outro] [Salvar]
```

- Só o que é decisão do Mestre fica aberto; o resto já vem sugerido (FE-17) e recolhido em `p-fieldset`.
- Cada seção recolhida diz o efeito de estar vazia.
- "Salvar e criar outro" só no "Novo": grava, limpa, avança ordem e sigla sugeridas, foco no nome.
- No celular, os três botões em coluna: Salvar, Salvar e criar outro, Cancelar.
- Número de atributo por item (bônus de raça, dificuldade): `grid` `col-6 md:col-4`; com mais de 10, campo "Buscar atributo"; só as linhas preenchidas quando a lista é de "adicionar".

### 7.4 Fórmulas

```
Fórmula do ímpeto
[ total / 10___________________________ ]
Inserir: [Total] [Nível] [FOR Força] [AGI Agilidade] …     (botões de 44 px)
Funções: [min( , )] [max( , )] [floor( )]
Exemplo
  total  [−][ 10 ][+]
  → Com total 10, o ímpeto é 1.
✓ Fórmula válida
▸ Como escrever fórmulas
    + − * / e parênteses. Ex.: total / 3 · min(total / 20, 3) · nivel * 2
```

| Regra | Como |
|---|---|
| Variáveis | `p-button size="small" severity="secondary"` com sigla **e nome**; só as que aquele cálculo recebe (ímpeto: total e nível; bônus: siglas dos atributos; custo: custo_base e nivel_vantagem; efeito: nível da vantagem, nível e siglas) |
| Funções | só as que o back avalia (conferir BE-4 antes de listar) |
| Exemplo | frase pronta, só com as variáveis usadas na fórmula; valor inicial: total 10, atributo 10, nível 1 |
| Custo de vantagem | além da frase, tabela "Nível 1: 2 pts · 2: 4 · 3: 6" até o nível máximo (no máximo 10 linhas), respeitando o modo de custo (BE-6) |
| Erro | em português, embaixo do campo: "Falta um número depois do +.", "A sigla XYZ não existe neste jogo.", "Divide por zero." Salvar desabilitado só enquanto a fórmula é inválida, com o motivo escrito |
| Vazio | dizer o efeito: "Sem fórmula, este bônus vale 0." |
| Teclado | `autocapitalize="off"`, `autocorrect="off"`, `spellcheck="false"`, `inputmode="text"` |

### 7.5 Avisos do que falta

`app-avisos-jogo` (FE-15) no detalhe do jogo, no painel e no topo da configuração: uma linha recolhida ("2 impedem criar fichas · 3 avisos"), expandindo em linhas com texto simples e **"Resolver"**. Sem aviso: "Jogo pronto para receber fichas."

### 7.6 Tela "Regras do jogo"

Conteúdo do FE-15, item 1, em uma coluna, com mais dois `p-toggleswitch`, ambos ligados (D-N1):

- **"Usar dano por membro do corpo"**. Desligado: "Só existe a vida total. Os membros cadastrados ficam guardados." Somem os membros da sessão, da ficha e do menu de configuração, e a opção abaixo.
- **"Dano em um membro também tira da vida total"**. Exemplo: "5 de dano no braço tiram 5 do braço e 5 da vida." Desligado: "O dano fica só no braço."

### 7.7 Estados e aceite

Todas as telas: carregando com `p-skeleton`; vazio com caminho; erro com "Tentar novamente"; troca de jogo recarrega e fecha diálogos.
**Toques:** abrir outra configuração: 1 (computador), 2 (celular). Criar um gênero: 3 mais o nome; cinco em seguida: sem reabrir o diálogo.
**Aceite:** 1. Jogo com 3 e com 30 atributos: formulário e fórmula sem rolagem lateral, rodapé visível. 2. Fórmula do ímpeto mostra a frase com o resultado e muda ao mudar o exemplo. 3. Raça sem classe permitida diz "todas". 4. Menu marca a configuração que bloqueia e "Resolver" leva até ela. 5. Claro e escuro.

---

## 8. Pacotes e ordem

FE-4, FE-6 e FE-7 ficaram grandes e foram divididos. Um dono por arquivo:

| Pacote | Arquivos | Parte |
|---|---|---|
| [FE-4A](../pacotes/FE-4A.md) casca da ficha | `JD/ficha-detail.component.ts`, `ficha-header/**` | 1 |
| [FE-4B](../pacotes/FE-4B.md) aba Ficha | `ficha-resumo-tab`, `ficha-atributos-tab`, `ficha-aptidoes-tab` | 1.4 |
| [FE-4C](../pacotes/FE-4C.md) vantagens e subir de nível | `ficha-vantagens-tab`, `level-up-dialog/**` | 3.1, TELAS 3 |
| [FE-6A](../pacotes/FE-6A.md) sessão | `ficha-sessao-tab/**` (inclui a fila) | 2 |
| [FE-6B](../pacotes/FE-6B.md) prospecção | `prospeccao/**`, `prospeccao.api.service.ts` | 3.3 |
| [FE-7A](../pacotes/FE-7A.md) mochila | `ficha-equipamentos-tab/**`, `ficha-equipamentos.store.ts`, `ficha-item.service.ts` | 3.2 |
| [FE-7B](../pacotes/FE-7B.md) diário | `ficha-anotacoes-tab`, `anotacao-card`, `ficha-galeria-tab`, `imagem-card`, `markdown.pipe.ts` | 3.4, TELAS 2 |

Telas 4 a 7 (seção Desenho acrescentada em cada pacote):

| Pacote | O quê | Parte |
|---|---|---|
| [FE-8](../pacotes/FE-8.md) | jogos e lista de fichas | 4.2, 4.3 |
| [FE-18](../pacotes/FE-18.md) | perfil | 4.4 |
| [FE-14](../pacotes/FE-14.md) | painel da sessão (depois do FE-6A) | 5 |
| [FE-13](../pacotes/FE-13.md) | detalhe do jogo | 6 |
| [FE-12B](../pacotes/FE-12B.md) | editor de fórmulas (sai do FE-12; antes de FE-12 e FE-9) | 7.4 |
| [FE-9](../pacotes/FE-9.md), [FE-12](../pacotes/FE-12.md) | listas e formulários | 7.2, 7.3 |
| [FE-15](../pacotes/FE-15.md) | home sem jogo, menu, avisos, regras | 4.1, 7.1, 7.5, 7.6 |
| [FE-17](../pacotes/FE-17.md) | valores sugeridos e "Salvar e criar outro" | 7.3 |

Ordem: FE-3 → (FE-4B, FE-6A, FE-6B, FE-7A, FE-7B em paralelo; FE-4C depois de FE-5B) → **FE-4A por último**, porque monta as abas e liga as saídas. FE-6A e FE-7 podem ir antes de tudo se FE-3 já estiver dentro.

---

## 9. Decisões

Tomadas (reversíveis):

| ID | Decisão |
|---|---|
| N-01 | 5 abas; no celular a barra fica embaixo |
| N-02 | Sessão salva sozinha, por variação, lendo o servidor antes de gravar |
| N-03 | "Desfazer" vale só para vida, essência e membros, neste aparelho |
| N-04 | Dado de prospecção não é usado sem rede |
| N-05 | Botões de sessão: −5, −1, +1, +5 e "Outro…" |
| N-06 | Sem rolador de dados: "dados" são os de prospecção; rolar é na mesa |

| N-07 | XP para o grupo vai um personagem por vez, sem repetir quem já recebeu |
| N-08 | Recusar, banir e remover pedem confirmação; aprovar não |
| N-09 | "Salvar e criar outro" nos cadastros de configuração |

Respondida (24/12):

| ID | Pergunta | Decisão |
|---|---|---|
| D-N1 | Dano em um membro também tira da vida total? | Sim. Membro com dano igual ou maior que a vida dele fica perdido. O Mestre pode desligar o desconto ou o dano por membro inteiro |

Sugestões, fora dos pacotes: aplicar dano a vários personagens de uma vez; manter a tela acesa na sessão (Wake Lock).

Atualização da 2.3 (24/12): a leitura antes de gravar e a pergunta de conflito foram substituídas por ações aplicadas no servidor. Vale o BE-10 e a seção nova do FE-6A.
