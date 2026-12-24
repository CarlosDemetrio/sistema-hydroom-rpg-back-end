# Spec 027 — Proposta de UX Frontend v2
## Roles Multi-Contexto: Onboarding + Switch de Contexto + Admin

> Produzido pelo UX Architect (PrimeNG) em 2026-04-16.
> Substitui e supera `proposta-ux-frontend.md` (v1, Spec BUG-018) e a Spec 010 FE (cortada).
> Fundamento: análise do código real de `header.component.ts`, `auth.service.ts`, `role.guard.ts`,
> `current-game.service.ts`, `app.routes.ts`, `mestre-layout.component.ts`.

---

## 0. Resumo Executivo

Esta proposta cobre quatro problemas distintos que antes estavam em specs separadas:

| Problema | Spec anterior | Status |
|---|---|---|
| Switch de contexto Mestre/Jogador | Spec BUG-018 / 027 v1 | Substituído |
| Onboarding usuário novo | Spec 010 FE (cortada) | Incorporado aqui |
| Tela de administração de usuários | Spec 010 FE (cortada) | Incorporado aqui |
| ADMIN no switch de contexto | Novo requisito PO | Novo |

**Decisão central:** um único `ContextService` gerencia todos os estados possíveis
(`ADMIN`, `MESTRE-no-jogo-X`, `JOGADOR-no-jogo-Y`) com um único widget no header.
Nenhuma tela separada de "trocar papel" é necessária — a troca acontece pelo seletor
de jogo que já existe, expandido para suportar o contexto ADMIN.

---

## 1. Fluxo de Onboarding (usuário novo — `tipoUsuario: null`)

### 1.1 Fluxo de navegação

```
GET /api/v1/auth/eu → tipoUsuario: null
        ↓
onboardingGuard redireciona → /onboarding
        ↓
Usuário escolhe papel
        ↓
POST /api/v1/usuarios/me/role   { tipoUsuario: "MESTRE" | "JOGADOR" }
        ↓
Sucesso → AuthService.setCurrentUser(updatedUser)
        ↓
Mestre → /mestre/jogos    Jogador → /jogador/jogos
```

### 1.2 Guard de onboarding

```typescript
// guards/onboarding.guard.ts
export const onboardingGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!auth.isAuthenticated()) {
    return router.createUrlTree(['/login']);
  }

  // tipoUsuario null = novo usuário, deve ir para onboarding
  if (auth.currentUser()?.tipoUsuario == null) {
    return router.createUrlTree(['/onboarding']);
  }

  return true;
};
```

O `authGuard` existente é atualizado para chamar `onboardingGuard` em sequência
— ou simplesmente: o `onboardingGuard` é adicionado ao array `canActivate` das
rotas filhas do `MainLayoutComponent`.

### 1.3 Layout da tela `/onboarding`

A rota `/onboarding` fica **fora** do `MainLayoutComponent` (sem header com seletor
de contexto, sem sidebar) — layout mínimo centrado, foco total na escolha.

```
┌──────────────────────────────────────────────────────────────┐
│                                                              │
│              [Logo] RPG Ficha Controlador                    │
│                                                              │
│  ┌────────────────────────────────────────────────────────┐  │
│  │  Olá, Carlos! Como você vai usar o Klayrah?            │  │
│  │  (subtítulo: Você pode mudar isso depois nas configs)  │  │
│  └────────────────────────────────────────────────────────┘  │
│                                                              │
│  ┌─────────────────────┐  ┌─────────────────────────────┐   │
│  │  [pi-crown 3rem]    │  │  [pi-user 3rem]             │   │
│  │                     │  │                             │   │
│  │  Quero criar        │  │  Quero jogar                │   │
│  │  campanhas          │  │                             │   │
│  │                     │  │  Vou participar de          │   │
│  │  Serei o Mestre     │  │  campanhas de outras        │   │
│  │  da mesa — vou      │  │  pessoas como Jogador       │   │
│  │  criar jogos e      │  │                             │   │
│  │  gerenciar fichas   │  │                             │   │
│  │                     │  │                             │   │
│  │  [Começar como      │  │  [Começar como              │   │
│  │    Mestre]          │  │    Jogador]                 │   │
│  └─────────────────────┘  └─────────────────────────────┘   │
│                                                              │
│              [p-progressSpinner — hidden]                    │
│              [p-message severity="error" — hidden]           │
│                                                              │
└──────────────────────────────────────────────────────────────┘
Mobile: cards empilhados verticalmente, largura 100%
```

**Componentes PrimeNG:**
- Dois `p-card` com `[style]="{'cursor':'pointer'}"` e hover via `surface-hover`
- Ícone principal: `<i class="pi pi-crown text-5xl text-primary">` / `pi-user`
- Botão de ação: `p-button` com `severity="primary"` (Mestre) e `severity="secondary"` (Jogador)
- Loading: `p-progressSpinner [style]="{'width':'2rem','height':'2rem'}"` inline abaixo dos cards
- Erro: `p-message [severity]="'error'" [text]="errorMsg()"` — aparece apenas se API falhar

**Especificações de design:**
- Padding container: `p-6` (96px lateral em desktop, `p-4` em mobile)
- Gap entre cards: `gap-4` (32px)
- Cards: largura máxima `28rem` cada, `min-height: 20rem`
- Ícone: `text-5xl` (40px), `mb-3`
- Título do card: `text-2xl font-bold mb-2`
- Descrição: `text-sm text-color-secondary line-height-3`
- Botão: `w-full mt-4`
- Fundo da página: `surface-ground` com logo centralizado no topo com `pt-8`

**Estados:**
- **Idle:** dois cards com hover destacado
- **Loading:** spinner substitui botões (ambos desabilitados), `p-button [loading]="true"`
- **Erro:** `p-message` com o erro da API; botões reabilitados para nova tentativa
- **Sucesso:** nenhum toast — navegação imediata sinaliza o sucesso

**Acessibilidade:**
- Cards com `role="button"` e `aria-label="Começar como Mestre"` / `"Começar como Jogador"`
- Focus trap não necessário (tela sem dialogs)
- `aria-busy="true"` no container durante o loading
- Navegação por teclado: Tab entre os dois cards, Enter para confirmar

---

## 2. Modelo Mental do Contexto

### 2.1 Hierarquia de estados possíveis

```
ADMIN
  └── pode entrar em contexto MESTRE dentro de Jogo X (se for participante)
  └── pode entrar em contexto JOGADOR dentro de Jogo Y (se for participante)
  └── contexto ADMIN = estado "global" sem jogo associado

MESTRE (tipoUsuario ≠ ADMIN)
  └── contexto é sempre "Jogo X como MESTRE"
  └── se tiver role JOGADOR no mesmo jogo: pode ver como Jogador (Opção A — ver seção 4)

JOGADOR
  └── contexto é sempre "Jogo X como JOGADOR"
  └── sem acesso ao contexto ADMIN ou Mestre
```

### 2.2 Tipo `ContextState`

```typescript
// core/services/context.service.ts

export type ContextType = 'ADMIN' | 'MESTRE' | 'JOGADOR';

export interface ContextState {
  type: ContextType;
  jogoId?: number;
  jogoNome?: string;
  // true apenas quando MESTRE está navegando como JOGADOR no mesmo jogo
  isViewingAsJogador?: boolean;
}

export interface ContextOption {
  key: string;               // 'admin' | `${jogoId}-MESTRE` | `${jogoId}-JOGADOR`
  type: ContextType;
  jogoId?: number;
  label: string;             // 'Modo Admin' | 'Jogo X — Mestre' | 'Jogo X — Jogador'
  tagLabel: string;          // 'ADMIN' | 'MESTRE' | 'JOGADOR'
  tagSeverity: TagSeverity;  // 'danger' | 'warn' | 'info'
  tagIcon: string;           // 'pi-shield' | 'pi-crown' | 'pi-user'
}

type TagSeverity = 'danger' | 'warn' | 'info';
```

### 2.3 Mapeamento visual dos papéis

| Contexto | `p-tag` severity | Ícone | Cor |
|---|---|---|---|
| ADMIN | `'danger'` | `pi-shield` | Vermelho/roxo — `--red-500` no Aura |
| MESTRE | `'warn'` | `pi-crown` | Âmbar — `--amber-500` |
| JOGADOR | `'info'` | `pi-user` | Azul — `--blue-500` |

A escolha de `'danger'` para ADMIN é intencional: sinaliza visualmente que o usuário
tem poder elevado, reduzindo o risco de ações acidentais em produção.

---

## 3. `ContextService` Revisado

```typescript
// core/services/context.service.ts
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '@services/auth.service';
import { CurrentGameService } from '@core/services/current-game.service';
import { JogosStore } from '@core/stores/jogos.store';
import { ToastService } from '@services/toast.service';
import { RoleJogo } from '@core/models/jogo.model';

export type ContextType = 'ADMIN' | 'MESTRE' | 'JOGADOR';

export interface ContextState {
  type: ContextType;
  jogoId?: number;
  jogoNome?: string;
  isViewingAsJogador?: boolean;
}

export interface ContextOption {
  key: string;
  type: ContextType;
  jogoId?: number;
  label: string;
  tagLabel: string;
  tagSeverity: 'danger' | 'warn' | 'info';
  tagIcon: string;
}

@Injectable({ providedIn: 'root' })
export class ContextService {
  private authService = inject(AuthService);
  private currentGameService = inject(CurrentGameService);
  private jogosStore = inject(JogosStore);
  private router = inject(Router);
  private toastService = inject(ToastService);

  // Forçar volta ao contexto ADMIN (ADMIN only)
  private _forceAdminContext = signal(false);

  // ---------------------------------------------------------------
  // Opções disponíveis no seletor
  // ---------------------------------------------------------------

  contextOptions = computed<ContextOption[]>(() => {
    const options: ContextOption[] = [];
    const tipoUsuario = this.authService.currentUser()?.tipoUsuario;
    const jogos = this.jogosStore.jogos().filter(j => j.ativo);

    // ADMIN sempre tem a opção "Modo Admin" no topo
    if (tipoUsuario === 'ADMIN') {
      options.push({
        key: 'admin',
        type: 'ADMIN',
        label: 'Modo Admin',
        tagLabel: 'ADMIN',
        tagSeverity: 'danger',
        tagIcon: 'pi pi-shield'
      });
    }

    // Jogos com roles — pode aparecer duas vezes se tiver MESTRE+JOGADOR no mesmo jogo
    for (const jogo of jogos) {
      // meuRole vem do backend (JogoResumo.meuRole)
      // Para MESTRE com role JOGADOR também: o backend deve retornar ambas as entradas
      // Isso é habilitado pela Spec 027 BE — `GET /auth/eu` lista roles por jogo
      const roles = jogo.meuRoles ?? [jogo.meuRole]; // meuRoles é array (novo campo)

      for (const role of roles) {
        if (role === 'MESTRE') {
          options.push({
            key: `${jogo.id}-MESTRE`,
            type: 'MESTRE',
            jogoId: jogo.id,
            label: `${jogo.nome}`,
            tagLabel: 'MESTRE',
            tagSeverity: 'warn',
            tagIcon: 'pi pi-crown'
          });
        } else if (role === 'JOGADOR') {
          options.push({
            key: `${jogo.id}-JOGADOR`,
            type: 'JOGADOR',
            jogoId: jogo.id,
            label: `${jogo.nome}`,
            tagLabel: 'JOGADOR',
            tagSeverity: 'info',
            tagIcon: 'pi pi-user'
          });
        }
      }
    }

    return options;
  });

  // ---------------------------------------------------------------
  // Contexto ativo
  // ---------------------------------------------------------------

  activeContext = computed<ContextState>(() => {
    const tipoUsuario = this.authService.currentUser()?.tipoUsuario;

    // ADMIN forçando contexto global
    if (tipoUsuario === 'ADMIN' && this._forceAdminContext()) {
      return { type: 'ADMIN' };
    }

    const game = this.currentGameService.currentGame();
    if (!game) {
      // Sem jogo → ADMIN fica em modo ADMIN, outros ficam sem contexto
      if (tipoUsuario === 'ADMIN') return { type: 'ADMIN' };
      return { type: this.authService.currentUser()?.tipoUsuario === 'MESTRE'
        ? 'MESTRE' : 'JOGADOR' };
    }

    // O contexto ativo usa a opção selecionada no seletor
    const selectedKey = this._selectedContextKey();
    const option = this.contextOptions().find(o => o.key === selectedKey);

    if (option) {
      return {
        type: option.type,
        jogoId: option.jogoId,
        jogoNome: game.nome,
        isViewingAsJogador: option.type === 'JOGADOR'
          && this.authService.currentUser()?.tipoUsuario === 'MESTRE'
      };
    }

    // Fallback para meuRole do jogo
    const role = game.meuRole;
    return {
      type: role,
      jogoId: game.id,
      jogoNome: game.nome
    };
  });

  // Chave da opção selecionada (persiste em sessionStorage)
  private _selectedContextKey = signal<string | null>(
    sessionStorage.getItem('contextKey')
  );

  activeRole = computed<ContextType | null>(() => this.activeContext().type);

  isAdminMode = computed(() => this.activeContext().type === 'ADMIN');

  isSimulatingJogador = computed(() => this.activeContext().isViewingAsJogador === true);

  hasMultipleContexts = computed(() => this.contextOptions().length > 1);

  // ---------------------------------------------------------------
  // Actions
  // ---------------------------------------------------------------

  switchContext(key: string) {
    const option = this.contextOptions().find(o => o.key === key);
    if (!option) return;

    const previous = this.activeContext();

    this._selectedContextKey.set(key);
    sessionStorage.setItem('contextKey', key);

    if (key === 'admin') {
      this._forceAdminContext.set(true);
      this.currentGameService.clearGame();
      this.toastService.info('Modo Admin ativado');
      this.router.navigate(['/admin/usuarios']);
      return;
    }

    this._forceAdminContext.set(false);

    if (option.jogoId) {
      this.currentGameService.selectGame(option.jogoId);
    }

    const tipoPrevio = previous.type;
    const tipoNovo = option.type;

    if (option.jogoNome) {
      this.toastService.info(
        `Contexto: ${option.label} — ${option.tagLabel}`
      );
    }

    if (tipoPrevio !== tipoNovo || previous.jogoId !== option.jogoId) {
      if (tipoNovo === 'ADMIN') {
        this.router.navigate(['/admin/usuarios']);
      } else if (tipoNovo === 'MESTRE') {
        this.router.navigate(['/mestre/dashboard']);
      } else {
        this.router.navigate(['/jogador/fichas']);
      }
    }
  }

  backToAdmin() {
    if (this.authService.currentUser()?.tipoUsuario !== 'ADMIN') return;
    this.switchContext('admin');
  }

  clearContext() {
    this._selectedContextKey.set(null);
    this._forceAdminContext.set(false);
    sessionStorage.removeItem('contextKey');
  }
}
```

**Nota sobre `meuRoles`:** o modelo `JogoResumo` atual tem `meuRole: RoleJogo` (string única).
A Spec 027 BE propõe `GET /auth/eu` com `jogos[].roles: RoleJogo[]`. Até o backend estar pronto,
o `ContextService` usa `meuRoles ?? [meuRole]` com fallback gracioso.

---

## 4. MESTRE como JOGADOR no próprio jogo

### Recomendação: Opção A — Backend suporta dual role (mais limpa)

**Argumento:** A Spec 027 BE já propõe `GET /auth/eu` retornando `roles: RoleJogo[]` por jogo.
Com isso, o seletor naturalmente exibe "Campanha X — MESTRE" e "Campanha X — JOGADOR" como
opções separadas. Não há estado especial, sem `signal viewingAsJogador` extra, sem lógica
condicional no frontend além do que já existe.

**Por que Opção B é inferior:**
- Cria estado paralelo (`viewingAsJogador`) não persistido no backend — recarregar a página perde o modo
- Acoplamento forte ao tipo de usuário (MESTRE com dual role vs MESTRE puro) em cada componente
- "Simular Jogador" cria expectativa de que o Mestre vê exatamente o que o Jogador vê —
  mas como MESTRE ele pode ter tokens de API extras, acesso a dados que a sessão Jogador real não teria

**Aparência no seletor com Opção A:**

```
┌─────────────────────────────────────┐
│ [pi-crown] Campanha X    [MESTRE] ✓ │  ← contexto ativo
│ [pi-user]  Campanha X   [JOGADOR]   │  ← mesmo jogo, role diferente
│ [pi-user]  Campanha Y   [JOGADOR]   │  ← outro jogo
└─────────────────────────────────────┘
```

O nome do jogo é idêntico para as duas linhas — a tag diferencia. Em mobile,
o `tagLabel` ("MESTRE" / "JOGADOR") aparece em badge colorido ao lado.

**Indicação visual de "Mestre testando como Jogador":**

Quando `isViewingAsJogador === true` (derivado do `activeContext`), o header exibe
um banner sutil abaixo da toolbar:

```html
@if (contextService.isSimulatingJogador()) {
  <div class="w-full px-4 py-2 bg-orange-100 border-bottom-1 border-orange-300
              flex align-items-center gap-2 text-orange-700"
       role="status"
       aria-live="polite">
    <i class="pi pi-eye text-sm" aria-hidden="true"></i>
    <span class="text-sm font-medium">
      Você está visualizando como Jogador neste jogo.
    </span>
    <p-button
      label="Voltar para Mestre"
      icon="pi pi-arrow-left"
      [text]="true"
      size="small"
      severity="warning"
      (onClick)="contextService.switchContext(mesmoJogoMestreKey())"
      class="ml-auto"
    ></p-button>
  </div>
}
```

---

## 5. Widget de Contexto no Header

### 5.1 Localização

Header, **região direita, antes do avatar**. O widget substitui completamente o bloco
`shouldShowGameSelector()` + `hasBothRoles()` existentes — ambos são removidos do `HeaderComponent`.

### 5.2 Variantes por breakpoint

```
Desktop (≥ 1280px — xl):
┌──────────────────────────────────────────────────────────────────┐
│ [Logo]    [Theme]    [Contexto Atual ▼ — seletor completo]  [👤]  │
│                       ┌───────────────────────────────────┐      │
│                       │ Contexto atual                    │      │
│                       │ ┌───────────────────────────────┐ │      │
│                       │ │ Campanha X      [MESTRE] ▼    │ │      │
│                       │ └───────────────────────────────┘ │      │
│                       └───────────────────────────────────┘      │
└──────────────────────────────────────────────────────────────────┘

Tablet (768px–1279px — md a lg):
┌────────────────────────────────────────────────────────────┐
│ [Logo]   [Theme]   [Campanha X [MESTRE]▼]   [👤]            │
│                     (sem label "Contexto atual")            │
└────────────────────────────────────────────────────────────┘

Mobile (< 768px):
┌─────────────────────────────┐
│ [≡]  [Logo]  [Theme]  [👤]   │
│                              │
│ Avatar menu inclui:          │
│  ↕ Campanha X [MESTRE]       │
│  → Trocar contexto...        │
└─────────────────────────────┘
```

### 5.3 Template do widget — Desktop XL

```html
<!-- Contexto único → widget estático (sem dropdown) -->
@if (contextService.contextOptions().length === 1) {
  <div class="hidden xl:flex align-items-center gap-2 px-3 py-2
              border-round-lg surface-100 border-1 surface-border"
       aria-label="Contexto atual"
       role="status">
    <i [class]="'text-lg ' + activeOption()?.tagIcon" aria-hidden="true"></i>
    <div class="flex flex-column gap-0">
      <span class="text-xs text-color-secondary font-semibold uppercase">Contexto atual</span>
      <span class="text-sm font-semibold">{{ activeOption()?.label }}</span>
    </div>
    <p-tag [value]="activeOption()?.tagLabel ?? ''"
           [severity]="activeOption()?.tagSeverity ?? 'info'"
           styleClass="text-xs ml-1">
    </p-tag>
  </div>
}

<!-- Múltiplos contextos → seletor dropdown -->
@if (contextService.contextOptions().length > 1) {
  <div class="hidden xl:flex flex-column gap-1 px-3 py-2
              border-round-lg surface-100 border-1 surface-border"
       style="min-width: 20rem">
    <span class="text-xs font-semibold uppercase text-color-secondary"
          id="ctx-label">
      Contexto atual
    </span>
    <p-select
      [options]="contextService.contextOptions()"
      optionValue="key"
      [ngModel]="activeContextKey()"
      (ngModelChange)="contextService.switchContext($event)"
      placeholder="Selecionar contexto..."
      appendTo="body"
      class="w-full"
      aria-labelledby="ctx-label">
      <!-- Cada item do dropdown -->
      <ng-template #item let-opt>
        <div class="flex align-items-center justify-content-between w-full gap-3 py-1">
          <div class="flex align-items-center gap-2 min-w-0">
            <i [class]="opt.tagIcon + ' text-base flex-shrink-0'" aria-hidden="true"></i>
            <span class="font-medium text-sm truncate">{{ opt.label }}</span>
          </div>
          <p-tag [value]="opt.tagLabel"
                 [severity]="opt.tagSeverity"
                 styleClass="text-xs flex-shrink-0 white-space-nowrap">
          </p-tag>
        </div>
      </ng-template>
      <!-- Item selecionado visível na caixa -->
      <ng-template #selectedItem let-opt>
        @if (opt) {
          <div class="flex align-items-center gap-2">
            <i [class]="opt.tagIcon + ' text-sm'" aria-hidden="true"></i>
            <span class="font-medium text-sm">{{ opt.label }}</span>
            <p-tag [value]="opt.tagLabel"
                   [severity]="opt.tagSeverity"
                   styleClass="text-xs">
            </p-tag>
          </div>
        }
      </ng-template>
    </p-select>
  </div>
}
```

### 5.4 Template do widget — Tablet (md–lg)

```html
<!-- Versão compacta: só badge clicável que abre p-menu popup -->
@if (contextService.activeRole()) {
  <div class="hidden md:flex xl:hidden align-items-center gap-2 px-2 py-2
              border-round-lg surface-100 border-1 surface-border cursor-pointer"
       (click)="ctxPopup.toggle($event)"
       (keydown.enter)="ctxPopup.toggle($event)"
       role="button"
       tabindex="0"
       [attr.aria-label]="'Contexto: ' + activeOption()?.label + ' — trocar'">
    <i [class]="(activeOption()?.tagIcon ?? 'pi pi-user') + ' text-base'"
       aria-hidden="true"></i>
    <span class="text-sm font-medium max-w-7rem white-space-nowrap
                 overflow-hidden text-overflow-ellipsis">
      {{ activeOption()?.label ?? 'Selecionar' }}
    </span>
    <p-tag [value]="activeOption()?.tagLabel ?? ''"
           [severity]="activeOption()?.tagSeverity ?? 'info'"
           styleClass="text-xs">
    </p-tag>
    <i class="pi pi-chevron-down text-xs text-color-secondary" aria-hidden="true"></i>
  </div>
  <p-menu #ctxPopup [model]="contextMenuItems()" [popup]="true"></p-menu>
}
```

O `contextMenuItems()` é um `computed<MenuItem[]>` que mapeia `contextOptions()`:

```typescript
contextMenuItems = computed<MenuItem[]>(() =>
  this.contextService.contextOptions().map(opt => ({
    label: `${opt.label}`,
    icon: opt.tagIcon,
    badge: opt.tagLabel,
    command: () => this.contextService.switchContext(opt.key)
  }))
);
```

### 5.5 Mobile — no menu do avatar

```typescript
userMenuItems = computed<MenuItem[]>(() => {
  const items: MenuItem[] = [];

  // Linha de contexto ativo (informativo)
  const active = this.contextService.activeContext();
  items.push({
    label: active.jogoNome
      ? `${active.jogoNome} — ${active.type}`
      : active.type,
    icon: this.contextService.activeContextOption()?.tagIcon ?? 'pi pi-user',
    disabled: true,
    styleClass: 'text-xs font-semibold'
  });

  // Trocar contexto (se múltiplos)
  if (this.contextService.hasMultipleContexts()) {
    items.push({ separator: true });
    items.push({
      label: 'Trocar contexto',
      icon: 'pi pi-sync',
      items: this.contextService.contextOptions().map(opt => ({
        label: `${opt.label} — ${opt.tagLabel}`,
        icon: opt.tagIcon,
        command: () => this.contextService.switchContext(opt.key)
      }))
    });
  }

  items.push({ separator: true });
  items.push({ label: 'Perfil', icon: 'pi pi-user',
    command: () => this.router.navigate(['/profile']) });
  items.push({ label: 'Sair', icon: 'pi pi-sign-out',
    command: () => this.logout() });

  return items;
});
```

### 5.6 Badge de identidade real para ADMIN simulando outro papel

Quando ADMIN está em contexto MESTRE ou JOGADOR, o `p-avatar` exibe um `p-badge`
sobreposto indicando a identidade real:

```html
<div class="relative inline-flex cursor-pointer"
     (click)="userMenu.toggle($event)">
  <p-avatar
    [label]="getInitials()"
    [image]="authService.currentUser()?.picture || undefined"
    shape="circle"
    size="large">
  </p-avatar>

  <!-- Badge "ADMIN" visível apenas quando ADMIN simula outro papel -->
  @if (contextService.isAdminInAlternateContext()) {
    <p-badge
      value="ADM"
      severity="danger"
      class="absolute"
      style="bottom: -4px; right: -4px; font-size: 0.6rem"
      pTooltip="Você é ADMIN navegando como {{ contextService.activeContext().type }}"
      tooltipPosition="left">
    </p-badge>
  }
</div>
```

`isAdminInAlternateContext()` é um `computed`:

```typescript
isAdminInAlternateContext = computed(() =>
  this.authService.currentUser()?.tipoUsuario === 'ADMIN'
  && this.activeContext().type !== 'ADMIN'
);
```

---

## 6. Tela de Administração de Usuários (`/admin/usuarios`)

### 6.1 Rota e acesso

Rota `/admin/usuarios` usa o `AdminLayoutComponent` (novo, ver seção 8).
Guard: `adminGuard` (novo) — verifica `tipoUsuario === 'ADMIN'`.

O link para `/admin/usuarios` aparece em dois lugares:
1. **No seletor de contexto** — quando ADMIN escolhe "Modo Admin", navega para lá automaticamente
2. **No menu do avatar** — item "Painel Admin" visível apenas quando `tipoUsuario === 'ADMIN'`

Não há link na sidebar (evita confusão com o menu contextual do Mestre/Jogador).

### 6.2 Layout da tela

```
┌──────────────────────────────────────────────────────────────────┐
│ [AdminLayoutComponent — header ADMIN com fundo surface-900]      │
├──────────────────────────────────────────────────────────────────┤
│ [p-breadcrumb] Home > Admin > Usuários                           │
│                                                                  │
│ [H1] Gerenciamento de Usuários                                   │
│                                                                  │
│ ┌────────────────────────────────────────────────────────────┐   │
│ │ [Toolbar]                                                  │   │
│ │  [p-iconField + p-inputIcon] Buscar por nome ou email      │   │
│ │  [p-select] Filtrar por tipo: Todos / MESTRE / JOGADOR     │   │
│ │                              [Atualizar lista p-button]    │   │
│ └────────────────────────────────────────────────────────────┘   │
│                                                                  │
│ ┌────────────────────────────────────────────────────────────┐   │
│ │ [p-table]                                                  │   │
│ │ Avatar | Nome         | Email           | Tipo  | Data     │   │
│ │ [img]  | Carlos D.    | carlos@...      | MESTRE| 01/01/26 │   │
│ │ [img]  | Ana S.       | ana@...         | JOGADOR| ...     │   │
│ │                                     [Alterar Role] [...]   │   │
│ └────────────────────────────────────────────────────────────┘   │
│                                                                  │
│ [p-paginator]                                                    │
└──────────────────────────────────────────────────────────────────┘
Mobile: tabela → modo scrollX com colunas fixas Avatar+Nome
```

### 6.3 Especificação da `p-table`

```html
<p-table
  [value]="usuarios()"
  [loading]="loading()"
  [paginator]="true"
  [rows]="20"
  [totalRecords]="totalRecords()"
  [lazy]="true"
  (onLazyLoad)="onLazyLoad($event)"
  [globalFilterFields]="['nome', 'email']"
  dataKey="id"
  [scrollable]="true"
  scrollHeight="calc(100vh - 280px)"
  styleClass="p-datatable-sm">

  <ng-template #header>
    <tr>
      <th style="width: 4rem">Avatar</th>
      <th pSortableColumn="nome">
        Nome <p-sortIcon field="nome"></p-sortIcon>
      </th>
      <th class="hidden md:table-cell" pSortableColumn="email">
        Email <p-sortIcon field="email"></p-sortIcon>
      </th>
      <th style="width: 10rem" pSortableColumn="tipoUsuario">
        Tipo <p-sortIcon field="tipoUsuario"></p-sortIcon>
      </th>
      <th class="hidden lg:table-cell" style="width: 10rem">Cadastro</th>
      <th style="width: 8rem">Ações</th>
    </tr>
  </ng-template>

  <ng-template #body let-user>
    <tr>
      <td>
        <p-avatar
          [image]="user.picture"
          [label]="user.nome[0]"
          shape="circle"
          size="normal">
        </p-avatar>
      </td>
      <td>
        <div class="flex flex-column">
          <span class="font-medium">{{ user.nome }}</span>
          <span class="text-xs text-color-secondary md:hidden">
            {{ user.email }}
          </span>
        </div>
      </td>
      <td class="hidden md:table-cell text-sm text-color-secondary">
        {{ user.email }}
      </td>
      <td>
        <p-tag
          [value]="user.tipoUsuario"
          [severity]="tipoSeverity(user.tipoUsuario)"
          styleClass="text-xs">
        </p-tag>
      </td>
      <td class="hidden lg:table-cell text-sm text-color-secondary">
        {{ user.criadoEm | date:'dd/MM/yy' }}
      </td>
      <td>
        <!-- Desabilitado para o próprio ADMIN logado -->
        @if (user.id !== authService.currentUser()?.id) {
          <p-button
            icon="pi pi-pencil"
            [text]="true"
            size="small"
            pTooltip="Alterar tipo de usuário"
            (onClick)="openAlterarRole(user)"
            aria-label="Alterar tipo de {{ user.nome }}">
          </p-button>
        } @else {
          <p-button
            icon="pi pi-lock"
            [text]="true"
            size="small"
            [disabled]="true"
            pTooltip="Não é possível alterar o próprio tipo"
            severity="secondary">
          </p-button>
        }
      </td>
    </tr>
  </ng-template>

  <ng-template #emptymessage>
    <tr>
      <td colspan="6" class="text-center p-6 text-color-secondary">
        <i class="pi pi-users text-3xl mb-3 block"></i>
        Nenhum usuário encontrado com os filtros aplicados.
      </td>
    </tr>
  </ng-template>

  <ng-template #loadingbody>
    @for (i of [1,2,3,4,5]; track i) {
      <tr>
        <td><p-skeleton shape="circle" size="2.5rem"></p-skeleton></td>
        <td><p-skeleton width="8rem"></p-skeleton></td>
        <td class="hidden md:table-cell">
          <p-skeleton width="12rem"></p-skeleton>
        </td>
        <td><p-skeleton width="5rem"></p-skeleton></td>
        <td class="hidden lg:table-cell">
          <p-skeleton width="6rem"></p-skeleton>
        </td>
        <td><p-skeleton width="3rem"></p-skeleton></td>
      </tr>
    }
  </ng-template>
</p-table>
```

### 6.4 Dialog de alterar tipo de usuário

```html
<p-dialog
  [visible]="dialogVisible()"
  (visibleChange)="dialogVisible.set($event)"
  header="Alterar Tipo de Usuário"
  [modal]="true"
  [style]="{ width: '28rem' }"
  [closable]="!saving()"
  [draggable]="false">

  @if (selectedUser()) {
    <div class="flex flex-column gap-4 pt-2">
      <!-- Usuário selecionado -->
      <div class="flex align-items-center gap-3 p-3 surface-100 border-round">
        <p-avatar [image]="selectedUser()!.picture"
                  [label]="selectedUser()!.nome[0]"
                  shape="circle" size="large">
        </p-avatar>
        <div class="flex flex-column">
          <span class="font-semibold">{{ selectedUser()!.nome }}</span>
          <span class="text-sm text-color-secondary">{{ selectedUser()!.email }}</span>
        </div>
      </div>

      <!-- Seletor de novo tipo -->
      <div class="flex flex-column gap-2">
        <label for="novo-tipo" class="font-medium text-sm">Novo tipo</label>
        <p-select
          inputId="novo-tipo"
          [options]="tiposDisponiveis"
          [(ngModel)]="novoTipo"
          optionLabel="label"
          optionValue="value"
          class="w-full">
          <ng-template #item let-opt>
            <div class="flex align-items-center gap-2">
              <i [class]="opt.icon + ' text-base'" aria-hidden="true"></i>
              <div class="flex flex-column">
                <span class="font-medium text-sm">{{ opt.label }}</span>
                <span class="text-xs text-color-secondary">{{ opt.desc }}</span>
              </div>
            </div>
          </ng-template>
        </p-select>
      </div>

      <!-- Aviso de impacto -->
      @if (novoTipo !== selectedUser()!.tipoUsuario) {
        <p-message
          severity="warn"
          [text]="impactoTexto()"
          styleClass="w-full">
        </p-message>
      }
    </div>
  }

  <ng-template #footer>
    <p-button
      label="Cancelar"
      [text]="true"
      (onClick)="closeDialog()"
      [disabled]="saving()">
    </p-button>
    <p-button
      label="Confirmar Alteração"
      icon="pi pi-check"
      [loading]="saving()"
      [disabled]="novoTipo === selectedUser()?.tipoUsuario"
      (onClick)="confirmarAlteracao()">
    </p-button>
  </ng-template>
</p-dialog>
```

**`tiposDisponiveis`:**

```typescript
tiposDisponiveis = [
  {
    value: 'MESTRE',
    label: 'Mestre',
    icon: 'pi pi-crown',
    desc: 'Cria e gerencia jogos e fichas'
  },
  {
    value: 'JOGADOR',
    label: 'Jogador',
    icon: 'pi pi-user',
    desc: 'Participa de jogos como personagem'
  }
];
```

Note: ADMIN não é opção no seletor — essa role é atribuída diretamente via backend,
nunca via UI de self-service. Previne escalonamento acidental de privilégio.

**`impactoTexto()`:**

```typescript
impactoTexto = computed(() => {
  if (this.novoTipo() === 'JOGADOR') {
    return 'Esta pessoa perderá acesso à área do Mestre. Jogos criados por ela permanecem.';
  }
  return 'Esta pessoa poderá criar e gerenciar jogos como Mestre.';
});
```

**Feedback pós-confirmação:**

```typescript
confirmarAlteracao() {
  this.saving.set(true);
  this.adminService.alterarTipo(this.selectedUser()!.id, this.novoTipo()).subscribe({
    next: () => {
      this.toastService.success(`Tipo de ${this.selectedUser()!.nome} alterado para ${this.novoTipo()}`);
      this.closeDialog();
      this.reload();
    }
    // Sem handler error — interceptor exibe toast genérico
  });
}
```

---

## 7. Layouts e Rotas

### 7.1 `AdminLayoutComponent` (novo)

```typescript
// shared/layout/admin-layout.component.ts

@Component({
  selector: 'app-admin-layout',
  standalone: true,
  imports: [RouterOutlet, HeaderComponent, BreadcrumbModule, TagModule],
  template: `
    <div class="min-h-screen surface-ground">
      <app-header (menuToggle)="mobileMenuOpen.set(true)"></app-header>

      <!-- Faixa ADMIN — indica visualmente o contexto elevado -->
      <div class="w-full px-4 py-2 flex align-items-center gap-2"
           style="background: var(--red-900); color: var(--red-50);"
           role="banner"
           aria-label="Área de administração">
        <i class="pi pi-shield text-sm" aria-hidden="true"></i>
        <span class="text-sm font-semibold">Painel de Administração</span>
        <p-tag value="ADMIN" severity="danger" styleClass="text-xs ml-1"></p-tag>
      </div>

      <main class="p-4">
        <router-outlet></router-outlet>
      </main>
    </div>
  `
})
export class AdminLayoutComponent {
  mobileMenuOpen = signal(false);
}
```

A faixa vermelha no topo é uma convenção visual deliberada (inspirada em ferramentas
como pgAdmin, Django Admin) — previne que o ADMIN esqueça em qual contexto está.

### 7.2 Novas rotas em `app.routes.ts`

```typescript
// Rota de onboarding — fora do MainLayoutComponent
{
  path: 'onboarding',
  loadComponent: () =>
    import('./pages/onboarding/onboarding.component')
      .then(m => m.OnboardingComponent),
  canActivate: [authGuard]  // autenticado, mas sem validar tipoUsuario
},

// Rotas Admin — layout próprio + adminGuard
{
  path: 'admin',
  component: AdminLayoutComponent,
  canActivate: [authGuard, adminGuard],
  children: [
    {
      path: '',
      redirectTo: 'usuarios',
      pathMatch: 'full'
    },
    {
      path: 'usuarios',
      loadComponent: () =>
        import('./features/admin/pages/usuarios/admin-usuarios.component')
          .then(m => m.AdminUsuariosComponent)
    }
  ]
}
```

### 7.3 Atualização do `authGuard`

```typescript
// Adicionar verificação de onboarding
export const authGuard: CanActivateFn = (route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!auth.isAuthenticated()) {
    sessionStorage.setItem('REDIRECT_URL', state.url);
    return router.createUrlTree(['/login']);
  }

  // Redirecionar novo usuário (exceto se já está no onboarding)
  if (auth.currentUser()?.tipoUsuario == null
      && !state.url.startsWith('/onboarding')) {
    return router.createUrlTree(['/onboarding']);
  }

  return true;
};
```

### 7.4 `adminGuard` (novo)

```typescript
// guards/admin.guard.ts
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (auth.currentUser()?.tipoUsuario === 'ADMIN') {
    return true;
  }

  return router.createUrlTree(['/unauthorized']);
};
```

### 7.5 Atualização do `roleGuard`

O `roleGuard` atual só consulta `user.role`. Com a Spec 027 BE, ele passa a consultar
`ContextService.activeRole()` para suportar ADMIN em modo Mestre/Jogador:

```typescript
export const roleGuard: CanActivateFn = (route) => {
  const contextService = inject(ContextService);
  const authService = inject(AuthService);
  const router = inject(Router);

  const requiredRoles = route.data['roles'] as string[] | undefined;

  if (!authService.isAuthenticated()) {
    return router.createUrlTree(['/login']);
  }

  // ADMIN tem acesso a tudo — sem verificação de role
  if (authService.currentUser()?.tipoUsuario === 'ADMIN') {
    return true;
  }

  if (!requiredRoles?.length) return true;

  const activeRole = contextService.activeRole();
  const hasRole = requiredRoles.includes(activeRole ?? '');

  if (!hasRole) {
    return router.createUrlTree(['/unauthorized']);
  }

  return true;
};
```

### 7.6 Mudanças nos layouts existentes

**`MainLayoutComponent`:** nenhuma mudança estrutural. O `HeaderComponent` (filho) receberá
o `ContextService` e passará a renderizar o widget novo.

**`MestreLayoutComponent`:** adicionar o banner de "Você está simulando como Jogador"
(ver seção 4) quando `contextService.isSimulatingJogador()`. Fora isso, sem mudança.

**`SidebarComponent`:** substituir `isMestre()`/`isJogador()` por `contextService.activeRole()`.
Adicionar seção "Admin" quando `tipoUsuario === 'ADMIN'`:

```typescript
// Seção Admin (apenas para ADMIN)
if (tipoUsuario === 'ADMIN') {
  items.push({
    label: 'Administração',
    items: [
      {
        label: 'Usuários',
        icon: 'pi pi-users',
        command: () => this.router.navigate(['/admin/usuarios'])
      }
    ]
  });
}
```

---

## 8. Impacto em `AuthService` / `UserInfo`

O backend passa a retornar `tipoUsuario` em vez de `role`. A interface `UserInfo` precisa
ser atualizada:

```typescript
// services/auth.service.ts
export interface UserInfo {
  id: string;
  nome: string;           // 'name' → 'nome' (alinha com backend)
  email: string;
  picture?: string;
  tipoUsuario: 'MESTRE' | 'JOGADOR' | 'ADMIN' | null;
  // DEPRECADO — mantido durante transição
  role?: 'MESTRE' | 'JOGADOR';
  jogos?: JogoMembro[];   // novo — vem de GET /auth/eu
}

export interface JogoMembro {
  jogoId: number;
  nome: string;
  roles: RoleJogo[];  // array — suporta dual role
}
```

`isMestre` e `isJogador` do `AuthService` devem ser mantidos como computed de compatibilidade
temporária, delegando para `ContextService.activeRole()` quando disponível:

```typescript
// Backward-compat — componentes existentes continuam funcionando
public isMestre = computed(() =>
  this.currentUser()?.tipoUsuario === 'MESTRE'
  || this.currentUser()?.tipoUsuario === 'ADMIN'
);
```

---

## 9. Acessibilidade e Responsividade

### 9.1 Widget de contexto

- `aria-labelledby="ctx-label"` no `p-select`
- Container estático com `role="status"` e `aria-label="Contexto atual: [valor]"`
- `aria-live="polite"` no banner de "simulando jogador"
- Ícones decorativos: `aria-hidden="true"` em todos
- Teclado: `p-select` do PrimeNG suporta navegação por seta nativo
- Contraste: `p-tag` severity `'danger'`/`'warn'`/`'info'` no Aura passa 4.5:1

### 9.2 Tela de Admin em mobile

- `p-table` com `[scrollable]="true"` — scroll horizontal dentro da tabela, não na página
- Colunas Email e Data de Cadastro ocultadas em mobile (`hidden md:table-cell`)
- Botão "Alterar Role" com touch target de 44px mínimo via `size="normal"` no `p-button`
- Filtros empilhados verticalmente em mobile (PrimeFlex `flex-column md:flex-row`)

### 9.3 Tela de Onboarding

- `prefers-reduced-motion`: sem transições de entrada nos cards
- Contraste: texto `text-color-secondary` nos cards → verificar ratio com `--surface-card`
  (Aura Light garante ≥ 4.5:1)
- `aria-busy="true"` no `<form>` durante o loading
- Screen reader anuncia o resultado via `aria-live="assertive"` na região de erro

---

## 10. Lista de Arquivos

### Novos arquivos

| Arquivo | Responsabilidade |
|---|---|
| `core/services/context.service.ts` | `ContextService` completo com suporte a ADMIN, dual role, `isViewingAsJogador` |
| `core/services/api/admin-api.service.ts` | HTTP para `GET /api/v1/admin/usuarios`, `PATCH /api/v1/admin/usuarios/:id/tipo` |
| `guards/admin.guard.ts` | Protege rotas `/admin/**` — verifica `tipoUsuario === 'ADMIN'` |
| `guards/onboarding.guard.ts` | Redireciona `tipoUsuario: null` para `/onboarding` |
| `pages/onboarding/onboarding.component.ts` | Tela de escolha Mestre vs Jogador |
| `shared/layout/admin-layout.component.ts` | Layout da área Admin com faixa vermelha |
| `features/admin/pages/usuarios/admin-usuarios.component.ts` | Tabela de usuários com filtros e dialog de alteração de role |
| `features/admin/pages/usuarios/admin-usuarios.component.spec.ts` | Testes da tela Admin |
| `pages/onboarding/onboarding.component.spec.ts` | Testes do Onboarding |

### Arquivos existentes a modificar

| Arquivo | Mudança necessária |
|---|---|
| `services/auth.service.ts` | `UserInfo.tipoUsuario` (novo campo), `jogos: JogoMembro[]` (novo), manter `role` como deprecated |
| `guards/auth.guard.ts` | Adicionar redirecionamento para `/onboarding` quando `tipoUsuario == null` |
| `guards/role.guard.ts` | Consultar `ContextService.activeRole()` em vez de `user.role`; ADMIN bypassa |
| `shared/layout/header.component.ts` | Remover `hasBothRoles`/`switchRole`/`shouldShowGameSelector`; injetar `ContextService`; adicionar widget de contexto v2; atualizar `userMenuItems` com "Trocar contexto" e "Painel Admin" |
| `shared/layout/sidebar.component.ts` | Usar `contextService.activeRole()`; adicionar seção "Administração" para ADMIN |
| `features/mestre/mestre-layout.component.ts` | Adicionar banner "Visualizando como Jogador" quando `isSimulatingJogador()` |
| `app.routes.ts` | Adicionar `/onboarding` (fora do MainLayout) e `/admin/**` (com AdminLayout + adminGuard) |
| `core/models/jogo.model.ts` | Adicionar `meuRoles?: RoleJogo[]` em `JogoResumo` (compatível com v1 que tem só `meuRole`) |

---

## 11. Casos Edge e Proteções

| Caso | Comportamento especificado |
|---|---|
| ADMIN sem nenhum jogo | `contextOptions` tem apenas "Modo Admin"; seletor aparece como widget estático |
| Usuário com apenas 1 jogo | Widget estático (sem dropdown) para não adicionar overhead cognitivo |
| MESTRE tenta acessar `/admin/**` | `adminGuard` bloqueia → `/unauthorized` |
| ADMIN em modo MESTRE acessa rota que precisa de jogo | `currentGameGuard` funciona normalmente |
| Sessão expirada durante troca | `error.interceptor.ts` captura 401 → toast "Sessão expirada" → `/login` |
| `contextKey` no sessionStorage aponta para jogo que o usuário não participa mais | `switchContext` não encontra a opção → fallback para contexto default via `activeContext` computed |
| ADMIN altera própria role | Botão de ação desabilitado na tabela + tooltip explicativo |
| Backend ainda não retorna `tipoUsuario` (transição) | `AuthService` lê `tipoUsuario ?? role` — compatibilidade reversa |

---

## 12. Toast de Troca de Contexto

```typescript
// Especificação padrão para todos os toasts de contexto
severity: 'info'
icon: 'pi pi-sync'
summary: 'Contexto alterado'
detail: `Você está em "${jogoNome}" como ${tipoLabel}`
life: 3000
closable: true
```

Casos especiais:
- Modo Admin ativado: `summary: 'Modo Admin'`, `detail: 'Gerenciando o sistema'`, `severity: 'warn'`
- Primeiro login após onboarding: sem toast — a navegação para a área correta é o feedback

---

## 13. Decisões Registradas

| Decisão | Alternativa rejeitada | Motivo |
|---|---|---|
| `p-select` único para todos os contextos | Dois selects separados (jogo + role) | Unificar reduz carga cognitiva; o papel é consequência do jogo |
| ADMIN usa `severity='danger'` no badge | `'primary'` ou roxo customizado | Sinaliza autoridade elevada; previne ações acidentais |
| Opção A (dual role via backend) para MESTRE simulando Jogador | Opção B (signal `viewingAsJogador`) | Estado persistido no backend, sem risco de dessincronização no refresh |
| Rota `/onboarding` fora do `MainLayoutComponent` | Dentro com modal sobreposta | Foco total, sem distração do header com seletor de contexto vazio |
| `sessionStorage` para `contextKey` (não `localStorage`) | `localStorage` | Context deve ser limpo no fechamento da aba — evita estado zumbi entre sessões diferentes |
| Botão "Alterar Role" desabilitado para próprio usuário | Oculto | Desabilitado com tooltip é mais informativo que simplesmente invisível |
