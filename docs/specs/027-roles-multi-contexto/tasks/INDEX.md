# Spec 027 — Tasks: Roles Multi-Contexto + ADMIN

> Produzido pelo BA/PO em 2026-04-17.
> Baseline: decisoes-po.md (autoritativo) + proposta-arquitetura-backend-v2.md + proposta-ux-frontend-v2.md.
> Estado do código verificado: 796 testes, `Usuario.role` = String ("JOGADOR" padrão), sem `tipoUsuario`, sem `RoleHierarchy`, sem `ContextService`.

---

## ALERTA CRITICO: Divergencia entre Proposta Backend v2 e Decisoes PO

A proposta backend v2 (secoes 2.1 e 6) descreve `role=null` como estado inicial de usuario novo e um endpoint `POST /api/v1/usuarios/me/role` para onboarding com escolha. As **`decisoes-po.md`** contradizem isso explicitamente:

> **RN-01:** Todo usuário novo começa como JOGADOR automaticamente. Não há onboarding com escolha de perfil.
> **RN-02:** O endpoint `POST /api/v1/usuarios/me/role` (autodefinicao de role do onboarding) **nao existe**. Cancelado.

As decisoes-po.md sao **autoritativas**. As tasks abaixo refletem as decisoes do PO, nao a proposta v2 onde houver conflito.

**Impacto direto:** As tasks T3 (CustomOAuth2UserService), T8 (relaxar constraint) e T9 (FE onboarding/guards) precisam ser ajustadas. A proposta UX v2 tambem descreve `/onboarding` — mas como o PO cancela o onboarding, essa tela NAO e implementada.

---

## Tabela de Rastreabilidade FE → BE

| Tela / Componente FE | Endpoint BE consumido | Metodo | Endpoint existe? | Observacao |
|---|---|---|---|---|
| Widget de contexto no header | `GET /api/v1/auth/eu` | GET | **Novo (T6-BE)** | Retorna tipoUsuario + jogos + roles por jogo |
| Seletor de contexto (dropdown) | `GET /api/v1/auth/eu` | GET | **Novo (T6-BE)** | Fonte das opcoes do `ContextService` |
| `/admin/usuarios` — listagem | `GET /api/v1/admin/usuarios` | GET | **Novo (T5-BE)** | Paginado, filtros busca + tipo |
| `/admin/usuarios` — alterar tipo | `PUT /api/v1/admin/usuarios/{id}/tipo-usuario` | PUT | **Novo (T5-BE)** | MESTRE/JOGADOR/ADMIN pelo ADMIN |
| `/admin/usuarios` — banir usuario | `PUT /api/v1/admin/usuarios/{id}/status` | PUT | **Novo (T5-BE)** | `{ status: "BANIDO"/"ATIVO" }` |
| Switch contexto MESTRE→JOGADOR (seletor) | `POST /api/v1/jogos/{id}/entrar-como-jogador` | POST | **Novo (T8-BE)** | Cria JogoParticipante(JOGADOR) idempotente |
| Botao "Voltar para Mestre" no banner | `DELETE /api/v1/jogos/{id}/sair-como-jogador` | DELETE | **Novo (T8-BE)** | Remove JP(JOGADOR), mantém JP(MESTRE) |
| authGuard — verificar tipoUsuario | `GET /api/v1/auth/eu` | GET | **Novo (T6-BE)** | Substitui `GET /api/v1/auth/me` como fonte de contexto |
| adminGuard — verificar ADMIN | `GET /api/v1/auth/eu` | GET | **Novo (T6-BE)** | `tipoUsuario === 'ADMIN'` |
| roleGuard — contexto ativo | Nenhum chamado extra | — | Usa `ContextService.activeRole()` local | Guard lê sinal computado, sem request |
| Seed ADMIN (nao e tela) | N/A — backend only | — | N/A | Seed via `CommandLineRunner` |

---

## Tabela de Rastreabilidade BE → FE

| Endpoint BE | Tela FE que consome | Quando e chamado | Observacao |
|---|---|---|---|
| `GET /api/v1/auth/eu` | Widget header (qualquer tela), authGuard, adminGuard | Ao carregar qualquer rota protegida + ao trocar contexto | Substitui `/auth/me` como fonte principal de estado de usuario |
| `GET /api/v1/admin/usuarios?page&size&search&tipoUsuario` | `/admin/usuarios` | Ao entrar na tela + filtrar + paginar | — |
| `PUT /api/v1/admin/usuarios/{id}/tipo-usuario` | `/admin/usuarios` — dialog "Alterar tipo" | Confirmar alteracao no dialog | — |
| `PUT /api/v1/admin/usuarios/{id}/status` | `/admin/usuarios` — botao banir/desbanir | Confirmar banimento no dialog | — |
| `POST /api/v1/jogos/{id}/entrar-como-jogador` | Widget contexto (seletor) | MESTRE seleciona contexto JOGADOR no mesmo jogo | Idempotente |
| `DELETE /api/v1/jogos/{id}/sair-como-jogador` | Banner "Visualizando como Jogador" | Clicar "Voltar para Mestre" | — |
| Seed/`AdminSeedRunner` (interno) | Nenhuma tela — backend only | Startup da aplicacao | — |
| `RoleHierarchy` bean (interno) | Nenhuma tela diretamente | Avaliacao dos 224 `@PreAuthorize` | Efeito transparente: ADMIN nao recebe 403 |
| `AuthorizationService @authz` (interno) | Nenhuma tela diretamente | Invocado via SpEL em `@PreAuthorize` | Reutilizavel por futuras specs |

---

## Itens Cortados e Motivo

| Item | De onde vem | Motivo do corte |
|---|---|---|
| `POST /api/v1/usuarios/me/role` | Proposta v2 secao 6, Spec 010 RF-03 | **PO cancela onboarding** — `decisoes-po.md` RN-01/RN-02 explicitamente removem este endpoint. JOGADOR e atribuido automaticamente no primeiro login. |
| Tela `/onboarding` (OnboardingComponent) | Proposta UX v2 secao 1, Spec 010 RF-12/13/US-10-06 | PO cancela o wizard de onboarding. Nao ha escolha de perfil inicial. |
| `onboardingGuard` | Proposta UX v2 secao 1.2 | Sem onboarding, guard nao e necessario. |
| `PUT /admin/usuarios/{id}/role-global` (endpoint separado) | Proposta backend v2 secao 5 | **Redundante.** `PUT /admin/usuarios/{id}/tipo-usuario` cobre todos os casos (MESTRE/JOGADOR/ADMIN). Manter dois endpoints causa confusao. O campo `role` legado sera atualizado internamente no service ao mudar `tipoUsuario`. |
| Fases 4 e 5 (migracao `@authz` para os 34 controllers) | Proposta backend v2 secao 8 | **Opcionais e fora do escopo MVP.** `RoleHierarchy` resolve os 224 `@PreAuthorize` sem tocar nenhum controller. Migrar para `@authz` e trabalho futuro. |
| `DefinirRoleInicialRequest` DTO | Proposta backend v2 secao 6 | Sem endpoint de onboarding, DTO nao existe. |
| `UsuarioController.definirRoleInicial()` | Proposta backend v2 | Sem endpoint de onboarding. |
| `ADMIN` como opcao no dialog "Alterar tipo" (na UI) | Proposta UX v2 secao 6.4 menciona exclusao | JA excluido na proposta, confirmado: `tiposDisponiveis` = [MESTRE, JOGADOR]. Promover para ADMIN e acao administrativa que exige conscio; por ora nao ha UI para isso. ADMIN so pode ser criado via seed ou outro ADMIN que altere via API. **Nota para PO:** devemos adicionar ADMIN como opcao no dialog futuro ou manter apenas via seed/API? Registrado como PA-027-01. |

---

## Lista de Tasks

| ID | Area | Titulo | Prioridade | Depende de | Estim. |
|---|---|---|---|---|---|
| T1 | BE | RoleHierarchy + MethodSecurityExpressionHandler no SecurityConfig | P0 | — | Pequena |
| T2 | BE | TipoUsuario enum + UsuarioStatus enum + campos em Usuario.java | P0 | — | Pequena |
| T3 | BE | CustomOAuth2UserService: JOGADOR automatico + bypass ADMIN via tipoUsuario | P0 | T2 | Pequena |
| T4 | BE | AuthorizationService (@authz bean) + repository methods | P0 | T2 | Media |
| T5 | BE | UsuarioAdminController + UsuarioAdminService (listar, alterar tipo, banir) | P0 | T2, T4 | Media |
| T6 | BE | AuthContextoController + GET /auth/eu + DTOs | P0 | T2, T4 | Media |
| T7 | BE | AdminSeedRunner (seed do primeiro ADMIN via properties) | P0 | T2 | Pequena |
| T8 | BE | JogoParticipante: relaxar constraint + endpoints entrar/sair-como-jogador | P1 | T4 | Media |
| T9 | FE | ContextService + ContextType + widget header + AuthService.tipoUsuario | P0 | T6-BE | Media |
| T10 | FE | AdminLayoutComponent + rota /admin/usuarios + AdminUsuariosComponent | P0 | T5-BE, T9 | Grande |
| T11 | FE | authGuard + adminGuard + roleGuard atualizados | P0 | T9 | Pequena |
| T12 | FE | MESTRE como JOGADOR: banner + switch no seletor de contexto | P1 | T8-BE, T9 | Media |

**Total:** 12 tasks — 8 BE + 4 FE.

**Ordem de execucao sugerida (faseada):**

- Fase 1 (paralelo): T1, T2, T7
- Fase 2 (apos T2): T3, T4
- Fase 3 (apos T4): T5, T6, T8
- Fase 4 (apos T6-BE): T9, T11
- Fase 5 (apos T9, T5-BE): T10
- Fase 6 (apos T8-BE, T9): T12

---

## Pontos em Aberto para o PO

| ID | Pergunta | Impacto |
|---|---|---|
| PA-027-01 | O ADMIN pode promover outro usuario para ADMIN via tela `/admin/usuarios`? Ou apenas via seed/API direta? | Afeta `tiposDisponiveis` no dialog de alteracao de tipo (incluir ADMIN ou nao) |
| PA-027-02 | O MESTRE auto-inscrito como JOGADOR aparece na lista de participantes (visto pelos outros jogadores) ou fica oculto? | Afeta visibilidade em `GET /jogos/{id}/participantes` e cards de fichas |
| PA-027-03 | `GET /api/v1/auth/eu` substitui `GET /api/v1/auth/me` ou coexiste? O `/auth/me` precisa ser atualizado para retornar `tipoUsuario`? | Afeta refactoring do `AuthService` no FE — dois endpoints ou migrar para um? |
| PA-027-04 | Usuario BANIDO: ao tentar logar, recebe erro no OAuth2 ou consegue autenticar mas todas as requests retornam 403? | Afeta onde a verificacao de `status=BANIDO` ocorre (CustomOAuth2UserService ou filtro HTTP) |

---

## Relatorio de Coerencia Final

**Backend:**
- 6 novos endpoints criados (GET /auth/eu, GET /admin/usuarios, PUT /admin/usuarios/{id}/tipo-usuario, PUT /admin/usuarios/{id}/status, POST /jogos/{id}/entrar-como-jogador, DELETE /jogos/{id}/sair-como-jogador)
- Todos os 6 sao consumidos por telas/componentes FE identificados
- 0 endpoints orfaos

**Frontend:**
- 4 telas/componentes novos principais (ContextService+widget, AdminLayout+AdminUsuarios, guards, banner simulacao)
- Todos os 4 dependem de endpoints BE identificados e mapeados
- 0 telas orfas

**Regressao:** RoleHierarchy + 796 testes existentes — nenhum teste deve falhar com a adicao dos beans de hierarquia (transparente para `@WithMockUser(roles="MESTRE")`).
