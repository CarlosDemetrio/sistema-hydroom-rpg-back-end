# PACOTE ONLINE-3E (FE-230E) · Ficha e mesa ao mesmo tempo, para o jogador

28/12/2026. Análise do Cardeal. Nenhum código do projeto foi escrito ou testado.
Maquete: `docs/tracking/revisao-geral-2026-12/maquetes/ficha-e-mesa.html`, prints em `prints/`. A maquete manda na aparência; este arquivo manda no comportamento.
Vale a parte 0 do `ONLINE-3.md` ("Vale para todos os pacotes" e "Conferir").

## 0. Leia antes

### Três partes, três commits
| Parte | O que entrega | Base | Publica sozinha? |
|---|---|---|---|
| **E1** | **Conserto:** a chamada do Mestre à vista em qualquer altura e aba | `origin/main` (32f40879) ou FE-230C | **Sim, antes de tudo** |
| **E2** | Celular: troca Ficha e Mesa a um toque. Janela de rolar que não perde o digitado | E1 + FE-230C | Sim |
| **E3** | Computador: a mesa ao lado da ficha | E2 | Sim |

- E1 não usa nada das peças novas (230A, B, C). Os arquivos que ele mexe são iguais em `origin/main` e em `b2bb1440`. O FE-230C só somou a linha `[coberta]` em `mesa-na-ficha`: o commit passa de uma base para a outra com conflito pequeno ou nenhum.
- O total deve caber em 2 h. Passou disso, PARE no fim da parte em que estiver e relate.
- **O servidor não muda.**

### O defeito (E1), confirmado em tela
Em `mesa-na-ficha.component.ts`, a `.linha` fica no fluxo da página, no topo. Rolada 500 px, ela está a -426 px, e nada mais avisa da chamada (`dano-prints/ficha.png`, 3º quadro).

### Decidido
| Assunto | Decisão | Por quê |
|---|---|---|
| Lugar da faixa no celular | Fixa, logo acima das abas, 56 px | Fica ao alcance do polegar e no mesmo lugar nas duas telas. As ações fixas, o fim da página, o dado e os avisos já se medem por `--barra-abas-altura`: basta somar a faixa |
| Sexta aba "Mesa" | Não | Com 6 abas em 360 px sobram 60 px para cada; "Vantagens" não cabe em 14 px |
| Faixa presa no topo do celular | Não | Disputa lugar com o seletor de parte e o placar de pontos, que já se prendem ali |
| Altura da faixa | A mesma com e sem chamada | Se crescesse, "Aplicar dano" sairia de baixo do dedo |
| Lado esquerdo da faixa | Sempre a troca, também durante a chamada | Um lugar só para aprender |
| Mesa aberta no celular | Cobre a ficha até a faixa. Faixa e abas continuam à vista | A volta é no mesmo ponto da ida. Tocar numa aba vai direto a ela |
| Fechar a janela de rolar de uma chamada | Guarda o que foi digitado. "Rolar" devolve | Olhar a ficha não custa a chamada |
| Computador, 1280 px ou mais | Mesa em coluna de 366 px, já aberta para quem entrou. Fechável | Como no Painel do Mestre; não cobre nada |
| Computador e tablet, de 768 a 1279 px | Faixa presa no topo. A mesa abre na gaveta de 448 px | Com o menu lateral, não cabem ficha e coluna |
| Mesa grande | Em "Mais", "Ver a mesa grande": a gaveta de 1120 px do FE-230C | Só se a pessoa pedir |

### Não mudar
- Sem mesa aberta: nenhuma diferença na ficha, nenhum pedido `/mesa`.
- Mestre, Painel, `dado-da-mesa`, fila, prazos, visual da mesa desenhada.
- A rolagem sem chamada e a do Mestre: fechar a janela descarta, como hoje.

---

## 1. E1 · A chamada sempre à vista

**Objetivo:** com a mesa aberta, a faixa está na tela em qualquer aba e altura.

### Mudanças
**1. `components/mesa-na-ficha/mesa-na-ficha.component.ts`**

Injete `TelaCelular` (`protected readonly telaCelular`). O `:host` deixa de ser caixa: sem isso o `sticky` só valeria dentro dele, e um `z-index` nele prenderia o dado embaixo das gavetas.
```css
:host { display: contents; }
.linha {
  position: sticky; top: 0; z-index: 10;
  display: flex; align-items: center; gap: 7px;
  height: 56px; padding: 0 12px;
  background: var(--app-cartao);
  border-bottom: 1px solid var(--app-linha);
}
.linha.embaixo {
  position: fixed; inset: auto 0 0 0; z-index: 900;
  box-sizing: content-box;
  padding-bottom: env(safe-area-inset-bottom);
  border-bottom: 0; border-top: 1px solid var(--app-linha);
}
/* as abas já guardam a área segura */
.linha.sobre-abas { bottom: calc(56px + env(safe-area-inset-bottom)); padding-bottom: 0; }
.troca {
  flex: 1; min-width: 0; min-height: 44px;
  display: flex; align-items: center; gap: 10px;
  border: 0; background: none; color: inherit; text-align: left;
}
button.troca { cursor: pointer; }
.troca > span { min-width: 0; }
.troca small, .troca strong {
  display: block; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; line-height: 1.3;
}
.troca small { font-size: 14px; color: var(--app-apagado); }
.troca strong { font-weight: 600; }
/* a recusa não muda a altura da faixa */
.recusa { position: absolute; left: 0; right: 0; top: 100%; background: var(--app-cartao); }
.embaixo .recusa { top: auto; bottom: 100%; }
```
`border-top` com `content-box` dá 57 px: use `box-shadow: 0 -1px var(--app-linha)` no lugar da borda se a soma não fechar com os 56 px do item 2.

Modelo da `.linha`, sem utilitárias `flex` do PrimeFlex:
```html
<div class="linha" [class.embaixo]="telaCelular.celular()"
  [class.sobre-abas]="telaCelular.celular() && !telaCelular.deitado()">
  <!-- sempre na tela, para o leitor ouvir quando a chamada chega sem perder o foco -->
  <span role="status" class="p-hidden-accessible">@if (chamada(); as c) {O Mestre chamou: {{ c.titulo }}@if (outras()) {, mais {{ outras() }}}}</span>
  …
</div>
```
| Situação, nesta ordem | Esquerda | Direita |
|---|---|---|
| Chamada | Troca: "O Mestre chamou" (+ " · mais 1") e o teste em baixo | "Agora não", "Rolar" |
| Sem leitura (`!store.estado()`) | "Não foi possível ler a mesa" | "Tentar de novo" |
| `entrei === false` | "O Mestre abriu a mesa online" | "Entrar" |
| Nenhuma | Troca: "Mesa online" e `resumoDaMesa()` | |

- Troca: `<button type="button" class="troca">` com `pi pi-comments` (`aria-hidden`) e um `span` com `small` e `strong`. Tocar faz `tela.set(true)`. Com chamada e `entrei === false`, é um `div`: ainda não há mesa para abrir.
- `resumoDaMesa()` sem jogada passa de "Mesa online aberta" para "Nenhuma jogada ainda", porque a linha de cima já diz "Mesa online".
- O parágrafo da `recusa` entra na `.linha`, com a classe `recusa`.
- Saída nova, para a ficha reservar o espaço:
  ```ts
  /** A faixa está na tela: a ficha reserva o espaço dela */
  readonly faixa = output<boolean>();
  // no constructor
  effect(() => {
    const ha = this.visivel();
    untracked(() => this.faixa.emit(ha));
  });
  ```

**2. `ficha-detail.component.ts`**
- No `app-mesa-na-ficha`: `(faixa)="faixaDaMesa.set($event)"`.
  ```ts
  /** Some junto com a mesa, que é destruída sem avisar */
  protected readonly faixaDaMesa = linkedSignal({
    source: () => this.comMesa() || this.mesaEmUso(), computation: () => false,
  });
  ```
- `alturaDasAbas` passa a receber a altura (a chamada no `onDestroy` vira `0`):
  ```ts
  effect(() => {
    const pronta = !this.loading() && !this.erro() && !this.somenteResumo();
    const abas = this.abasEmbaixo() && pronta ? 56 : 0;
    const faixa = this.tela.celular() && pronta && this.faixaDaMesa() ? 56 : 0;
    this.alturaDasAbas(abas + faixa);
  });

  private alturaDasAbas(px: number): void {
    const raiz = this.documento.documentElement;
    if (px) raiz.style.setProperty('--barra-abas-altura', `calc(${px}px + env(safe-area-inset-bottom))`);
    else raiz.style.removeProperty('--barra-abas-altura');
  }
  ```
  Só com isso, `app-barra-acoes`, o fim da página, o cartão do dado e o aviso do rodapé sobem. Não mexa neles.
- No computador o placar de pontos também se prende no topo e ficaria atrás da faixa. Ponha `[style.--faixa-topo]="faixaDaMesa() && !tela.celular() ? '56px' : null"` na `div.corpo` e, na regra que já existe:
  ```css
  app-ficha-atributos-tab, app-ficha-vantagens-tab { --placar-topo: var(--faixa-topo, 0px); }
  ```
  A do `@media (max-width: 767px)` continua depois dela e vence no celular.

### Teste a escrever primeiro
`mesa-na-ficha.component.spec.ts` (forneça `TelaCelular` falso, com `celular` e `deitado`):
- celular: a linha tem `embaixo` e `sobre-abas`; deitado, só `embaixo`; computador, nenhuma;
- com chamada: a troca abre a mesa, "Rolar" abre a janela e "Agora não" responde, cada um só o seu;
- `faixa` avisa verdadeiro com a mesa aberta e falso quando encerra;
- chamada com `entrei: false`: não há botão de troca, há "Rolar".

Os testes de hoje que comparam o texto inteiro da linha ("Mesa online aberta›" e parecidos) mudam só no texto. Nenhum some.

`ficha-detail.mesa.spec.ts`:
- celular: com a faixa, `--barra-abas-altura` é `calc(112px + …)`; mesa encerrada, volta a `calc(56px + …)`; ao destruir a tela, sai;
- o teste "mesmo HTML" com a mesa fechada passa sem mudança.

### Critérios na tela (E1)
| # | Critério |
|---|---|
| 1 | 390 px, nas cinco abas, no topo, no meio e no fim da página: o Mestre chama e a chamada aparece sem rolar, com "Rolar" tocável |
| 2 | Na Sessão, as ações ficam logo acima da faixa. Nada se cobre, e a chegada da chamada não move "Aplicar dano" |
| 3 | O último item de cada aba aparece inteiro acima das barras |
| 4 | O dado de um colega cai acima da faixa e das ações |
| 5 | 1440 px com a página rolada: a faixa está no topo, e o placar de pontos da aba Ficha logo abaixo dela |
| 6 | Celular deitado e 360 px: "Agora não" e "Rolar" inteiros; só o nome do teste corta, com reticências |
| 7 | Gaveta, diálogo e janela de rolar continuam por cima da faixa |
| 8 | Mesa fechada ou desligada: ficha igual à de hoje |

---

## 2. E2 · Celular: ida e volta a um toque

**Objetivo:** ir à mesa e voltar pelo mesmo ponto, caindo na mesma aba e altura, sem perder o que se digitou.

### Mudanças
**1. `tela-da-mesa.component.ts`**
- Gaveta no celular:
  ```ts
  protected readonly altura = 'calc(100dvh - var(--barra-abas-altura, 0px))';
  ```
  ```html
  [style]="telaCelular.celular() ? { height: altura, bottom: 'var(--barra-abas-altura, 0px)' } : …"
  [maskStyle]="telaCelular.celular() ? { height: altura } : null"
  [motionOptions]="{ disabled: telaCelular.celular() }"
  ```
  O fundo da gaveta para na faixa: por isso faixa e abas seguem tocáveis. Sem animação, porque ela subiria por cima das abas. A rolagem da página continua travada (`blockScroll`), e é o que guarda a altura.
  Confira na tela que `disabled` não deixa o fundo preso depois de fechar. Se deixar, PARE e relate.
- Rodapé com chamada: "Agora não" (texto, secundário) ao lado de "Rolar {teste}", que ocupa o resto. "Agora não" usa o `pedir` daqui e, dando certo, `adiou.emit(c.id)`:
  ```ts
  readonly adiou = output<string>();
  protected agoraNao(c: Chamada): void {
    this.pedir(this.api.agoraNao(this.jogoId(), c.id, this.fichaId()), () => this.adiou.emit(c.id));
  }
  ```

**2. `mesa-na-ficha.component.ts`**
- Entrada `readonly aba = input('')`, o nome da aba aberta. A ficha passa o `rotulo` de `ABAS`.
- Com `tela()` aberta no celular, a faixa inteira é a volta, com chamada ou sem: `pi pi-arrow-left`, "Voltar à ficha" e o nome da aba. A chamada está no rodapé da mesa, logo acima.
- `(adiou)` soma o id a `adiadas`.
- Para a ficha:
  ```ts
  /** Fecha a mesa que cobre a ficha; falso se não havia o que fechar */
  voltarAFicha(): boolean {
    if (!this.telaCelular.celular() || !this.tela()) return false;
    this.tela.set(false);
    return true;
  }
  ```
- Janela guardada:
  ```ts
  /** A janela da chamada, fora da vista e com o que foi digitado */
  protected readonly guardada = linkedSignal({ source: this.fichaId, computation: () => false });

  protected rolar(chamada: Chamada | null): void {
    this.guardada.set(false);
    if (chamada && this.janela()?.chamada?.id === chamada.id) return;
    this.janela.set({ chamada });
  }
  protected verFicha(): void {
    this.guardada.set(true);
    this.tela.set(false);
  }
  ```
  No E3, `verFicha` no computador fecha só a mesa grande; a coluna fica.
- A chamada guardada some se o Mestre a cancelou ou encerrou a mesa. "Agora não" **não** apaga, porque ela continua na lista da mesa:
  ```ts
  effect(() => {
    const id = this.janela()?.chamada?.id;
    const estado = this.store.estado();
    if (!id || !this.guardada() || !estado || estado.chamadas?.some((c) => c.id === id)) return;
    untracked(() => this.janela.set(null));
  });
  ```
- `coberta` e `emUso` contam a janela só à vista: `janela() !== null && !guardada()`.
- No modelo:
  ```html
  @if (janela(); as j) {
    <app-rolar-na-mesa … [escondida]="guardada()" (guardar)="guardada.set(true)" (verFicha)="verFicha()" />
  }
  ```
  `@if` com objeto novo e o componente no lugar não o recria. Ao trocar de uma chamada para outra, use `@for (j of janela() ? [janela()!] : []; track j)` para a segunda não herdar o digitado da primeira.

**3. `shared/components/mesa/rolar-na-mesa.component.ts`** (também é do Mestre)
- `readonly escondida = input(false); readonly guardar = output<void>(); readonly verFicha = output<void>();`
- `app-janela-da-carteira` dentro de `@if (!escondida())`. O estado mora no componente, que continua vivo.
- `podeGuardar = computed(() => !!this.chamada() && !this.mestre() && this.envio() !== 'encerrada')`.
- O `(fechar)` da janela, que é X, toque fora e voltar do celular, chama:
  ```ts
  protected fecharJanela(): void {
    if (this.podeGuardar()) this.guardar.emit();
    else this.sair();
  }
  ```
  `sair()` continua no fim da jogada e no botão "Fechar" de mesa encerrada.
- Na linha "Ajuste do Mestre", à direita: botão de texto "Ver a ficha", só com `podeGuardar()`, desabilitado enquanto envia.
- Ganho: em "Sem resposta do servidor", fechar guarda a mesma chave. Voltar e tocar em "Tentar de novo" não rola duas vezes.

**4. `ficha-detail.component.ts`**
- `[aba]="nomeDaAba()"` no `app-mesa-na-ficha`, e `private readonly mesaOnline = viewChild(MesaNaFichaComponent)`.
- `<p-tablist (click)="mesaOnline()?.voltarAFicha()">`: tocar na aba já aberta também volta. O sinal precisa ser visível ao modelo (`protected`).
- Trocar de aba com a mesa aberta grava o endereço, e a gaveta tem uma entrada no histórico: primeiro ela sai.
  ```ts
  protected onTabChange(valor: unknown): void {
    const aba = ABAS.find((a) => a.id === valor)?.id;
    if (!aba || aba === this.abaAtiva()) return;
    if (!this.mesaOnline()?.voltarAFicha()) return this.abrirAba(aba);
    // `depois` só espera a entrada da mesa sair do histórico se a gaveta já tiver sido desmontada
    afterNextRender(() => this.voltarFecha.depois(() => this.abrirAba(aba)), { injector: this.injetorDaTela });
  }
  ```
  `voltarFecha` é o `VoltarFechaService`.

### Teste a escrever primeiro
`rolar-na-mesa.component.spec.ts`:
- com chamada de jogador: digitar, fechar pelo X, esconder e mostrar de novo traz o valor digitado e o modo físico;
- em "Sem resposta", esconder e mostrar mantém a chave do pedido;
- sem chamada, e do Mestre com chamada: fechar emite `fechar`, e não há "Ver a ficha".

`mesa-na-ficha.component.spec.ts`:
- celular com a tela aberta: a faixa diz "Voltar à ficha" e a aba; tocar fecha a mesa e não chama `sair`;
- guardar, tocar em "Rolar" da mesma chamada: a **mesma** janela. Outra chamada: janela nova;
- guardada e a chamada some do estado: a janela some. "Agora não": não some;
- guardada não conta em `emUso` nem em `coberta`;
- "Ver a ficha" com a mesa aberta por baixo fecha as duas.

`tela-da-mesa.component.spec.ts`: "Agora não" só com chamada sem resposta; responde e emite `adiou`; recusa aparece no rodapé.
`ficha-detail.mesa.spec.ts`: com a mesa aberta, tocar em outra aba fecha a mesa e abre a aba.

### Critérios na tela (E2)
| # | Critério |
|---|---|
| 9 | Nas cinco abas, com a página rolada: ir à mesa e voltar cai na mesma aba e no mesmo `scrollY`. O botão de ida e o de volta ocupam o mesmo lugar |
| 10 | Da mesa, tocar em "Mochila" abre a Mochila. O voltar do celular em seguida sai da ficha, e não reabre a mesa |
| 11 | O voltar do celular com a mesa aberta volta à ficha e não sai da mesa |
| 12 | Mesa aberta, chamada, "Digitar dado físico", 14, "Ver a ficha": ficha à vista com a chamada na faixa. Trocar de aba, "Rolar": o 14 está lá. Enviar grava uma jogada só |
| 13 | O mesmo fechando a janela pelo X, por fora e pelo voltar |
| 14 | A página não rola atrás da mesa, e depois de fechar rola e responde ao toque |
| 15 | Mestre encerra com a mesa aberta: o aviso aparece e as abas levam de volta à ficha |

---

## 3. E3 · Computador: a mesa ao lado

**Objetivo:** com 1280 px ou mais, ficha e mesa usáveis juntas.

### Mudanças
**1. `mesa-na-ficha.component.ts`**
- `tela` deixa de ser gravável direto. `tela.set(x)` vira `escolha.set(x)`:
  ```ts
  /** Nulo: a pessoa ainda não escolheu. No computador largo, quem entrou já vê a mesa ao lado */
  private readonly escolha = linkedSignal<number, boolean | null>({ source: this.fichaId, computation: () => null });
  protected readonly cabeAoLado = computed(() => !this.telaCelular.celular() && this.telaCelular.duasListas());
  protected readonly tela = computed(() => {
    const e = this.store.estado();
    return this.escolha() ?? (this.cabeAoLado() && !!e?.aberta && e.entrei !== false);
  });
  protected readonly grande = linkedSignal({ source: this.fichaId, computation: () => false });
  protected readonly naColuna = computed(() => this.tela() && this.cabeAoLado());
  readonly aoLado = output<boolean>(); // por effect, como `faixa`
  ```
- `emUso` conta a tela só quando a pessoa a abriu (`escolha() === true`). Assim, a coluna que abriu sozinha some com a mesa encerrada, e a aberta por ela fica para ler, como hoje.
- `host: { '[class.ao-lado]': 'naColuna()' }`, com `:host(.ao-lado) { display: block; min-width: 0; }`.
- A faixa não aparece com `naColuna()`: a chamada está no rodapé da coluna, sempre à vista. `faixa` emite `visivel() && !naColuna()`.
- `<app-tela-da-mesa [emColuna]="naColuna() && !grande()" (ampliar)="grande.set(true)" (fechar)="grande() ? grande.set(false) : escolha.set(false)">`. **Uma instância só:** duas mesas teriam dois centros brigando pelo dado.
- `verFicha()`: `grande.set(false)` e, fora da coluna, `escolha.set(false)`.

**2. `tela-da-mesa.component.ts`**
- `readonly emColuna = input(false); readonly ampliar = output<void>();`
- Cabeçalho, conteúdo e rodapé viram `ng-template` usados pela gaveta e pela coluna, como já faz `mesa-no-painel.component.ts`:
  ```html
  @if (emColuna()) {
    <aside class="coluna" aria-label="Mesa online">
      <div class="cabeca"> …cabeçalho… <button pButton … aria-label="Fechar"><i class="pi pi-times" aria-hidden="true"></i></button></div>
      <div class="meio"> …conteúdo… </div>
      <div class="pe"> …rodapé… </div>
    </aside>
  } @else { <p-drawer …> }
  ```
  ```css
  .coluna {
    position: sticky; top: 0;
    height: calc(100dvh - 74px); /* o cabeçalho do aplicativo, que rola com a página */
    display: flex; flex-direction: column;
    background: var(--app-cartao);
    border-left: 1px solid var(--app-linha);
  }
  .meio { flex: 1; min-height: 0; overflow-y: auto; padding: 0 14px 10px; }
  .cabeca { display: flex; align-items: center; padding: 6px 6px 4px 14px; }
  .pe { padding: 10px 14px; border-top: 1px solid var(--app-linha); }
  ```
- `lado()` (duas colunas, 1120 px) passa a ser `!emColuna() && !celular() && duasListas()`. De 768 a 1279 px a gaveta tem 448 px.
- "Mais" ganha "Ver a mesa grande" (`pi pi-window-maximize`) antes de "Sair da mesa", só com `emColuna()`. `itens` vira `computed`.

**3. `ficha-detail.component.ts`**
- Envolva `app-mesa-na-ficha`, `app-ficha-header`, `app-ficha-ajustes` da Glória e `.corpo` numa `div.ficha-e-mesa` com `[class.lado-a-lado]="mesaAoLado()"`. `mesaAoLado` é um `linkedSignal` igual a `faixaDaMesa`, alimentado por `(aoLado)`.
  ```css
  /* a sobra vai para a última linha: sem isso a coluna alta esticaria o cabeçalho */
  .lado-a-lado { display: grid; grid-template-columns: minmax(0, 1fr) 366px; grid-template-rows: auto auto 1fr; }
  .lado-a-lado > * { grid-column: 1; min-width: 0; }
  .lado-a-lado > app-ficha-header { grid-row: 1; }
  .lado-a-lado > app-ficha-ajustes { grid-row: 2; }
  .lado-a-lado > .corpo { grid-row: 3; width: 100%; }
  .lado-a-lado > app-mesa-na-ficha { grid-column: 2; grid-row: 1 / -1; }
  ```
- Aba Ficha em uma coluna quando a mesa aperta: `emColunas = fichaEmColunas() && !mostrarPainelNpc() && (!mesaAoLado() || tela.larga())`.

### Teste a escrever primeiro
`mesa-na-ficha.component.spec.ts` (some `duasListas` ao `TelaCelular` falso):
- 1280 px ou mais: quem entrou vê a mesa sem tocar; quem não entrou vê "Entrar"; fechar traz a faixa, e tocar nela traz a coluna;
- 768 a 1279 px e celular: não abre sozinha;
- com a coluna, sem faixa; `faixa` e `aoLado` avisam o certo;
- grande: uma só `app-tela-da-mesa`; fechar volta à coluna;
- encerrada: a coluna que abriu sozinha some; a aberta pela pessoa fica.

`tela-da-mesa.component.spec.ts`: em coluna não há `p-drawer` nem fundo; "Ver a mesa grande" só em coluna. O teste das duas colunas passa a usar `duasListas`.
`ficha-detail.mesa.spec.ts`: a classe `lado-a-lado` entra com `aoLado` e sai com a mesa encerrada.

### Critérios na tela (E3)
| # | Critério |
|---|---|
| 16 | 1440 e 1280 px: rolar a ficha, trocar de aba e dar dano com a mesa à vista. Nada sai da largura nas cinco abas |
| 17 | Com a página rolada e a mesa ao lado, "Rolar {teste}" continua à vista |
| 18 | Colega rola: o dado cai na coluna, e não por cima da ficha. Nunca há mais de um `canvas` de 3D da mesa |
| 19 | Fechar a coluna: a ficha volta à largura de sempre e a faixa aparece. Mesa grande só por "Mais"; fechar volta à coluna |
| 20 | "Ver a ficha" na janela: o diálogo some, a ficha responde, "Rolar" na coluna traz de volta o digitado |
| 21 | 1024 px: faixa no topo e gaveta de 448 px |
| 22 | Encerrar a mesa: a ficha volta a ocupar tudo, sem buraco à direita |

---

## 4. Conferir e entregar
```bash
/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/testar.sh <specs da parte>
npm run -s tipos
npx eslint <arquivos mexidos>
```
Rode sempre `mesa-na-ficha`, `ficha-detail.mesa` e `ficha-detail.component`. No E2, também `rolar-na-mesa`, `tela-da-mesa` e, porque a janela é do Mestre também, `mesa-no-painel`.

Prints de cada parte: 390 e 1440, claro e escuro, com servidor e banco próprios. No E3, também 1280.
Entrega: hash de cada parte, `git diff --stat`, saída dos comandos e linha final do `jev-gate`.

## 5. Limites que ficam
- Uma janela guardada por vez: rolar a segunda chamada descarta o digitado da primeira.
- Com uma gaveta ou diálogo da ficha aberto, a faixa fica atrás dele até fechar.
- A faixa ocupa 56 px do celular enquanto a mesa está aberta (hoje são 52 px, só no topo da página).
