# Rodada 20 — 2026-04-17 (Sessao 23 — Wave Bugs FE + Spec 027)

> Branch: `main`
> Sessao: 23
> Backend: sem alteracoes de codigo (796-832 testes — a auditar)
> Frontend: 11 bugs resolvidos em 3 waves paralelas + Spec 027 arquitetura completa

---

## Resumo

Sessao dedicada a correcao em massa de bugs visuais e de UX identificados durante inspecao de 2026-04-16, mais a criacao completa da Spec 027 (Roles Multi-Contexto + ADMIN), que consolida a Spec 010 cancelada com o novo design de roles.

Foram lancados multiplos agentes em paralelo para maximizar throughput. Ao final, o agente BA produziu revisao criteriosa BE-FE com tabela de rastreabilidade (0 endpoints orfaos, 0 telas orfas) e 12 task files prontos para execucao.

---

## Entregas Frontend (FE)

### Wave 1 (paralela)

| Bug | Componente | Fix |
|-----|-----------|-----|
| BUG-001 | `ConfigSidebarComponent` | `.sidebar-container` flex+col; `.nav-scroll` flex:1+overflow-y:auto; spec criado (16 testes) |
| BUG-004 | `ConfigLayoutComponent` | Sidebar sticky 260px desktop; overlay + slide mobile via `sidebarVisivel` signal; botao hamburguer; 5 testes |
| BUG-005 | `RaridadesItemConfigComponent`, `VantagensConfigComponent` | `[ngModelOptions]="{ standalone: true }"` em `p-colorpicker` e `p-checkbox`; 1531 testes passando |
| BUG-006 FE | 16 componentes de config | `Validators.required` removido de `ordemExibicao`; asterisco dos labels removido; resets limpos em 4 arquivos |
| BUG-009 | Auditoria geral | Nenhuma ocorrencia de `allowSignalWrites`; ja corrigido anteriormente |
| BUG-014 | `ficha-detail`, `prospeccao`, `ficha-vantagens-tab` | 6 dialogs com `[style]="{ 'min-width': '320px', width: '...', 'max-width': '95vw' }"` + layout interno `flex flex-col gap-3`; 85 testes |

### Wave 2 (paralela)

| Bug | Componente | Fix |
|-----|-----------|-----|
| BUG-008 | `BonusConfigComponent` | `SKIP_ERROR_INTERCEPTOR + HttpContext` + `takeUntilDestroyed`; causa raiz: `ErrorInterceptor` exibia toast 400 na pagina destino pos-navegacao; 2 testes; 1478 passando |
| BUG-011 | `app.routes.ts` | 19 rotas `mestre/config/**` extraidas para `CONFIG_ROUTES` constante; entrada raiz independente sem `MainLayout`; 1476 testes |
| BUG-013 | `FichaAnotacoesTabComponent`, `AnotacaoCardComponent` | Grid 1-2 colunas; `p-dialog` criar/editar; `p-editor` (Quill) substituindo textarea; cards verticais com badges; `quill` adicionado; 27 testes |
| BUG-017 | `ficha-detail.component.scss` | `background: var(--app-surface-card)` no `.ficha-header-sticky`; causa: `surface-card` so define `background-color` |

### Wave 3 (paralela)

| Bug | Componente | Fix |
|-----|-----------|-----|
| BUG-012 | `NpcsComponent` | Removido `ConfigStore` (nunca populado nessa rota); 5 signals locais + chamadas diretas `ConfigApiService` em paralelo no `ngOnInit`; +12 testes; 49 passando |

---

## Arquitetura e Specs

### BUG-018 — Analise de Arquitetura (Tech Lead Java + UX Architect)

- **Java Tech Lead v2** (28KB): `RoleHierarchy(ADMIN>MESTRE>JOGADOR)` elimina 224 `@PreAuthorize` sem tocar controllers; `TipoUsuario{USUARIO,ADMIN}` + `UsuarioStatus{ATIVO,BANIDO}`; `@authz` bean contextual por `jogoId`; dual-role MESTRE+JOGADOR via 2 `JogoParticipante`; `AdminSeedRunner` por email; `GET /auth/eu`; 5 fases incrementais
- **UX Architect v2** (48KB): `ContextService` com `ContextType='ADMIN'|'MESTRE'|'JOGADOR'`; widget `p-select` + `p-tag` no header; `AdminLayoutComponent` com faixa vermelha; `adminGuard`; banner "Visualizando como Jogador"; guards atualizados

### Decisoes PO (Spec 027)

1. Todo usuario novo comeca como JOGADOR automaticamente (sem onboarding com escolha)
2. Apenas ADMIN pode mudar roles (JOGADOR→MESTRE→ADMIN e vice-versa)
3. MESTRE pode alternar MESTRE↔JOGADOR no proprio jogo (contexto de teste)
4. ADMIN pode banir usuarios (`status: ATIVO | BANIDO`)
5. Seed do primeiro ADMIN via email em properties
6. Onboarding cancelado; `POST /usuarios/me/role` cancelado

### Spec 027 — Tasks (BA/PO — revisao criteriosa BE-FE)

- **INDEX.md**: tabela de rastreabilidade completa + itens cortados + 5 pontos abertos para PO
- **12 task files** (T1..T12): 8 BE + 4 FE
- **0 endpoints orfaos** (todos os 6 endpoints novos tem tela FE consumidora)
- **0 telas orfas** (todos os 4 componentes FE tem endpoint BE alimentando)
- **796 testes existentes: impacto zero** — `RoleHierarchy` transparente para `@WithMockUser`

| Task | Area | Titulo | Prio |
|------|------|--------|------|
| T1 | BE | RoleHierarchy + MethodSecurityExpressionHandler | P0 |
| T2 | BE | TipoUsuario + UsuarioStatus enums + campos em Usuario | P0 |
| T3 | BE | CustomOAuth2UserService: JOGADOR automatico + bypass ADMIN | P0 |
| T4 | BE | AuthorizationService (@authz bean) + repository methods | P0 |
| T5 | BE | UsuarioAdminController + UsuarioAdminService | P0 |
| T6 | BE | AuthContextoController + GET /auth/eu + DTOs | P0 |
| T7 | BE | AdminSeedRunner idempotente | P0 |
| T8 | BE | JogoParticipante dual role + endpoints entrar/sair-como-jogador | P1 |
| T9 | FE | ContextService + widget header + AuthService.tipoUsuario | P0 |
| T10 | FE | AdminLayoutComponent + /admin/usuarios + AdminUsuariosComponent | P0 |
| T11 | FE | authGuard + adminGuard + roleGuard atualizados | P0 |
| T12 | FE | MESTRE como JOGADOR: banner + switch no seletor | P1 |

---

## Pontos em Aberto (PA-027-01..05) — Aguardando PO

| ID | Pergunta |
|----|----------|
| PA-027-01 | ADMIN pode promover outro para ADMIN via tela? Ou so seed/API? |
| PA-027-02 | MESTRE inscrito como JOGADOR aparece na lista de participantes? |
| PA-027-03 | `/auth/eu` substitui ou coexiste com `/auth/me`? |
| PA-027-04 | Usuario BANIDO bloqueado no OAuth2 ou no filtro HTTP? |
| PA-027-05 | Como MESTRE remove JP(JOGADOR) permanentemente? (UX T12) |

---

## Implementacao Spec 027 — Todas as 12 Tasks Concluidas

### Backend (T1–T8) — sessao 23

| Task | Arquivo principal | Resultado |
|------|-------------------|-----------|
| T1 — RoleHierarchy + MethodSecurity | `SecurityConfig.java` | ✅ `RoleHierarchyImpl.fromHierarchy(ADMIN>MESTRE>JOGADOR)` + bean static |
| T2 — TipoUsuario + UsuarioStatus + campos | `TipoUsuario.java`, `UsuarioStatus.java`, `Usuario.java` | ✅ 2 enums + campos na entity |
| T3 — CustomOAuth2UserService | `CustomOAuth2UserService.java` | ✅ BANIDO bloqueia OAuth2; ADMIN bypass; novos usuarios USUARIO+ATIVO. 904 testes. |
| T4 — AuthorizationService (@authz bean) | `AuthorizationService.java` | ✅ `isMestreNoJogo`, `isDonoDaFicha`, `isParticipanteNoJogo`, ADMIN bypass |
| T5 — UsuarioAdminController + Service | `UsuarioAdminController.java` | ✅ GET /admin/usuarios (paginado), PUT tipo-usuario (PA-027-01: ADMIN incluso), PUT status |
| T6 — Enriquecer GET /usuarios/me | `UsuarioService.buscarAtualComContexto()`, `JogoContextoResponse.java`, `UsuarioResponse.java` | ✅ tipoUsuario + status + jogos (dual role agrupado). PA-027-03 honrado. |
| T7 — AdminSeedRunner idempotente | `AdminSeedRunner.java` | ✅ `@Profile("!test")`, propriedade `app.admin.seed-emails` |
| T8 — Dual role + ConstraintMigrationRunner | `JogoParticipante.java`, `ConstraintMigrationRunner.java` | ✅ uk_jogo_usuario_role; POST entrar-como-jogador; DELETE sair-como-jogador |

**Nota T8:** `JogoParticipanteRepositoryTest.testParticipanteDuplicado` falhou apos T8 (constraint relaxada). Corrigido: dividido em `testDualRolePermitido()` + `testParticipanteDuplicadoMesmaRole()`.

### Frontend (T9–T12) — sessao 23

| Task | Arquivos criados/modificados | Testes |
|------|------------------------------|--------|
| T9 — ContextService + AuthService + header | `context.service.ts` (novo, 32 testes), `auth.service.ts` (JogoMembro + tipoUsuario), `header.component.ts` (p-select contexto + badge ADM) | 1576 total, 0 falhas |
| T10 — AdminLayout + AdminUsuarios | `admin-layout.component.ts`, `admin-api.service.ts`, `admin-usuarios.component.ts`, rotas `/admin`, sidebar + header menu | 46 novos |
| T11 — authGuard + roleGuard + adminGuard | `auth.guard.ts` (BANIDO→/unauthorized), `role.guard.ts` (ADMIN bypass + ContextService.activeRole), `admin.guard.ts` (novo) | 24 (guards) |
| T12 — MESTRE banner + context switch | `jogo-contexto-api.service.ts` (novo), `context.service.ts` (entrarComoJogador auto), `mestre-layout.component.ts` (banner laranja) | 670+ mestre folder |

**Spec 027 CONCLUIDA** — 12/12 tasks (8 BE + 4 FE).

---

## Proxima Acao

1. **GAP-ESTADO-COMBATE** (P1) — endpoint `GET /fichas/{id}/estado-combate` + aba Sessao FE (desbloqueado)
2. **AUDIT-BE-FE** (P2) — auditar endpoints sem tela (baixa prio)
3. **Fechamento v0.0.1-RC** — apos GAP-ESTADO-COMBATE
