# TELAS · Desenho das telas a refazer

Analista - Croqui · 2026-12-24 · só leitura de código, prints e do PrimeNG instalado. Nada executado.

Atende QA-48, 56, 60, 61, 86, 38, 39, 97 a 100 e o modo claro. Onde este desenho e a FLUXO-UX ou a MOBILE divergirem, vale este (é mais detalhado); a única mudança de estrutura é o wizard passar de 6 para 5 passos.
`JD/` = `features/jogador/pages/ficha-detail/`; `WZ/` = `features/jogador/pages/ficha-form/`.

Partes: [0. Regras visuais](#0-regras-visuais) · [1. Criação de personagem](#1-criação-de-personagem) · [2. Anotação](#2-anotação) · [3. Subir de nível](#3-subir-de-nível) · [4. Criação de NPC](#4-criação-de-npc) · [5. Modelo de diálogo e formulário](#5-modelo-único-de-diálogo-e-formulário) · [6. Pacotes](#6-pacotes-e-dependências) · [7. Decisões pendentes](#7-decisões-pendentes)

---

## 0. Regras visuais

- **Identidade mantida:** o preset atual (azul no claro, âmbar no escuro). Nenhuma cor, fonte ou dependência nova.
- **Só tokens do tema.** Fundo `var(--p-content-background)`, borda `var(--p-content-border-color)`, texto `var(--p-text-color)`, texto de apoio `var(--p-text-muted-color)`, destaque `var(--p-primary-color)`. Proibido `#hex`, `surface-100`, `border-200`, `text-green-500`, `text-red-400` e `yellow-50` (QA-97, QA-95, QA-16). Estado de saldo, erro e ganho usa `p-tag` e `p-message` com `severity`, e sempre com texto ou ícone junto da cor.
- **Listas longas são linhas, não cartões com moldura:** linha de no mínimo 56 px, separada por `border-bottom-1` na cor do tema. É o que faz 30 atributos caberem.
- **Nomes longos** quebram em até 2 linhas (`line-height-2`, `overflow-wrap: anywhere`); nunca empurram os controles (nome em `flex-1 min-w-0`, controle em `flex-shrink-0`).
- **Alvos de 44 px**, campo com 16 px (FE-18), uma coluna abaixo de 768 px, nenhuma rolagem lateral.
- **Texto:** "você", verbo no botão, acentuação completa, singular e plural corretos ("1 ponto", "2 pontos"). Nunca nome de enum.

---

## 1. Criação de personagem

### 1.1 Objetivo

Do nome ao personagem pronto, no celular, sabendo a cada toque quanto sobra e o que mudou. Vale para personagem e NPC.

### 1.2 Passos: de 6 para 5

| # | Passo | Rótulo curto | O que é |
|---|---|---|---|
| 1 | Quem é | Quem é | nome, raça, classe, gênero, índole, presença e a descrição (opcional, recolhida) |
| 2 | Atributos | Atributos | |
| 3 | Aptidões | Aptidões | |
| 4 | Vantagens | Vantagens | |
| 5 | Revisão | Revisão | |

O passo "Descrição" (um campo opcional sozinho numa tela) entra no passo 1. Rascunho completo reabre no passo 2.

**Título:** "Criar personagem", "Editar personagem" (ficha que não é rascunho), "Criar NPC" (NPC em rascunho), "Editar NPC". Vem de `ficha.isNpc` e `ficha.status`, não só da rota.

### 1.3 Casca (vale nos 5 passos)

390 px:

```
┌──────────────────────────────────────┐
│ Criar personagem                     │
│ Klayrah                  Sair ⎋      │  "Sair e continuar depois"
│ ①─②─❸─④─⑤   Passo 3 de 5: Atributos  │
├──────────────────────────────────────┤  ← daqui para baixo fica preso no topo
│ Restam 6 de 10 pontos      [Zerar]   │
│ ▓▓▓▓▓▓▓▓░░░░░░░░░░░░                 │
│ Vida 16 ▲2 · Essência 4 ▲1 · Ameaça 2│  [ver tudo ⌄]
├──────────────────────────────────────┤
│        (conteúdo do passo)           │
├──────────────────────────────────────┤  ← preso embaixo
│ ✓ Rascunho salvo                     │
│ [← Voltar]        [Salvar e avançar →]│
└──────────────────────────────────────┘
```

1440 px: coluna de conteúdo (`col-12 lg:col-8`) e resumo ao vivo preso à direita (`col-12 lg:col-4`, `sticky`), tudo em `max-width: 75rem` centralizado.

```
┌ Criar personagem · Klayrah ──────────────────────── [Sair e continuar depois] ┐
│  ① Quem é ── ② Atributos ── ③ Aptidões ── ④ Vantagens ── ⑤ Revisão           │
│ ┌ Restam 6 de 10 pontos  ▓▓▓▓░░  [Distribuir o resto] [Zerar] ┐ ┌ Resumo ──┐ │
│ │ conteúdo do passo (2 colunas de linhas)                     │ │ Aria     │ │
│ │                                                             │ │ Humano · │ │
│ │                                                             │ │ Guerreiro│ │
│ └─────────────────────────────────────────────────────────────┘ │ Vida  16 │ │
│                                                                 │  (+2)    │ │
│                                                                 │ Essência │ │
│                                                                 │ Bônus …  │ │
│                                                                 └──────────┘ │
│ ✓ Rascunho salvo                              [← Voltar] [Salvar e avançar →]│
└──────────────────────────────────────────────────────────────────────────────┘
```

| Parte | Componente |
|---|---|
| Passos | `p-stepper [value]="passo()" [linear]="false"` com `p-step-list` e `p-step [value]`; `[disabled]` só nos passos ainda não liberados. Feito = número trocado por ✓ e clicável. Abaixo de 768 px, rótulos escondidos e a linha "Passo N de 5: Nome" embaixo |
| Sair | `p-button [text]="true"` "Sair e continuar depois" (grava o passo atual e volta à lista) |
| Barra de saldo | componente novo `app-barra-saldo` (`sticky top-0`): texto, `p-progressbar [showValue]="false"`, linha de vida, essência e ameaça |
| "ver tudo" e coluna de resumo | componente novo `app-resumo-ao-vivo`. No celular abre em `p-drawer position="bottom"`; no computador é a coluna fixa |
| Rodapé | `app-wizard-rodape`, `sticky bottom-0`, `padding-bottom: max(.75rem, env(safe-area-inset-bottom))`; aviso de salvamento em linha própria, com `aria-live="polite"` |
| Carregando | `p-skeleton` com a forma do passo (não um spinner no meio) |

**O que muda, na hora.** `FichasApiService.previewFicha(fichaId, { atributoBase, aptidaoBase })` (`POST /fichas/{id}/preview`, já existe e não grava), com `debounceTime(400)` e `switchMap`. A resposta traz vida, essência, ameaça, bônus, total e ímpeto de cada atributo, já com raça, classe, vantagens e itens. As chaves do corpo são `FichaAtributo.id` e `FichaAptidao.id` (o wizard hoje só guarda o `configId`: guardar os dois). A seta ▲/▼ compara com o último valor salvo. Se o preview falhar, a linha mostra "Não deu para calcular agora" e nada mais trava.

**Salvar.** Continua igual ao de hoje (grava ao avançar e ao voltar). Acrescenta: clicar num passo, "Sair" e fechar o passo pelo menu também gravam o passo atual. Erro ao gravar: fica no passo, `p-message severity="error"` acima do rodapé com "Tentar novamente".

**Sucesso.** "Concluir" abre `/jogador/fichas/{id}` (ou `/mestre/fichas/{id}` para NPC e Mestre) com o toast "Aria: ficha concluída."

### 1.4 Passo 1 · Quem é

390 px, tudo em uma coluna; 1440 px, `grid` com `md:col-6`.

```
Nome do personagem *
[ Aria_______________________________ ]
Raça *
[ Humano                           ⌄ ]
  Humano dá: +1 Força · 2 pontos de vantagem no nível 1
Classe *
[ Guerreiro                        ⌄ ]
  Guerreiro dá: +2 B.B.A por nível · +1 Atletismo · começa com Ambidestria
Gênero *        [ Feminino ⌄ ]
Índole *        [ Bom      ⌄ ]
Presença *      [ Bom      ⌄ ]
▸ Descrição e história (opcional)
```

| Parte | Componente |
|---|---|
| Nome | `input pInputText`, `autocapitalize="words"`, `maxlength="100"`, foco automático só de 768 px para cima |
| Selects | `p-select [fluid]="true"`, `[filter]="true"` quando houver mais de 8 itens, `emptyFilterMessage="Nada encontrado"` |
| "X dá:" | componente novo `app-efeitos-escolha`, `p-tag severity="secondary"` por efeito, lido da configuração já carregada (`raca.bonusAtributos`, `raca.classesPermitidas`, `classe.bonusConfig`, `classe.aptidaoBonus`, `classe.pontosConfig` até o nível da ficha, `vantagensPreDefinidas`). Sem efeito: "Guerreiro não altera valores." |
| NPC (só Mestre) | `p-toggleswitch` "Este personagem é um NPC", como hoje |
| Descrição | `p-fieldset [toggleable]="true" [collapsed]="true"` com `textarea pTextarea [autoResize]="true" maxlength="2000"` e contador. Abre sozinho se já houver texto. Apagar tudo envia `''` (DP-3) |

**Valores padrão (só em ficha nova, campo ainda não tocado):** o primeiro item por `ordemExibicao` em raça, classe (primeira permitida pela raça), gênero, índole e presença. Trocar de raça mantém a classe se ela for permitida; senão, escolhe a primeira permitida e avisa: "Guerreiro não é permitido para Elfo. Mudamos para Arqueiro." Rascunho e edição mostram o que está gravado, sem preencher nada.

**Estados**

| Estado | O que aparece |
|---|---|
| Carregando | 6 `p-skeleton` de campo |
| Falta configuração | `p-message severity="warn"` no topo: "Este jogo ainda não tem: raças e índoles. Sem isso não dá para criar um personagem." Mestre: um `p-button [link]` por item ("Cadastrar raças"). Jogador: "Avise o Mestre." Avançar desabilitado, com o motivo em texto acima do rodapé |
| Raça sem classe permitida | usa todas, como hoje, sem aviso |
| Referência excluída | o select vem vazio com "A raça anterior (Anão) foi excluída pelo Mestre. Escolha outra." (DP-4, QA-75) |
| Erro ao carregar | `p-message severity="error"` "Não foi possível carregar as opções do jogo." + "Tentar novamente". Nunca select vazio |
| Campo faltando | ao tocar em avançar: erro embaixo do campo, rolagem até o primeiro |

O botão de avançar **não fica desabilitado por campo faltando**: ele mostra o erro. Só fica desabilitado enquanto salva ou quando falta configuração.

### 1.5 Passo 2 · Atributos

390 px (linha):

```
Força (FOR)                 [−] [ 3 ] [+]
Raça +1 · total 4 · ímpeto 2,0
──────────────────────────────────────────
Capacidade de Concentração Arcana (CCA)
                            [−] [ 0 ] [+]
total 0
```

1440 px: duas colunas de linhas (`col-12 xl:col-6`), ordem de exibição preenchida linha a linha.

| Parte | Componente |
|---|---|
| Lista | componente novo `app-distribuidor-pontos` (o mesmo nos passos 2 e 3 e no subir de nível) |
| Controle | `p-inputnumber [showButtons]="true" buttonLayout="horizontal" [min]="0" [max]="maximoDaLinha" inputStyleClass="w-3rem text-center"`. Digitar o número é o caminho para muitos pontos. `highlightOnFocus` via `(onFocus)` selecionando o texto |
| Máximo da linha | `min(base atual + restantes, teto − nível)`. Digitar acima ajusta para o máximo e mostra "Máximo aqui: 10" embaixo da linha |
| Atalhos | menu "Distribuir" (`p-menu [popup]="true"`): "Dividir o que sobra por igual" (um a um, na ordem de exibição, respeitando o teto) e "Zerar". No computador, dois botões na barra |
| Segurar o `+` | o `p-inputnumber` já repete sozinho |
| Busca | `p-iconfield` + `input pInputText` "Buscar atributo", só com mais de 10 |
| Detalhe | texto pequeno: "Raça +1", "Outros +5" (não "bônus de raça" para tudo, QA-54), total e ímpeto do preview |

Barra: "Restam 6 de 10 pontos" · "Todos os 10 pontos usados" · "Sem pontos para distribuir". Ao lado: "Limite por atributo: 10". Nunca "4 / 0": o total é `disponíveis (resumo) + já gasto na ficha` (QA-49).

**Estados**

| Estado | O que aparece |
|---|---|
| Jogo sem atributos | "Este jogo ainda não tem atributos. Pode avançar; o Mestre cadastra depois." Mestre: "Cadastrar atributos". Barra de saldo some |
| Sem níveis | "Este jogo ainda não tem níveis configurados, por isso não há pontos de nível para distribuir." Sem teto e sem "/ 20" |
| Sem pontos | controles só diminuem; texto "Você não tem pontos para distribuir agora." |
| Teto em todos e sobra ponto | "Todos chegaram ao limite (10). Os 3 pontos que sobram ficam guardados." |
| NPC | saldo vira informação: "Gastos: 80 (sugerido para o nível 1: 10)". Sem teto e sem travar (decisão do BE-2) |
| Erro ao carregar | `p-message` com "Tentar novamente" |

Avançar nunca trava por ponto sobrando.

### 1.6 Passo 3 · Aptidões

Mesmo distribuidor, agrupado por tipo.

```
[ 🔎 Buscar aptidão ]  [Só com pontos ◯]
▾ Físicas (14)                       usados 2
  Atletismo                   [−][ 2 ][+]
  Classe +1 · total 3
  Acrobacia                   [−][ 0 ][+]
▸ Mentais (10)                       usados 0
```

| Parte | Componente |
|---|---|
| Grupos | `p-accordion [multiple]="true"`, primeiro aberto; cabeçalho com quantidade e `p-badge` de pontos usados no grupo |
| Filtro | busca (acento e maiúscula ignorados; abre os grupos com resultado) e `p-toggleswitch` "Só com pontos" |
| 1440 px | duas colunas de linhas dentro de cada grupo |

**Estados:** sem aptidões: "Este jogo ainda não tem aptidões. Pode avançar." + atalho do Mestre. Busca sem resultado: "Nenhuma aptidão com esse nome." + "Limpar busca". Tipo excluído: grupo "Sem tipo".

### 1.7 Passo 4 · Vantagens

390 px:

```
Restam 6 pontos de vantagem            (preso no topo)
[ Posso comprar (12) | Ainda não (41) | Minhas (2) ]
[ 🔎 Buscar ]  [ Categoria: todas ⌄ ]

TREINAMENTO FÍSICO
Treinamento em Combate Ofensivo      4 pts
+1 B.B.A e 1 dado de dano por nível
[Detalhes]                       [Comprar]

(aba "Ainda não")
Ataque Poderoso                      8 pts
🔒 Faltam 2 pontos · Requer Força 5 (você tem 3)
```

1440 px: `grid` com `md:col-6 xl:col-4`.

| Parte | Componente |
|---|---|
| Separação | `p-selectbutton [options]` com contagem, `[allowEmpty]="false"`, `[fluid]="true"` |
| Item | bloco com `border-1` do tema: nome, custo, 2 linhas de descrição, motivos em **texto** (nunca tooltip), "Detalhes" e "Comprar" |
| Detalhes | `p-dialog` (modelo M): descrição inteira, custo, nível máximo, o que dá, pré-requisitos com ✓ ou ✗. "Comprar" no rodapé |
| Comprar | `p-confirmDialog`: "Comprar Combate Ofensivo por 4 pontos? Restam 2 depois. Só o Mestre pode desfazer." Botões "Comprar" e "Agora não" |
| Minhas | nome, nível atual/máximo, pontos gastos, origem ("da classe", "da raça", "comprada"); "Subir de nível (mais 2 pts)" quando couber |
| Muitas | categoria vira cabeçalho; renderizar 30 e "Mostrar mais" (sem dependência) |

**Como saber o que dá para comprar.** Fórmula de custo e pré-requisito são configuráveis, e o front não avalia fórmula. Pedido ao back (item novo, ver 6.2): `GET /api/v1/fichas/{id}/vantagens/disponiveis` → `[{ vantagemConfigId, custoProximoNivel, podeComprar, motivos: string[] }]`, usando o mesmo código que a compra usa. A tela só mostra o que vier. **Sem esse endpoint** o passo não separa com segurança: hoje o front trata fórmula como 1 ponto (`Number(formula) || 1`), o que está errado. Insólitus não aparece.

**Estados:** jogo sem vantagens ("Este jogo ainda não tem vantagens. Pode avançar.", atalho do Mestre); sem saldo ("Você não tem pontos de vantagem agora. Eles chegam ao subir de nível.", e a aba "Posso comprar" lista só as de custo 0); aba vazia ("Nada para comprar com 1 ponto. Veja em 'Ainda não' o que falta."); comprando (`[loading]` só naquele botão); erro de compra (um toast com a mensagem do back; item continua na lista); erro de carga ("Tentar novamente").

O componente tem entradas `fichaId`, `jogoId`, `saldo` e saída `comprada`: serve ao wizard, à aba da ficha (FX-13) e ao subir de nível.

### 1.8 Passo 5 · Revisão

```
Aria · Humano · Guerreiro
Vida 18 · Essência 5 · Ameaça 2
⚠ Sobram 2 pontos de atributo. Ficam guardados.   [Voltar e usar]

Quem é                                   [Editar]
  Feminino · Bom · Presença boa
Atributos (10 de 10)                     [Editar]
  FOR 4  VIG 3  SAB 2  …(só os maiores que zero)  [ver todos]
Aptidões (5)                             [Editar]
  Atletismo 3 · Furtividade 2
Vantagens (2)                            [Editar]
  Ambidestria (da classe) · Combate Ofensivo nv 1
                                  [← Voltar]  [Concluir personagem ✓]
```

| Parte | Componente |
|---|---|
| Seções | `p-panel` (uma coluna no celular, `md:col-6` no computador), botão "Editar" no `#icons` |
| Valores | `p-tag severity="secondary"` por item com valor; "ver todos" expande |
| Sobras | `p-message severity="warn"` calculada com o que está na tela, não com o saldo do início (QA-49) |
| Concluir | o único botão de criar da tela, no rodapé: "Concluir personagem" / "Concluir NPC" / "Salvar alterações" (ficha já ativa), `[loading]` |

**Erro ao concluir:** `p-message severity="error"` com a lista de campos do 400 e um botão por campo que leva ao passo 1.

### 1.9 Critérios de aceite (390x844 primeiro, depois 360x800 e 1440, claro e escuro)

1. Em nenhum passo `document.documentElement.scrollWidth > clientWidth`; os 5 passos aparecem sem cortar.
2. Com 30 atributos, o saldo e o botão de avançar continuam visíveis depois de rolar até o último.
3. Digitar 25 num campo com 40 pontos livres e teto 50 grava 25 de uma vez; digitar 90 vira 40 e mostra o máximo.
4. "Dividir o que sobra por igual" com 10 pontos e 7 atributos zerados: 2, 2, 2, 1, 1, 1, 1.
5. Subir VIG atualiza vida e essência em até 1 s, sem gravar (recarregar mostra o valor antigo até avançar).
6. Trocar de raça mostra o que a nova raça dá antes de avançar.
7. Ficha nova abre o passo 1 com raça, classe, gênero, índole e presença preenchidos; rascunho não é sobrescrito.
8. Jogo sem raças: aparece o aviso; Mestre tem link, jogador lê "Avise o Mestre".
9. "Sair e continuar depois" no passo 3 e reabrir traz os pontos gravados.
10. Vantagem sem saldo ou sem pré-requisito aparece só em "Ainda não", com o motivo escrito.
11. Comprar pede confirmação com custo e saldo.
12. NPC mostra "Criar NPC" no título e não trava por saldo nem teto.
13. Concluir abre a ficha (nunca 404).
14. Nenhum texto sem acento; todo botão com 44 px; bordas visíveis e sem traço preto ou branco duro nos dois temas.

---

## 2. Anotação

### 2.1 Objetivo

Escrever uma nota no celular, durante a sessão, com o título legível e o botão de salvar sempre à mão.

### 2.2 Lista

390 px:

```
[ Pasta: Todas ⌄ ]              [+ Nova anotação]
[ 🔎 Buscar anotação ]
─────────────────────────────────
Dívida com o ferreiro         ⋮
Devo 30 moedas a Bruno antes da…
Você · 12/12  [Só Mestre]
─────────────────────────────────
```

1440 px: pastas em coluna `col-3` (`p-tree`) e cartões em `col-9`, `xl:col-6` cada.

| Parte | Componente |
|---|---|
| Pastas | abaixo de 1024 px `p-select` (subpasta com recuo no rótulo); acima `p-tree`. Sem pastas, o seletor some |
| Cartão | toque abre a leitura; `⋮` = `p-menu [popup]="true"` com "Editar" e "Excluir" (só para quem pode) |
| Selos | `p-tag`: "Do Mestre", "Só Mestre", "Visível ao jogador", "Compartilhada" |
| Excluir | `p-confirmDialog` "Excluir a anotação 'Dívida com o ferreiro'? Não dá para desfazer." (QA-105) |

### 2.3 Editor

390 px, diálogo em tela cheia:

```
┌ Nova anotação                        ✕ ┐
│ Título *                               │
│ [ Dívida com o ferreiro______________ ]│
│ [B] [I] [S] [H] [•] [1.] [❝]           │  barra em uma linha
│ ┌────────────────────────────────────┐ │
│ │ Escreva aqui…                      │ │  ocupa o resto da altura
│ └────────────────────────────────────┘ │
│ Quem vê                                │
│ (Mestre) Tipo: [ Jogador | Mestre ]    │
│ (Mestre) ◯ O jogador da ficha pode ler │
│ ◯ Todos os participantes podem ler     │
├────────────────────────────────────────┤
│ [Cancelar]              [Salvar ✓]     │  preso
└────────────────────────────────────────┘
```

1440 px: modelo G (56rem), mesma ordem; "Quem vê" numa linha só abaixo do editor.

| Parte | Componente |
|---|---|
| Diálogo | modelo da parte 5, `#footer` |
| Título | `input pInputText class="w-full"`, `maxlength="200"` |
| Texto | `p-editor` com `<ng-template #header>` própria: negrito, itálico, tachado, título, listas, citação (só o que o leitor mostra). Altura `40dvh` no celular, `18rem` no computador |
| Tipo | `p-selectbutton`; na edição, texto "Tipo: Mestre (não muda depois de criada)" |
| Visibilidade | `p-toggleswitch` com rótulo ao lado (não `p-togglebutton`, cujo rótulo muda e confunde) |

**Regras**
- Padrões: título vazio, tipo "Jogador" (como hoje, também para o Mestre), os dois compartilhamentos desligados, pasta = a selecionada na lista.
- Criar envia `visivelParaTodos` e `pastaPaiId`: o back aceita e o front hoje não manda, então "Compartilhar" é ignorado na criação.
- "Salvar" não fica desabilitado em silêncio: sem título ou texto, mostra o erro no campo. Texto só com formatação (`<p><br></p>`) conta como vazio.
- Fechar com alteração: "Descartar o que você escreveu?" ("Descartar" / "Continuar escrevendo").
- O formato gravado não muda.

**Estados:** carregando (3 `p-skeleton`); vazio ("Nenhuma anotação ainda. Guarde aqui pistas, dívidas e promessas." + "Escrever a primeira"); pasta vazia ("Nada nesta pasta."); erro de carga ("Tentar novamente"); salvando (`[loading]`); erro ao salvar (diálogo continua aberto com o texto); sem permissão de excluir (opção não aparece).

### 2.4 Aceite

1. Em 390x844 o título ocupa a largura toda e mostra pelo menos 25 caracteres.
2. A barra do editor cabe em uma linha; "Salvar" visível sem rolar.
3. Com o teclado aberto, o campo em uso continua visível.
4. "Todos os participantes" ligado na criação aparece como "Compartilhada" depois de recarregar.
5. Excluir pede confirmação; fechar com texto digitado também.
6. Sem rolagem lateral nem texto cortado, claro e escuro.

---

## 3. Subir de nível

### 3.1 Objetivo

Depois do XP, o jogador gasta os três tipos de ponto sem sair do diálogo, vendo o que ganhou.

### 3.2 Esboço

390 px (tela cheia):

```
┌ Aria chegou ao nível 2               ✕ ┐
│ Vida 16 → 18 · Essência 4 → 4          │
│ ❶ Atributos (3)  ② Aptidões (3)  ③ Vantagens (2)
│ Restam 3 de 3 · limite por atributo 10 │  preso
│ Força (FOR)              [−][ 4 ][+]   │
│ era 4                                  │
│ Agilidade (AGI)          [−][ 0 ][+]   │
│ …                                      │
├────────────────────────────────────────┤
│ [Depois]          [Salvar e avançar →] │  preso
└────────────────────────────────────────┘
```

1440 px: modelo G (56rem), linhas em 2 colunas e uma faixa lateral "O que você ganhou" (pontos, vida, essência, ímpeto que mudou).

| Parte | Componente |
|---|---|
| Passos | `p-stepper` com valores **1, 2, 3** (hoje 0, 1, 2), rótulo com o saldo; passo sem pontos e sem nada a fazer não aparece |
| Listas | `app-distribuidor-pontos` e, no passo 3, o `step-vantagens` (comprar e subir ali mesmo, sem "vá até a aba") |
| Efeito | preview com `atributoBase = base atual + adicionados` (o total é o mesmo que gravar em `nivel`) |
| Botões | no `#footer` do `p-dialog`, mudando com o passo: "Depois" / "Voltar" + "Salvar e avançar" / "Concluir" |
| Valor mostrado | `base + nível + adicionados`; teto compara essa soma (CT-42). Teto vem do `NivelConfig` do nível da ficha, nunca 999 |

Abre com os atributos e aptidões carregados pelo próprio diálogo ou pela ficha (QA-85); enquanto carrega, `p-skeleton` de linhas, botão de avançar desabilitado.

**Estados:** sem pontos em nada ("Nível 2! Nada para distribuir desta vez." + "Fechar"); jogo sem níveis (diálogo não abre); teto em todos; erro ao salvar (fica no passo, valores mantidos, "Tentar novamente"); erro de carga. "Depois" com pontos sobrando: "Os pontos ficam guardados. Você distribui quando quiser." sem pedir confirmação se nada foi alterado; com alteração não salva: "Descartar a distribuição?".

**Textos:** título "{nome} chegou ao nível {n}"; aviso na ficha "Você tem 3 pontos de atributo, 3 de aptidão e 2 de vantagem para gastar." + "Distribuir".

### 3.3 Aceite

1. Em 390x844 com 7 e com 30 atributos, todos são alcançáveis por rolagem vertical e o rodapé não se mexe.
2. O saldo aparece em número e diminui a cada ponto.
3. Passos numerados 1, 2, 3.
4. Teto 10, base 6, nível 3: aceita 1 ponto e trava.
5. Comprar vantagem acontece dentro do diálogo.
6. O botão da ficha abre o diálogo logo na primeira visita, sem passar pela aba Atributos.
7. Claro e escuro sem cor fixa.

---

## 4. Criação de NPC

### 4.1 Objetivo

O Mestre põe um goblin em jogo em poucos toques, com os atributos que escolheu realmente gravados.

### 4.2 Esboço

390 px (tela cheia):

```
┌ Novo NPC                             ✕ ┐
│ Nome *                                 │
│ [ Goblin 3___________________________ ]│
│ Dificuldade                            │
│ [ Médio · foco físico              ⌄ ] │
│ Raça   [ Goblin ⌄ ]                    │
│ Classe [ Ladino ⌄ ]                    │
│ ▾ Atributos   FOR 5 · AGI 5 · VIG 5 …  │
│   Força (FOR)            [−][ 5 ][+]   │
│   mín. 1 · máx. 120                    │
│ ▸ Mais detalhes (gênero, índole,       │
│   presença, descrição, visibilidade)   │
├────────────────────────────────────────┤
│ [Cancelar]            [Criar NPC ✓]    │
└────────────────────────────────────────┘
```

1440 px: modelo G (56rem), duas colunas: à esquerda identificação, à direita atributos em 2 colunas; "Mais detalhes" embaixo.

| Parte | Componente |
|---|---|
| Diálogo | modelo da parte 5 |
| Dificuldade | `p-select [showClear]="true"`; ao escolher, preenche os atributos e mostra "Valores de Médio. Você pode mudar." |
| Atributos | `p-fieldset [toggleable]="true"` com resumo no cabeçalho; aberto quando não há dificuldade. `p-inputnumber` horizontal por atributo, com nome completo, mín. e máx. da configuração |
| Mais detalhes | `p-fieldset` recolhido: três `p-select`, `textarea pTextarea maxlength="2000"`, `p-toggleswitch` "Visível para os jogadores" (o back já aceita `descricao` e `visivelGlobalmente`; o `NpcCreateDto` precisa dos dois campos) |

**Padrões:** nome "NPC {n}" (selecionado ao focar, para digitar por cima); primeiro item por ordem em raça, classe, gênero, índole e presença; atributos no mínimo configurado (ou 0); visibilidade desligada.

**Depois de criar:** `POST` do NPC, `PUT /fichas/{id}/atributos` com todos os valores, abre `/mestre/fichas/{id}` com o toast "Goblin 3 criado.". Se o `PUT` falhar, o NPC já existe: abrir a ficha com aviso "O NPC foi criado, mas os atributos não foram gravados." + "Tentar novamente". Não repetir o `POST`.

**Na ficha do NPC em rascunho:** faixa `p-message` "Rascunho." + "Continuar no assistente" (abre o wizard como "Criar NPC"). Ver D-T1.

**Estados**

| Estado | O que aparece |
|---|---|
| Carregando configurações | `p-skeleton`; "Criar NPC" desabilitado |
| Sem dificuldades | o select não aparece; texto "Nenhuma dificuldade cadastrada." + link "Cadastrar dificuldades" (FE-16). Criar continua possível |
| Sem raça, classe etc. | campo não aparece; uma linha: "Este jogo não tem raças. O NPC será criado sem raça." + link |
| Sem atributos | seção some; "Este jogo ainda não tem atributos." + link |
| Atributo novo que a dificuldade não cobre | fica no mínimo |
| Salvando | `[loading]`, campos desabilitados, não fecha |
| Erro | mensagem do back dentro do diálogo, campos mantidos |

### 4.3 Aceite

1. Dificuldade "Médio", criar: a API devolve os mesmos valores de atributo mostrados na tela (QA-38).
2. Sem tocar em nada além de "Criar NPC", o NPC é criado.
3. 30 atributos em 390x844: rodapé sempre visível, sem rolagem lateral.
4. Sem dificuldades: não há select vazio e há o caminho para cadastrar.
5. Depois de criar, a ficha do NPC está aberta.
6. Nenhum "No results found"; claro e escuro.

---

## 5. Modelo único de diálogo e formulário

Todas as telas com formulário seguem isto.

```html
<p-dialog [(visible)]="aberto" [modal]="true" [draggable]="false" [resizable]="false"
          [closable]="!salvando()" [style]="{ width: '38rem' }" [breakpoints]="{ '768px': '95vw' }"
          [header]="editando() ? 'Editar raça' : 'Nova raça'">
  <form [formGroup]="form" (ngSubmit)="salvar()" id="form-raca" class="flex flex-column gap-3">
    <div class="flex flex-column gap-2">
      <label for="nome">Nome *</label>
      <input pInputText id="nome" formControlName="nome" class="w-full" />
      <app-form-field-error [control]="form.controls.nome" />
    </div>
  </form>
  <ng-template #footer>
    <p-button label="Cancelar" [text]="true" severity="secondary" (onClick)="cancelar()" />
    <p-button label="Salvar" type="submit" [loading]="salvando()" (onClick)="salvar()" />
  </ng-template>
</p-dialog>
```

(Conferir as entradas de `app-form-field-error` antes de usar.)

| Regra | Como |
|---|---|
| Tamanhos | P `30rem` (1 a 4 campos) · M `38rem` (formulário) · G `56rem` (abas, listas, editor) |
| Celular | tela cheia pelo CSS global do FE-18; não sobrescrever com `[style]` |
| Cabeçalho | só o título: "Novo X" ou "Editar X". Sem seta de voltar |
| Rodapé | sempre `#footer`: "Cancelar" à esquerda em texto, ação à direita com o verbo. Uma ação principal |
| Campos | rótulo em cima, campo em largura total; lado a lado só com `grid` + `col-12 md:col-6`; ordem: obrigatórios primeiro |
| Padrões | `form.reset({ ...PADROES })`, nunca `reset()` vazio (QA-15, QA-24). Todo select com um primeiro valor razoável já escolhido; ordem = maior + 1 (FE-17) |
| Obrigatório | `*` no rótulo, explicado uma vez: "* obrigatório" |
| Erro | ao tocar em salvar: `markAllAsTouched`, mensagem no campo, rolar até o primeiro. Erros por campo do 400 entram nos mesmos lugares. Um aviso só |
| Botão | não desabilitar por formulário inválido; só enquanto salva |
| Fechar sujo | confirmar "Descartar as alterações?" |
| Select vazio | `emptyMessage` dizendo o que cadastrar, e link abaixo |
| Seções opcionais | `p-fieldset [toggleable]="true"`, recolhido |
| Listas dentro do diálogo | linhas com "Adicionar" no fim; sem tabela com `min-width` |
| Sucesso | fecha, toast curto com o nome, item novo visível na lista |
| Classes | só PrimeFlex (tabela na MOBILE.md) |

**Aceite de qualquer diálogo:** em 390x844 ocupa a tela, título e rodapé ficam parados, o meio rola; em 1440x900 o rodapé aparece sem rolar; salvar vazio marca os campos; abrir "Novo" duas vezes mostra os mesmos padrões; claro e escuro legíveis.

Fora destas quatro telas, o diálogo de adicionar item (QA-61, QA-99) segue este modelo com MB-50 e MB-51 (FE-7).

---

## 6. Pacotes e dependências

### 6.1 Dividir o FE-5: sim

Um pacote só hoje significa reescrever 894 linhas do wizard, seis passos e dois specs comentados, com dois componentes que o FE-4 também precisa. Proposta, um dono por arquivo:

| Pacote | Arquivos (dono único) | Entrega | Modelo sugerido |
|---|---|---|---|
| **FE-5A · Distribuidor de pontos** | novos `shared/components/distribuidor-pontos/*` e `shared/components/barra-saldo/*`; `WZ/steps/step-atributos/*`, `WZ/steps/step-aptidoes/*` | 1.5, 1.6 | Sonnet |
| **FE-5B · Vantagens** | `WZ/steps/step-vantagens/*` | 1.7, reutilizável | Sonnet |
| **FE-5C · Quem é e revisão** | `WZ/steps/step-identificacao/*`, `WZ/steps/step-revisao/*`, novo `WZ/steps/efeitos-escolha/*` | 1.4, 1.8 | Sonnet |
| **FE-5D · Casca** | `WZ/ficha-wizard.component.ts` e spec, `WZ/ficha-wizard.types.ts`, specs de passo na raiz de `WZ/`, `shared/components/wizard-rodape/*`, novo `shared/components/resumo-ao-vivo/*`, `WZ/steps/step-descricao/*` (removido no fim) | 1.2, 1.3, preview, J01, sair, padrões | Opus ou Sonnet high |

**Ordem:** 5A → (5B e 5C em paralelo) → 5D → FE-4. Cada um compila sozinho: entradas novas nascem opcionais e as antigas só saem no 5D. O FE-4 usa `distribuidor-pontos`, `barra-saldo` e `step-vantagens` sem editá-los.

**Contratos entre eles**

```ts
// app-distribuidor-pontos (burro)
itens = input.required<{ id: number; nome: string; sigla?: string; grupo?: string;
                         valor: number; minimo: number; fixo: number; detalhe?: string }[]>();
restantes = input.required<number>();
teto = input<number | null>(null);            // vale para fixo + valor; null = sem teto
semLimiteDeSaldo = input(false);              // NPC
mudou = output<{ id: number; valor: number }[]>();
// app-barra-saldo: restantes, total, rotulo, vitais?: { nome, antes, depois }[]
// app-step-vantagens: fichaId, jogoId, saldo; comprada = output<void>()
```

### 6.2 Item de back novo (sugestão ao Orquestrador)

`GET /api/v1/fichas/{id}/vantagens/disponiveis` (1.7). Mexe em `FichaVantagemService` e no controller: entrar no **BE-2** se ainda não começou, ou um pacote curto depois dele. Testes: sem saldo, pré-requisito OU do mesmo tipo e E entre tipos, fórmula com `nivel_vantagem`, já comprada, Insólitus fora. Bloqueia o FE-5B; o BE-6 (custo base, modo de custo) passa a valer na tela sem mudar o front.

### 6.3 Arquivos que este desenho toca fora dos pacotes atuais

| O quê | Onde encaixar |
|---|---|
| `visivelParaTodos` e `pastaPaiId` em `CriarAnotacaoDto`; `descricao` e `visivelGlobalmente` em `NpcCreateDto` | FE-3 (dono dos modelos) |
| Faixa "Rascunho · Continuar no assistente" do NPC na ficha | FE-4 |

---

## 7. Decisões pendentes

| ID | Pergunta | Recomendação |
|---|---|---|
| D-T1 | O NPC criado pelo diálogo com os cinco campos deve nascer "Ativo" (chamar `completar`)? Hoje nasce "Rascunho" (QA-40) | Sim. Até o dono decidir, fica como hoje, com "Continuar no assistente" |
| D-T2 | Preencher raça, classe etc. com o primeiro da lista pode levar o jogador a avançar sem escolher. Aceito? (o dono pediu padrão em tudo) | Sim; a revisão mostra tudo antes de concluir |
| D-T3 | Desfazer a compra de vantagem enquanto a ficha é rascunho? Hoje só o Mestre | Manter como está |
