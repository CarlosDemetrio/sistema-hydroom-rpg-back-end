# BUGS — Klayrah RPG Ficha Controlador

> Preenchido manualmente durante inspeção do sistema.
> Última revisão: 2026-04-17

---

## BUG-SCHEMA — `vantagem_pre_requisitos` sem coluna `tipo` | **RESOLVIDO** — `@Column(columnDefinition = "VARCHAR(20) NOT NULL DEFAULT 'VANTAGEM'")` adicionado em `VantagemPreRequisito.java`; Hibernate agora gera DDL compatível com PostgreSQL em tabelas existentes. 2 testes adicionados.

---

## Diagnóstico Geral (2026-04-16)

**Todo o fluxo do Mestre está comprometido.** Problemas sistêmicos identificados:

1. **Backend — `lower(bytea)` generalizado**: BUG-003/007 afetam itens, classes e provavelmente outros endpoints de listagem com filtro por nome. H2 mascara o problema; PostgreSQL explode em 500. Qualquer listagem com filtro opcional falha. **Raiz**: `ddl-auto=update` + H2 nos testes = schema drift silencioso e bugs que nunca chegam a ser pegos.

2. **Frontend — UX/layout não testado manualmente**: dialogs truncados, sem responsividade, formulários sem feedback de validação, ngModel dentro de formGroup, menus duplicados. Os testes unitários cobrem lógica mas não validam usabilidade real.

3. **Rotas erradas**: BUG-010 (URL sem `/v1/`), BUG-015 (404 no Editar NPC) — endpoints chamados com paths incorretos, nunca exercitados em testes de integração reais.

**Ação necessária**: revisão completa dos testes de backend com PostgreSQL real (não H2) + walkthrough manual dos fluxos básicos do Mestre antes de qualquer nova feature.

---

## Como usar

- **ID**: sequencial (BUG-001, BUG-002, ...)
- **Area**: Frontend / Backend / BE+FE
- **Prio**: P0 (bloqueia uso) | P1 (incomoda muito) | P2 (cosmético / baixo impacto)
- **Status**: ABERTO | EM ANÁLISE | RESOLVIDO

---

## Bugs Abertos

| ID | Área | Prio | Tela / Endpoint | Descrição | Status |
|----|------|------|-----------------|-----------|--------|
| BUG-001 | Frontend | P1 | `/mestre/config` — menu lateral de configurações | Menu lateral de configurações não tem barra de rolagem; itens ficam cortados quando há muitas configs. Rever layout com UX/UI. | **RESOLVIDO** — `ConfigSidebarComponent`: `.sidebar-container` flex+col, `.nav-scroll` flex:1+overflow-y:auto; spec criado (16 testes) |
| BUG-002 | Frontend | P2 | Telas de config — botão "Nova X" | Botão de inclusão exibe ícone `+` duplicado: ícone PrimeNG `pi-plus` + texto `+ Nova Aptidão` (e similares). Ver print `3.png`. | **RESOLVIDO** — label corrigido em `BaseConfigTableComponent` |
| BUG-003 | Backend | P0 | `GET /api/v1/configuracoes/itens?jogoId=X` | 500 — `function lower(bytea) does not exist` no PostgreSQL. JPQL chama `LOWER(:nomeQuery)` e quando o param é `null` o PG infere tipo `bytea`. H2 (testes) passa, PG falha. | **RESOLVIDO** — `nomeQuery` pré-processado no service; 3 testes adicionados |
| BUG-004 | Frontend | P1 | `/mestre/config/*` — layout ConfigLayout | Sem responsividade: ao diminuir a tela, o sidebar de navegação ocupa a largura toda e o conteúdo principal cai para baixo. Nenhum breakpoint responsivo aplicado no `ConfigLayoutComponent`. Ver print `5.png`. | **RESOLVIDO** — `ConfigLayoutComponent`: sidebar sticky em desktop (260px), overlay + slide em mobile via `sidebarVisivel` signal; botão hamburguer no header; overlay escuro ao clicar fecha o menu; 5 testes adicionados |
| BUG-005 | Frontend | P1 | `/mestre/config/raridades-item`, `/mestre/config/vantagens` (e possivelmente outros) | `NG01350`: `[(ngModel)]` usado dentro de `[formGroup]` sem `[ngModelOptions]="{standalone: true}"`. Causa RuntimeError no console. Afeta ao menos `RaridadesItemConfigComponent` e `VantagensConfigComponent`. | **RESOLVIDO** — Auditoria completa: `raridades-item-config` usa `[ngModelOptions]="{ standalone: true }"` no `p-colorpicker`; `vantagens-config` usa no `p-checkbox isInsolitus`. Todos os demais `[(ngModel)]` nos outros componentes estão em abas/seções fora do `[formGroup]`. 1531 testes passando. |
| BUG-006 | BE+FE | P1 | Formulários de criação de config (ex: Nova Aptidão) | Campo "Ordem de Exibição" obrigatório no cadastro inicial é impeditivo. | **RESOLVIDO** — BE: `calcularProximaOrdemExibicao()` em todos os 18 services. FE: `Validators.required` removido de `ordemExibicao` em 16 componentes, asterisco nos labels removido, resets de criação limpos (4 arquivos). 1531 testes passando. |
| BUG-007 | Backend | P0 | `GET /api/v1/configuracoes/classes?jogoId=1` | 500 — padrão `lower(bytea)`. | **AUDITADO — NÃO REQUER FIX** — `ConfiguracaoClasseRepository` só chama `LOWER(:param)` com valores não-nulos (verificado na auditoria do agente). Investigar causa real do 500 separadamente. |
| BUG-008 | Frontend | P1 | `/mestre/config/racas` — navegação para aba | `PUT /api/v1/configuracoes/bonus/6` retorna 400 ao acessar a aba de Raças. Chamada inesperada ao bonus — provavelmente estado sujo de formulário de bônus não descartado ao trocar de aba. | **RESOLVIDO** — Causa raiz: `ErrorInterceptor` exibia toast de erro 400 na tela de destino (raças) mesmo sendo o erro de um save iniciado antes da navegação. Fix: `BonusConfigComponent.save()` usa `SKIP_ERROR_INTERCEPTOR + HttpContext` + error handler manual. Com `takeUntilDestroyed`, se o componente for destruído antes da resposta, nenhum toast espúrio aparece. 2 testes adicionados; 1478 passando. |
| BUG-009 | Frontend | P2 | `/mestre/config/vantagens` — `VantagensConfigComponent` | Warning: `allowSignalWrites` flag deprecated e ignorado no Angular 21. `effect()` aceita writes por padrão. Remover a opção `{ allowSignalWrites: true }` de todos os `effect()` do componente. | **RESOLVIDO** — Auditoria completa: nenhuma ocorrência de `allowSignalWrites` encontrada no projeto. Já estava corrigido anteriormente. |
| BUG-010 | Frontend | P0 | `/mestre/npcs` — `NpcsComponent` | URL errada no serviço de API: chama `/api/jogos/1/config/npc-dificuldades` (sem `/v1/` e path incorreto). | **RESOLVIDO** — `config-api.service.ts` corrigido para `/api/v1/configuracoes/npc-dificuldades?jogoId=`; 2 testes adicionados |
| BUG-011 | Frontend | P1 | Área do Mestre — navegação geral | Dois menus laterais coexistindo: o menu global (`MainLayout`/`MestreLayout`) aparece e desaparece dependendo da rota, gerando UX confusa. Usuário não sabe qual menu usar nem qual é o estado atual da navegação. Revisar arquitetura de layouts (MestreLayout vs MainLayout vs ConfigLayout). Ver print `13.png`. | **RESOLVIDO** — rotas `mestre/config/**` extraídas para `CONFIG_ROUTES` e movidas para entrada raiz independente em `app.routes.ts`, sem `MainLayout` na hierarquia. `ConfigLayoutComponent` agora é o componente raiz da seção config. 1476 testes passando. |
| BUG-012 | Frontend | P1 | Formulário de NPC (e provavelmente todos os forms) | Selects não são pré-preenchidos com opções disponíveis. Ao tentar salvar sem preencher campos obrigatórios, nenhuma mensagem de validação é exibida — o form falha silenciosamente sem indicar qual campo está faltando. Provavelmente afeta todos os formulários de config. | **RESOLVIDO** — Causa raiz: `NpcsComponent` lia raças/classes/gêneros/índoles/presenças do `ConfigStore` que nunca é populado nessa rota. Fix: 5 signals locais + chamadas diretas ao `ConfigApiService` em paralelo no `ngOnInit`. Isolado em `NpcsComponent` (demais forms carregam próprios dados). +12 testes; 49 passando. |
| BUG-013 | Frontend | P1 | Aba Anotações (ficha/NPC) — formulário inline | Layout truncado e sem responsividade: colunas Título, Conteúdo, Tipo e botões de visibilidade espremidos lado a lado de forma ilegível. Sem editor Markdown — campo "Conteúdo (Markdown)" é um textarea simples. Decisão original era usar `EditorModule` do PrimeNG para anotações ricas. UX precisa de redesign completo. Ver print `14.png`. | **RESOLVIDO** — `AnotacaoCardComponent` redesenhado (cards verticais, badges visibilidade, line-clamp 4 linhas, 18 testes). `FichaAnotacoesTabComponent`: grid responsivo 1-2 colunas, `p-dialog` para criar/editar, `p-editor` (Quill) substituindo textarea. `quill` adicionado às dependências. 27 testes passando. |
| BUG-014 | Frontend | P1 | Todos os dialogs "Conceder X" na ficha/NPC (Prospecção, XP, Insolitus, etc.) | Dialogs truncados: labels ocupam colunas espremidas, selects cortados, campos invisíveis, sem responsividade. UX inutilizável. Prospecção confirmada via print `16.png`; todos os demais "Conceder" afetados pelo mesmo padrão de layout. | **RESOLVIDO** — 6 dialogs corrigidos em 3 arquivos (`ficha-detail`, `prospeccao`, `ficha-vantagens-tab`): `[style]="{ 'min-width': '320px', width: 'NNNpx', 'max-width': '95vw' }"` adicionado; layout interno `flex flex-col gap-3`. 85 testes passando. |
| BUG-015 | Frontend | P0 | Botão "Editar" na tela de detalhe do NPC | Clique em "Editar" retorna 404. Rota `/mestre/fichas/:id/edit` não existia. | **RESOLVIDO** — rota adicionada em `app.routes.ts`; 2 testes adicionados |
| BUG-016 | Frontend | P0 | Abas Atributos e Aptidões da ficha/NPC | Não é possível editar atributos/aptidões diretamente nas abas. | **NÃO É BUG** — comportamento por design. Atributos/Aptidões são read-only nas abas; edição ocorre via Wizard (level-up ou criação). |
| BUG-017 | Frontend | P1 | Tela de detalhe NPC — scroll geral | Ao rolar a página, o header fixo (nome, nível, status, botões Editar/Duplicar/etc.) sobrescreve o conteúdo da tabela, gerando sobreposição visual. Header não tem `z-index` correto ou `position: sticky` conflitando com o scroll do conteúdo. Ver print `18.png`. | **RESOLVIDO** — `background: var(--app-surface-card)` adicionado ao `.ficha-header-sticky` em `ficha-detail.component.ts`. Causa raiz: `surface-card` utility só define `background-color`, insuficiente para stacking contexts criados por componentes PrimeNG. |
| BUG-018 | Arquitetura | P1 | Sistema de usuários e permissões (roles) | Sem troca de role sem deslogar: impossível testar JOGADOR↔MESTRE↔ADMIN no mesmo login. Spec 010 (ADMIN) foi cortada mas o problema permanece. | **SPEC PRONTA + TASKS CRIADAS** — Spec 027 consolidada (Spec 010+027 fundidas). Decisões PO: JOGADOR padrão automático; apenas ADMIN muda roles; ADMIN pode banir. BE v2: `RoleHierarchy(ADMIN>MESTRE>JOGADOR)` elimina 224 `@PreAuthorize` sem tocar controllers; `TipoUsuario{USUARIO,ADMIN}` + `@authz` contextual; dual-role MESTRE+JOGADOR via `JogoParticipante`. FE v2: `ContextService`; widget `p-select` + `p-tag`; `AdminLayoutComponent`; guards atualizados. **12 tasks em `docs/specs/027-roles-multi-contexto/tasks/`** (T1-T12; 8 BE + 4 FE; 0 endpoints órfãos; 0 telas órfãs). |

---

## Detalhamento

### BUG-001 — Menu lateral de configurações sem scroll

- **Área:** Frontend
- **Tela:** `/mestre/config` — sidebar de configurações do Mestre
- **Prioridade:** P1
- **Descrição:** O menu lateral de configurações do Mestre não possui barra de rolagem (`overflow-y: auto` ausente ou equivalente PrimeFlex). Com muitos itens de configuração (Categorias de Vantagem, Pontos de Vantagem, Níveis, Gêneros, Indoles, Presenças, Prospecção, Membros do Corpo, Habilidades, Raridades de Item, etc.), os itens do fundo ficam cortados/inacessíveis.
- **Resultado esperado:** Menu lateral com scroll para acessar todos os itens.
- **Resultado obtido:** Menu corta os itens; sem scroll visível.
- **Notas:** Possível oportunidade de redesign UX — considerar agrupamento por seção ou menu colapsável. Ver print `2.png`.

---

### BUG-002 — Botão "Nova X" com ícone + duplicado

- **Área:** Frontend
- **Tela:** Todas as telas de configuração do Mestre (ex: Aptidões, provavelmente todas as que usam `BaseConfigComponent`)
- **Prioridade:** P2
- **Descrição:** O botão de inclusão mostra o símbolo `+` duas vezes: uma vez como ícone PrimeNG (`icon="pi pi-plus"`) e outra embutida no label do texto (`+ Nova Aptidão`). Resultado visual: `+ + Nova Aptidão`.
- **Resultado esperado:** `+ Nova Aptidão` (ícone OU prefixo no texto, não os dois).
- **Resultado obtido:** `+ + Nova Aptidão`.
- **Notas:** Provavelmente em `BaseConfigComponent` ou no template padrão de todas as configs. Ver print `3.png`.

---

### BUG-003 — 500 em GET /configuracoes/itens (`lower(bytea)` no PostgreSQL)

- **Área:** Backend
- **Endpoint:** `GET /api/v1/configuracoes/itens?jogoId=X&page=0&size=200`
- **Prioridade:** P0 (bloqueia aba de equipamentos na edição de Classe)
- **Descrição:** `PSQLException: function lower(bytea) does not exist`. Ocorre no JPQL de `ItemConfigRepository.findByJogoIdWithFilters()` na linha com `LOWER(:nomeQuery)` — quando `nomeQuery` é `null`, o PostgreSQL não consegue inferir o tipo e trata como `bytea`. H2 (usado nos testes) aceita silenciosamente; PostgreSQL falha.
- **Arquivo:** `src/main/java/.../repository/ItemConfigRepository.java` linha 48
- **Linha problemática:** `AND (:nomeQuery IS NULL OR LOWER(i.nome) LIKE LOWER(CONCAT('%', :nomeQuery, '%')))`
- **Fix sugerido:** remover `LOWER()` do lado do parâmetro; passar `nomeQuery` já em lowercase do service, ou usar cast explícito.
- **Resultado esperado:** Lista de itens retornada normalmente.
- **Resultado obtido:** HTTP 500.
- **Notas:** Bloqueia `/mestre/config/itens` diretamente, via edição de Classe (aba equipamentos), via `/mestre/config/raridades-item`, e via dialog "Adicionar Item" na aba Equipamentos de qualquer ficha/NPC. Mesmo padrão pode existir em outros repositories com filtro por nome — auditar.

---

### BUG-004 — ConfigLayout sem responsividade (sidebar empurra conteúdo para baixo)

- **Área:** Frontend
- **Tela:** `/mestre/config/*` — `ConfigLayoutComponent`
- **Prioridade:** P1
- **Descrição:** Ao reduzir a largura da janela, o sidebar de navegação de configurações ocupa 100% da largura e o painel de conteúdo cai completamente para baixo. Nenhum breakpoint responsivo (ex: `lg:col-3` / `lg:col-9` do PrimeFlex) está aplicado no layout.
- **Resultado esperado:** Em telas pequenas, sidebar colapsável ou menu hamburguer; conteúdo sempre visível.
- **Resultado obtido:** Sidebar ocupa tela toda; conteúdo inacessível sem scroll.
- **Notas:** Relacionado ao BUG-001 (scroll ausente no sidebar). Ver print `5.png`. Pode ser resolvido em conjunto com redesign UX do menu de configurações.

---

### BUG-005 — `NG01350`: `ngModel` dentro de `formGroup` em RaridadesItemConfig

- **Área:** Frontend
- **Tela:** `/mestre/config/raridades-item` — `RaridadesItemConfigComponent`
- **Prioridade:** P1
- **Descrição:** `RuntimeError: NG01350` — algum campo do template usa `[(ngModel)]` dentro de um `[formGroup]`, o que é inválido. O campo precisa usar `formControlName` ou ter `[ngModelOptions]="{standalone: true}"`.
- **Resultado esperado:** Tela abre sem erros.
- **Resultado obtido:** RuntimeError no console; comportamento do formulário pode estar incorreto.
- **Notas:** Provavelmente campo de cor (`p-colorpicker` ou `input` de hex) que usa `ngModel` fora do padrão Reactive Forms do restante do form.

---

### BUG-006 — Ordem de Exibição obrigatória no cadastro inicial

- **Área:** Frontend + Backend
- **Tela:** Formulários de criação de todas as configs (Nova Aptidão, Novo Atributo, etc.)
- **Prioridade:** P1
- **Descrição:** O campo "Ordem de Exibição" é obrigatório no formulário de criação. Em listas grandes o usuário não tem como saber qual número usar sem consultar a lista — é um impeditivo de usabilidade. O valor deveria ser opcional no formulário: se omitido, o backend calcula automaticamente como `MAX(ordemExibicao) + 1` para o jogo/entidade.
- **Resultado esperado:** Campo opcional; novo registro inserido como último da lista por padrão.
- **Resultado obtido:** Campo obrigatório bloqueia criação até o usuário digitar um número.
- **Notas:** Afeta todas as entidades de configuração que usam `BaseConfigComponent` (ou formulário próprio com `ordemExibicao`). Fix envolve BE (calcular último+1 quando campo ausente) e FE (remover validação `required`). Ver print `8.png`.

---

<!-- Copiar o bloco acima para cada novo bug -->
