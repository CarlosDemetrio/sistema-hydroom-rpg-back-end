# TELAS-2 · Ficha e sessão no celular, listas do jogador, painel e configuração do Mestre

Analista - Nanquim · 2026-12-24 · só leitura de código, prints, API e PrimeNG instalado. Nada executado.

Valem as **regras visuais (parte 0)** e o **modelo de diálogo e formulário (parte 5)** da [TELAS.md](TELAS.md): só tokens do tema, linhas de 56 px com borda inferior, alvo de 44 px, campo de 16 px, nada de `#hex`, sem Tailwind, textos com "você" e acento. Onde este desenho divergir da FLUXO-UX, da MOBILE ou do texto antigo de um pacote, vale este.
`JD/` = `features/jogador/pages/ficha-detail/`.

Partes: [1. Ficha aberta](#1-ficha-aberta-e-navegação) · [2. Modo sessão](#2-modo-sessão) · [3. Vantagens, mochila, dados e imagens](#3-vantagens-mochila-dados-e-imagens) · [8. Pacotes](#8-pacotes-e-ordem) · [9. Decisões](#9-decisões) (as partes 4 a 7 entram na segunda entrega)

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
│ 14 / 18                     [Outro…] │  número de 2.5rem
│ ▓▓▓▓▓▓▓▓▓▓▓▓▓▓░░░░                   │
│ [ −5 ]  [ −1 ]   [ +1 ]  [ +5 ]      │  4 botões de 52 px de altura
└──────────────────────────────────────┘
┌ ESSÊNCIA ────────────────────────────┐
│ 3 / 4                       [Outro…] │
│ [ −5 ]  [ −1 ]   [ +1 ]  [ +5 ]      │
└──────────────────────────────────────┘
 ✓ Salvo às 21:14        [↶ Desfazer −5 vida]     preso acima das abas
MEMBROS DO CORPO
 Cabeça            12 / 12            ›
 Braço direito      4 / 9  · dano 5   ›
DADOS DE PROSPECÇÃO                                (parte 3.3)
▸ Números de combate   BBA +6 · Defesa +2 · ímpeto por atributo
[Restaurar tudo]  (só Mestre)
```

1440 px: `col-12 lg:col-6` para vida/essência à esquerda e membros + dados à direita.

| Parte | Componente |
|---|---|
| Número e barra | texto grande + `p-progressbar [showValue]="false"` |
| −5 −1 +1 +5 | `p-button severity="secondary"` em `grid` de `col-3`; `touch-action: manipulation` (sem zoom por toque duplo); `aria-label="Perder 5 de vida"` |
| Outro… | `p-dialog` (modelo P): `p-inputnumber inputmode="numeric" [min]="1"`, dois botões no `#footer`: "Dano" / "Cura" (essência: "Gastar" / "Recuperar") |
| Membro | linha inteira tocável; abre `p-drawer position="bottom"` com nome, "4 / 9" e **[+1 dano] [+5 dano] [−1 dano] [−5 dano]** e "Curar o membro" (zera o dano dele) |
| Barra de salvamento | linha presa acima das abas, `aria-live="polite"`, com "Desfazer" à direita |
| Restaurar tudo | só Mestre, `p-confirmDialog`: "Restaurar vida, essência e membros de Aria ao máximo?" |

- Membros vêm de `estado-combate` (nome, vida, dano, restante), não do `ConfigStore` (resolve J06 e QA-65).
- Dano em membro **não** mexe na vida total: é como a API faz hoje (decisão pendente D-N1).
- Limites iguais aos de hoje: vida e essência entre 0 e o total; dano de membro a partir de 0. Em 0 de vida aparece `p-tag severity="danger"` "Sem vida"; nada muda de status sozinho.
- "Salvar estado" deixa de existir (pedido do dono: salvar sozinho).

### 2.3 Salvar sozinho, sem conexão e sem somar duas vezes

Cada toque é uma **variação** (vida −5, essência −1, membro 3 +5), aplicada na tela na hora e guardada numa fila em `localStorage` (`sessao:<fichaId>`). Toda a fila fica num serviço próprio (`fila-sessao.service.ts`).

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

**Desfazer:** pilha das últimas 20 ações deste aparelho; o botão diz o que volta ("Desfazer −5 vida") e aplica a variação inversa (a efetiva: 10 de dano com 4 de vida desfaz 4). Vale para vida, essência e membros. **Não** vale para dado de prospecção nem "Restaurar tudo", que pedem confirmação antes.

Ler o servidor: ao abrir, a cada 30 s com a tela visível, ao voltar para o app e ao voltar a rede (MB-40 a 42). O ciclo lê `estado-combate` (vida, essência e membros). Depois de gravar ou de ler valor novo, emitir `estadoAlterado` para o cabeçalho.

### 2.4 Estados

| Estado | O que aparece |
|---|---|
| Carregando | dois blocos `p-skeleton` e três linhas |
| Erro ao carregar sem nada guardado | "Não foi possível carregar vida e essência." + "Tentar novamente". Nunca mostrar 0 |
| Abriu sem rede com fila guardada | mostra os últimos valores conhecidos, com "Última leitura às 21:02" |
| Total 0 (jogo sem o atributo de vida) | "A vida deste jogo está em 0. Avise o Mestre." Mestre: link "Ajustar regras do jogo" (`/mestre/config/regras`, FE-15) |
| Jogo sem membros | a seção não aparece para o jogador; Mestre: "Este jogo não tem membros do corpo." + "Cadastrar" |
| Só leitura (NPC alheio, morta) | números sem botões |

**Toques:** dano de 1 ou 5: **1**. Dano de 12: "Outro…" → digitar → "Dano" = **2 + digitação**. Dano em membro: **2**. Desfazer: **1**. Salvar: **0**.

### 2.5 Aceite

1. Em 390x844 vida e essência, com os oito botões, aparecem sem rolar.
2. Dez toques em −1 em 2 s geram um `PUT`, e o valor cai 10.
3. Com o Mestre baixando a vida de 18 para 12 e o jogador com −5 pendente, o resultado é 7.
4. `PUT` com resposta perdida e nova tentativa: o dano é aplicado uma única vez.
5. Em modo avião, três toques mostram "3 mudanças guardadas"; recarregar mantém; ao voltar a rede, grava.
6. "Desfazer" volta exatamente o último toque, inclusive depois de gravado.
7. Membros aparecem com nome e restante; dano em um membro não altera a vida total.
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

Para o dono (muda regra do jogo):

| ID | Pergunta | Como está desenhado |
|---|---|---|
| D-N1 | Dano em um membro também tira da vida total? | Não, como a API faz hoje |
