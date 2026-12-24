# Decisões do PO — Spec 027 (Roles + ADMIN)

> Registradas em 2026-04-17. Substituem premissas conflitantes nas propostas v1 e v2.

---

## Regras de Negócio Definitivas

### RN-01 — Role padrão de novos usuários

**Todo usuário novo começa como JOGADOR automaticamente.**
- `CustomOAuth2UserService` atribui `role = JOGADOR` no primeiro login OAuth2
- **Não há onboarding com escolha de perfil.** O wizard de onboarding da Spec 010 (RF-12, RF-13, US-10-06, T7) está **cancelado**
- O usuário simplesmente entra como JOGADOR e pode solicitar ao ADMIN promoção para MESTRE se quiser criar campanhas

### RN-02 — Quem pode mudar roles

**Apenas o ADMIN pode alterar roles de usuários.**

| Ação | Quem pode | Endpoint |
|------|-----------|---------|
| JOGADOR → MESTRE | Apenas ADMIN | `PUT /api/v1/admin/usuarios/{id}/role` |
| MESTRE → JOGADOR | Apenas ADMIN | `PUT /api/v1/admin/usuarios/{id}/role` |
| Qualquer → ADMIN | Apenas ADMIN | `PUT /api/v1/admin/usuarios/{id}/role` |
| ADMIN → qualquer | Apenas ADMIN (outro, para evitar lock-out) | `PUT /api/v1/admin/usuarios/{id}/role` |

**Implicação:** O endpoint `POST /api/v1/usuarios/me/role` (autodefinição de role do onboarding) **não existe**. Cancelado.

### RN-03 — Switch de contexto por perfil

| Perfil | Pode alternar para |
|--------|--------------------|
| ADMIN | ADMIN ↔ MESTRE ↔ JOGADOR (qualquer contexto) |
| MESTRE | MESTRE ↔ JOGADOR (no próprio jogo — para testar experiência) |
| JOGADOR | Apenas JOGADOR (sem switch) |

O switch do MESTRE para JOGADOR é **contextual ao jogo** (visualizar como jogador no mesmo jogo que administra), não uma mudança de role global.

### RN-04 — ADMIN pode banir usuários

**ADMIN tem poder de banir qualquer usuário do sistema.**

- Banimento é diferente de revogação de role
- Usuário banido não consegue logar / acessar nenhum recurso
- Endpoint: `PUT /api/v1/admin/usuarios/{id}/status` com `{ status: "BANIDO" | "ATIVO" }`
- ADMIN não pode banir a si mesmo
- Banimento é reversível pelo ADMIN

### RN-05 — Seed do primeiro ADMIN

O primeiro ADMIN é provisionado por email via seed SQL/properties. Não há outro caminho para criar o primeiro ADMIN.

---

## Impacto nas propostas v2

### Backend v2 — alterações

| Seção | Antes | Agora |
|-------|-------|-------|
| Onboarding | `POST /usuarios/me/role`, `role=null` estado inicial | **Removido.** `CustomOAuth2UserService` atribui `JOGADOR` no primeiro login |
| RF-02/RF-03 Spec 010 | Fluxo de autodefinição de role | **Cancelados** |
| `Usuario.role` estado inicial | null (pendente onboarding) | `JOGADOR` (padrão imediato) |
| Novo endpoint | `PUT /admin/usuarios/{id}/status { status }` | **Adicionar** para banimento |
| `UsuarioStatus { ATIVO, BANIDO }` | Não existia | **Adicionar** campo `status` em `Usuario` |

### Frontend v2 — alterações

| Seção | Antes | Agora |
|-------|-------|-------|
| Rota `/onboarding` | Wizard com escolha MESTRE/JOGADOR | **Removida** — pode ser substituída por welcome page simples sem ação |
| `authGuard` — role null | Redireciona para onboarding | Não existe mais (role nunca é null) |
| Switch MESTRE | MESTRE ↔ JOGADOR | Mantido — MESTRE pode ver como JOGADOR no próprio jogo |
| Switch JOGADOR | Apenas JOGADOR | **Sem switch visível** — widget de contexto simplificado para JOGADOR |
| Tela admin | Alterar role | Adicionar coluna/ação de **banimento** + indicador de status BANIDO/ATIVO |

---

## O que NÃO muda

- `RoleHierarchy (ADMIN > MESTRE > JOGADOR)` — mantida, elimina os 224 `@PreAuthorize`
- `AuthorizationService (@authz)` — mantido, contextual por jogo
- Dual-role MESTRE+JOGADOR no mesmo jogo via `JogoParticipante` — mantido
- `ContextService` no FE com `ContextType = 'ADMIN' | 'MESTRE' | 'JOGADOR'` — mantido
- ADMIN com bypass total de `canAccessJogo()` — mantido
- Seed do primeiro ADMIN — mantido
