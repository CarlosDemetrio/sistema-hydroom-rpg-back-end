# UX-JOGADOR-1 · Pacotes de construção

Origem: `achados/UX-JOGADOR-1.md`.

- **Parte 1 (P1 a P5):** não depende de decisão. Pode começar.
- **Parte 2 (A1, A2, B1, B3+A8):** espera o dono. Cada pacote sai inteiro sem afetar os outros.

**Base lida.** Servidor em `wt-be-juncao` (78f73bc4). Telas em `wt-fe-juncao`, pedida em 9b622f4a; durante a leitura a pasta avançou para 87d6364a, com mudanças de outro agente ainda sem commit. As linhas citadas com `~` podem ter andado: **localize pelo nome da função**. Tudo aqui foi lido no código; nenhum teste foi rodado.

Não estão aqui, porque são do `UX-JOGADOR-2.md`: personagem morto só leitura (C1), redistribuir pontos (B2), "Usar como retrato".

---

## 1. Ordem e divisão

| Pacote | O que entrega | Repositório | Começa depois de | Tamanho |
| --- | --- | --- | --- | --- |
| P1 | Criação: A3, A4, C2, C3, C4, C5 e o convite do retrato (A5) | telas | nada | grande |
| P2 | Conta guarda tema, claro ou escuro e cor dos dados (A6) | servidor | nada | pequeno |
| P3 | Telas da A6 e mãos de dados (A7) | telas | pode construir já; publicar depois do P2 | médio |
| P4 | Jogos, Início, lista, ficha vazia, Perfil: C7 a C11 | telas | nada | pequeno |
| P5 | Ficha aberta: janela Duplicar (C6) e caminho até o retrato (A5) | telas | nada | pequeno |
| A1-S, A1-T | Sair do jogo | servidor, telas | A1-T: P4 e A1-S | pequeno, pequeno |
| A2 | Gênero, índole e presença vazios | telas | P1 | pequeno |
| R-S | As duas regras novas (B1 e B3), no servidor | servidor | S0 e S1 do Bigodinho | médio |
| R-T | As duas regras nas telas | telas | R-S, P5, T0 e T3 do Bigodinho | médio |

P1, P2, P3, P4 e P5 andam juntos: nenhum arquivo aparece em dois deles.

### Dono de cada arquivo na Parte 1

| Pacote | Arquivos (e os `.spec.ts` deles) |
| --- | --- |
| P1 | `ficha-form/ficha-wizard.component.ts`, `ficha-form/kit-inicial.ts`, `ficha-form/steps/step-identificacao/**`, `steps/step-atributos/**`, `steps/step-revisao/**` |
| P2 | servidor: `Usuario`, `UsuarioService`, `UsuarioController`, `UsuarioResponse` e arquivos novos |
| P3 | `services/theme.service.ts`, `services/auth.service.ts` (só o tipo), `app.ts`, `shared/components/aparencia/**`, `shared/components/dado/aparencia-do-dado.ts`, `shared/components/dado/cor-dos-dados.component.ts`, `features/dados/**`, `core/services/rolagens.service.ts` e arquivos novos |
| P4 | `pages/dashboard/dashboard.component.ts`, `pages/profile/profile.component.ts`, `shared/ajuda/ajuda.textos.ts` (só `jogador.jogos`), `shared/components/baixar-ficha-vazia.component.ts`, `fichas-list/**`, `jogos-disponiveis/**` |
| P5 | `ficha-detail/ficha-detail.component.ts`, `ficha-detail/components/ficha-header/**` |

### Arquivos em comum com o UX-JOGADOR-2, e em que ordem

| Arquivo | Meu | Dele | Ordem |
| --- | --- | --- | --- |
| `ficha-detail.component.ts` | P5; depois R-T | T3 | **P5 → T3 → R-T** |
| `ficha-header.component.ts` | P5 | T3 (entrada `mexe`) | **P5 → T3** |
| `ficha-wizard.component.ts` | P1; depois A2 (só spec) | T3 | **P1 → T3** |
| `steps/step-atributos/**` | P1 (botão do peso) | T3 (mínimo por linha) | **P1 → T3** |
| `ajuda.textos.ts` | P4 (uma entrada); depois R-T | T0 | **P4 → T0 → R-T** |
| `partes-jogo.service.ts`, `regras-config.component.ts` | R-T | T0 | **T0 → R-T** |
| `RegrasJogo`, `PartesDoJogo`, `PartesDoJogoService`, `RegrasJogoService`, os dois DTOs, `ConfigExportResponse`, `ConfigExportImportService`, `JogoDuplicacaoService`, `GameConfigInitializerService` | R-S | S0 | **S0 → R-S** |
| `FichaService.java` | R-S | S1 | **S1 → R-S** |

- Sem arquivo em comum: P2, P3, A1-S e A1-T. O T1 dele usa `rolagens.mao.set(...)`, que o P3 mantém igual.
- Se o T3 ou o T0 já tiver entrado quando P1, P4 ou P5 começar, o meu parte da base com ele. Nunca os dois abertos ao mesmo tempo no mesmo arquivo.
- A2 e `steps/step-vantagens` (T5) não se cruzam.

---

## 2. Vale para todos

**Repo, branch e worktree:** uma worktree por pacote, criada pelo Orquestrador. `wt-be-juncao` e `wt-fe-juncao` não se editam.

**Não mudar:** nada fora do pacote. Rolar dado não muda ficha. XP é do Mestre. Vantagem só se desfaz no rascunho. Ficha não se apaga. Visual padrão do PrimeNG, sem CSS por cima.

**Banco:** sem Flyway. Coluna nova é anulável, com o comentário "Nulo é …", e o nulo mantém o que existe hoje.

**Verificação do servidor** (um por vez, na fila):
```
scripts/qa/testar.sh NomeDaClasse OutraClasse
scripts/qa/um-teste.sh ./mvnw -q test        # suíte, só no fim
```
**Verificação das telas:**
```
scripts/qa/testar.sh src/app/caminho/arquivo.spec.ts
npm run lint
scripts/qa/um-teste.sh npx ng build > build.log
```
Se a worktree de telas não tiver `scripts/qa`, usar o caminho completo do script do servidor.

**Pronto quando:** testes verdes e `jev-decide gate` COMPLETE ≥ 0,90. Tela aceita em 390 px antes do computador, toques de 44 px, conferida com `PADROES-UI.md`.

**Se algo não bater com o pacote: PARE e reporte. Não improvise.**

**Commit:** semântico, em português, autoria só do dono, sem citar IA.

**Entrega:** hash, `diff --stat`, saída dos comandos e veredito do gate.

---

# PARTE 1 · SEM DECISÃO

Raiz das telas: `src/app`. `FF` = `features/jogador/pages/ficha-form`. `FD` = `features/jogador/pages/ficha-detail`.

## PACOTE UXJ1-P1 · Criação do personagem

**Objetivo:** quem cria entende o que foi sorteado, o que falta, de onde vem o peso e onde pôr o retrato.

**Não mudar:**
- O que impede ou não finalizar.
- A retomada de rascunho (`ondeParou` para RASCUNHO) e o endereço com `?passo=`.
- Onde abre a edição do Mestre e a de NPC: continuam em Atributos.
- Gênero, índole e presença preenchidos sozinhos (é o pacote A2).
- As classes que cada raça permite, e quem pode escolher classe insólita.

### 1. A3: "Sortear pela raça", quantas vezes quiser
`FF/steps/step-identificacao/aparencia-campos.component.ts`

Hoje `preencher()` chama `sugerirAparencia(this.raca(), this.atual())`, que só preenche campo vazio. Depois do primeiro toque não há vazio e o botão some.

- Rótulo: `Sortear pela raça`. Depois de sortear, `Sortear de novo`.
- Guardar o que saiu do sorteio, para um novo toque trocar **só isso**. O que a pessoa digitou nunca muda:
```ts
/** O que o último sorteio pôs. Valor diferente do guardado foi mudado pela pessoa. */
private readonly sorteado = signal<Partial<Aparencia>>({});

private semOSorteio(): Aparencia {
  const base = { ...this.atual() };
  for (const campo of CAMPOS_OBRIGATORIOS) {
    if (campo in this.sorteado() && base[campo] === this.sorteado()[campo]) {
      Object.assign(base, { [campo]: null });
    }
  }
  return base;
}
```
- `podePreencher()` compara com `semOSorteio()`, e não com o valor da tela. `preencher()` sorteia a partir dela, grava em `sorteado` os campos postos agora e emite uma vez.
- `camposPreenchiveis` hoje compara com o valor atual: passar a receber a base como parâmetro.
- Trocar de raça zera `sorteado`: os valores antigos ficam, como hoje.
- Frase: `Sorteado: altura, idade e olhos. Você pode mudar.` no lugar de `Preenchido: …`.
- Se a raça só admite um valor em todos os campos, o botão continua e o resultado é igual. Está certo.
- Não mexer em `sugerirAparencia`.

### 2. A4: outra cor se pede ao Mestre
Mesmo arquivo, `#campoCor`. Hoje a lista é fechada para o jogador (`[editable]="isMestre()"`) e nada diz isso.

Uma linha só, logo depois do `@for (cor of cores …)`, dentro do `.grid`:
```html
@if (!isMestre() && (temLista('olhos') || temLista('cabelo'))) {
  <small class="col-12 pt-0 text-color-secondary">Só aparecem as cores da raça. Quer outra? Peça ao Mestre.</small>
}
```

### 3. C2: raça sem classe avisa antes da escolha
`FF/steps/step-identificacao/step-identificacao.component.ts`

`classesFiltradas` recebe todas as classes do jogo, então dá para calcular por raça:
```ts
/** Raças que o jogador não consegue levar adiante sozinho */
private readonly soComOMestre = computed(() => new Set(
  this.isMestre() || !this.classesFiltradas().length ? [] : this.racas()
    .filter((r) => !classesParaEscolher(this.classesFiltradas(), r, false, null).length)
    .map((r) => r.id)));
```
- `racasNaLista`: essas raças vão para o fim, mantendo a ordem entre si. O resumo delas vira `Só com o Mestre · <resumo de hoje>`, no texto e em `comLeitura` (o leitor de tela também ouve). Usar o `resumo` da própria opção no `#item`, no lugar de `resumoRaca(r)`.
- A raça continua podendo ser escolhida, e a mensagem de hoje depois da escolha fica igual.
- Para o Mestre, nada muda.

### 4. C3: Editar abre em "Quem é"
`FF/ficha-wizard.component.ts`, `ondeParou`:
```ts
if (this.ehNpc()) return 2;
if (this.status() !== 'RASCUNHO') return this.ehMestre() ? 2 : 1;
```
Atualizar o comentário. A ordem `passoPedido ?? guardado?.passo ?? ondeParou(...)` fica.

Testes que abrem ficha `ATIVA` como jogador e contavam com o passo 2: rodar o spec inteiro. Se o teste não é sobre a abertura, acrescentar `query: { passo: '2' }`; não mudar o que ele afirma.

### 5. C4: o que falta e o que pode esperar
`FF/kit-inicial.ts`, `textoDoQueFalta`. Cada opção tem `categoria`:
```ts
const NOME_DA_CATEGORIA: Record<string, string> = { ARMA: 'a arma', ARMADURA: 'a armadura', ACESSORIO: 'o acessório' };
```
- Se todas as opções do grupo têm a mesma categoria conhecida: `a arma`. Se dois grupos em falta dariam o mesmo nome: `a arma (grupo 1)` e `a arma (grupo 2)`.
- Senão, o texto de hoje: `grupo 1 de Guerreiro`.
- Resultado: `Falta escolher: a arma.` O começo `Falta escolher:` não muda. Botão e revisão usam a mesma função.

`FF/steps/step-revisao/step-revisao.component.ts`: juntar os avisos em dois blocos, nesta ordem, com `h3`:
- **Falta para finalizar** (`severity="warn"`): `pendencias()`, `excessos()`, `faltaNoKit()`.
- **Pode deixar para depois** (`severity="secondary"`): `sobras()`.
- Bloco sem aviso não aparece. O aviso de peso (`app-aviso-carga`) fica fora dos dois, como está.
- Os botões e o que eles emitem não mudam.
- Editando (`naEdicao()`), o primeiro título é `Falta para salvar`.

### 6. C5: o peso vem dos itens iniciais
`FF/steps/step-atributos/step-atributos.component.ts`. O rodapé do atributo já diz "Excesso de peso −2 (dos itens iniciais)". Falta dizer uma vez, em cima, e levar até lá.
```ts
readonly verItens = output<void>();
/** O kit pesa mais do que o personagem carrega */
protected readonly pesoDoKit = computed(() => this.itensDoKit()
  && (this.calculo()?.atributos ?? []).some((a) => a.origens?.some((o) => o.origem === 'CONDICAO' && o.nome === 'Excesso de peso')));
```
Entre a barra de saldo e a lista:
```html
@if (pesoDoKit()) {
  <p-message severity="info" styleClass="w-full mt-2">
    <div class="flex flex-wrap align-items-center gap-2">
      <span>Os itens iniciais pesam mais do que o personagem carrega. Veja o que veio neles.</span>
      <p-button label="Ver itens iniciais" severity="secondary" [outlined]="true" [style]="{ minHeight: '44px' }" (onClick)="verItens.emit()" />
    </div>
  </p-message>
}
```
- Não citar "Força": o Mestre escolhe qual atributo vale para a carga.
- No assistente: `(verItens)="irPara(numeracao().equipamentos!)"`, só se o passo Equipamentos existir. **Não** usar `irParaEscolha()`, que rola até um grupo pendente. `irPara` já grava o que mudou antes de sair do passo.

### 7. A5: convite do retrato ao finalizar
`ficha-wizard.component.ts`, `concluir()`, no `next`. Hoje sai um aviso rápido e abre a ficha.
- Só quando o status era RASCUNHO e não é NPC: antes de navegar, `confirm` com a chave `finalizar`, que já existe:
  - Título: `${nome} está pronto`
  - Texto: `Quer pôr um retrato agora? Dá para fazer isso depois, em Diário, Imagens.`
  - Aceitar: `Pôr retrato`. Recusar: `Agora não` (secundário).
- `Pôr retrato` abre a ficha em `?aba=diario&secao=imagens`; `Agora não` (e fechar a janela) abre a ficha como hoje. As duas saídas por `abrirNoLugarDaCriacao`, que ganha um segundo parâmetro opcional `queryParams`.
- `liberado = true` e `apagarRascunho(...)` acontecem **antes** da janela: fechar o navegador nessa hora não traz o rascunho de volta.
- O endereço `secao=imagens` é lido pelo P5. Sem o P5, abre o Diário em Anotações: não quebra.
- Edição e NPC: igual a hoje.

**Teste a escrever primeiro:** `aparencia-campos.component.spec.ts`
1. Dado olhos digitados "verdes" e o resto vazio, quando toco em "Sortear pela raça" e depois em "Sortear de novo", então altura e idade são emitidas duas vezes dentro da faixa e os olhos seguem "verdes".
2. Dado que sorteei e mudei a idade à mão, quando sorteio de novo, então a idade fica.
3. Raça com lista e jogador: aparece "Peça ao Mestre". Mestre, ou raça sem lista: não aparece.

O teste atual "some quando não há o que preencher e sem raça" continua valendo: valores digitados não são sorteio.

Depois:
- `step-identificacao`: raça cujas classes são todas insólitas ou nenhuma vai para o fim com "Só com o Mestre"; para o Mestre, não.
- `ficha-wizard`: ficha ATIVA do jogador abre no 1; a do Mestre e o NPC, no 2; `?passo=2` abre no 2; finalizar pergunta do retrato e cada resposta leva ao endereço certo.
- `kit-inicial`: grupo só de armas diz "a arma"; grupo misto mantém "grupo 1 de Guerreiro"; dois grupos de arma não se confundem.
- `step-revisao`: sobra fica em "Pode deixar para depois"; sem falta, o primeiro título não aparece.
- `step-atributos`: o aviso aparece só com excesso e `itensDoKit`; o botão emite.

**Critério na tela (390 px):**
- Sortear três vezes seguidas muda os números e nunca o que foi digitado.
- Na lista de raças, Karzarcryer e Anakarys estão no fim, com "Só com o Mestre".
- Editar, pela lista e pela ficha, abre em "Quem é".
- Na Revisão, sobra de ponto não parece erro, e lê-se "Falta escolher: a arma."
- Espadart: o passo Atributos diz de onde vem o peso, e o botão leva aos itens.
- Finalizar, "Pôr retrato", cai em Imagens (com o P5 na base).

**Verificação:** `testar.sh` com os specs de `aparencia-campos`, `step-identificacao`, `step-atributos`, `step-revisao`, `ficha-wizard.component` e `ficha-wizard.saida`, mais o de `kit-inicial` se existir (senão, criar).

---

## PACOTE UXJ1-P2 · A conta guarda a aparência (servidor)

**Objetivo:** a conta guarda tema, claro ou escuro e cor dos dados, e devolve no `/usuarios/me`.

**Não mudar:** `PUT /usuarios/me` (nome), a resposta reduzida da conta pendente, a lista de usuários do administrador e o que os outros jogadores recebem.

Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Mudanças:**
- `model/PreferenciasDoUsuario.java` (novo):
```java
/** Escolhas de aparência da conta. Campo nulo: a pessoa nunca escolheu. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PreferenciasDoUsuario(String tema, String aparencia, DadoEscolhido dado) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DadoEscolhido(String modelo, String corDado, String corNumero) {}
}
```
- `model/PreferenciasDoUsuarioConverter.java` (novo): copiar `ConfigConflitoConverter`, que grava JSON numa coluna e devolve nulo para vazio.
- `model/Usuario.java`:
```java
/** Nulo: nunca escolheu; vale o do aparelho. */
@Convert(converter = PreferenciasDoUsuarioConverter.class)
@Column(name = "preferencias", columnDefinition = "TEXT")
private PreferenciasDoUsuario preferencias;
```
- `dto/request/AtualizarPreferenciasRequest.java` (novo). O servidor confere o formato, e **não** a lista de temas, que mora nas telas:
```java
public record AtualizarPreferenciasRequest(
    @Pattern(regexp = "[a-z0-9-]{1,30}", message = "Tema inválido") String tema,
    @Pattern(regexp = "claro|escuro|aparelho", message = "Aparência inválida") String aparencia,
    @Valid Dado dado) {
    public record Dado(
        @NotNull @Pattern(regexp = "[a-z0-9-]{1,30}", message = "Modelo inválido") String modelo,
        @NotNull @Pattern(regexp = "#[0-9a-fA-F]{6}", message = "Cor inválida") String corDado,
        @NotNull @Pattern(regexp = "#[0-9a-fA-F]{6}", message = "Cor inválida") String corNumero) {}
}
```
  Conferir em `src/app/theme/temas/index.ts` das telas: hoje são `escama`, `runa` e `animus`, e cabem no padrão.
- `UsuarioService.atualizarPreferencias(request)`: `@Transactional`. **Campo nulo mantém o gravado**, para um aparelho não apagar o que outro escolheu. O `dado` vai inteiro.
- `UsuarioController`: `PUT /me/preferencias`, `@PreAuthorize("isAuthenticated()")`, devolve 200 com as preferências resultantes.
- `UsuarioResponse`: campo `preferencias`, preenchido só em `buscarAtualComContexto`. No `UsuarioMapper`, ignorar (`@Mapping(target = "preferencias", ignore = true)`), para não sair em nenhuma outra resposta.

**Teste a escrever primeiro:** `UsuarioServiceIntegrationTest`
1. Dado um usuário novo, então `preferencias` vem nulo no `/me`.
2. Dado que gravo só o tema e depois só o dado, então o `/me` traz os dois.
3. Outro usuário não recebe nada disso.

No controller: aparência "roxo" e cor "vermelho" respondem 400; sem login, recusa; a lista do administrador não traz o campo.

**Critério:** `PUT` seguido de `GET /usuarios/me` em outra sessão da mesma conta devolve o gravado.

**Verificação:** `testar.sh UsuarioServiceIntegrationTest ContaPendenteIntegrationTest UsuarioAdminControllerIntegrationTest FotoDoUsuarioMvcTest`.

---

## PACOTE UXJ1-P3 · Aparência na conta e mãos de dados (telas)

**Objetivo:** a mesma conta abre igual em qualquer aparelho, e a mão de dados montada não se perde ao recarregar.

**Não mudar:**
- A abertura: `temaDaAbertura()` continua lendo o aparelho antes de o aplicativo subir. Sem conta ou sem rede vale o do aparelho.
- As chaves `app-theme`, `app-tema` e `dados-aparencia:<id>`, e os valores já gravados nelas.
- Sorteio, animação, limite de 30 dados. As últimas rolagens seguem só na memória. O resultado continua sem mudar a ficha.

### 1. A6: guardar na conta

`services/auth.service.ts`: só o tipo. Em `UserInfo`, `preferencias?: PreferenciasDaConta | null`. **Ausente** = servidor antigo. **Nulo** = conta que nunca escolheu.

`core/services/preferencias-da-conta.service.ts` (novo):
```ts
export interface PreferenciasDaConta {
  tema?: string | null;
  aparencia?: 'claro' | 'escuro' | 'aparelho' | null;
  dado?: { modelo: string; corDado: string; corNumero: string } | null;
}
```
`ThemeService` e `AparenciaDoDado` ganham `readonly escolhida = new Subject<PreferenciasDaConta>()`, que emite só o campo tocado pela pessoa. Aplicar o que veio da conta **não** emite:
- `escolherTema(id, daConta = false)`: emite `{ tema: id }` só depois de baixar com sucesso e se não for da conta. `escolherAparencia(a, daConta = false)`: idem. `AparenciaDoDado.escolher(a, daConta = false)`: idem.
- **Não** observar os sinais com `effect`: quando o tema guardado não baixa, o aplicativo abre no padrão, e um `effect` gravaria o padrão por cima da escolha.

Regras do serviço, instanciado em `app.ts` ao lado de `inject(ThemeService)`:

| Situação, ao receber a conta (uma vez por conta e por página) | O que faz |
| --- | --- |
| `preferencias` ausente (servidor antigo) | nada, hoje e depois |
| Há escolha que não chegou ao servidor (`preferencias-pendentes:<id>`) | envia; ela vale mais que a da conta |
| Campo vazio na conta, e o aparelho tem escolha desta pessoa | envia a do aparelho |
| Campo na conta, e o aparelho não tem escolha desta pessoa | aplica a da conta e grava no aparelho |
| Campo na conta, aparelho com escolha diferente, **primeira vez** | fica a do aparelho e aparece "Usar a da conta" (abaixo) |
| Campo na conta, aparelho já ligado à conta | aplica a da conta |

- **"O aparelho tem escolha"** = a chave existe em `localStorage`. Valor padrão sem chave não é escolha.
- **"Desta pessoa"**: `dados-aparencia` já tem o id. Tema e claro/escuro não têm: guardar `app-tema-dono`. Ausente (como em todos hoje), pertence à primeira conta que entrar. Com outro id, a escolha é de outra pessoa: não se envia; aplica-se a da conta, se houver.
- **"Já ligado"**: `preferencias-ligadas:<id>`, gravado por campo (`tema`, `aparencia`, `dado`) quando o campo foi enviado, aplicado ou trocado aqui.
- Escolha feita pela pessoa: vale na tela na hora, grava no aparelho, marca pendente e envia 500 ms depois da última, só os campos tocados. Resposta certa tira a pendência; falha deixa, sem aviso. Chamada com `SKIP_ERROR_INTERCEPTOR`.
- Vindo da conta, conferir com `temaPorId`, `MODELOS` e as mesmas checagens de cor que `ler()` já faz. Valor desconhecido é ignorado, e não enviado de volta.
- Todo acesso a `localStorage` com `try/catch`, como em `ficha-imprimir/preferencias.ts`.

**"Usar a da conta"**: em `aparencia.component.ts` (tema e claro/escuro) e em `cor-dos-dados.component.ts` (dado), só enquanto houver diferença não resolvida:
```
Este aparelho está diferente da sua conta.   [Usar a da conta]
```
Tocar aplica a da conta. Escolher outra opção ali faz a nova valer na conta. Nos dois casos a linha some.

### 2. A7: última mão e mãos com nome

`core/services/maos-guardadas.ts` (novo), no molde de `ficha-imprimir/preferencias.ts`, com a chave `dados-maos:<id>`:
```ts
export interface MaoGuardada { nome: string; mao: Mao }
interface Guardado { ultima: Mao | null; comNome: MaoGuardada[] }
```
- Ler com conferência: `faces` inteiro de 2 a 1000, `quantos` de 1 a 30, total até 30, `soma` até 999 para os dois lados, `vale` conhecido. Mão inválida é descartada, e as outras ficam.
- `RolagensService`: quando o usuário é conhecido e a mão está vazia, carrega a última. Ao mudar a mão, grava. Mão vazia grava `null`: "Limpar" fica limpo depois de recarregar.
- `limpar()` interno (sair ou trocar de conta) limpa **a memória, e não o aparelho**: ao voltar, a mão dela está lá, e a outra pessoa não a vê. Cuidado: a limpeza não pode disparar a gravação de `null`.
- O teste "sem nada no aparelho" (`localStorage.length` 0) passa a conferir que as **rolagens** não vão para o aparelho.

`features/dados/dados.component.ts`, na seção "Montar", depois da linha dos dados escolhidos:
- Com dados na mão: botão de texto `Guardar esta mão`. Abre `p-dialog` "Guardar mão" com o campo "Nome" (até 30 letras, já preenchido com `textoDaMao(mao())`), "Cancelar" e "Guardar". Nome repetido troca a antiga. Até 12; na 13ª: "Você já tem 12 mãos guardadas. Exclua uma antes."
- Com alguma guardada: título "Mãos guardadas" e uma linha por mão. Tocar no nome põe a mão, **sem rolar**, com `mudar(mao)`. Embaixo do nome, `textoDaMao`, se for diferente do nome. À direita, botão de excluir com "Excluir Bola de fogo".
- Guardadas só neste aparelho, e a tela diz: "Ficam neste aparelho."

**Teste a escrever primeiro:** `preferencias-da-conta.service.spec.ts`, uma linha da tabela por teste, mais:
1. Dado sem rede ao escolher, quando abro de novo com rede e a conta tem outro valor, então a minha escolha é enviada e fica.
2. Dado que o tema guardado não baixou, então nada é enviado.
3. Dado um aparelho com tema de outra conta, então ele não é enviado para a minha.

Depois: `theme.service` e `aparencia-do-dado` (o que vem da conta não emite), `rolagens.service` (recarregar traz a mão; trocar de conta não mostra a de outra; voltar traz a minha), `dados.component` (guardar, usar sem rolar, excluir, 13ª, registro estragado).

**Critério na tela (390 px):** escolher tema claro e dado verde no celular; abrir no computador, com aparelho novo, vem igual. Aparelho com escolha antiga mantém a sua e oferece "Usar a da conta". Modo avião: abre com o do aparelho, sem erro. Montar 2d6+3, recarregar: continua lá. Guardar como "Espada", limpar, tocar em "Espada": volta sem rolar.

**Verificação:** `testar.sh` com os specs de `preferencias-da-conta`, `theme.service`, `aparencia-do-dado`, `aparencia.component`, `cor-dos-dados`, `rolagens.service`, `dados.component`, `app` e `auth.service`.

---

## PACOTE UXJ1-P4 · Jogos, Início, lista, ficha vazia e Perfil

**Objetivo:** textos e botões dizem o que acontece, sem sobra.

**Não mudar:** pedido, aprovação e entrada direta; as rotas `/fichas/vazia` e `/jogos/:id/ficha-vazia`; quem pode editar na lista; o Perfil do Mestre e do administrador.

**Mudanças:**
- **C7** `pages/dashboard/dashboard.component.ts` (~48), jogador sem jogo:
  - Título: `Entre em um jogo`. Texto: `Alguns jogos pedem a aprovação do Mestre. Depois de entrar, você já cria a ficha.` O botão "Encontrar jogo" fica.
- **C7** `shared/ajuda/ajuda.textos.ts`, só `jogador.jogos`: `Toque em entrar. Alguns jogos pedem a aprovação do Mestre; nos outros, você entra na hora. Depois, crie o personagem.`
- **C8** `shared/components/baixar-ficha-vazia.component.ts`: um botão só, `Ficha vazia para imprimir`.
  - Com jogo escolhido, abre um `p-menu` (`[popup]="true" appendTo="body"`) com dois itens: `Deste jogo, com os nomes dele` e `Modelo em branco, para qualquer jogo`.
  - Sem jogo, vai direto ao modelo.
  - As rotas e `state: { imprimir: true }` ficam iguais. O componente também aparece em NPCs, do Mestre: muda junto, e está certo.
- **C9** `fichas-list.component.ts`: trocar o botão "Ações" por `Editar` (`ariaLabel` "Editar Aria"), com a mesma condição `!ficha.isNpc && canEdit(ficha)`. Remover `opcoes`, `abrirMenu`, o `p-menu` e o import, se nada mais usar.
- **C10** `pages/profile/profile.component.ts`: "Situação" e "Última atualização" só com `@if (authService.isMestre())`. O serviço hoje é `private`: passar a `protected readonly`, ou criar um `computed`. "Membro desde" fica.
- **C11** `jogos-disponiveis.component.ts` (~129 e ~242): tirar `uppercase` das duas classes. O resto da linha fica.

**Teste a escrever primeiro:** `baixar-ficha-vazia.component.spec.ts`: com jogo, o botão abre as duas opções e cada uma leva à sua rota pedindo impressão; sem jogo, um toque abre o modelo.

Depois: `fichas-list` ("o menu da ficha leva a editar" vira "Editar leva à edição"; morta e abandonada seguem sem botão), `profile` (jogador não vê os dois; Mestre vê; ajustar o teste dos rótulos), `dashboard` (texto novo) e `jogos-disponiveis` (sem `uppercase`).

**Critério na tela (390 px):** Minhas fichas tem um botão de ficha vazia e "Editar" em cada personagem. O Perfil do jogador termina em "Membro desde". Jogos mostra "Meus jogos" e "Jogos abertos". Nenhum texto promete aprovação que não vai acontecer.

**Verificação:** `testar.sh` com os specs de `baixar-ficha-vazia`, `fichas-list`, `profile`, `dashboard`, `jogos-disponiveis`, `ajuda.textos` e `npcs`.

---

## PACOTE UXJ1-P5 · Ficha aberta: Duplicar e caminho do retrato

**Objetivo:** a janela Duplicar diz tudo o que vai na cópia, e da ficha se chega às imagens com um toque.

**Não mudar:** o que a cópia leva; quem pode duplicar; a galeria e "Usar como retrato" (T4 do Bigodinho); as abas e o endereço delas.

**Mudanças:**
- **C6** `FD/ficha-detail.component.ts`, janela "Duplicar Ficha" (título vira `Duplicar ficha`). Para personagem, trocar o parágrafo por:
```html
<p class="m-0">A cópia começa como rascunho e leva:</p>
<ul class="m-0 pl-4">
  <li>nível, XP{{ comRenascimento() ? ', renascimentos e ascensões' : '' }}</li>
  <li>atributos{{ comAptidoes() ? ', aptidões' : '' }}, vantagens e habilidades</li>
  <li>itens, dinheiro, títulos e dados de prospecção</li>
  <li>aparência e descrição</li>
</ul>
<p class="m-0 text-color-secondary">Não vão: imagens, anotações{{ companheirosFicamDeFora() ? ' e companheiros' : '' }}.</p>
@if (!isMestre()) { <p class="m-0 text-color-secondary">Itens que só o Mestre entrega também não vão.</p> }
```
  - `comRenascimento = computed(() => this.partes.ligada('RENASCIMENTO', this.ficha()?.jogoId))`. A frase solta "Os companheiros não vão na cópia." sai, porque entrou na lista.
  - Lido em `FichaService.duplicar` e `copiarSubRegistros`. Se a base tiver mudado, a lista segue o código.
  - Companheiro: o texto de hoje fica.
- **A5, endereço.** Em `ngOnInit`, junto de `aba` e `parte`, só na primeira leitura: `secao=imagens` com `aba=diario` faz `secaoDoDiario.set('imagens')`. Outro valor é ignorado.
- **A5, toque no escudo.** `ficha-header.component.ts`: saída nova `retratoClick`. No computador, `app-emblema` fica dentro de um `button` sem borda nem fundo, 44 px, `aria-label="Retrato e imagens"`. O `emblema` é conteúdo projetado em `app-faixa`: o atributo passa para o `button`.
- **No celular o topo não tem escudo** (`@if (!tela.celular())`). Lá o caminho é um item no menu de ações, depois de "Editar": `Retrato e imagens`, ícone `pi pi-image`. Pôr o item nos dois tamanhos.
- O item e o toque só para quem pode editar (`podeEditar()`). Sem isso, o escudo fica como hoje, sem botão. Companheiro também tem Diário: vale para ele.
- Na página: `(retratoClick)` chama `abrirImagens()`, que faz `secaoDoDiario.set('imagens')` e `onTabChange('diario')`. Se a aba já é o Diário, só muda a seção.

**Teste a escrever primeiro:** `ficha-header.component.spec.ts`: no celular, o menu tem "Retrato e imagens" e emite; no computador, o escudo é um botão com nome e emite; sem `podeEditar`, nenhum dos dois.

Depois, `ficha-detail.component.spec.ts`: o clique abre Diário em Imagens; `?aba=diario&secao=imagens` também; `secao=outra` fica em Anotações; a janela Duplicar cita nível, XP e itens, esconde renascimentos com a parte desligada, e só o jogador lê a frase do Mestre.

**Critério na tela (390 px):** Ações, "Retrato e imagens", cai em Imagens. A janela Duplicar cabe sem rolar de lado, com o campo do nome e os botões à vista.

**Verificação:** `testar.sh` com os specs de `ficha-header`, `ficha-detail.component` e `ficha-detail.tempo-real`.

---

# PARTE 2 · ESPERANDO O DONO

Escrita com o padrão pedido. Cada pacote pode ficar de fora sem mexer nos outros.

## PACOTE UXJ1-A1 · Sair do jogo

**Padrão usado:** a ficha fica guardada com o Mestre. Para voltar, a pessoa pede de novo e reencontra a ficha.

**Objetivo:** o jogador aprovado sai do jogo sozinho, sem perder a ficha.

**Não mudar:** remover, banir, cancelar pedido, "sair do papel de jogador" do Mestre, e nada na ficha. Hoje já é assim quando o Mestre remove alguém: a ficha continua no nome da pessoa, o Mestre a vê, ela não a abre, e voltar reativa a mesma participação.

> **Um caso para o dono saber:** em jogo que não pede aprovação, quem sai volta na hora, sem o Mestre aprovar. É a regra de entrada de hoje. O pacote a mantém.

### A1-S · Servidor
- `JogoParticipanteService.sair(Long jogoId)`, no molde de `cancelarSolicitacao` e `remover`:
```java
/** O jogador aprovado sai sozinho. A ficha fica no jogo, e volta com ele se entrar de novo. */
@Transactional
public void sair(Long jogoId) {
    travarJogo(jogoId);
    Usuario usuario = getUsuarioAtual();
    JogoParticipante participante = participanteRepository
        .findByJogoIdAndUsuarioIdAndRole(jogoId, usuario.getId(), RoleJogo.JOGADOR)
        .orElseThrow(() -> new ResourceNotFoundException("Participacao", jogoId));
    assertStatus(participante, StatusParticipante.APROVADO, "sair do jogo com");
    participante.delete();
    participanteRepository.save(participante);
    conexoesIa.revogarDoJogo(jogoId, usuario.getId());
    eventos.participantes(jogoId, usuario.getId(), "saiu do jogo");
}
```
- A frase de `assertStatus` sai torta com essa ação. Lançar direto: `BusinessException("Você não está neste jogo.")` se o status não for APROVADO.
- Mestre que também joga: `sair-como-jogador` não revoga a IA, porque ele segue Mestre. Aqui, só revogar se não houver linha de MESTRE aprovada.
- `JogoParticipanteController`: `@DeleteMapping("/minha-participacao")`, `hasAnyRole('MESTRE', 'JOGADOR')`, 204. Não confundir com `/{participanteId}`: seguir a posição de `/minha-solicitacao`.

**Teste a escrever primeiro:** `JogoParticipanteServiceIntegrationTest`: aprovado com ficha sai → participação excluída, ficha com o mesmo `jogadorId` e status, Mestre ainda a lista, e a pessoa não a abre. Pede de novo e é aprovado → mesma participação, mesma ficha aberta. Banido não consegue sair (nem voltar por aqui). Pendente recusa. A linha de MESTRE nunca muda.

**Verificação:** `testar.sh JogoParticipanteServiceIntegrationTest JogoParticipanteDualRoleIntegrationTest DoisPapeisParticipacaoIntegrationTest UltimoMestreIntegrationTest`.

### A1-T · Telas (depois do P4, que mexe em `jogos-disponiveis`)
- `core/services/api/jogos-api.service.ts`: `sairDoJogo(jogoId)`, `DELETE …/participantes/minha-participacao`. `participante-business.service.ts`: `sairDoJogo`, **sem** reler participantes depois, porque a pessoa já não tem acesso.
- `jogos-disponiveis.component.ts`, `@case ('APROVADO')`: botão de texto `Sair do jogo`, secundário, à esquerda de "Entrar". Aparece **também** em jogo inativo. Desabilitado sem internet, como "Entrar no jogo".
- Confirmação, no molde de `confirmarCancelamento`:
  - Título: `Sair de ${jogo.nome}?`
  - Com aprovação: `Seus personagens ficam guardados com o Mestre. Para voltar, peça para entrar; quando ele aprovar, eles estarão lá.`
  - Entrada direta: `Seus personagens ficam guardados com o Mestre. Se entrar de novo, eles estarão lá.`
  - `Sair do jogo` / `Voltar`.
- Depois: se era o jogo aberto, `currentGameService.clearGame()` **antes** de `jogoService.recarregar()`, para não aparecer "Você não participa mais de…" a quem acabou de sair. Aviso: `Você saiu de ${nome}.` E `relerDepoisDaAcao(jogoId, null)`. Se falhar, reler sem mudar nada.

**Teste a escrever primeiro:** `jogos-disponiveis.component.spec.ts`: sair pede confirmação; cancelar não chama; sair do jogo aberto limpa a seleção e não mostra o aviso de perda; o cartão passa para "Jogos abertos"; falha mantém o cartão.

**Critério na tela (390 px):** sair, ver o jogo em "Jogos abertos", pedir de novo, o Mestre aprovar, e o personagem estar em Minhas fichas como antes.

---

## PACOTE UXJ1-A2 · Gênero, índole e presença começam vazios

**Padrão usado:** começam vazios, e a tela pede a escolha. **Depois do P1** (mesmo arquivo).

**Objetivo:** o jogador escolhe os três, em vez de receber o primeiro da lista.

**Não mudar:** NPC, que segue preenchido. Raça ou classe única, que segue escolhida. Ficha já criada. Os três continuam obrigatórios.

**Mudanças:** `step-identificacao.component.ts`, `preencherPadroes()`: nas três linhas do trio, trocar `primeira(...)` por `unica(...)`, que já existe na função e só preenche para NPC ou quando há uma opção só. Remover `primeira`, que fica sem uso. Conferir a mudança de NPC para personagem na tela do Mestre: vale a mesma função.
- As mensagens "Escolha o gênero.", "Escolha a índole." e "Escolha a presença." já existem. `trioResumido` já fica aberto quando falta um.
- Nada a mudar no assistente: `aoAplicarPadroes` só recebe menos campos.

**Teste a escrever primeiro:** o teste "jogador: raça e classe vazias, os outros três com o primeiro" vira "jogador: os cinco vazios". Com uma índole só, ela vem escolhida. NPC: os cinco preenchidos. No celular, o trio aparece aberto na ficha nova. O teste "(FE-161, F1)" passa a usar NPC. Em `ficha-wizard`, avançar sem escolher mostra as três mensagens e não cria a ficha.

**Critério na tela (390 px):** criar personagem mostra os três campos com "Escolha…"; "Próximo" sem eles leva ao primeiro que falta.

**Verificação:** `testar.sh` com os specs de `step-identificacao` e `ficha-wizard`.

---

## PACOTE UXJ1-R · Regras do Mestre: duplicar (B1) e companheiro (B3 e A8)

As duas moram nos mesmos arquivos de Regras do jogo, então andam num pacote de servidor e num de telas. **Para deixar uma de fora:** pular as linhas marcadas com ela. Nada de uma depende da outra.

| Campo | Coluna | Nulo (jogo existente) | Jogo novo | Achado |
| --- | --- | --- | --- | --- |
| `jogadorDuplicaFicha` | `jogador_duplica_ficha` | **ligado**, como hoje | **desligado** | B1 |
| `jogadorDistribuiCompanheiro` | `jogador_distribui_companheiro` | **desligado**, como hoje | **desligado** | B3, A8 |

### Quantos pontos o jogador distribui no companheiro
Não falta decidir: o companheiro **já tem** saldo. É a tabela de níveis do jogo, no nível dele, sem classe nem raça (`PontosFichaService.calcularTotais`), e o que veio do modelo conta como gasto. O comentário "Sem saldo de pontos, o jogador daria ao companheiro o que quisesse" ficou velho. Só falta saldo quando o Mestre o marcou "sem limite de pontos": nesse caso o jogador segue sem mexer.

### R-S · Servidor (depois de S0 e S1 do Bigodinho)
**Não mudar:** o Mestre, em tudo. Criar e duplicar companheiro, vantagens e XP dele: só o Mestre. O que a cópia leva.

- **As duas:** os mesmos arquivos do pacote UXJ2-S0, no mesmo molde (`jogadoresPassamItens`): `RegrasJogo`, `PartesDoJogo` (no fim; em `TUDO`: `true, false`), `PartesDoJogoService` (B1 `!Boolean.FALSE.equals(...)`, B3 `Boolean.TRUE.equals(...)`), os dois DTOs, `RegrasJogoService` (`buscar`, `mudaX` e `set`, **fora** de `mudaCalculo`), `RegrasExport`, `ConfigExportImportService` (exportar e importar) e `JogoDuplicacaoService` (nulo continua nulo).
- `GameConfigInitializerService.criarRegras` (~356): `.jogadorDuplicaFicha(false)` (B1). B3 não precisa: nulo já é desligado.
- **B1** `FichaService.duplicar`, logo depois da recusa "Só o Mestre duplica um companheiro.":
```java
if (!isMestre && !partesDoJogoService.doJogo(jogoId).jogadorDuplicaFicha()) {
    throw new ForbiddenException("Neste jogo, só o Mestre duplica personagem.");
}
```
- **B3** `FichaService.exigirMestreEmCompanheiro`, usado só por `atualizarAtributos` e `atualizarAptidoes`:
```java
/** O jogador só distribui o saldo do companheiro, e se o jogo deixar. */
private void exigirMestreEmCompanheiro(Ficha ficha) {
    if (!ficha.ehCompanheiro() || ehMestreDoJogo(ficha)) return;
    if (!partesDoJogoService.doJogo(ficha.getJogo().getId()).jogadorDistribuiCompanheiro()) {
        throw new ForbiddenException("Só o Mestre muda os números de um companheiro.");
    }
    if (ficha.semSaldoDePontos()) {
        throw new ForbiddenException("Este companheiro está sem limite de pontos. Só o Mestre muda os números dele.");
    }
}
```
  `ehMestreDoJogo` é a consulta que já está na função. Teto do nível, saldo e dívida já são conferidos depois, para qualquer ficha. O método de mesmo nome em `FichaVantagemService` **não muda**.
- Tirar ponto do companheiro segue `jogadorRedistribuiPontos`, do S1: companheiro nasce ATIVO, então vale a regra de ficha finalizada.

**Teste a escrever primeiro:** `FichaDuplicacaoIntegrationTest`: jogo sem regra gravada, jogador duplica; jogo novo, recusa com a frase e nada é criado; Mestre duplica nos dois.
Depois, `CompanheiroRegrasIntegrationTest`: desligada, o jogador recebe a recusa de hoje; ligada, distribui até o saldo e recusa um a mais; acima do teto recusa; "sem limite" recusa; vantagem segue recusada; companheiro de outro jogador recusa. Os dois campos exportam, importam (arquivo antigo não muda nada) e copiam. Mudar a regra não recalcula ficha.

**Verificação:** `testar.sh FichaDuplicacaoIntegrationTest CompanheiroRegrasIntegrationTest CompanheiroIntegrationTest PartesDoJogoIntegrationTest ConfigExportImportServiceIntegrationTest JogoDuplicacaoServiceIntegrationTest`.

### R-T · Telas (depois de R-S, P5, T0 e T3)
**Não mudar:** o diálogo do Mestre. Nome, tipo e descrição, que o jogador já muda. Quem cria companheiro.

- `partes-jogo.service.ts`: os 2 campos opcionais em `RegrasDoJogo` e em `Guardado`. Métodos `jogadorDuplica(jogoId)` (sem resposta: **ligado**) e `jogadorDistribuiCompanheiro(jogoId)` (sem resposta: **desligado**).
- `regras-config.component.ts`, grupo "Na mesa", no desenho de `PASSAM`. Campo ausente na resposta: não aparece.

| Rótulo | Apoio | Achado |
| --- | --- | --- |
| Jogador pode duplicar personagem | Desligado, só o Mestre duplica. A cópia leva nível, XP e itens. | B1 |
| Jogador distribui os pontos do companheiro | Só atributos e aptidões, dentro dos pontos do nível. Vantagens seguem com o Mestre. | B3 |

  O segundo só aparece com a parte COMPANHEIROS ligada.
- `ajuda.textos.ts` e o spec: `config.regras.jogadorDuplica` e `config.regras.distribuiCompanheiro`, no tamanho de `config.regras.jogadoresPassamItens`.
- **B1** `ficha-detail`, `podeDuplicar`, ramo de personagem: `this.isMestre() || (this.podeEditar() && this.partes.jogadorDuplica(this.ficha()?.jogoId))`.
- **B3** `ficha-detail`:
```ts
protected readonly distribuiCompanheiro = computed(() => this.companheiro() && !this.isMestre()
  && !this.semLimite() && this.partes.jogadorDistribuiCompanheiro(this.ficha()?.jogoId));
```
  - Na aba Ficha, "Os números do companheiro são do Mestre." some com ela ligada. No lugar: "Toque em Editar para distribuir os pontos dele." Na aba Vantagens a frase vira "As vantagens do companheiro são do Mestre."
  - `numerosSoDoMestre` continua mandando em Vantagens (`podeAumentarNivel`). **Não** mudar o valor dele.
  - Em `<app-companheiro-dialogo>`: `[distribui]="distribuiCompanheiro()"`.
- **B3** `companheiro-dialogo.component.ts`: entrada `distribui = false` e `protected get comNumeros() { return this.mestre || (this.distribui && !!this.ficha); }`. Trocar `mestre` por `comNumeros` em: o `@if` de Atributos, `carregarAtributos`, `carregarPontos`, `comAptidoes` e `gravarAtributos`. **Não** trocar em `carregarModelos`. A barra de saldo e o teto do campo já funcionam.

**Teste a escrever primeiro:** `companheiro-dialogo.component.spec.ts`: jogador com `distribui` edita Força até o saldo e envia só o que mudou; sem `distribui`, só nome, tipo e descrição, como hoje; ao criar, nunca aparece.
Depois: `ficha-detail` (Duplicar some para o jogador com a regra desligada e fica para o Mestre; servidor antigo mantém), `regras-config` (dois interruptores, cada um envia só o seu campo), `partes-jogo.service` (padrões) e `ajuda.textos`.

**Critério na tela (390 px):** em jogo novo, o jogador não vê "Duplicar". O Mestre liga, e o item aparece sem recarregar. Com a segunda ligada, o jogador abre o companheiro, Editar, vê quantos pontos sobram, distribui e salva; o botão de aumentar vantagem não aparece.

**Verificação:** `testar.sh` com os specs de `companheiro-dialogo`, `ficha-detail.component`, `regras-config.component`, `partes-jogo.service` e `ajuda.textos`.

---

## FICHA UXJ1-B4 · Jogadores escrevem no mural (sem pacote)

- **Pedido:** da revisão de UX, B4. Prioridade baixa: a conversa do grupo já é no Discord.
- **Hoje:** só o Mestre escreve; o jogador lê.
- **Interpretação:** uma opção do Mestre, desligada em jogo novo e nos existentes, deixa o jogador escrever.
- **Critérios de aceite:**
  1. Dado a opção desligada, quando o jogador abre o mural, então só lê, como hoje.
  2. Dado a opção ligada, quando o jogador escreve, então o recado sai com o nome dele e todos recebem o aviso de novo.
  3. Dado um recado de outra pessoa, então o jogador não o muda nem apaga. O Mestre apaga qualquer um.
- **Não mudar:** o que o Mestre faz no mural, a contagem de novos, as Anotações.
- **Perfis e telas:** jogador e Mestre; mural na ficha e no jogo; Regras do jogo.
- **Risco:** médio (texto de jogador visto por todos).
- **A decidir, se o dono quiser:** o jogador pode mudar o próprio recado depois? Pode pôr imagem?

---

## 3. Para o Orquestrador resolver

1. **O critério do T4 do Bigodinho não fecha como está.** Ele diz "trocar o retrato muda o rosto no topo da ficha". O topo da ficha não mostra retrato: no computador é um escudo com desenho ou letra (`<app-emblema chave="raca" [nome]=…>`, sem `foto`), e no celular não há escudo. O próprio pacote manda parar nesse caso. Saída: conferir pela lista "Minhas fichas", que mostra a miniatura, ou pedir a foto no topo como mudança à parte.
2. **"Toque no escudo" no celular não existe.** Por isso o P5 põe também "Retrato e imagens" no menu.
3. **A6, segundo aparelho com escolha própria.** Fiquei com a do aparelho e um botão "Usar a da conta", para cumprir "não se perde na primeira vez".
4. **B3 é distribuir, e não criar.** Segui a revisão: criar companheiro continua só com o Mestre.
