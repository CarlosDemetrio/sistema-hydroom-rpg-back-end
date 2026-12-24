# S027-T9 — ContextService + ContextType + widget header + AuthService.tipoUsuario

**Area:** Frontend
**Prioridade:** P0
**Depende de:** T6-BE (GET /api/v1/auth/eu deve existir)
**Desbloqueia:** T10-FE, T11-FE, T12-FE
**Estimativa:** Media (2-4h)

---

## Objetivo

Criar o `ContextService` centralizado que gerencia o estado de contexto do usuario (ADMIN / MESTRE-no-jogo / JOGADOR-no-jogo) e atualizar o `HeaderComponent` para exibir o widget de seletor de contexto conforme proposta UX v2.

Tambem atualizar o `AuthService` / `UserInfo` para incluir `tipoUsuario` e `jogos` vindos de `GET /api/v1/auth/eu`.

---

## Criterios de Aceite

- [ ] `ContextService` criado em `core/services/context.service.ts` com `contextOptions`, `activeContext`, `activeRole`, `switchContext()`, `isAdminMode`, `isSimulatingJogador`, `hasMultipleContexts`
- [ ] `ContextType = 'ADMIN' | 'MESTRE' | 'JOGADOR'` exportado
- [ ] `UserInfo` atualizado com `tipoUsuario: 'ADMIN' | 'JOGADOR' | 'MESTRE' | null` e `jogos?: JogoMembro[]`
- [ ] `AuthService.getUserInfo()` migrado para consumir `GET /api/v1/auth/eu` (em vez de `/auth/me`)
- [ ] `isMestre` e `isJogador` no `AuthService` mantidos como computed de compatibilidade (nao quebrar componentes existentes)
- [ ] Widget no `HeaderComponent` exibe: contexto estatico (1 opcao) ou dropdown `p-select` (multiplas opcoes)
- [ ] Ao trocar contexto via dropdown: `switchContext(key)` navega para rota correta (ADMIN → `/admin/usuarios`, MESTRE → `/mestre/dashboard`, JOGADOR → `/jogador/fichas`)
- [ ] `contextKey` salvo em `sessionStorage` (nao localStorage)
- [ ] ADMIN com `isAdminInAlternateContext()` exibe `p-badge "ADM"` no avatar

---

## Detalhes Tecnicos

**Arquivo novo:** `src/app/core/services/context.service.ts`

Implementar conforme especificacao completa na `proposta-ux-frontend-v2.md` secao 3. Pontos criticos:

```typescript
// Tipos a exportar
export type ContextType = 'ADMIN' | 'MESTRE' | 'JOGADOR';

export interface ContextState {
  type: ContextType;
  jogoId?: number;
  jogoNome?: string;
  isViewingAsJogador?: boolean;
}

export interface ContextOption {
  key: string;           // 'admin' | `${jogoId}-MESTRE` | `${jogoId}-JOGADOR`
  type: ContextType;
  jogoId?: number;
  label: string;
  tagLabel: string;
  tagSeverity: 'danger' | 'warn' | 'info';
  tagIcon: string;
}
```

**Regra critica para `contextOptions`:**
- ADMIN aparece como primeira opcao com key `'admin'`, severity `'danger'`, icon `'pi pi-shield'`
- Jogos com `roles: RoleJogo[]` (novo campo do `/auth/eu`) geram uma entrada por role
- Se `meuRoles` nao existe (backend legado): fallback para `[meuRole]` como array singleton

**Arquivo a modificar:** `src/app/services/auth.service.ts`

```typescript
export interface UserInfo {
  id?: string;
  name: string;
  email: string;
  picture?: string;
  // NOVO — vem de GET /auth/eu
  tipoUsuario?: 'ADMIN' | 'MESTRE' | 'JOGADOR' | null;
  status?: 'ATIVO' | 'BANIDO';
  jogos?: JogoMembro[];
  // DEPRECADO — manter para compatibilidade com componentes existentes
  role?: 'MESTRE' | 'JOGADOR';
}

export interface JogoMembro {
  jogoId: number;
  jogoNome: string;
  roles: string[];  // ["MESTRE"] | ["JOGADOR"] | ["MESTRE", "JOGADOR"]
  statusParticipacao: string;
}

// Atualizar getUserInfo() para chamar /auth/eu
getUserInfo(): Observable<UserInfo> {
  return this.http.get<UserInfo>(`${this.apiUrl}/auth/eu`, {
    withCredentials: true,
    context: new HttpContext().set(SKIP_ERROR_INTERCEPTOR, true)
  }).pipe(
    tap(user => this.setCurrentUser(user))
  );
}

// Manter como computed de compatibilidade
public isMestre = computed(() =>
  this.currentUser()?.tipoUsuario === 'ADMIN'
  || this.currentUser()?.role === 'MESTRE'
  || this.currentUser()?.tipoUsuario === 'MESTRE'
);
```

**Arquivo a modificar:** `src/app/shared/layout/header.component.ts`

Remover: `hasBothRoles()`, `switchRole()`, `shouldShowGameSelector()` (ou mantelos como deprecated sem exibicao)

Adicionar:
- `inject(ContextService)` para obter `contextService`
- Widget de contexto conforme proposta UX v2 secoes 5.2 a 5.5
- `p-badge "ADM"` no avatar quando `isAdminInAlternateContext()`
- `contextMenuItems` como `computed<MenuItem[]>` para versao tablet

**Arquivo a modificar:** `src/app/core/models/jogo.model.ts`

```typescript
export interface JogoResumo {
  // ... campos existentes ...
  meuRole: RoleJogo;          // manter — compatibilidade
  meuRoles?: RoleJogo[];      // NOVO — array para dual role; fallback: [meuRole]
}
```

---

## Endpoints envolvidos

| Metodo | Path | Quando e chamado |
|--------|------|-----------------|
| GET | `/api/v1/auth/eu` | `authGuard` (ao navegar para qualquer rota protegida) |

---

## Testes obrigatorios

- [ ] `ContextService.contextOptions()` com usuario ADMIN (sem jogos) → retorna `[{ key: 'admin', type: 'ADMIN' }]`
- [ ] `contextOptions()` com MESTRE em 2 jogos → retorna 2 entradas MESTRE
- [ ] `contextOptions()` com MESTRE com dual role (MESTRE+JOGADOR no mesmo jogo) → retorna 2 entradas para o mesmo jogo
- [ ] `switchContext('admin')` navega para `/admin/usuarios` e seta `_forceAdminContext = true`
- [ ] `switchContext('123-MESTRE')` navega para `/mestre/dashboard`
- [ ] `isSimulatingJogador()` retorna `true` quando MESTRE esta no contexto JOGADOR do mesmo jogo
- [ ] `sessionStorage` salvo com `contextKey` ao trocar contexto
- [ ] Widget header: `p-select` visivel quando `contextOptions().length > 1`, widget estatico quando `length === 1`
