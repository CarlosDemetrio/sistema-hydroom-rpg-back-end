# FE-MESTRE · PrimeNG e lógica (mestre, admin, shared, pages, guards, interceptors, services globais)

Status: **EM ANDAMENTO** (gravação parcial de 2026-12-24). Só leitura de código: não rodei suíte, build nem lint e não abri telas.
Severidade pelo critério do dono (FICHA.md): fluxo quebrado > funcionalidade do front > UI/UX > back. Segurança fora do escopo. Estados: (a) padrão, (b) lista vazia, (c) parcial, (d) alterada/excluída com fichas em uso.
Caminhos relativos a `src/app/` do front. `configs/` = `features/mestre/pages/config/configs/`. PrimeNG 21.1.1, PrimeFlex 3.3.1.

Formato: `ID | severidade | arquivo:linha | o que o usuário vê | causa | correção exata | confirmado por`

## 1. Achados confirmados

### Configuração (maior risco)

- **FM-01 | P1 | shared/components/base-config/base-config-table.component.ts:341-352** | Arrasta uma linha e a ordem gravada não é a que ficou na tela. | O `onRowDrop` do PrimeNG já reordena o array de `[value]` in-place antes de emitir `onRowReorder`; o handler faz o splice de novo (e o array é o próprio valor do signal). | Não refazer o splice: montar o payload `{itemId, novaOrdem: i+1}` direto da lista já reordenada, e passar ao `p-table` uma cópia do array para não mutar o signal. | Código + `primeng-table.mjs:2779-2791`.
- **FM-02 | P1 | mesmo arquivo:341-352** | Com busca ativa, arrastar dá 1..n só aos itens filtrados, repetindo a ordem dos demais. | O payload sai da lista filtrada. | Desabilitar o arraste enquanto houver busca. | Código.
- **FM-03 | P1 | `handleReorder` das telas** (ex.: configs/prospeccao-config/prospeccao-config.component.ts:262-271; configs/membros-corpo-config/membros-corpo-config.component.ts:265-274; mesmo padrão em generos, indoles, presencas) | Depois de arrastar, a coluna "Ordem" fica com os números antigos; se o servidor recusar, a tela continua na ordem não salva. | Nem `next` nem `error` recarregam. | Chamar `this.loadData()` nos dois casos. | Código.
- **FM-04 | P1 | shared/components/base-config/base-config.component.ts (`resetForm`)** | Em "Novo", os valores padrão somem: "Ativo" desmarcado e números vazios (níveis 1/0/3/3/10, pontos de vantagem 1/1, membro do corpo 75%). | `form.reset()` sem argumentos leva todos os controles a `null`. | Resetar com os valores iniciais: `this.form.reset(this.buildForm().getRawValue())`. | Código. Não atinge as telas que reconstroem o form (raridades, tipos de item, itens).
- **FM-05 | P1 | base-config.component.ts (`openDialog`)** | Ao editar um item, pode aparecer dado do item aberto antes. | `patchValue` sem reset: campo ausente na resposta mantém o valor anterior. | Resetar para os padrões antes do `patchValue`. | Código.
- **FM-06 | P0 provisório | base-config.component.ts (`ngOnInit`), telas que o estendem, e dashboard-mestre, npcs, prospeccao-pendentes** | Trocar de jogo no seletor muda o rótulo "Configurando: …", mas a lista continua a do jogo anterior; um "Novo" grava no jogo novo e um "Editar" altera o jogo antigo. | A carga ocorre só no init; nada reage a `currentGameId()`. | Recarregar por `effect`/`toObservable(currentGameId)`: limpar `items`, fechar o dialog e chamar `loadData()`. | Código.
- **FM-07 | P1 | configs/tipos-item-config/tipos-item-config.component.ts:384-391 (uso em :297)** | O campo Subcategoria nunca aparece no dialog, nem ao criar nem ao editar. | `computed` lê `form.get('categoria').value`, que não é signal: sem dependência reativa, guarda para sempre o `[]` da primeira leitura. | Criar `categoriaSelecionada = signal<CategoriaItem \| null>(null)`, atualizar em `onCategoriaChange` e `openDialog`, e ler esse signal no computed. | Código.
- **FM-08 | P2 | configs/itens-config/itens-config.component.ts:823-827** | A amostra de cor da raridade não aparece no dialog do item. | Mesma causa de FM-07 (retorna antes de ler `raridades()`). | Signal `raridadeSelecionadaId` alimentado pelo `onChange` do select, por `openDialog` e por `editItem`. | Código.
- **FM-09 | P1 | configs/itens-config/itens-config.component.ts:221-225** | A coluna "Efeitos" mostra 0 para todo item, mesmo com efeitos. | `[value]="'0'"` fixo no template. | Remover a coluna, ou exibir a contagem se o resumo da API passar a trazê-la (muda contrato: decisão). | Código.
- **FM-10 | P2 | itens-config.component.ts:844-852** | Permite adicionar efeito "Fórmula customizada" com a fórmula vazia. | `podeAdicionarEfeito` não checa `novoEfeitoFormula`. | Exigir `novoEfeitoFormula().trim()` para esse tipo. | Código.
- **FM-11 | P2 | itens-config.component.ts:1049-1060 e 1095-1106** | A lixeira de efeito/requisito apaga na hora, sem pergunta. | `confirmRemoveEfeito`/`confirmRemoveRequisito` chamam a API direto. | Passar por `confirmationService.confirm`, como em `confirmDelete` (:1002). | Código.
- **FM-12 | P1 | configs/membros-corpo-config/membros-corpo-config.component.ts:202 e 239 (exibição :28)** | Membro com 12,5% abre como 13% e, ao salvar outro campo, passa a 13%. | `Math.round(valor * 100)` ao abrir; o campo só aceita inteiros. | Não arredondar para inteiro e usar `[maxFractionDigits]` conforme a escala do BigDecimal no back. | Código (escala do back a conferir).
- **FM-13 | P1 | configs/pontos-vantagem** | A coluna "Acumulado" mostra sempre "—". | A tela passa `<ng-template #customCell>`, que `base-config-table` não suporta. | Incluir o acumulado como campo calculado nos itens passados à tabela. | Código.
- **FM-14 | P1 | configs/atributos** | Digita "for", vê "FOR" e recebe "Deve estar em maiúsculas". | `text-transform: uppercase` é só visual; `uppercaseValidator` recebe minúsculas. | Converter o valor do controle para maiúsculas no `input`. | Código.
- **FM-15 | P2 | base-config-table.component.ts** | Seletor de linhas por página sem o valor em uso nas telas com 15 linhas. | Opções `[5,10,25,50]`. | Incluir `rowsPerPage()` nas opções. | Código.
- **FM-16 | P2 | telas que usam o `loadData` da base** | Pisca "Nenhum cadastrado" antes de os dados chegarem. | `loading` só vira true ao salvar. Habilidades, raridades, tipos de item e itens já tratam isso. | Ligar/desligar `loading` no `loadData`. | Código.

### Configuração: rodada 2 (critério do dono: estados a/b/c/d)

- **FM-50 | P1 | configs/racas-config/racas-config.component.ts (`openDrawer`, `refreshSelectedRaca`, `closeDrawer`) e configs/classes-config/classes-config.component.ts (mesmos métodos)** | Adiciona bônus/aptidão/classe permitida, fecha, reabre: o que acabou de adicionar não aparece, e adicionar de novo tende a dar erro de duplicado. A coluna "Classes" da raça também fica velha. | O sub-recurso atualiza só `selectedRaca`/`selectedClasse`; `openDrawer(item)` usa o item antigo de `items()`. | Em `refreshSelected*`, também trocar o item em `items` (`items.update(...)`), e em `openDrawer(item)` buscar o registro atual por id. | Código.
- **FM-51 | P1 | classes-config.component.ts (`openDrawer`, `closeDrawer`, `save`)** | Abre a classe A, fecha, cria a classe B: as abas Pontos por Nível e Vantagens de B mostram os dados de A. | `pontosConfig` e `vantagensPreDefinidas` nunca são limpos (racas-config limpa). | Limpar os dois em `openDrawer` e `closeDrawer`, e carregá-los após criar, como em racas-config. | Código, comparado com racas-config.
- **FM-52 | P1 | itens-config.component.ts:347-382, 867-868** | Jogo sem raridades ou sem tipos de item: "Novo Item" abre com selects obrigatórios vazios e não há como salvar nem explicação. | Nenhum tratamento para `raridades()`/`tipos()` vazios. | Aviso no dialog com link para a tela que falta (`/mestre/config/...`), estado b. | Código.
- **FM-53 | P2 | classes-config (abas Bônus, Aptidões, Vantagens) e racas-config (`atributosDisponiveis`, `classesDisponiveis`, `todasVantagens`)** | Selects vazios sem dizer se falta cadastrar ou se tudo já foi usado. | Sem mensagem de lista vazia. | `emptyMessage` específico e link para a configuração. | Código (template de racas a ler).
- **FM-54 | P1 | configs/categorias-vantagem-config/categorias-vantagem-config.component.ts (`#customCell`)** | Chip de cor aparece como texto cru e a coluna "Vantagens" não mostra a contagem. | Mesma causa de FM-13: `base-config-table` não suporta `#customCell`. | Dar suporte ao template em `base-config-table` (`contentChild('customCell')`); resolve também FM-13. | Código.
- **FM-55 | P1 (estado d) | categorias-vantagem-config.component.ts (`vantagensCount`, `confirmDelete`)** | Ao excluir categoria em uso, o aviso "N vantagens perderão a categoria" não aparece. | A contagem lê `configStore.vantagens()`, que esta tela não carrega. | Carregar as vantagens pela `ConfigApiService.listVantagens` no `loadData`. | Código + grep: `setVantagens` só existe na definição do store.
- **FM-56 | P1 | configs/bonus-config/bonus-config.component.ts (campo sigla)** | Mesmo defeito de FM-14 na sigla do bônus. | `text-transform` visual + `uppercaseValidator`. | Mesma correção. | Código.
- **FM-57 | P2 | bonus-config.component.ts (campo `formulaBase`)** | A fórmula não é validada na tela, e a dica cita FOR, AGI e DES fixos, que podem não existir no jogo. | Input livre e texto fixo. | Usar o `formula-editor` com as siglas do jogo atual. | Código.
- **FM-58 | P1 (estado d) | `confirmDelete` de classes, raças, bônus, itens, tipos, raridades etc.** | A confirmação diz só "não pode ser desfeita", sem informar uso em fichas ou em outras configurações. | Texto fixo. | Depende do que o back devolve ao excluir algo em uso: conferir antes de propor. | Código (tela); back pendente.
- **FM-59 | P2 | classes-config (`removeClasseBonus`, `removeClasseAptidaoBonus`) e racas-config (`removeRacaBonus`, `removeRacaClasse`)** | A lixeira remove sem perguntar, enquanto pontos e vantagens da mesma tela perguntam. | Chamada direta. | Mesmo `confirm` dos demais. | Código.

### Configuração: rodada 3 (vantagens, efeitos, equipamentos, raças)

- **FM-60 | P0 | configs/vantagens-config/efeito-form/efeito-form.component.ts (`podeSubmeter`; também `podeMostrarPreview`, `calcularPreview`, `formulaInvalida`)** | Na aba Efeitos da vantagem, escolhe o tipo, o alvo e o valor, e o botão "Salvar efeito" continua desabilitado. Só "Avanço de Dado" salva direto; vida e essência só salvam trocando o tipo depois de preencher o valor. A previsão por nível também não aparece. | Os `computed` leem `this.form.*`, objeto comum: a única dependência reativa é `tipoSelecionado`, então o resultado `false` calculado ao escolher o tipo fica guardado. | Transformar `form` em signal (ou um signal por campo) e atualizar por `[ngModel]`/`(ngModelChange)`; `onTipoChange` reseta por `set`. | Código. Teste: escolher tipo, depois alvo e valor, e esperar o botão habilitado.
- **FM-61 | P1 | configs/vantagens-config/vantagens-config.component.ts (`openDrawer`, `setupInsolitusEffect`)** | Ao criar uma vantagem comum, o tipo vai nulo e o nível máximo padrão (1) some. | `form.reset()` da base zera `tipoVantagem`; o effect não roda de novo porque `isInsolitus` já era `false`. | Coberto pela correção de FM-04 (reset com os valores iniciais). Teste próprio: criar vantagem e conferir `tipoVantagem='VANTAGEM'` no envio. | Código; reação do back ao nulo a conferir.
- **FM-62 | P1 | vantagens-config.component.ts (campo sigla)** | A sigla aparece em maiúsculas e é gravada em minúsculas. | `text-transform` visual, sem conversão nem validador. | Converter o valor, como em FM-14. | Código.
- **FM-63 | P1 | configs/classes-config/classes-config.component.ts (`openDrawer`, `onTabChange`) e configs/classes-config/classe-equipamento-inicial/classe-equip-inicial.component.ts (`carregarCatalogoPorClasseId`, vazio)** | Cria uma classe e vai direto a Equipamentos Iniciais: a lista de itens está vazia e não dá para adicionar. | `_pendingJogoIdParaItens` só é preenchido ao abrir classe existente, e o fallback do filho não faz nada. | Passar `jogoId` como `input` ao filho e carregar o catálogo por effect; remover o `setTimeout`/`ViewChild`. | Código.
- **FM-64 | P2 | classe-equip-inicial.component.ts (`carregarItensParaJogo`)** | Em jogo com mais de 200 itens, os demais não aparecem no select. | `listItens(jogoId, 0, 200)` fixo. | Buscar todas as páginas ou filtrar no servidor. | Código.
- **FM-65 | P2 | classe-equip-inicial.component.ts (`confirmRemoveGrupo`)** | Se uma das remoções falhar, os itens já removidos continuam na tela. | A lista só atualiza quando todas dão certo. | `forkJoin` e recarregar no fim, com sucesso ou erro. | Código.
- **FM-66 | P2 | vantagens-config.component.ts (template, `p-dialog`)** | O dialog de vantagem não tem largura definida e muda de tamanho conforme a aba. | Falta `[style]`, presente nas outras telas. | `[style]="{ width: '56rem', maxWidth: '95vw' }"`. | Código.
- **FM-67 | P2 | vantagens-config.component.ts (lista de efeitos e `confirmarDelecaoEfeito`)** | O Mestre vê "BONUS_ATRIBUTO" em vez de "Bônus em Atributo". | Exibe o enum cru. | Usar os rótulos de `TIPOS_EFEITO`. | Código.
- **FM-68 | P1 (estado b) | vantagens-config.component.ts (campo Categoria)** | Jogo sem categoria de vantagem: o campo é obrigatório, o select vem vazio e nada explica o que falta. | Sem tratamento de lista vazia. | Mesmo aviso com link de FM-52. | Código.

### Navegação e acesso

- **FM-20 | P1 | pages not-found.component.ts:16 e unauthorized.component.ts:16** | "Ir para Home" leva a outro 404. | `goHome()` navega para `/home`, rota inexistente. | Navegar para `/dashboard`. | app.routes.ts.
- **FM-21 | P1 | sidebar.component.ts:107** | O item de menu Participantes abre 404. | Rota `/mestre/participantes` não existe. | Apontar para o detalhe do jogo atual, que tem os participantes. | app.routes.ts.
- **FM-22 | P1 | current-game.guard.ts:26** | Jogador sem jogo selecionado que abre `/jogador/habilidades` cai em "não autorizado". | O guard sempre redireciona a `/mestre/jogos`. | Redirecionar conforme o contexto (`/jogador/jogos` para Jogador). | Código.
- **FM-23 | P1 | sidebar (carga de participantes via `participante-business.loadParticipantes`)** | No detalhe do jogo a lista de participantes pode ficar só com os pendentes. | A sidebar busca só PENDENTE e sobrescreve o store do jogo. | Contar pendentes em estado próprio, sem `setParticipantes`. | Código.
- **FM-24 | P1 | sidebar, carga do menu** | Se essa busca falhar, o menu não é montado. | `subscribe` sem `error`. | Montar o menu antes e só atualizar o badge depois. | Código.
- **FM-25 | P1 | main-layout e header (layout)** | No desktop o Jogador fica sem menu. | A sidebar só existe no drawer e o botão tem `lg:hidden`. | Mostrar a sidebar fixa em `lg` ou manter o botão visível. | Código.
- **FM-26 | P2 | main-layout** | O drawer continua aberto depois de clicar num item. | Nada o fecha na navegação. | Fechar em `NavigationEnd`. | Código.
- **FM-27 | P1 | auth.service.ts:74-75** | Quem abre um link direto deslogado perde o destino após o login. | `login()` em `/login` grava `REDIRECT_URL='/login'` por cima da URL salva pelo authGuard. | Não gravar quando a URL atual for `/login` ou já houver destino. | Código.
- **FM-28 | P1 | core/services/context.service.ts:174-179** | Possível sequência infinita de requisições ao entrar como jogador. | No erro, `getUserInfo` chama `switchContext`, que repete se a opção continuar inexistente. | Tentar uma única vez e mostrar erro. | Código; condição a reproduzir.

- **FM-29 | P1 | config-sidebar** | Os contadores do menu de configuração nunca aparecem, então o Mestre não vê o que falta configurar. | Leem o `ConfigStore`, cujos setters ninguém chama. | Buscar as contagens por API ao trocar de jogo e após salvar/excluir. | Código + grep dos setters de atributos, classes e vantagens.

### PrimeNG e visual

- **FM-40 | P1 | src/styles.css (afeta quase todas as telas)** | Mensagens de erro sem vermelho, item de menu ativo sem destaque, faixas de admin/simulação sem fundo. | PrimeFlex 3.3.1 e os estilos locais usam `--surface-*`, `--red-*`, `--orange-*`, `--primary-color`, `--text-color-secondary`, não definidos em primeflex.css nem em styles.css. | Bloco de aliases em styles.css: `--red-400: var(--p-red-400)`, `--surface-50: var(--p-surface-50)`, `--primary-color: var(--p-primary-color)`, `--primary-color-text: var(--p-primary-contrast-color)` etc. | grep com zero definições; tokens `--p-*` a conferir.
- **FM-41 | P2 | jogo-form (:75)** | Textarea de descrição sem estilo. | `pInputTextarea` não existe na v21. | Usar `pTextarea` (o módulo já está importado). | Código.
- **FM-42 | P1 | jogo-form (:37)** | Cada aviso aparece duas vezes. | `<p-toast />` local além do global, com o mesmo `MessageService`. | Remover o local. | Código.
- **FM-43 | P2 | jogo-form, jogos-list, jogo-detail, npcs, `handleReorder` das configs** | Dois toasts no mesmo erro. | O interceptor e o componente notificam. | Deixar só o interceptor. | Código.
- **FM-44 | P2 | jogos-list, jogo-detail, dashboard-mestre (uso de `app-empty-state`)** | Estados vazios sem ícone. | Passam `"pi-book"` sem a classe base `pi`. | Passar `"pi pi-book"`. | Código.
- **FM-45 | P2 | admin-usuarios:90 e jogos-list:65** | Ícone de busca fora do lugar. | `p-input-icon-left` foi removido. | Usar `p-iconfield` + `p-inputicon`. | Código.
- **FM-46 | P1 | admin-usuarios:121, 417, 532** | Ao escolher 10 ou 50 por página, usuários são pulados ou repetidos. | `pageSize` fixo em 20 ignora `event.rows`. | Usar `event.rows` e `page = first / rows`; zerar `first` ao buscar. | Código.
- **FM-47 | P2 | admin-usuarios** | Clicar em ordenar por nome não muda nada. | `pSortableColumn` numa tabela lazy sem enviar o sort. | Enviar o sort, se a API aceitar, ou remover. | Código.
- **FM-48 | P2 | page-header** | Tooltip não aparece. | `pTooltip` sem `TooltipModule`. | Importar o módulo. | Código.

## 2. A confirmar (não tratar como bug ainda)

- **Possível P0, primeiro jogo:** role.guard.ts:30-38 usa `contextService.activeRole()`, derivado de `user.jogos`. Mestre sem jogo não entraria em `/mestre/*` nem criaria o primeiro; Jogador sem jogo não entraria em `/jogador/jogos`. Falta ver `jogos` em `/usuarios/me`.
- **Possível P0, F5 em `/mestre/config` e `/admin`** (app.routes.ts:254 e :263): guards do mesmo array rodariam em paralelo, com o usuário ainda nulo. Falta conferir no fonte do Angular Router.
- npcs:584-592: valores `atributo_*` montados e não enviados no dto. Conferir o contrato.
- Excluir NPC chama `deleteFicha`: conferir se o endpoint existe, já que a regra diz que ficha nunca é deletada.
- jogo-form em edição envia só nome e descrição: conferir se o back zera as datas.
- aptidoes: coluna `tipoNome` e `patchValue` de `tipoAptidaoId` contra a resposta da API; campos `ativo` e `sigla` no back.
- itens: `p-tabs [value]="activeTab()"` (:289) sem retorno da mudança; "Novo Item" pode reabrir na aba Efeitos.
- itens: `alvo` do requisito é texto livre (:697-702); ver o que ocorre ao renomear a classe ou o atributo.
- prospeccao: o select vai só até d12 (:28-32) e o back aceita 1 a 100 faces; dado já gravado fora da lista abriria em branco.
- raridades: aceita mínimo maior que máximo (:457-460); conferir se o back valida.
- formula-editor recusa `min`, `max`, `floor`, `^`; conferir com o FormulaEvaluatorService.
- Selects dentro de dialog sem `appendTo`: conferir se `overlayOptions.appendTo` global é honrado.
- Causa das 8 falhas do spec do header (Maximum call stack).
- authInterceptor: cookie XSRF sem `decodeURIComponent` e domínio do cookie em produção.
- Cenários do dono: jogo sem configuração, configuração parcial, configuração alterada ou excluída com fichas existentes.

## 3. Arquivos do escopo que faltam ler

Em `configs/`:
- [x] classes-config
- [x] classe-equipamento-inicial (classe-equip-inicial)
- [x] racas-config
- [x] vantagens-config
- [x] vantagens-config/efeito-form
- [x] efeito-form/dado-up-preview
- [x] categorias-vantagem-config
- [x] bonus-config

Em `core/services/`:
- [ ] api/config-api.service.ts
- [ ] prospeccao.api.service.ts
- [ ] demais services de config em business/config ainda não lidos

Specs:
- [ ] header.component.spec

Lidos nesta etapa: generos, indoles e presencas (as duas últimas por diff contra generos), prospeccao, membros-corpo, habilidades, raridades-item, tipos-item, itens.

## 4. Pacotes

A escrever no fechamento, sem dois pacotes no mesmo arquivo.
