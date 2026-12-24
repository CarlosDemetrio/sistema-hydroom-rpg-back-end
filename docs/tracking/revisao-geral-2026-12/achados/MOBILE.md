# MOBILE · O jogador usa tudo no celular

Analista - Bolso · 2026-12-24 · só leitura de código, prints do QA e do `dist` já existente. Nada de teste, build ou navegador.
Caminhos relativos a `src/app/` do front, salvo indicação. Linhas lidas na branch `fix/revisao-geral` (commit `e57199f`); FE-1 e FE-2 estão em construção e podem deslocar linhas.
`JD/` = `features/jogador/pages/ficha-detail/`; `WZ/` = `features/jogador/pages/ficha-form/`; `CFG/` = `features/mestre/pages/config/`; `MP/` = `features/mestre/pages/`.
Severidade como na FICHA. Largura de referência: 390 px (depois 360 e 1440). Medida marcada com "≈" foi calculada do CSS e vai para a seção "A confirmar em tela".

## 1. Resumo

1. **Causa número um:** o projeto não tem Tailwind. `flex flex-col` não vira coluna, fica em linha; `grid grid-cols-*` não cria colunas; `hidden sm:table-cell` esconde a coluna em qualquer largura (o PrimeFlex instalado não tem nenhuma classe `table-cell`). É o que desmonta a ficha no print `mobile-ficha.png`.
2. **Abrir a ficha carrega as 9 abas de uma vez** e liga o polling, mesmo que o jogador só olhe o Resumo. O polling segue com a tela apagada e morre no primeiro erro de rede.
3. **O que se usa na sessão está longe:** Sessão é a 9ª aba, atrás de um cabeçalho ≈ 350 px, e "Salvar estado" fica no fim da rolagem.
4. **Nada está preparado para o dedo:** fonte base de 14 px (o iOS dá zoom em todo campo), botões ≈ 28 a 35 px, explicações só em tooltip.
5. **Peso inicial está bom** (≈ 690 kB, 116 kB comprimido). O que pesa é a ficha (399 kB num pedaço só, mais editor) e imagem em tamanho original.

### Tradução de classes (vale em todo arquivo tocado, é o J07)

| Hoje (não existe) | PrimeFlex 3.3.1 |
|---|---|
| `flex flex-col` | `flex flex-column` |
| `items-center` / `items-start` / `items-end` | `align-items-center` / `-start` / `-end` |
| `justify-between` / `justify-end` | `justify-content-between` / `-end` |
| `grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4` | `grid` no pai e `col-12 md:col-6 lg:col-4` em cada filho (sem `gap-*`: o `grid` já espaça) |
| `lg:grid lg:grid-cols-3` + `lg:col-span-2` | `grid` + `col-12 lg:col-8` e `col-12 lg:col-4` |
| `hidden sm:table-cell`, `hidden md:table-cell`, `hidden lg:table-cell` | não esconder coluna: no celular a linha vira cartão (abaixo) |
| `truncate` | `white-space-nowrap overflow-hidden text-overflow-ellipsis` |
| `w-56`, `w-20`, `w-16`, `max-h-64`, `min-w-24`, `rounded`, `font-mono` | `w-14rem`, `[inputStyle]="{width:'100%'}"`, `max-h-20rem`, estilo do componente, `border-round`, estilo do componente |

**Tabela vira cartões:** abaixo de 768 px, `@for` com `p-card` (ou `<div class="surface-card border-round p-3">`) com os mesmos dados e os mesmos botões; `p-table` só de 768 px para cima (`hidden md:block` na tabela, `md:hidden` nos cartões, ambas existem no PrimeFlex).

### Regras para todo pacote de front

- Diálogo: botões sempre em `<ng-template #footer>`. Tela cheia no celular vem do CSS global do FE-18, sem mexer em cada `[style]`.
- Toque de 44 px e campo de 16 px vêm do FE-18. Pacote não pode reduzir com `[style]` próprio.
- `pTooltip` não existe no dedo: motivo de botão desabilitado vai em texto visível (`<small>` ou `p-message`).
- Linha com rótulo e controles: `flex flex-column sm:flex-row` ou `flex flex-wrap`.
- Aba que não foi aberta não carrega e não pede dado.

## 2. Achados

### 2.1 Entrada e navegação

| ID | Sev | Arquivo:linha | Efeito para o usuário | Correção (PrimeNG/PrimeFlex) | Dono |
|---|---|---|---|---|---|
| MB-01 | P1 | `pages/login/login.component.html:5,24,64` | No celular, "Entrar com Google" fica abaixo da dobra: antes dele vêm um topo grande e três blocos de propaganda | Topo compacto (`p-3`, título `text-2xl md:text-4xl`), lista `hidden md:flex` depois do botão, `p-button [fluid]="true"` | FE-18 |
| MB-02 | P0 | `shared/layout/header.component.ts` (seletor `hidden xl:flex`, contexto `hidden md:flex`) | No celular não dá para saber nem trocar o jogo | Um `p-select` de contexto visível em todos os tamanhos (FLUXO 4.1) | FE-1 |
| MB-03 | P1 | `shared/layout/main-layout.component.ts:22-30`, `sidebar.component.ts:21` | Menu lateral de 18rem dentro de drawer de 18rem com padding: rola na horizontal; não fecha ao navegar | Tirar a largura fixa da sidebar (`w-full`), fechar o `p-drawer` no `NavigationEnd` | FE-1 |
| MB-04 | P1 | `features/dashboard/jogador-dashboard/jogador-dashboard.component.ts` | "Voltar" inútil e título `text-4xl` tomam a primeira tela | Home como ponto de passagem (FLUXO 4.2) | FE-1 |
| MB-05 | P1 | `app.html:1-2` | Toast no centro cobre o formulário (print `mobile-wizard.png`) | `p-toast position="top-right" [breakpoints]` | FE-1 (item 11) |
| MB-06 | P1 | `CFG/config-layout.component.ts:47-126,170-200` | Cabeçalho da configuração ocupa ≈ 225 px; menu em `100vh` fica atrás da barra do Safari | Cabeçalho numa linha (botão, nome, `p-select`); menu em `p-drawer`; `100dvh` | FE-1 |
| MB-07 | P2 | `pages/profile/profile.component.ts` | 4 usos de classes que não existem | Tradução de classes | FE-18 |

### 2.2 Meus jogos, entrar em jogo, lista de fichas

| ID | Sev | Arquivo:linha | Efeito | Correção | Dono |
|---|---|---|---|---|---|
| MB-10 | P0 | `features/jogador/pages/jogos-disponiveis/jogos-disponiveis.component.ts:57,94` | Cartões de jogo não ocupam a largura e se amontoam lado a lado | `grid` + `col-12 md:col-6 lg:col-4`; botões do cartão com `[fluid]="true"` | FE-8 |
| MB-11 | P2 | mesmo arquivo `:222,239` | Uma chamada `meuStatus` por jogo: em rede móvel os botões aparecem um a um | Aceitável com poucos jogos; com `GET /jogos/publicos` (J58) usar o status que vier na lista, se vier | FE-8 |
| MB-12 | P1 | `features/jogador/pages/fichas-list/fichas-list.component.ts` (tag "Incompleta", ≈ linha 189 do template) | Continuar um rascunho depende de tocar numa etiqueta pequena com explicação só em tooltip | `p-button label="Continuar" [fluid]="true"` no rodapé do cartão | FE-8 |
| MB-13 | P2 | mesmo arquivo (`w-14rem` na busca) | Busca e "Nova Ficha" disputam a linha a 360 px | `flex-wrap`, `p-iconfield` em `w-full sm:w-auto` | FE-8 |
| MB-14 | P1 | `features/jogador/pages/habilidades/jogador-habilidades.component.ts:91,161` | Tabela com `min-width: 44rem` rola na horizontal; diálogo de 40rem sem limite estoura a tela | Cartões no celular (jogador só consulta, D-F4); diálogo do Mestre coberto pelo CSS global | FE-8 |

### 2.3 Wizard

| ID | Sev | Arquivo:linha | Efeito | Correção | Dono |
|---|---|---|---|---|---|
| MB-20 | P0 | `WZ/ficha-wizard.component.ts` (`p-steps`, ≈ linha 97) | Os 6 passos saem da tela; o 6º não aparece (print `mobile-wizard.png`) | `p-stepper [linear]="true"` só com números e o nome do passo atual abaixo | FE-5 |
| MB-21 | P0 | `shared/components/wizard-rodape/wizard-rodape.component.ts:36-113` | "Voltar", "Salvo automaticamente" e "Próximo" não cabem numa linha a 360 px (≈); o botão principal só aparece depois de rolar o passo inteiro | Rodapé `position: sticky; bottom: 0` com fundo opaco e `padding-bottom: env(safe-area-inset-bottom)`; aviso de salvamento em linha própria | FE-5 (arquivo entra no pacote) |
| MB-22 | P1 | `WZ/steps/step-atributos`, `step-aptidoes`, `step-vantagens` | O saldo de pontos some ao rolar | Saldo fixo no topo do passo (`sticky top-0 surface-card`) | FE-5 |
| MB-23 | P1 | `WZ/steps/step-aptidoes/step-aptidoes.component.ts:88-145` | Nome, sorte, classe e −/valor/+ na mesma linha se espremem | `flex flex-column sm:flex-row`; sorte e classe numa segunda linha | FE-5 |
| MB-24 | P1 | `WZ/steps/step-vantagens/step-vantagens.component.ts:154-158` | A descrição é cortada em 3 linhas e não há como ler o resto no celular | Botão de texto "Ver mais" que abre `p-dialog` com nome, custo, descrição e pré-requisitos | FE-5 (serve também à aba, via FX-13) |
| MB-25 | P2 | `WZ/steps/step-identificacao` | `p-select` já em `col-12`, está bom; só o nome do personagem não tem `autocapitalize` | `autocapitalize="words"` no `pInputText` do nome | FE-5 |

### 2.4 Ficha

| ID | Sev | Arquivo:linha | Efeito | Correção | Dono |
|---|---|---|---|---|---|
| MB-30 | P0 | `JD/ficha-detail.component.ts:162-308` | Sessão é a 9ª aba, fora da tela; prospecção a 7ª | Sessão primeiro (ficha ativa) com vida, essência e dados; Vantagens em 3º; 6 abas (FLUXO 4.8). `<p-tabs scrollable>` já existe | FE-4 |
| MB-31 | P0 | mesmo arquivo `:162-308` | Todas as abas são criadas ao abrir: anotações, pastas, inventário, prospecção, galeria, estado de combate e polling disparam de uma vez | `<p-tabs [lazy]="true">` e, em cada `p-tabpanel`, o conteúdo dentro de `<ng-template #content>`. Sem o `ng-template` o Angular cria o filho mesmo com `lazy` (conferido em `primeng-tabs.mjs`, `shouldRender`) | FE-4 |
| MB-32 | P1 | mesmo arquivo `:42-53` | A ficha baixa 399 kB (91 kB comprimido) antes de mostrar qualquer coisa, com todas as abas juntas | Dentro de cada `ng-template #content`, `@defer { <app-… /> } @placeholder { <p-skeleton/> }` para anotações, equipamentos, galeria, prospecção, level-up e visibilidade do NPC. `FichaVantagensTabComponent` fica fora (é usado em `viewChild`) | FE-4 |
| MB-33 | P0 | `JD/ficha-detail.component.ts:92-126,157-160`; `ficha-header`, `ficha-resumo-tab` | Skeleton, resumo e painel do NPC em linha, texto em colunas de uma palavra (print `mobile-ficha.png`) | Tradução de classes | FE-4 |
| MB-34 | P1 | `JD/components/ficha-header/ficha-header.component.ts` (template e `.ficha-stats-grid`) | Cabeçalho ≈ 350 px antes das abas: 4 botões (um é "Deletar") e vida/essência em uma coluna | Até 1 botão visível mais `p-menu [popup]="true"` para Editar, Duplicar, Resetar, Deletar, Visibilidade; vida e essência em 2 colunas; `p-avatar size="large"`; tocar na barra abre a aba Sessão | FE-4 |
| MB-35 | P1 | `JD/components/ficha-atributos-tab/…:44-48` | Tabela de 6 colunas com `min-width: 500px` rola na horizontal | Cartões: nome e total grande; base, nível, outros e ímpeto em linha menor | FE-4 |
| MB-36 | P1 | `JD/components/ficha-aptidoes-tab/…:31-57` | Tabela de 5 colunas apertada | Lista: nome e total; base, sorte e classe embaixo | FE-4 |
| MB-37 | P1 | `JD/components/ficha-vantagens-tab/…` | "Pontos insuficientes" só em tooltip; lixeira pequena ao lado do nome; lista de Insólitus com `max-h-64` inexistente cresce sem limite | Motivo em `<small>`; confirmação já prevista (J71); `max-h-20rem overflow-y-auto` | FE-4 |
| MB-38 | P1 | `JD/components/level-up-dialog/level-up-dialog.component.ts:56-150` | "Próximo" fica no fim do conteúdo, longe do dedo; linha de atributo com nome, barra, valor e 2 botões se espreme | Botões no `#footer` do `p-dialog`, mudando com o passo; `p-progressbar` `hidden sm:block` | FE-4 |
| MB-39 | P1 | `JD/components/npc-visibilidade/npc-visibilidade.component.ts` | 9 usos de classes que não existem | Tradução de classes | FE-3 |

### 2.5 Modo sessão e prospecção

| ID | Sev | Arquivo:linha | Efeito | Correção | Dono |
|---|---|---|---|---|---|
| MB-40 | P0 | `JD/components/ficha-sessao-tab/ficha-sessao-tab.component.ts:328-346` | Uma falha de rede encerra o polling para sempre: o erro termina o `timer`. No celular isso acontece ao trocar de rede ou voltar do bloqueio | `catchError(() => EMPTY)` dentro do `switchMap`, não no `subscribe` | FE-6 |
| MB-41 | P1 | mesmo arquivo `:328-337` | Pede o resumo a cada 30 s com a tela apagada ou o app em segundo plano; ao voltar, mostra valor velho por até 30 s | Sem dependência: `fromEvent(document,'visibilitychange')` com `startWith`, `switchMap(visível ? timer(0, 30000) : EMPTY)` | FE-6 |
| MB-42 | P1 | mesmo arquivo `:328-344` | O polling não relê o estado de combate: dano por membro aplicado pelo Mestre não aparece, apesar do selo "Sincronizando" | No mesmo ciclo, chamar `getEstadoCombate` quando não houver edição pendente | FE-6 |
| MB-43 | P0 | mesmo arquivo, template `:53-216` | Vida e essência em linha quebrada (classes inexistentes); "Salvar estado" no fim, depois dos membros, fácil de esquecer | `flex-column`; `p-inputnumber [fluid]="true" [inputStyle]="{width:'100%'}" buttonLayout="horizontal"`; barra de salvar `sticky bottom-0` com `env(safe-area-inset-bottom)`, visível quando houver alteração | FE-6 |
| MB-44 | P0 | `JD/components/prospeccao/prospeccao.component.ts` (colunas "Personagem" e "Data") | As duas colunas nunca aparecem, nem no computador | Cartões no celular; tabela de 768 px para cima, sem `hidden *:table-cell` | FE-6 |
| MB-45 | P2 | `prospeccao` (botões ✓ e ↶ do Mestre) | Dois ícones lado a lado, só com tooltip | No cartão, botões com `label="Confirmar"` e `label="Reverter"` | FE-6 |

### 2.6 Inventário, anotações, galeria

| ID | Sev | Arquivo:linha | Efeito | Correção | Dono |
|---|---|---|---|---|---|
| MB-50 | P0 | `…/ficha-item-adicionar-dialog.component.ts` (painel `itemSelecionado`) | Tocar no "+" parece não fazer nada: o painel de confirmação nasce abaixo de uma tabela de 300 px, fora da tela | Com item escolhido, esconder a lista e mostrar só o painel; "Confirmar Adição" no `#footer` | FE-7 |
| MB-51 | P1 | mesmo arquivo (tabela de 4 colunas) | Nome do item espremido | Lista: nome, raridade e peso, "+" de 44 px à direita | FE-7 |
| MB-52 | P1 | `ficha-equipamentos-tab`, `ficha-item-card`, `ficha-item-detalhe-drawer` | Grade e linhas quebradas (classes inexistentes); "Equipar" desabilitado explica só em tooltip | Tradução de classes; motivo em texto | FE-7 |
| MB-53 | P0 | `JD/components/ficha-anotacoes-tab/…` (`w-56`, `flex gap-3 items-start`) | Pastas e anotações lado a lado em 390 px | `flex flex-column lg:flex-row`; no celular as pastas viram `p-select` | FE-7 |
| MB-54 | P1 | mesmo arquivo (`p-dialog` com `p-editor` de 220 px) | Com o teclado aberto sobra pouco editor e o botão pode ficar escondido | `#footer` (hoje `pTemplate="footer"` já serve); altura `40dvh`; tela cheia pelo CSS global | FE-7 |
| MB-55 | P1 | `imagem-card/imagem-card.component.ts:25-31`, `ficha-galeria-tab` (`:194` do arquivo original) | Miniaturas de ≈ 170 px baixam a foto original (até 10 MB cada, 20 por ficha) | Transformação na própria URL do Cloudinary: `/upload/` → `/upload/f_auto,q_auto,c_fill,w_400,h_400/` na miniatura e `f_auto,q_auto,w_1200` na ampliada; `loading="lazy"`, `width` e `height`. Só quando a URL for do Cloudinary | FE-7 |
| MB-56 | P2 | `ficha-galeria-tab` (diálogo expandido `maxWidth: 90vw`) | Imagem ampliada com borda e rolagem | Coberto pelo diálogo em tela cheia; `max-w-full`, `max-height: 80dvh` | FE-7 |

### 2.7 Telas do Mestre

| ID | Sev | Arquivo:linha | Efeito | Correção | Dono |
|---|---|---|---|---|---|
| MB-60 | P0 | `shared/components/base-config/base-config-table.component.ts:97-238` | Em todas as configurações a tabela rola na horizontal e Editar/Excluir ficam fora da tela (print `mobile-config-atributos.png`) | Cartões abaixo de 768 px (nome, sigla, ordem, lápis e lixeira); busca em `w-full` | FE-2 |
| MB-61 | P1 | mesmo arquivo `:154-190` | Reordenar por arraste é instável no toque (conferir) | No cartão, botões subir e descer chamando o mesmo evento de reordenar | FE-2 |
| MB-62 | P1 | 21 diálogos em `CFG/configs/*`, `MP/npcs`, admin | Larguras fixas, 56rem com abas; no celular sobra margem e o teclado cobre o rodapé (print `mobile-dialog-classe.png`) | CSS global de tela cheia; cada pacote põe os botões no `#footer` | FE-18 + FE-9 a FE-13 |
| MB-63 | P1 | `CFG/configs/{itens,tipos-item,raridades-item}-config` (`min-width` 60rem, 50rem, 50rem) | Rolagem horizontal larga | Cartões no celular | FE-11 |
| MB-64 | P2 | `CFG/configs/racas-config:285` (`[min]="-99"`) | O teclado do iOS para `p-inputnumber` é `decimal`, sem sinal de menos | `[showButtons]="true" buttonLayout="horizontal"` para chegar a negativo sem teclado | FE-10 |
| MB-65 | P1 | `CFG/configs/{classes,racas}-config` (tabelas e formulários internos com `min-width`) | Linha de cadastro dentro do diálogo não cabe | `grid` com `col-12 md:col-*` | FE-10 |
| MB-66 | P1 | `CFG/configs/vantagens-config` | Diálogo sem largura definida (FM-66) e linhas de efeito apertadas | Largura mais CSS global; `col-12 md:col-6` | FE-9 |
| MB-67 | P1 | `MP/jogo-detail/jogo-detail.component.ts:81-107,111,194` | Cinco botões numa linha sem quebra; abas sem rolagem; tabela de participantes com Aprovar/Recusar fora da tela | `flex-wrap` e `p-menu` para o excedente; `<p-tabs scrollable>`; cartões no celular | FE-13 |
| MB-68 | P1 | `MP/{jogos-list,npcs}`, `features/admin/pages/usuarios` (`min-width: 60rem`) | Tabelas rolam na horizontal | Cartões no celular | FE-13 |
| MB-69 | P0 | `MP/prospeccao-pendentes` (colunas "Dado" e "Data do Uso") | O Mestre não vê qual dado está aprovando, em nenhuma largura | Cartões no celular; sem `hidden *:table-cell` | FE-13 |
| MB-70 | P0 | `MP/dashboard/dashboard-mestre.component.ts:169,224-242` | Coluna "Última alteração" nunca aparece; duas tabelas no celular | O painel da sessão nasce em cartões: vida, essência e "+XP" por personagem | FE-14 |

### 2.8 Global e peso

| ID | Sev | Arquivo:linha | Efeito | Correção | Dono |
|---|---|---|---|---|---|
| MB-80 | P1 | `src/styles.css:145-149` | Fonte base 14 px: todo campo tem menos de 16 px e o iOS dá zoom ao focar | `@media (pointer: coarse)` com 16 px em `input`, `textarea`, `.p-inputtext`, `.p-select-label`, `.p-multiselect-label`, `.ql-editor`. Não mudar a base de 14 px nem travar o zoom | FE-18 |
| MB-81 | P1 | todo o app (≈ 28 a 35 px) | Botões de ícone e "size small" difíceis de acertar | `@media (pointer: coarse)`: `.p-button { min-height: 44px }`, `.p-button-icon-only, .p-inputnumber-button { min-width: 44px }`, `.p-tab { min-height: 44px }` | FE-18 |
| MB-82 | P1 | todos os `p-dialog` | Diálogo não ocupa a tela | `@media (max-width: 640px)`: `.p-dialog:not(.p-confirmdialog)` com `width:100vw !important; height:100dvh; max-height:100dvh; margin:0; border-radius:0`; conteúdo com `flex:1; overflow:auto`; rodapé com `padding-bottom: max(1rem, env(safe-area-inset-bottom))` | FE-18 |
| MB-83 | P1 | `src/index.html:14` | Sem área segura do iPhone nem cor da barra do navegador | `viewport-fit=cover, interactive-widget=resizes-content`; `<meta name="theme-color" content="#0a0e1a">`; `env(safe-area-inset-*)` em `.p-toolbar`, `.p-drawer` e nas barras fixas | FE-18 |
| MB-84 | P2 | `src/styles.css:151-157` | `overflow-x: hidden` no `body` esconde o estouro em vez de mostrar; `100vh` corta o fim no Safari | `min-height: 100dvh`. Manter o `overflow-x` e medir estouro pelo `scrollWidth` no aceite | FE-18 |
| MB-85 | P2 | `angular.json` (budgets) | Alerta só a partir de 2 MB: o peso pode triplicar sem aviso | `initial` 900 kB aviso / 1,1 MB erro; `anyScript` 450 kB aviso | FE-18 |
| MB-86 | P2 | `firebase.json` (cabeçalhos) | A regra `no-cache` vale para o caminho `index.html`; rota interna (`/jogador/fichas`) pode guardar a página antiga e falhar ao carregar pedaço novo após deploy (conferir) | Cabeçalho `no-cache` em `**` antes da regra dos estáticos | FE-18 |
| MB-87 | P2 | `src/styles.css:84-87` | Fontes Cinzel, Inter e Fira são declaradas e nunca carregadas | Nada a fazer: a fonte do sistema não pesa. Não adicionar download | — |

**Medidas do `dist`** (24/12, 09:44): inicial 689 kB, 116 kB comprimido (`main` 232 kB, `styles.css` 361 kB); ficha 399 kB (91 kB); Quill é `import('quill')` à parte, ≈ 200 kB (60 kB), e o editor fica dentro de diálogo. Rotas de funcionalidade já são sob demanda; `pages/*` e os layouts são fixos e pequenos, não vale mexer. Ícones: o navegador baixa só o `woff2` (35 kB).

## 3. Pacote novo FE-18 e ordem

Arquivo: `../pacotes/FE-18.md`. Donos (um por arquivo): `src/styles.css` (depois do FE-2), `src/index.html`, `angular.json`, `firebase.json`, `pages/login/*`, `pages/profile/*`.

`FE-1 e FE-2` → **FE-18** (antes ou junto do FE-3 e das telas, sem arquivo em comum) → FE-3 → FE-5 → FE-4, FE-6, FE-7, FE-8 → FE-9 a FE-14 (ordem do registro) → FE-16 → FE-15 → FE-17.

Mudança de dono: `shared/components/wizard-rodape/*` passa a ser do FE-5 (não era de ninguém).

## 4. O que é do FE-1 e do FE-2 (não editados)

- **FE-1:** MB-02, 03, 04, 05, 06; `100dvh` e tradução de classes em `shared/layout/*`, `features/dashboard/*`, `mestre-layout`, `config-layout`, `config-sidebar`. O FE-1 também troca classes em `not-found` e `unauthorized`.
- **FE-2:** MB-60 e 61; `page-header` e `empty-state` com ações que quebram linha e ocupam a largura no celular.

Se algum desses não entrar na entrega atual, o Orquestrador abre um complemento depois da integração; o FE-18 não pega arquivo de layout nem `base-config`.

## 5. A confirmar em tela (QA, 390x844 e 360x800)

1. Zoom do iOS ao focar campo (só em aparelho ou simulador).
2. Altura do cabeçalho da ficha e largura do rodapé do wizard.
3. Arraste para reordenar no toque.
4. Teclado cobrindo o rodapé do diálogo (`dvh` não encolhe com o teclado no iOS).
5. Cabeçalho `Cache-Control` de uma rota interna publicada.
6. Critério geral: `document.documentElement.scrollWidth <= clientWidth` em toda tela do jogador, e também nos contêineres que rolam por dentro.

## 6. Sugestões (não entram em pacote sem pedido)

- Reduzir a foto no aparelho antes do upload (canvas), para economizar franquia.
- Mostrar a descrição da vantagem também na aba da ficha.
- Manter a tela acesa durante a sessão (Wake Lock do navegador).
