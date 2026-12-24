# Spec 027 — BUG-018: Design Spec UX — Troca de Contexto Multi-Role

> Produzido pelo UX Architect (PrimeNG) em 2026-04-17 a partir da análise do código real.

---

## Diagnóstico do Estado Atual

1. `UserInfo.role` no `AuthService` é uma `string` única (`'MESTRE' | 'JOGADOR'`) — dado global, não por jogo.
2. `JogoResumo.meuRole: RoleJogo` **já existe** no modelo — cada jogo já sabe qual papel o usuário tem. Esta é a fonte de verdade correta.
3. `hasBothRoles()` está hardcoded como `return false` com comentário "MVP". O switcher visual já existe no template do `HeaderComponent`, apenas desativado.
4. `switchRole()` atual navega para `/mestre` ou `/jogador` sem considerar qual jogo está selecionado.
5. O `roleGuard` só olha `user.role` (papel global), não `meuRole` do jogo atual.
6. `CurrentGameService` não expõe `meuRole` do jogo atual — a informação está em `JogoResumo` mas não é surfaceada para o header.

---

## 1. Modelo Mental do Usuário

### Metáfora: "Eu estou jogando como..."

O usuário pensa "agora estou no Jogo A como Mestre" ou "no Jogo B como Jogador". O papel é **consequência do jogo selecionado** — não uma escolha independente.

**Hierarquia mental:**
```
Usuário seleciona JOGO → Sistema deriva PAPEL automaticamente via meuRole
                       → Sistema apresenta área correta (Mestre vs Jogador)
```

---

## 2. Componente de Troca de Contexto

### 2.1 Localização no layout

No **header, região direita, antes do avatar**. Mobile: menu do avatar.

```
Desktop:
┌───────────────────────────────────────────────────────┐
│ [Logo]                         [Contexto Atual]  [Avatar] │
│                                ┌──────────────┐         │
│                                │ Jogo Alfa    │         │
│                                │ [MESTRE]   ▼ │         │
│                                └──────────────┘         │
└───────────────────────────────────────────────────────┘

Mobile (< 768px):
→ Contexto aparece no menu popup do Avatar
```

### 2.2 Componente PrimeNG

`p-select` com `ng-template #item` e `#selectedItem` para exibir `p-tag` com a role de cada jogo.

**Indicação visual do papel:**

| Papel | Tag severity | Ícone |
|---|---|---|
| MESTRE | `'warn'` (âmbar) | `pi-crown` |
| JOGADOR | `'info'` (azul) | `pi-user` |

---

## 3. Novo Serviço: `ContextService`

```typescript
// core/services/context.service.ts

export interface ContextOption {
  jogoId: number;
  nome: string;
  role: RoleJogo;
  roleLabel: string;       // 'Mestre' | 'Jogador'
  roleSeverity: string;    // 'warn' | 'info'
  roleIcon: string;        // 'pi pi-crown' | 'pi pi-user'
}

@Injectable({ providedIn: 'root' })
export class ContextService {
  private currentGameService = inject(CurrentGameService);
  private jogosStore = inject(JogosStore);
  private router = inject(Router);
  private toastService = inject(ToastService);

  contextOptions = computed<ContextOption[]>(() =>
    this.jogosStore.jogos()
      .filter(j => j.ativo)
      .map(j => ({
        jogoId: j.id,
        nome: j.nome,
        role: j.meuRole,
        roleLabel: j.meuRole === 'MESTRE' ? 'Mestre' : 'Jogador',
        roleSeverity: j.meuRole === 'MESTRE' ? 'warn' : 'info',
        roleIcon: j.meuRole === 'MESTRE' ? 'pi pi-crown' : 'pi pi-user'
      }))
  );

  activeRole = computed<RoleJogo | null>(() =>
    this.currentGameService.currentGame()?.meuRole ?? null
  );

  hasMultipleContexts = computed(() => this.contextOptions().length > 0);

  hasMixedRoles = computed(() => {
    const opts = this.contextOptions();
    return opts.some(o => o.role === 'MESTRE') && opts.some(o => o.role === 'JOGADOR');
  });

  switchContext(jogoId: number) {
    const option = this.contextOptions().find(o => o.jogoId === jogoId);
    if (!option) return;
    const previousRole = this.activeRole();
    this.currentGameService.selectGame(jogoId);
    this.toastService.info(`Agora você está em "${option.nome}" como ${option.roleLabel}`);
    if (previousRole !== option.role) {
      this.router.navigate(option.role === 'JOGADOR' ? ['/jogador/fichas'] : ['/mestre/dashboard']);
    }
  }
}
```

---

## 4. Template do Widget no HeaderComponent

```html
<!-- Desktop XL — widget completo -->
<div class="hidden xl:flex align-items-center gap-2 px-3 py-2
            border-round-lg surface-100 border-1 surface-border"
     style="min-width: 20rem">
  <i [class]="'text-xl ' + contextIconClass()" aria-hidden="true"></i>
  <div class="flex flex-column gap-1 flex-1 min-w-0">
    <span class="text-xs font-semibold uppercase text-color-secondary" id="context-label">
      Contexto atual
    </span>
    <p-select
      [options]="contextService.contextOptions()"
      optionValue="jogoId"
      [ngModel]="currentGameService.currentGameId()"
      (ngModelChange)="contextService.switchContext($event)"
      placeholder="Selecionar jogo..."
      appendTo="body"
      class="w-full"
      aria-labelledby="context-label">
      <ng-template #item let-opt>
        <div class="flex align-items-center justify-content-between w-full gap-3 py-1">
          <span class="font-medium text-sm">{{ opt.nome }}</span>
          <p-tag [value]="opt.roleLabel" [severity]="opt.roleSeverity"
                 [icon]="opt.roleIcon" styleClass="text-xs white-space-nowrap">
          </p-tag>
        </div>
      </ng-template>
      <ng-template #selectedItem let-opt>
        @if (opt) {
          <div class="flex align-items-center gap-2">
            <span class="font-medium text-sm">{{ opt.nome }}</span>
            <p-tag [value]="opt.roleLabel" [severity]="opt.roleSeverity" styleClass="text-xs">
            </p-tag>
          </div>
        }
      </ng-template>
    </p-select>
  </div>
</div>

<!-- Tablet MD-XL — versão compacta -->
<div class="hidden md:flex xl:hidden align-items-center gap-2 px-2 py-2
            border-round-lg surface-100 border-1 surface-border cursor-pointer"
     (click)="mobileContextMenu.toggle($event)"
     role="button"
     aria-label="Contexto atual: abrir seletor">
  <i [class]="'text-lg ' + contextIconClass()" aria-hidden="true"></i>
  <span class="text-sm font-medium max-w-8rem overflow-hidden
               text-overflow-ellipsis white-space-nowrap">
    {{ currentGameService.currentGame()?.nome ?? 'Selecionar' }}
  </span>
  <p-tag [value]="contextService.activeRole() ?? ''"
         [severity]="activeRoleSeverity()" styleClass="text-xs">
  </p-tag>
</div>
<p-menu #mobileContextMenu [model]="contextMenuItems()" [popup]="true"></p-menu>
```

### Modo estático (apenas 1 jogo)

```html
@if (contextService.contextOptions().length === 1) {
  <div class="flex align-items-center gap-2 px-3 py-2
              border-round-lg surface-100 border-1 surface-border">
    <i [class]="contextIconClass()" aria-hidden="true"></i>
    <div class="flex flex-column">
      <span class="text-xs text-color-secondary">Jogo ativo</span>
      <span class="text-sm font-semibold">{{ contextService.contextOptions()[0].nome }}</span>
    </div>
    <p-tag [value]="contextService.contextOptions()[0].roleLabel"
           [severity]="contextService.contextOptions()[0].roleSeverity"
           styleClass="text-xs ml-1">
    </p-tag>
  </div>
}
```

---

## 5. Fluxo UX

### Troca de jogo com papel diferente

```
Usuário abre dropdown → vê lista com badges de papel
  ┌─────────────────────────────┐
  │ Jogo Alfa      [MESTRE]  ✓  │  ← atual
  │ Jogo Beta      [JOGADOR]    │
  └─────────────────────────────┘

Ao clicar "Jogo Beta":
1. ContextService.switchContext(betaId)
2. Toast info: "Agora você está em Jogo Beta como Jogador"
3. Router navega para /jogador/fichas
4. Header atualiza: tag [JOGADOR] em azul, ícone pi-user
```

**Regras de navegação pós-troca:**
- MESTRE → JOGADOR: `/jogador/fichas`
- JOGADOR → MESTRE: `/mestre/dashboard`
- Mesmo papel, outro jogo: permanece na área atual

### Toast de feedback
```
severity: 'info'
icon: pi-refresh
summary: "Contexto alterado"
detail: "Agora você está em [Nome do Jogo] como [Papel]"
duration: 3s
```

---

## 6. Casos Edge

| Caso | Comportamento |
|------|---------------|
| Apenas 1 jogo | Widget estático (sem dropdown), só exibe nome + badge |
| Sem jogos | Widget não aparece; dashboard exibe CTA "Ver jogos" / "Criar jogo" |
| Papel PENDENTE | Filtrado de `contextOptions()` — aparece apenas em `/jogador/jogos` |
| Jogo removido/banido | `CurrentGameService.syncSelection()` limpa seleção; widget volta ao estado vazio |
| Mestre acessando ficha | `verFicha()` no `JogoDetailComponent` verifica `activeRole()` e navega para `/mestre/fichas/:id` |

---

## 7. Correção cirúrgica em `JogoDetailComponent`

```typescript
// jogo-detail.component.ts
verFicha(fichaId: number) {
  const role = this.contextService.activeRole();
  const basePath = role === 'MESTRE' ? '/mestre' : '/jogador';
  this.router.navigate([`${basePath}/fichas/${fichaId}`]);
}
```

---

## 8. Impacto nos Layouts

| Arquivo | Mudança |
|---------|---------|
| `header.component.ts` | Adicionar `ContextService`, `TagModule`; substituir `hasBothRoles`/`switchRole`/`currentRole`; atualizar `p-select` com templates de role badge; atualizar `userMenuItems()` |
| `jogo-detail.component.ts` | Corrigir `verFicha()` para usar `ContextService.activeRole()` |
| `role.guard.ts` | **Sem mudança** |
| `main-layout.component.ts` | **Sem mudança** |
| `mestre-layout.component.ts` | **Sem mudança** |
| `current-game.service.ts` | **Sem mudança** |
| `app.routes.ts` | **Sem mudança** (rota `/mestre/fichas/:id` já existe) |

---

## 9. Novos arquivos

- `core/services/context.service.ts` — `ContextService` completo com `contextOptions`, `activeRole`, `hasMixedRoles`, `switchContext`

---

## 10. Acessibilidade

- `aria-labelledby="context-label"` no `p-select`
- `aria-live="polite"` no container do p-tag de role
- Items do dialog mobile com `role="button"` + `aria-pressed`
- Ícones decorativos com `aria-hidden="true"`
- Toast com summary + detail descritivos
- Contraste: severity `'warn'` e `'info'` do PrimeNG Aura têm ratio > 4.5:1
