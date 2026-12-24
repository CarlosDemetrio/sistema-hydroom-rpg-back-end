# FE-MESTRE · PrimeNG e lógica (mestre, admin, shared, pages, guards, interceptors, services globais)

Status: **CONCLUÍDO** em 2026-12-24. Leitura de código do front, do PrimeNG 21.1.1, do Angular Router e dos contratos do back. Rodei só o `header.component.spec`. Não abri telas: tudo aqui precisa da confirmação do QA.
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
- **FM-06 | P0 | base-config.component.ts (`ngOnInit`), telas que o estendem, e dashboard-mestre, npcs, prospeccao-pendentes** | Trocar de jogo no seletor muda o rótulo "Configurando: …", mas a lista continua a do jogo anterior; um "Novo" grava no jogo novo e um "Editar" altera o jogo antigo. | A carga ocorre só no init; nada reage a `currentGameId()`. | Recarregar por `effect`/`toObservable(currentGameId)`: limpar `items`, fechar o dialog e chamar `loadData()`. | Código.
- **FM-07 | P1 | configs/tipos-item-config/tipos-item-config.component.ts:384-391 (uso em :297)** | O campo Subcategoria nunca aparece no dialog, nem ao criar nem ao editar. | `computed` lê `form.get('categoria').value`, que não é signal: sem dependência reativa, guarda para sempre o `[]` da primeira leitura. | Criar `categoriaSelecionada = signal<CategoriaItem \| null>(null)`, atualizar em `onCategoriaChange` e `openDialog`, e ler esse signal no computed. | Código.
- **FM-08 | P2 | configs/itens-config/itens-config.component.ts:823-827** | A amostra de cor da raridade não aparece no dialog do item. | Mesma causa de FM-07 (retorna antes de ler `raridades()`). | Signal `raridadeSelecionadaId` alimentado pelo `onChange` do select, por `openDialog` e por `editItem`. | Código.
- **FM-09 | P1 | configs/itens-config/itens-config.component.ts:221-225** | A coluna "Efeitos" mostra 0 para todo item, mesmo com efeitos. | `[value]="'0'"` fixo no template. | Remover a coluna, ou exibir a contagem se o resumo da API passar a trazê-la (muda contrato: decisão). | Código.
- **FM-10 | P2 | itens-config.component.ts:844-852** | Permite adicionar efeito "Fórmula customizada" com a fórmula vazia. | `podeAdicionarEfeito` não checa `novoEfeitoFormula`. | Exigir `novoEfeitoFormula().trim()` para esse tipo. | Código.
- **FM-11 | P2 | itens-config.component.ts:1049-1060 e 1095-1106** | A lixeira de efeito/requisito apaga na hora, sem pergunta. | `confirmRemoveEfeito`/`confirmRemoveRequisito` chamam a API direto. | Passar por `confirmationService.confirm`, como em `confirmDelete` (:1002). | Código.
- **FM-12 | retirado** | A coluna do back tem 2 casas decimais (`MembroCorpoConfig.java:46`), então 12,5% não existe e o arredondamento da tela não perde dado.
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
- **FM-58 | P1 (estado d) | `confirmDelete` de todas as telas de configuração** | O Mestre exclui raça, classe, atributo ou aptidão usada em fichas sem aviso e sem bloqueio. | A mensagem é fixa. No back, `deletar` de Atributo, Classe, Aptidão e Raça só confere pré-requisito de vantagem, e o `deletar` da base não confere nada. A regra registrada do projeto diz que classe em uso por ficha ativa deveria dar 409. | Back: recusar com 409 e a contagem de fichas. Front: mostrar essa mensagem. Para as demais configurações, ver decisão pendente D1. | Código dos quatro services e de `AbstractConfiguracaoService.java:96`.
- **FM-59 | P2 | classes-config (`removeClasseBonus`, `removeClasseAptidaoBonus`) e racas-config (`removeRacaBonus`, `removeRacaClasse`)** | A lixeira remove sem perguntar, enquanto pontos e vantagens da mesma tela perguntam. | Chamada direta. | Mesmo `confirm` dos demais. | Código.

### Configuração: rodada 3 (vantagens, efeitos, equipamentos, raças)

- **FM-60 | P0 | configs/vantagens-config/efeito-form/efeito-form.component.ts (`podeSubmeter`; também `podeMostrarPreview`, `calcularPreview`, `formulaInvalida`)** | Na aba Efeitos da vantagem, escolhe o tipo, o alvo e o valor, e o botão "Salvar efeito" continua desabilitado. Só "Avanço de Dado" salva direto; vida e essência só salvam trocando o tipo depois de preencher o valor. A previsão por nível também não aparece. | Os `computed` leem `this.form.*`, objeto comum: a única dependência reativa é `tipoSelecionado`, então o resultado `false` calculado ao escolher o tipo fica guardado. | Transformar `form` em signal (ou um signal por campo) e atualizar por `[ngModel]`/`(ngModelChange)`; `onTipoChange` reseta por `set`. | Código. Teste: escolher tipo, depois alvo e valor, e esperar o botão habilitado.
- **FM-61 | P0 | configs/vantagens-config/vantagens-config.component.ts:832 (`openDrawer`), effect perto de :782; causa em shared/components/base-config/base-config.component.ts:194-195** | Criar uma vantagem comum falha ao salvar. Só passa quem marca e desmarca "Insólitus". | `form.reset()` põe `tipoVantagem` em `null`; o effect não roda de novo porque `isInsolitus` já era `false`. O back grava o nulo (`VantagemConfigMapperImpl:140`) numa coluna `nullable = false` (`VantagemConfig.java`, `tipo_vantagem`). O nível máximo padrão (1) também some. | FM-04 resolve. Teste próprio: abrir "Nova Vantagem", preencher e conferir `tipoVantagem: 'VANTAGEM'` no envio. | Código do front e do back; o erro exato na tela fica para o QA.
- **FM-62 | P1 | vantagens-config.component.ts (campo sigla)** | A sigla aparece em maiúsculas e é gravada em minúsculas. | `text-transform` visual, sem conversão nem validador. | Converter o valor, como em FM-14. | Código.
- **FM-63 | P1 | configs/classes-config/classes-config.component.ts (`openDrawer`, `onTabChange`) e configs/classes-config/classe-equipamento-inicial/classe-equip-inicial.component.ts (`carregarCatalogoPorClasseId`, vazio)** | Cria uma classe e vai direto a Equipamentos Iniciais: a lista de itens está vazia e não dá para adicionar. | `_pendingJogoIdParaItens` só é preenchido ao abrir classe existente, e o fallback do filho não faz nada. | Passar `jogoId` como `input` ao filho e carregar o catálogo por effect; remover o `setTimeout`/`ViewChild`. | Código.
- **FM-64 | P2 | classe-equip-inicial.component.ts (`carregarItensParaJogo`)** | Em jogo com mais de 200 itens, os demais não aparecem no select. | `listItens(jogoId, 0, 200)` fixo. | Buscar todas as páginas ou filtrar no servidor. | Código.
- **FM-65 | P2 | classe-equip-inicial.component.ts (`confirmRemoveGrupo`)** | Se uma das remoções falhar, os itens já removidos continuam na tela. | A lista só atualiza quando todas dão certo. | `forkJoin` e recarregar no fim, com sucesso ou erro. | Código.
- **FM-66 | P2 | vantagens-config.component.ts (template, `p-dialog`)** | O dialog de vantagem não tem largura definida e muda de tamanho conforme a aba. | Falta `[style]`, presente nas outras telas. | `[style]="{ width: '56rem', maxWidth: '95vw' }"`. | Código.
- **FM-67 | P2 | vantagens-config.component.ts (lista de efeitos e `confirmarDelecaoEfeito`)** | O Mestre vê "BONUS_ATRIBUTO" em vez de "Bônus em Atributo". | Exibe o enum cru. | Usar os rótulos de `TIPOS_EFEITO`. | Código.
- **FM-68 | P1 (estado b) | vantagens-config.component.ts (campo Categoria)** | Jogo sem categoria de vantagem: o campo é obrigatório, o select vem vazio e nada explica o que falta. | Sem tratamento de lista vazia. | Mesmo aviso com link de FM-52. | Código.

### Rodada 4: contratos com o back e acesso

- **FM-70 | P0 | role.guard.ts (`activeRole`) + core/services/context.service.ts:81-89 + app.routes.ts:132, 207** | Mestre recém-promovido, sem nenhum jogo, cai em "não autorizado" ao abrir Jogos e não cria o primeiro. Jogador novo, sem jogo, também não abre a área do Jogador para pedir entrada. | O papel vem só dos jogos em que a pessoa participa (`UsuarioService.buscarAtualComContexto` monta `jogos` pelas participações); lista vazia dá `activeRole = null`. | No guard, quando não houver contexto, usar o papel da conta: `contextService.activeRole() ?? user.role`. Após criar jogo, recarregar `getUserInfo()`. | Código do front e do back.
- **FM-71 | P0 | app.routes.ts:254 e :263 (role.guard.ts, admin.guard.ts, current-game.guard.ts)** | F5 ou link direto em qualquer tela de `/mestre/config` ou em `/admin` tira a pessoa da página e manda ao login. | Os guards do mesmo array são avaliados juntos (`_router-chunk.mjs:2367-2464`): o `roleGuard` lê `currentUser()` nulo antes de o `authGuard` terminar o `getUserInfo()`. Não há carga do usuário na inicialização do app. | Pôr `authGuard` numa rota pai sem componente e os demais guards na rota filha, como já ocorre nas outras áreas. | Código + fonte do Angular Router.
- **FM-72 | P1 | core/services/api/config-api.service.ts:216 e :394** | Arrastar classes ou raças sempre dá "Erro ao salvar a ordem". | O front chama `PUT /classes/reordenar` e `PUT /racas/reordenar`; `ClasseController` e `RacaController` não têm esse endpoint (os outros 10 têm). | Criar os dois endpoints no padrão de `AtributoController`. | Código dos controllers.
- **FM-73 | P1 | campo `ativo` em classes, generos, indoles, presencas, membros-corpo, atributos, racas e aptidoes** | Desmarca "Ativo", salva com sucesso e nada muda. | Nenhum DTO de entrada do back tem `ativo`; o valor é descartado. | Remover o campo das telas, ou implementá-lo: decisão pendente D2. | grep nos DTOs e models do back.
- **FM-74 | P1 | configs/aptidoes-config/aptidoes-config.component.ts:160-165 e :265** | A sigla da aptidão some depois de salvar. | O back não tem `sigla` em aptidão (`AptidaoResponse`). | Remover o campo da tela. | Código.
- **FM-75 | P1 | aptidoes-config.component.ts:244** | A coluna "Tipo" fica vazia. | Lê `tipoNome`; a API devolve `tipoAptidaoNome`. | Trocar o campo da coluna. | Código.
- **FM-76 | P1 | npcs (:584-592)** | Escolhe a dificuldade, vê os atributos preenchidos, salva e o NPC nasce sem eles. | `NpcCreateRequest` não tem atributos e o dto não os envia. | Ou gravar os atributos numa segunda chamada após criar, ou retirar os campos: decisão pendente D3. | Código.
- **FM-77 | P1 | core/services/business/config/categoria-vantagem-config.service.ts (`createItem`, `updateItem`)** | Muda a ordem da categoria e ela não é salva. | Os dois métodos montam o corpo sem `ordemExibicao`. | Incluir `ordemExibicao`, conferindo o DTO do back. | Código.
- **FM-78 | P1 | configs/raridades-item-config/raridades-item-config.component.ts:508-513** | Escolher a cor pelo seletor deixa o campo inválido ("##RRGGBB") e bloqueia o salvar. | O `p-colorpicker` já devolve o valor com `#` (`primeng-colorpicker.mjs:315-319`) e a tela acrescenta outro. | Só acrescentar `#` se faltar, como em categorias-vantagem (`onColorChange`). | Código + fonte do PrimeNG.
- **FM-79 | P2 | jogo-form (:169-187)** | Editar nome ou descrição apaga as datas do jogo, se houver. | O form não envia as datas e `JogoService.java:124-125` grava o nulo. | Reenviar as datas carregadas. | Código.
- **FM-80 | P2 | core/services/business/config/item-config.service.ts (`getApiListMethod`)** | Jogo com mais de 200 itens não mostra o restante no catálogo. | Página fixa `0, 200`. | Paginar na tabela ou buscar todas as páginas. | Código.
- **FM-81 | P1 | racas-config.component.ts:111 e vantagens-config.component.ts:129 (também itens-config.component.ts:289)** | Fecha o dialog numa aba interna e abre outro registro: ele volta naquela aba, e em "Nova" ela está desabilitada. | `[value]="activeTab()"` sem `(valueChange)`: a troca feita pelo usuário não chega ao signal, e `set('dados')` não muda nada. | `[(value)]="activeTab"` com o tipo do signal ajustado, ou o `onTabChange` de classes-config. | Código + `primeng-tabs.mjs` (`value` é `model`).
- **FM-82 | P2 | shared/layout/header.component.spec.ts** | 8 testes falham. | Nesta execução, os erros visíveis são `localStorage` indefinido (`reading 'getItem'`), a mesma causa de `current-game.service`. Não reproduzi a recursão citada na ficha; a saída veio resumida e mostrou 5 dos 8 erros. | Definir `localStorage` no setup do Vitest e rodar de novo. | Execução do spec.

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

## 2. A confirmar em tela

- Estado d: abrir ficha cuja raça, classe ou atributo foi excluído (o registro some das consultas pelo soft delete).
- Estado c: fórmula com sigla que não existe mais; ver o que a ficha mostra.
- itens: `alvo` do requisito é texto livre (itens-config:697-702); ver o efeito de renomear a classe ou o atributo.
- formula-editor recusa `min`, `max`, `floor` e `^`; conferir com o que o motor do back aceita.
- FM-28: condição para as requisições repetidas em context.service.
- FM-40: conferir se os tokens `--p-*` indicados existem no tema.
- Cookie XSRF em produção, com front e API em subdomínios diferentes: se falhar, nenhuma gravação funciona.

Conferidos e descartados: excluir NPC usa endpoint existente; o `appendTo` global é honrado pelo `p-select`; raridade com mínimo maior que máximo é recusada pelo back (vale para atributo; derivado não conferido).

## 3. Decisões pendentes com o dono

- **D1:** ao excluir configuração em uso por fichas (vantagem, bônus, gênero, índole, presença, membro, nível): bloquear, ou permitir com aviso?
- **D2:** o campo "Ativo" das configurações deve existir de verdade ou sair das telas?
- **D3:** os atributos do NPC preenchidos pela dificuldade devem ser gravados?
- **D4:** o dado de prospecção vai só até d12 na tela (prospeccao-config:28-32) e o back aceita de 1 a 100 faces. Liberar outros?

## 4. Fluxos (origem, passos, onde trava, confirmação, destino)

1. **Primeiro jogo:** login → dashboard → Jogos. Trava no acesso (FM-70). Depois de criar, o contexto não é recarregado.
2. **Configurar o jogo:** jogo → configurações (tela cheia). Os contadores não aparecem (FM-29), então não se sabe o que falta; não há botão para voltar ao app; F5 expulsa (FM-71).
3. **Criar vantagem com efeito:** Dados → Pré-requisitos → Efeitos. Trava ao salvar (FM-61) e no efeito (FM-60).
4. **Criar classe completa:** Dados → 5 abas. Mostra dados de outra classe (FM-51) e o equipamento não carrega (FM-63). Avisa por toast e continua no dialog.
5. **Criar item:** exige raridade e tipo cadastrados e não avisa (FM-52). Salvar fecha o dialog: para pôr efeitos é preciso reabrir o item.

## 5. Cobertura

Lidos: todas as telas de `configs/`, layouts, guards, interceptors, rotas, páginas, shared e services globais.
Lidos em parte: `config-api.service.ts` e `prospeccao.api.service.ts` (só as chamadas HTTP); base-config-table e efeitos em vantagens-config, trecho final do template; racas-config, trecho final do template; imports e decorators de algumas telas de config; `header.component.spec` (até a linha 95).
Não lidos: demais arquivos `.spec.ts` do escopo. Nenhum estado foi testado em tela.

## 6. Pacotes (nenhum arquivo em dois pacotes)

Comum a todos. Repo: front `ficha-controlador-front-end`, branch `fix/revisao-geral`, uma worktree por pacote. Não mudar: textos, rotas e fluxos não citados; PrimeNG 21.1.1. Comandos: `npx vitest run <specs do pacote>`, `npx tsc --noEmit -p tsconfig.app.json`, `npx ng build`. Pronto quando: testes verdes e gate COMPLETE ≥ 0,90. Se algo não bater com o pacote: parar e reportar. Entrega: hash, `diff --stat`, saída dos comandos e veredito. A correção exata está no achado citado.

| Pacote | Objetivo | Arquivos | Achados | Teste a escrever primeiro |
| --- | --- | --- | --- | --- |
| **P1 Acesso** | Entrar e recarregar sem ser expulso | app.routes.ts, role.guard, current-game.guard, context.service, auth.service, not-found, unauthorized | FM-20, 22, 27, 28, 70, 71 | Dado Mestre com `jogos: []`, quando abre `/mestre/jogos`, então entra; dado F5 em `/mestre/config`, então permanece |
| **P2 Base de configuração** | Formulário com padrões, troca de jogo segura, reordenação correta | base-config.component, base-config-table.component | FM-01, 02, 04, 05, 06 (configs), 13, 15, 16, 54 | Dado 3 itens, quando arrasta o 1º para o fim, então o payload é 2,3,1 |
| **P3 Vantagens** | Criar vantagem e efeito | vantagens-config, efeito-form | FM-03, 60, 61, 62, 66, 67, 68, 81 | Dado tipo, alvo e valor preenchidos nessa ordem, então "Salvar efeito" habilita |
| **P4 Classes e raças** | Sub-recursos corretos ao reabrir | classes-config, classe-equip-inicial, racas-config | FM-03, 50, 51, 53, 59, 63, 64, 65, 81 | Dado classe A com pontos, quando cria B, então a aba de B está vazia |
| **P5 Itens** | Catálogo utilizável em jogo vazio | itens-config, tipos-item-config, raridades-item-config, item-config.service | FM-07, 08, 09, 10, 11, 52, 78, 80, 81 | Dado categoria com subcategorias, quando seleciona, então o campo aparece |
| **P6 Demais configs** | Campos que a tela mostra são salvos | aptidoes, atributos, bonus, categorias-vantagem (tela e service), pontos-vantagem, generos, indoles, presencas, membros-corpo, prospeccao, tipos-aptidao | FM-03, 14, 55, 56, 57, 73 (após D2), 74, 75, 77 | Dado "for" digitado, então o valor do controle é "FOR" |
| **P7 Layout e menu** | Menu presente e correto | sidebar, main-layout, layout/header e seu spec, config-sidebar, page-header, setup do Vitest | FM-21, 23, 24, 25, 26, 29, 48, 82 | Dado erro ao buscar pendentes, então o menu aparece |
| **P8 Jogos, NPC e admin** | Telas do Mestre e admin | jogo-form, jogos-list, jogo-detail, npcs, dashboard-mestre, prospeccao-pendentes, admin-usuarios | FM-06 (essas telas), 41, 42, 43, 44, 45, 46, 47, 76 (após D3), 79 | Dado 50 por página, quando vai à página 2, então pede `page=1&size=50` |
| **P9 Tema** | Cores visíveis | src/styles.css | FM-40 | Sem teste unitário: print antes e depois |
| **P10 Back** (repo `ficha-controlador`) | Reordenar classe/raça e proteger exclusão | ClasseController, RacaController e os services de Classe, Raça, Atributo e Aptidão | FM-58, 72 | `PUT /classes/reordenar` responde sucesso e grava a ordem; comando: `./mvnw test -Dtest=<classe>` |

Ordem sugerida: P1, P2, P3, depois P4 a P10. P2 vem antes de P3 porque FM-61 depende do reset da base.
FM-73 atravessa P4 e P6: cada pacote remove o campo só nos próprios arquivos.
