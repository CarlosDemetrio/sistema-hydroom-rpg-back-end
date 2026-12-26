# Padrões de tela
Vale para toda tela. PrimeNG 21.1.1 + PrimeFlex. Copie o trecho e troque o conteúdo. Se o caso não estiver aqui, pergunte ao Orquestrador. Celular é até 767 px (`tela.celular()`, prefixo `md:` acima disso). Exemplo pronto: Meus jogos (pacotes/FE-24.md, parte B).

## 1. Texto
| Uso | Classes | Na tela |
|---|---|---|
| O dado que domina (um por tela, se houver) | `text-5xl md:text-6xl font-bold` | 35 / 42 px |
| Título da página, `h1` | `text-3xl md:text-4xl font-semibold` | 24 / 28 px |
| Título de seção ou diálogo, `h2` | `text-2xl font-semibold` | 21 px |
| Nome do item, `h3` | `text-xl font-semibold` | 17 px |
| Leitura, campo, botão | `text-base` | 16 px |
| Apoio (descrição, rótulo do dado, data) | `text-sm text-color-secondary` | 14 px |

Os 16 e 14 px dependem da regra global do FE-23 ("valores que faltavam", item 5).
**Não faça:** `text-xs`; texto de apoio em negrito; texto em maiúsculas; dois tamanhos vizinhos para coisas de importância diferente.

## 2. Espaço
`gap-2` (7 px) entre rótulo e valor ou entre botões · `gap-3` (14 px) entre itens e campos · `mb-4` (21 px) entre seções. Só esses três. Dentro do cartão, o espaço padrão do `p-card`.
**Não faça:** margem em cada elemento para acertar no olho; `p-6` e `mb-5` para "respirar".

## 3. Página
```html
<div class="p-3 md:p-5" style="max-width: 1280px">
  <header class="flex align-items-center gap-3 mb-3">
    <h1 class="flex-1 min-w-0 text-3xl md:text-4xl font-semibold m-0">Título</h1>
    @if (!tela.celular()) { <p-button label="Novo item" icon="pi pi-plus" (onClick)="criar()" /> }
  </header>
  <!-- conteúdo -->
</div>
@if (tela.celular()) { <app-barra-acoes [principal]="acaoCriar()" /> }
```
Tela dentro de outra: `<app-page-header title="…" backRoute="…">` no lugar do `header`. O conteúdo começa na mesma margem do título.

**Largura no computador, por tipo de tela.** Celular (até 767 px): uma coluna, como sempre.
- Lista com detalhe: sem o painel, até 1280 px (até 720 com 2 colunas ou menos). Com o painel ao lado (de 1440 px em diante), a lista de 3 colunas ou mais ocupa o que sobra; a de até 2 mantém 720, com o painel até 720, encostados e centralizados.
- Interruptores e opções (Regras do jogo): colunas de 26rem ou mais, até 3.
- Jogo e participantes, de 1280 px em diante: duas listas lado a lado, cada uma até 40rem, o conjunto centralizado.
- NPCs: tabela até 60rem. Painel da sessão: até 1600 px, personagens em colunas de 44rem ou mais. Cartões: até 1280 px. Formulário: 38rem. Texto corrido: até 736 px.
- Numa linha, o ideal é no máximo 400 px entre um dado e o seguinte; nenhuma mudança pode aumentar o vão que já existe.
**Não faça:** ícone antes do título; subtítulo que repete o título; "Novo" no cabeçalho e na barra ao mesmo tempo; cartão em volta da tela inteira.

## 4. Cartão
Use `p-card` para **um item que se escolhe** (jogo, ficha) ou **um grupo de dados que se lê junto** (Vida). Fora disso, título de seção e conteúdo direto na página.
```html
<ul class="grade list-none p-0 m-0"> <!-- .grade { display: grid; gap: 14px; grid-template-columns: repeat(auto-fit, minmax(min(300px, 100%), 1fr)); } .grade > li { display: grid; } -->
  <li><p-card>…</p-card></li>
</ul>
```
**Não faça:** cartão dentro de cartão; um cartão por campo; cartão só para dar fundo a um título; `p-card` com um número e um rótulo ("Fichas 7") ocupando meia tela.

## 5. Lista
Poucos itens com descrição: cartões (4). Muitos itens para percorrer: linhas. Três ou mais dados por item: `p-table` no computador e linhas no celular.
```html
<ul class="list-none p-0 m-0">
  @for (item of itens(); track item.id) {
    <li class="flex align-items-center gap-3 py-2 border-bottom-1 surface-border" style="min-height: 64px">
      <a [routerLink]="['/rota', item.id]" class="flex-1 min-w-0 no-underline text-color py-2">
        <span class="block text-xl font-semibold" style="overflow-wrap: anywhere">{{ item.nome }}</span>
        <span class="block text-sm text-color-secondary">{{ item.apoio }}</span>
      </a>
      <p-button label="Ações" icon="pi pi-ellipsis-v" severity="secondary" [text]="true"
        [ariaLabel]="'Ações de ' + item.nome" (onClick)="abrirAcoes($event, item, menu)" />
    </li>
  }
</ul>
<p-menu #menu [popup]="true" appendTo="body" [model]="acoes()" />
```
- Tocar no item abre. Editar e o resto ficam em "Ações"; **Excluir** é o último, depois de `{ separator: true }`, e sempre confirma.
- Só sai do menu o próximo passo do item: "Continuar" no rascunho, "Aprovar" no pedido.
- Lista de linhas com um dado só: `max-width: 720px`. Busca (`p-iconfield`) só com mais de 8 itens, 320 px no computador.
**Não faça:** nome de um lado da tela e botões do outro com vazio no meio; "Excluir" vermelho em toda linha; ação só com ícone ou só ao passar o mouse.

## 6. Formulário e diálogo
```html
<p-dialog [(visible)]="aberto" header="Novo atributo" [modal]="true" [draggable]="false" [resizable]="false" [style]="{ width: '38rem' }">
  <form [formGroup]="form" class="flex flex-column gap-3">
    <div class="flex flex-column gap-2">
      <label for="nome" class="font-semibold">Nome *</label>
      <input id="nome" pInputText formControlName="nome" class="w-full" autocomplete="off" />
      <app-form-field-error [errors]="form.controls.nome.errors" [touched]="form.controls.nome.touched" />
    </div>
  </form>
  <ng-template #footer>
    <p-button label="Cancelar" severity="secondary" [text]="true" (onClick)="fechar()" />
    <p-button label="Criar atributo" [loading]="salvando()" (onClick)="salvar()" />
  </ng-template>
</p-dialog>
```
Uma coluna. Dois campos lado a lado só se forem um par curto (mínimo e máximo): `grid` + `col-12 md:col-6`. Até 6 campos, diálogo; mais que isso, página. No celular o diálogo já abre em tela cheia. O erro aparece embaixo do campo e o que foi digitado fica.
**Não faça:** rótulo só no placeholder; "Confirmar" ou "OK" no botão (diga o que faz: "Criar atributo"); diálogo aberto por cima de diálogo; Salvar desabilitado sem dizer por quê.

## 7. Botões
| Papel | Como | Quantos |
|---|---|---|
| Principal | `<p-button label="Salvar" />` | 1 por tela ou diálogo |
| Secundário | `severity="secondary" [outlined]="true"` | até 2 |
| Terciário (Cancelar, Ações) | `severity="secondary" [text]="true"` | livre |
| Perigo | `severity="danger"`, só no botão que confirma e em "Aplicar dano" | 1 |

Texto: verbo + o quê. Só ícone apenas em fechar, voltar e atualizar, com `ariaLabel`.
**Não faça:** `severity="success"`, `"info"` ou `"warn"` em botão; dois botões cheios lado a lado; `size="small"`.

## 8. Etiqueta (`p-tag`)
Só para estado que pede atitude: `warn` (Rascunho, Pendente), `danger` (Morta, Banido), `secondary` (Abandonada). Uma por item. Nível, papel, sigla e contagem são texto.
**Não faça:** etiqueta no estado normal ("Ativo", "Jogador", "Nível 3"); três etiquetas na mesma linha.

## 9. Vazio, carregando e erro
```html
@if (carregando()) {
  <div class="flex flex-column gap-3" aria-busy="true">
    @for (i of [1, 2, 3]; track i) { <p-skeleton height="4rem" /> }
  </div>
} @else if (erro()) {
  <div role="alert">
    <app-empty-state icon="pi pi-exclamation-circle" message="Não foi possível carregar os jogos"
      description="Confira a conexão e tente de novo." actionLabel="Tentar novamente" (action)="carregar()" />
  </div>
} @else if (itens().length === 0) {
  <app-empty-state icon="pi pi-book" message="Nenhum jogo ainda" description="Para que serve, em uma frase."
    [actionLabel]="tela.celular() ? '' : 'Criar jogo'" (action)="criar()" />
}
```
O esqueleto tem a forma do que vem. Busca sem resultado: "Nenhum jogo com “x”" + "Limpar busca".
**Não faça:** mostrar o vazio enquanto carrega ou quando deu erro; roda girando sozinha; aviso em toast repetindo o que a tela já diz.

## 10. Cor, só por token
| Papel | Token | Onde |
|---|---|---|
| Ação principal | `p-button` padrão | só no botão principal |
| Texto / apoio | `text-color` / `text-color-secondary` | todo texto |
| Cartão / linha | `p-card` / `surface-border` | |
| Vida, essência | `var(--app-vida)`, `var(--app-essencia)` | só a barra e o bloco delas |
| Dano, excluir | `severity="danger"` | botão e etiqueta |
| Perda e erro em texto | `var(--app-perda)` | mensagem de erro, valor que diminuiu |
| Ganho | `var(--app-sucesso)` | valor que aumentou |
| Aviso | `p-message severity="warn"` | sempre com ícone e texto |

Raridade de item: a cor que o Mestre escolheu entra só num quadrado de 12 px ao lado do nome, nunca no texto.
**Não faça:** `#hex`, `text-red-500`, `text-primary` ou `bg-primary` no componente; cor para enfeitar ícone; `!important`.

## Antes de entregar
390 e 1440, claro e escuro: uma ação principal; o mais importante é o maior; sem vazio ao lado do conteúdo; sem rolagem lateral; toque de 44 px no celular; nenhum texto abaixo de 14 px.

## Regra do dono (24/12), acima das outras deste documento
Usar o PrimeNG no padrão dele (Aura): sem CSS por cima para aparência. Nosso é só cor principal, neutros, fonte e claro/escuro. Ver pacotes/FE-28.md.

## Muita informação, bem planejada (dono, 24/12)
"é algo de rpg de mesa, é muito número, muita informação, tudo precisa ser bem planejado".
Antes de desenhar ou refazer uma tela, listar tudo o que ela mostra e separar:
1. O que se consulta ou muda toda hora na mesa (vida, essência, dado a rolar, bônus de teste): sempre à vista, número grande.
2. O que se consulta às vezes: um toque de distância, agrupado pelo uso no jogo.
3. O que explica a conta (de onde veio cada parte): ao tocar no número.
Número sempre com nome, sinal e, se for sigla, o nome por extenso ao alcance. Números da mesma lista alinhados, para comparar. Nada some sem dizer onde foi parar.

## Decidido com o desenho da Escama (24/12)
Material e notas: achados/temas/LEIA.md. Vale sobre o texto antigo quando divergir.
- Tela que não é de um personagem: faixa verde com título e resumo, no lugar do título solto.
- Vazio, carregando, erro, sem acesso e sem conexão: os dez estados do LEIA.md, "Vazio, carregando e erro". Não inventar outros.
- Formulário no celular: ação principal na largura toda; embaixo, Cancelar e "Criar e fazer outro".
- Configuração do Mestre: molde do LEIA.md, "Configuração do Mestre, molde", para lista e formulário.
- Condição: quadrado de 12 px na cor escolhida e o nome em texto normal; nunca faixa nem fundo colorido.
- Painel do Mestre: "+ XP" de um personagem fica em "Mais"; XP do grupo ou dos escolhidos fica na barra.
- Diálogo de quantidade ou de decisão encosta embaixo no celular; o de escrever ocupa a tela.
- Botão vermelho só para o que tira algo (dano, banir, excluir). Desligar uma parte do jogo é reversível: usa a cor principal.
- p-selectbutton com [fluid] não leva a classe "block" do PrimeFlex.
- Tela com barra fixa tem a folga no fim da rolagem descrita no LEIA.md.

Imagens das telas: achados/temas/telas/ (só neste computador, fora do git). Fonte do desenho: achados/temas/fonte-do-desenho/.

**Etiquetas (FE-51):** quatro cores por sentido, vindas do tema: neutro (papel, nível, NPC, tipo), pendente (rascunho, aguardando), positivo (ativa, aprovado, aliado), negativo (morta, banido). Sem azul e sem cor por enfeite. Vida e Essência têm sempre as mesmas cores (`--app-vida`, `--app-essencia`). Vermelho só para perigo. Nas confirmações, Cancelar é secundário com contorno. Detalhe em achados/CORES.md.

## Tela de cadastro nova: o que não pode faltar (26/12, cobrança do dono)

Toda lista de cadastro nasce com tudo o que as outras têm. Falta um item, a entrega volta:

1. **Detalhar:** tocar no nome abre `app-detalhe-gaveta` (painel ao lado no computador, gaveta no celular), com imagem ou ícone, descrição, todos os dados e ligação para os cadastros citados. "Editar" sai de lá.
2. **Ajuda:** o "?" no título, com texto próprio em `ajuda.textos.ts`.
3. **Busca** por nome, e por tag onde o cadastro tem tag.
4. **Erro ao salvar** não apaga o que foi digitado. (Dois Mestres ao mesmo tempo não é caso a tratar: dono, 26/12.)
5. **Vazio** que explica e leva ao próximo passo; erro com "Tentar novamente".
6. **390 px**, claro e escuro, ação principal fixa no rodapé.

O revisor confere os seis. Os três primeiros também têm teste que falha quando falta.
