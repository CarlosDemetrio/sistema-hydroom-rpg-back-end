# PACOTES ONLINE-3 · Mesa online, etapa 3: a mesa desenhada

28/12/2026. Análise do Uirapuru, sobre `fix/fe-224-acertos` (b2bb1440). Nenhum código do projeto foi escrito ou testado.
Maquete: `docs/tracking/revisao-geral-2026-12/maquetes/mesa-desenhada.html` (prints em `prints/`). A maquete manda na aparência; este arquivo manda no comportamento. O dado dela é um desenho simples: no sistema é a peça 3D de hoje.

## 0. Leia antes de qualquer pacote

### Pacotes, ordem e paralelo
| Pacote | O que entrega | Depende de |
|---|---|---|
| **FE-230A** | A mesa e as pessoas em volta, ainda fora das telas | Nada |
| **FE-230B** | O dado e o último resultado no centro da mesa | Nada |
| **FE-230C** | Jogador: a mesa na tela "Mesa" | A e B |
| **FE-230D** | Mestre: a mesa no Painel, com a pessoa a um toque | A e B |
| **QA-230** | Teste nas telas | C e D |

```
230A ┐
     ├→ 230C ┐
230B ┘  230D ┴→ QA-230
```
- A e B não mexem no mesmo arquivo: podem ir juntos. C e D também.
- **O servidor não muda.** Tudo sai do que `GET /mesa` já manda.
- Cada pacote cabe em 2 h. Passou disso, PARE e relate.
- Publicar só com C e D integrados.

### Decidido
| Assunto | Decisão |
|---|---|
| Aparência | Mesa vista um pouco de cima, com toalha na cor da faixa do tema e a beira do tema (`app-beira`). Serve aos três temas, sem cor nova |
| Lugares | Mestre na cabeceira. O primeiro a entrar senta ao pé; os outros alternam esquerda e direita. **Iguais em todos os aparelhos**, para "ao lado do Torvo" valer para todos |
| Quem entra | Senta no próximo lugar livre e ninguém troca de lado. Com número par de pessoas acima de 2 sobra simetria; com ímpar, fica uma cadeira vazia à direita |
| 390 px | Jogador: a tela "Mesa" abre com a mesa em cima e as jogadas embaixo. Mestre: o mesmo, na gaveta do Painel |
| 1440 px, jogador | Gaveta de até 1120 px: mesa à esquerda, jogadas à direita. A ficha continua atrás; fechar volta a ela |
| 1440 px, Mestre | A mesa fica na coluna de 22rem. Personagens e "Dano ou cura" continuam ao lado, sem trocar de tela |
| Onde o dado cai | No centro da mesa, se ela está à vista. Senão, no cartão por cima da tela, como hoje. **Nunca nos dois** |
| Depois que para | O dado e o resultado ficam na mesa até a próxima jogada |
| Quem rola | Anel na cor da ação e "rolando…" |
| Quem foi chamado | O Mestre vê "esperando" em cada um. O jogador vê "sua vez" só em si, porque o servidor não conta a ele quem mais foi chamado |
| Quem quer rolar | Só o Mestre vê: "quer rolar", sem anel |
| Quem está fora | Imagem apagada, contorno tracejado e "fora agora" |
| Jogada escondida | Nada muda na mesa do jogador. No aparelho do Mestre ela cai, com "Só você vê" |
| Só o total, dado físico, movimento reduzido, sem 3D | Sem dado: o total aparece grande no centro |
| Bonequinho | A caixa `.figura` de cada lugar é dele. Hoje quem a ocupa é o medalhão: imagem do personagem, foto da conta ou iniciais |

### Vale para todos os pacotes
- Presencial é o normal. Com a mesa desligada ou fechada, telas e pedidos são os de hoje.
- Não mude: regras de fila, prazo de 4 s, 2,5 s na tela, janelas de rolar, chamar, dano e anular, textos que já existem.
- Sem regra nova: nada de vida, pontuação, "acertou" ou ordem de turno na mesa.
- Cor só por token. Nenhuma animação além do dado. Texto de 14 px ou mais; toque de 44 px.
- Estado nunca só por cor: há sempre a palavra.
- Branch por pacote: `feat/fe-230a-mesa-desenhada` e assim por diante. Commits em português, sem autoria de IA, sem push.
- Se algo não bater com o código, PARE e relate.

**Conferir**, só com os specs do pacote:
```bash
/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/testar.sh <specs do pacote>
npm run -s tipos
npx eslint <arquivos mexidos>
```
Nunca a suíte inteira, nem `npm run build`, na máquina.

**Pronto quando:** testes verdes e `jev-gate` PRONTO.
**Entrega:** hash, `git diff --stat`, saída dos comandos, linha final do gate e prints de 390 e 1440, claro e escuro (C e D).

Nos testes, entrada de sinal se define com o ajudante `por(...)` que já está em `pessoas-da-mesa.component.spec.ts`.

---

## 1. PACOTE FE-230A · A mesa e os lugares

**Objetivo:** uma peça que desenha a mesa com as pessoas em volta e um espaço no centro.

**Não mudar:** nenhuma tela. A peça nasce sem uso; C e D a colocam. `pessoas-da-mesa` fica até o D.

### Mudanças
**1. `shared/components/mesa/lugares.ts`**, só funções:
```ts
import type { Jogada, PessoaDaMesa } from '@core/models/mesa.model';

export interface Lugar {
  pessoa: PessoaDaMesa;
  onde: 'cabeceira' | 'pe' | 'esquerda' | 'direita';
  /** Fileira dos lados, a partir de 1; 0 na cabeceira e ao pé */
  fileira: number;
}

/** O Mestre na cabeceira, o primeiro ao pé, os outros alternando: quem entra não muda ninguém de lado */
export function arrumar(pessoas: PessoaDaMesa[]): Lugar[] {
  const mestre = pessoas.find((p) => p.mestre);
  const outros = pessoas.filter((p) => p !== mestre);
  return [
    ...(mestre ? [{ pessoa: mestre, onde: 'cabeceira' as const, fileira: 0 }] : []),
    ...outros.map((pessoa, i): Lugar => i === 0
      ? { pessoa, onde: 'pe', fileira: 0 }
      : { pessoa, onde: i % 2 ? 'esquerda' : 'direita', fileira: Math.ceil(i / 2) }),
  ];
}

/** De quem é a jogada. O jogador não recebe a ficha: vale o nome, se for de uma pessoa só. */
export function quemRolou(jogada: Jogada | null, pessoas: PessoaDaMesa[]): PessoaDaMesa | null {
  if (!jogada) return null;
  const fichaId = jogada.soTotal ? undefined : jogada.fichaId;
  const achadas = pessoas.filter((p) => (fichaId ? p.fichaId === fichaId : p.nome === jogada.quem));
  return achadas.length === 1 ? achadas[0] : null;
}
```
NPC conhecido, ou alguém que já saiu, não acende ninguém: o centro diz o nome.

**2. `shared/components/mesa/mesa-desenhada.component.ts`**, `app-mesa-desenhada`, OnPush. Injeta `MesaStore`.
```ts
readonly pessoas = input.required<PessoaDaMesa[]>();
/** Fichas chamadas e ainda sem resposta: só o Mestre sabe */
readonly esperando = input<ReadonlySet<number>>(new Set());
/** O jogador deste aparelho foi chamado */
readonly minhaVez = input(false);
/** No Painel, tocar na pessoa abre as ações dela */
readonly tocavel = input(false);
readonly tocar = output<{ evento: Event; pessoa: PessoaDaMesa }>();
```
A situação de cada pessoa. Vale a primeira linha que servir:

| Quando | Texto | Anel | Cor do texto |
|---|---|---|---|
| `store.atual()` é dela (`quemRolou`) e `!store.pousou()` | rolando… | Sim | ação |
| `esperando` tem a ficha dela | esperando | Sim | ação |
| `eu && minhaVez()` | sua vez | Sim | ação |
| `querRolar` | quer rolar | Não | ação |
| `fora` | fora agora | Não | apoio |
| `eu` | você | Não | apoio |
| Nenhuma | (vazio, com a altura da linha guardada) | Não | |

A imagem apagada e o contorno tracejado de quem está fora valem junto com qualquer linha.

**3. Desenho.** Copie as medidas da maquete:
```html
<div class="lugares" [class.sem-lados]="fileiras() === 0" [style.grid-template-rows]="linhas()">
  <ul role="list" aria-label="Quem está na mesa" class="contents list-none m-0 p-0">
    @for (l of lugares(); track $index) {
      <li [class]="'lugar ' + l.onde" [style.grid-row]="linhaDaGrade(l)"> … </li>
    }
  </ul>
  <div class="toalha" [style.grid-row]="'2 / span ' + (fileiras() || 1)">
    <div class="pano">
      <svg class="tampo" viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true">
        <path class="fundo" d="M12 0H88Q94 0 94.6 7L100 100H0L5.4 7Q6 0 12 0z" />
        <path class="bordado" d="M13 3.5H87Q91 3.5 91.4 8L96 96.5H4L8.6 8Q9 3.5 13 3.5z" />
      </svg>
      <ng-content />
    </div>
    <div class="queda" aria-hidden="true"><i></i><app-beira /></div>
  </div>
</div>
```
- `fileiras()` é a maior `fileira`. `linhas()` é `auto repeat(max(1, fileiras), minmax(X, 1fr)) auto`, com X `var(--fileira)` ou `0` sem lados. Cabeceira na linha 1; pé na última; lados em `fileira + 1`.
- Dentro do `li`: um `button type="button"` com `aria-haspopup="menu"` se `tocavel()` e a pessoa tem `fichaId`; senão, um `div`. O miolo é o mesmo, num `ng-template`: `.figura` com `app-foto-usuario` (`pessoa.imagem ?? pessoa.foto`), nome e situação. Nome inteiro em `title`.
- Nome e situação ao lado da figura na cabeceira e ao pé; embaixo dela nos lados. Uma linha cada, com reticências.
- `:host { display: block; container-type: inline-size; }`

| Medida | Mesa com menos de 560 px | 560 px ou mais (`@container`) |
|---|---|---|
| `--figura` | 52px | 88px |
| Coluna dos lados (0 em `sem-lados`) | 78px | 128px |
| `--fileira` | 96px | 146px |
| Altura mínima da `.toalha` | 334px | 560px |
| Altura da queda, sem a beira | 16px | 30px |
| Nome | 14px | 16px |

- `.fundo` usa `var(--app-faixa)`. `.bordado` usa `var(--app-traco)`, opacidade 0,5, `vector-effect: non-scaling-stroke`. Texto no pano: `var(--app-faixa-texto)`.
- A queda é a mesma cor, mais escura. Precisa de um nome no meio, porque variável que cita a si mesma não vale:
  ```css
  .toalha { --pano: var(--app-faixa); }
  .queda { --app-faixa: color-mix(in srgb, var(--pano) 78%, black); border-top: 1px solid var(--app-traco); }
  ```
- Anel: `outline: 3px solid var(--app-acao)` na `.figura`, que é redonda. Texto na cor da ação: `var(--p-button-text-primary-color)`.
- `.figura` tem tamanho fixo e `place-items: end center`: o bonequinho entra ali sem mexer na mesa. O avatar ocupa 100% dela.

### Teste a escrever primeiro
`lugares.spec.ts`:
- com 2, 5 e 8 pessoas, cada uma no lugar da maquete;
- **de 2 até 9 pessoas, entrar mais uma não muda o `onde` nem a `fileira` de quem já estava**;
- sem Mestre na lista não quebra; um segundo Mestre senta como os outros;
- `quemRolou`: pela ficha; pelo nome sem ficha; nome repetido, ninguém; NPC, ninguém.

`mesa-desenhada.component.spec.ts`: cada linha da tabela de situação; esperando e fora ao mesmo tempo mostra "esperando" com a imagem apagada; tocável dá botão só a quem tem ficha e avisa a pessoa certa; não tocável não tem botão.

---

## 2. PACOTE FE-230B · O dado no centro da mesa

**Objetivo:** a mesma peça do dado sabe morar no centro da mesa, com o último resultado, e só um lugar desenha por vez.

**Não mudar:** o cartão de hoje quando não há mesa à vista (posição, textos, tocar pula, tocar de novo fecha); a fila; o que anima e o que não anima.

### Mudanças
**1. `shared/components/dado/mesa-de-dados.component.ts`**
- `lugar` aceita `'centro'`: sem moldura e com 100% da altura, dado no tamanho normal. O desenho continua recebendo `this.lugar === 'linha'`.
  ```html
  [class]="lugar === 'mesa' ? 'surface-card border-1 surface-border border-round' : 'linha'"
  ```
- Novos:
  ```ts
  /** Há dado desenhado: falso sem 3D */
  get temDado(): boolean { return this.naMesa !== undefined; }

  /** Tira o dado e solta o 3D; a próxima rolagem abre de novo */
  limpar(): void {
    this.pular();
    this.naMesa = undefined;
    this.lance = undefined;
    this.mesa?.fecha();
  }
  ```

**2. `shared/components/mesa/mesa.store.ts`**
```ts
/** A mesa desenhada está à vista: o dado cai nela, e não por cima da tela */
readonly noCentro = signal(false);
private lancada: string | null = null;

/** Verdadeiro só na primeira vez: trocando de lugar no meio, o dado aparece parado */
lancar(id: string): boolean {
  if (this.lancada === id) return false;
  this.lancada = id;
  return true;
}

/** O que está no centro: a jogada da vez ou a última que vale */
readonly ultima = computed(() => this.atual()
  ?? this._jogadas().find((j) => !j.anulada && !this.rolando().has(j.id)) ?? null);
```

**3. `shared/components/mesa/conta-da-jogada.ts`**: tire de `linha-da-jogada.component.ts`, sem mudar o que ela mostra:
- `somaDaJogada(j: JogadaAVista): string` — os dados e as somas ("d20 17 + 6 − 2");
- `segredoDaJogada(j: Jogada): string | null` — "Só você vê", "Os jogadores veem só o total" ou nulo.

A linha passa a usar as duas. O spec dela tem de passar sem alteração.

**4. `shared/components/mesa/dado-da-mesa.component.ts`**
```ts
readonly lugar = input<'solto' | 'centro'>('solto');
/** Há uma janela por cima da mesa: o dado cai por cima da tela */
readonly coberta = input(false);

/** Só um dos dois lugares tem a jogada */
protected readonly jogada = computed(() =>
  (this.lugar() === 'centro') === this.store.noCentro() ? this.store.atual() : null);
```
- `id`, `titulo`, `destaque`, `anuncio` e `lancar` passam a sair de `jogada()`, e não de `store.atual()`.
- Os estilos de hoje do `:host`, e o `::ng-deep` dos 232 px, passam para `:host(.solto)`. `host: { '[class]': 'lugar()' }`.
- No `lancar(id, mesa)`:
  ```ts
  const primeira = this.store.lancar(id);
  void mesa.rolar(…).then(() => this.store.pousar(id));
  if (!primeira || this.store.pousou()) mesa.pular();
  ```
- **Só no centro:**
  - À vista: `IntersectionObserver` no próprio elemento, com `threshold: 0.5`. Sem ele no navegador, conta como à vista. Começa falso até a primeira resposta.
  - Um `effect` grava `store.noCentro.set(aVista() && !coberta())`.
  - Quando `noCentro` vira falso, `mesa.limpar()`: nunca há dois 3D abertos.
  - `naToalha = signal<string | null>(null)`: recebe o `id` ao lançar. Quando pousa, fica com ele se `mesa.temDado`; senão, nulo. Ao limpar, nulo.
  - `comDado = computed(() => this.store.ultima()?.id === this.naToalha() && this.naToalha() !== null)`.
  - Se `ultima()` muda para outra jogada sem animação (dado físico, só o total, a anterior depois de anular), `mesa.limpar()`.
- No `onDestroy`: o centro faz `store.noCentro.set(false)`; **só o solto** chama `store.esvaziar()`.

**5. O que o centro mostra**, a partir de `store.ultima()`:
```html
<div class="palco-do-centro" [class.vazio]="!comDado()">
  @defer (on immediate) { <app-mesa-de-dados #mesa lugar="centro" /> } @error { <span #semDesenho></span> }
</div>
<div class="resultado" [class.no-meio]="!comDado()">
  quem · teste / total ou "…" / soma · dado físico / destaque / segredo
</div>
```
- O `app-mesa-de-dados` fica **fora** de qualquer `@if` da jogada: é o que deixa o dado na mesa depois de parar.
- O palco tem **tamanho fixo**: `position: absolute; inset: 12px 12px 116px` (150px embaixo a partir de 560 px). `.vazio` usa `visibility: hidden`, nunca `display: none`. Se o tamanho mudasse com a jogada, o `ResizeObserver` da peça pularia a animação.
- Enquanto rola: quem e o teste, com "…" no lugar do total. Soma, destaque e segredo só com o dado parado.
- Só o total: quem e o total, mais nada.
- Total: 35 px com dado e 56 px sem; a partir de 560 px, 42 e 72.
- Vazia: "Nenhuma jogada ainda" e "O Mestre chama quem rola.".
- Tocar no centro com o dado rolando pula; com ele parado, vem a próxima da fila. Sem `atual()`, não faz nada. Um botão de texto "Pular" só para teclado e leitor de tela (`p-hidden-accessible`, visível com foco) enquanto rola.
- O `role="status"` fica nos dois lugares; o que não tem a jogada fica vazio.

### Teste a escrever primeiro
`dado-da-mesa.component.spec.ts`. Os testes de hoje passam sem mudança. Novos, com as duas peças no mesmo teste:
- com a mesa à vista, só o centro lança e o cartão não aparece; sem ela, o contrário;
- `coberta` manda o próximo dado para o cartão;
- **trocar de lugar no meio não lança de novo:** o outro lugar mostra o dado parado e o total, uma vez só no leitor de tela;
- depois de 2,5 s o resultado continua no centro; dado físico em seguida tira o dado e mostra o total;
- anular a última volta para a anterior, sem dado;
- sem 3D: o total sai na hora, no meio;
- destruir o centro com o dado rolando não prende a linha em "está rolando…".

`mesa.store.spec.ts`: `ultima` ignora anulada e as que esperam na fila.
`mesa-de-dados.component.spec.ts`: `limpar` fecha, resolve a rolagem em curso e a seguinte abre de novo.
Rode também `linha-da-jogada.component.spec.ts` e `mesa.fila.spec.ts`.

---

## 3. PACOTE FE-230C · Jogador

**Objetivo:** a tela "Mesa" mostra a mesa com todos em volta e o dado caindo no meio.

**Não mudar:** a linha no topo da ficha, o rodapé e os seus botões, "Sair da mesa", voltar do celular, a janela de rolar. A tela não abre sozinha.

### Mudanças
**1. `mesa-na-ficha.component.ts`**: passe `[coberta]="janela() !== null"` a `app-tela-da-mesa`. O `<app-dado-da-mesa />` do fim continua: é o cartão de quando a tela está fechada.

**2. `tela-da-mesa.component.ts`**
- Entrada nova: `readonly coberta = input(false)`.
- `app-pessoas-da-mesa` sai. No lugar:
  ```html
  <app-mesa-desenhada [pessoas]="store.estado()!.pessoas!" [minhaVez]="principal() !== null">
    <app-dado-da-mesa lugar="centro" [coberta]="coberta()" />
  </app-mesa-desenhada>
  ```
- O `app-empty-state` "Nenhuma jogada ainda" sai: o centro já diz. O de erro e o esqueleto ficam.
- Encerrada, o servidor não manda mais as pessoas: a mesa some e ficam o aviso e as jogadas, como hoje.
- Ordem no celular: mesa, chamadas, jogadas, "Ver mais antigas".
- Computador, com `lado = computed(() => !telaCelular.celular() && telaCelular.painelAoLado())`:
  - gaveta com `width: min(1120px, calc(100vw - 64px))`; sem `lado`, os 448 px de hoje;
  - conteúdo em `grid-template-columns: minmax(0, 1fr) 22rem`, com 28 px entre as colunas: mesa à esquerda; chamadas e jogadas à direita. A mesa fica presa no topo (`position: sticky; top: 0`) quando a lista rola;
  - rodapé alinhado à direita, com 22rem.

### Teste a escrever primeiro
`tela-da-mesa.component.spec.ts` (troque `PessoasFalsas` por peças falsas da mesa e do dado; some `painelAoLado` ao `TelaCelular` falso):
- a mesa recebe as pessoas; `minhaVez` só com chamada sem resposta desta ficha, e não depois de "Agora não";
- `coberta` chega ao dado;
- vazia não mostra o vazio antigo; encerrada não tem mesa e guarda as jogadas;
- com `painelAoLado`, duas colunas; no celular, uma.

`mesa-na-ficha.component.spec.ts`: abrir a janela de rolar cobre a mesa; fechar descobre.

Na tela, com servidor próprio: 390 e 1440, claro e escuro, 2, 5 e 8 pessoas, nome comprido, celular deitado; os três temas em um print cada.

---

## 4. PACOTE FE-230D · Mestre

**Objetivo:** o Painel mostra a mesa, e tocar numa pessoa dá o que se faz com ela.

**Não mudar:** a lista de personagens, "Dano ou cura", chamadas, danos, menu das jogadas, "Mais da mesa", rolar por NPC. O sistema continua sem dizer quem passou.

### Mudanças
**1. `mesa-no-painel.component.ts`**
- `app-pessoas-da-mesa` sai. No topo do conteúdo:
  ```html
  <app-mesa-desenhada [pessoas]="estado.pessoas ?? []" [esperando]="esperando()" [tocavel]="true"
    (tocar)="abrirMenuDaPessoa($event.evento, $event.pessoa, menu)">
    <app-dado-da-mesa lugar="centro" [coberta]="coberta()" />
  </app-mesa-desenhada>
  ```
- Ordem: mesa, "Chamar" e "Rolar", quem quer rolar, erro, lista. As linhas "Duda quer rolar · Chamar" descem para a mesa não pular quando alguém pede.
- O `<app-dado-da-mesa />` do começo continua: é o cartão de quando a mesa não está à vista (gaveta fechada, Painel rolado).
- Novos:
  ```ts
  protected readonly esperando = computed<ReadonlySet<number>>(() => new Set((this.store.estado()?.pedidos ?? [])
    .flatMap((p) => p.respostas.filter((r) => r.situacao === 'ESPERANDO').map((r) => r.fichaId))));
  protected readonly coberta = computed(() => this.quemRola() || !!this.alvo() || !!this.chamando()
    || !!this.dando() || !!this.anulando() || !!this.anteriores());
  ```
- `abrirMenuDaPessoa` usa o `p-menu` que já existe, nesta ordem:
  1. "Chamar" → `abrirChamar([fichaId])`
  2. "Aplicar dano" → `dando.set({ jogada: null, alvo: fichaId })`
  3. "Abrir ficha" → `routerLink: ['/mestre/fichas', fichaId]`

  Os dois primeiros só se a ficha está em `emJogo()`.
- O `app-empty-state` "Nenhuma jogada ainda" sai.
- `.rolavel` no computador: `max-height: max(20rem, calc(100dvh - 44rem))`, porque agora a mesa ocupa o alto da coluna.

**2. `dano-da-mesa.component.ts`**: `readonly alvo = input<number | null>(null)`. No `ngOnInit`, com `alvo`, chame `this.escolher(alvo)`. Sem ele, tudo como hoje.

**3. Apague** `pessoas-da-mesa.component.ts` e o spec, se o FE-230C já estiver integrado. Se não estiver, deixe e diga na entrega. O que o spec provava (imagem antes da foto, fora, quer rolar) tem de estar no spec da mesa desenhada.

### Teste a escrever primeiro
`mesa-no-painel.component.spec.ts`:
- só quem está ESPERANDO entra em `esperando`; quem disse "agora não" ou rolou, não;
- menu da pessoa: os três itens; ficha fora de jogo só tem "Abrir ficha"; "Chamar" abre com ela marcada; "Aplicar dano" abre com ela escolhida;
- cada janela aberta cobre a mesa;
- gaveta fechada no celular não monta a mesa;
- o teste "no celular há respiro" passa a olhar a mesa desenhada.

`dano-da-mesa.component.spec.ts`: com `alvo`, já vem escolhido e lê o corpo; sem `alvo`, nada escolhido.

Na tela: 390 e 1440, claro e escuro, 2, 5 e 8 pessoas.

---

## 5. QA-230 · Teste nas telas
Três navegadores: Mestre 1440, um jogador 390 e outro 1440. Banco próprio. Para 8 pessoas, contas extras entram pela API.

| # | Critério |
|---|---|
| 1 | Os três mostram as mesmas pessoas nos mesmos lugares; entrar mais uma não troca ninguém de lado |
| 2 | Uma jogada cai no centro dos três, nas mesmas faces, com o mesmo total; o total só aparece com o dado parado |
| 3 | O resultado e o dado continuam na mesa até a próxima jogada |
| 4 | Com a tela da mesa fechada, a gaveta fechada ou o Painel rolado, o dado cai no cartão. Nunca nos dois |
| 5 | Abrir e fechar a mesa com o dado no ar não rola de novo |
| 6 | Nunca há mais de um `canvas` de 3D da mesa na página. Depois de 30 jogadas, sem aviso de contexto perdido no console |
| 7 | Chamar dois: o Mestre vê os dois "esperando"; cada chamado vê "sua vez" só em si; quem não foi chamado não vê nada |
| 8 | **Jogada escondida:** na tela e na rede do jogador não muda nada. No Mestre, cai com "Só você vê". "Mostrar a todos" faz cair para os outros |
| 9 | Só o total e dado físico: total no meio, sem dado de jogada anterior |
| 10 | Fechar o navegador de um jogador: em cerca de 2 minutos, "fora agora"; voltando, no mesmo lugar |
| 11 | Pessoa a um toque no Mestre: chamar, aplicar dano, abrir ficha |
| 12 | Movimento reduzido e Chrome sem WebGL: resultado na hora, legível, sem buraco na mesa |
| 13 | 390 e 1440, claro e escuro, três temas, 2, 5 e 8 pessoas: nada sai da largura, nenhum nome por cima de outro |
| 14 | Só com o teclado: chegar à pessoa, abrir o menu e pular o dado. O leitor anuncia o resultado uma vez |
| 15 | Mesa desligada e mesa fechada: ficha e Painel iguais aos de hoje, nenhum pedido `/mesa` |

---

## 6. Fora deste lote
- Bonequinho (etapa seguinte, no lugar da `.figura`), voz, mapa, ordem de turno.
- **Sugestões, só com pedido do dono:** contar a todos quem foi chamado (hoje só o Mestre e o chamado sabem; exige mudar o servidor); mesa grande para o Mestre num segundo monitor.
