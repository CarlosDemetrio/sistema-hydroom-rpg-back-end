# S027-T11 — authGuard + adminGuard + roleGuard atualizados

**Area:** Frontend
**Prioridade:** P0
**Depende de:** T9-FE (ContextService e AuthService com tipoUsuario disponiveis)
**Desbloqueia:** T10-FE (adminGuard e usado nas rotas /admin)
**Estimativa:** Pequena (< 2h)

---

## Objetivo

Atualizar os guards existentes para suportar o novo modelo de `tipoUsuario` e `ContextService.activeRole()`. Criar o `adminGuard` novo.

**Estado atual dos guards:**
- `authGuard`: faz `getUserInfo()` (agora chama `/auth/eu`) e verifica autenticacao. Sem verificacao de `tipoUsuario`.
- `roleGuard`: verifica `user.role` (String legado). Nao conhece `ContextService`.

**Mudancas necessarias:**
- `authGuard`: adicionar redirecionamento para `/unauthorized` se `status === 'BANIDO'`
- `roleGuard`: usar `ContextService.activeRole()` em vez de `user.role`; ADMIN bypassa qualquer role guard
- `adminGuard`: novo guard (especificado aqui para documentar dependencias; implementado tambem em T10)

---

## Criterios de Aceite

- [ ] `authGuard` redireciona para `/login` quando nao autenticado (comportamento existente mantido)
- [ ] `authGuard` redireciona para `/unauthorized` quando `status === 'BANIDO'`
- [ ] `authGuard` NAO redireciona para onboarding quando `tipoUsuario === null` — PO cancela onboarding
- [ ] `roleGuard` usa `contextService.activeRole()` como role do usuario
- [ ] `roleGuard` retorna `true` para qualquer rota quando `tipoUsuario === 'ADMIN'` (bypass total)
- [ ] `roleGuard` redireciona para `/unauthorized` quando role ativa nao satisfaz roles requeridas
- [ ] `adminGuard` retorna `true` apenas quando `tipoUsuario === 'ADMIN'`
- [ ] `adminGuard` redireciona para `/unauthorized` para nao-ADMIN

---

## Detalhes Tecnicos

**Arquivo a modificar:** `src/app/guards/auth.guard.ts`

```typescript
export const authGuard: CanActivateFn = (_route, state) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  return authService.getUserInfo().pipe(
    map((user) => {
      if (!user) {
        saveRedirectUrl(state.url);
        return router.createUrlTree(['/login']);
      }

      // NOVO — usuario banido nao acessa nada
      if (user.status === 'BANIDO') {
        return router.createUrlTree(['/unauthorized']);
      }

      authService.setCurrentUser(user);
      return true;
    }),
    catchError(() => {
      saveRedirectUrl(state.url);
      return of(router.createUrlTree(['/login']));
    })
  );
};
```

**Arquivo a modificar:** `src/app/guards/role.guard.ts`

```typescript
export const roleGuard: CanActivateFn = (route, _state) => {
  const authService = inject(AuthService);
  const contextService = inject(ContextService);
  const router = inject(Router);

  const requiredRole = route.data['role'] as string | undefined;
  const requiredRoles = route.data['roles'] as string[] | undefined;

  const user = authService.currentUser();

  if (!user) {
    return router.createUrlTree(['/login']);
  }

  // ADMIN bypassa qualquer role guard — acesso irrestrito
  if (user.tipoUsuario === 'ADMIN') {
    return true;
  }

  if (!requiredRole && (!requiredRoles || requiredRoles.length === 0)) {
    return true;
  }

  // Usar contexto ativo em vez de user.role legado
  const activeRole = contextService.activeRole();

  if (requiredRole && activeRole !== requiredRole) {
    return router.createUrlTree(['/unauthorized']);
  }

  if (requiredRoles && requiredRoles.length > 0) {
    const hasRole = requiredRoles.includes(activeRole ?? '');
    if (!hasRole) {
      return router.createUrlTree(['/unauthorized']);
    }
  }

  return true;
};
```

**Arquivo novo:** `src/app/guards/admin.guard.ts`

```typescript
import { inject } from '@angular/core';
import { Router, CanActivateFn } from '@angular/router';
import { AuthService } from '@services/auth.service';

export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (auth.currentUser()?.tipoUsuario === 'ADMIN') {
    return true;
  }

  return router.createUrlTree(['/unauthorized']);
};
```

**Nota sobre ciclo de dependencia:** `roleGuard` injeta `ContextService`. `ContextService` injeta `AuthService`. `authGuard` injeta `AuthService`. Nao ha ciclo — `roleGuard` NAO injeta `authGuard`. Guard correto de usar nas rotas: `[authGuard, roleGuard]` (authGuard primeiro, garante que user esta carregado antes de roleGuard verificar o contexto).

---

## Endpoints envolvidos

Nenhum endpoint novo. Os guards apenas usam dados ja carregados pelo `authGuard` via `/auth/eu`.

---

## Testes obrigatorios

- [ ] `authGuard` com usuario BANIDO → redireciona para `/unauthorized`
- [ ] `authGuard` com usuario normal → retorna `true`
- [ ] `roleGuard` com ADMIN (tipoUsuario=ADMIN) → retorna `true` independente da role requerida
- [ ] `roleGuard` com MESTRE (contextService retorna 'MESTRE') em rota que requer 'MESTRE' → `true`
- [ ] `roleGuard` com JOGADOR em rota que requer 'MESTRE' → redireciona para `/unauthorized`
- [ ] `adminGuard` com tipoUsuario=ADMIN → `true`
- [ ] `adminGuard` com tipoUsuario=USUARIO → redireciona para `/unauthorized`
