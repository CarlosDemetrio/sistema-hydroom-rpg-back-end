# S027-T10 — AdminLayoutComponent + rota /admin/usuarios + AdminUsuariosComponent

**Area:** Frontend
**Prioridade:** P0
**Depende de:** T5-BE (endpoints admin existem), T9-FE (ContextService, adminGuard disponivel)
**Desbloqueia:** —
**Estimativa:** Grande (> 4h — tabela paginada + dialog + guards + layout)

---

## Objetivo

Criar a area administrativa completa do frontend:

1. `AdminLayoutComponent` — layout com faixa vermelha "Painel de Administracao"
2. Rota `/admin/usuarios` com `adminGuard` e `AdminLayoutComponent`
3. `AdminUsuariosComponent` — tabela paginada de usuarios com filtros, dialog de alteracao de tipo, e acao de banimento

---

## Criterios de Aceite

- [ ] `AdminLayoutComponent` exibe header normal + faixa vermelha `background: var(--red-900)` com icone `pi-shield`
- [ ] Rota `/admin` redireciona para `/admin/usuarios`
- [ ] Rota `/admin/usuarios` protegida por `authGuard` + `adminGuard`
- [ ] `adminGuard` redireciona para `/unauthorized` se `tipoUsuario !== 'ADMIN'`
- [ ] Tabela `p-table` com paginacao lazy (20 por pagina), colunas: Avatar, Nome, Email, Tipo, Data, Acoes
- [ ] Filtro de busca por nome/email (debounce 400ms) e select de tipo (Todos/USUARIO/ADMIN)
- [ ] Botao "Alterar tipo" desabilitado + icone `pi-lock` para o proprio usuario logado (ADMIN nao edita a si mesmo via tela)
- [ ] Dialog `p-dialog` com `p-select` de novo tipo (MESTRE/JOGADOR/ADMIN — ver PA-027-01) e `p-message` de aviso de impacto
- [ ] Apos confirmar alteracao de tipo: toast de sucesso + reload da lista
- [ ] Coluna "Status" com `p-tag` (ATIVO=success, BANIDO=danger)
- [ ] Botao de banir/desbanir na coluna de acoes (com dialog de confirmacao `p-confirmDialog`)
- [ ] Estados de loading: `p-skeleton` nas linhas da tabela durante carregamento
- [ ] Estado vazio: mensagem com icone quando nenhum usuario encontrado com os filtros
- [ ] Link para `/admin/usuarios` no menu do avatar (visivel apenas para ADMIN)
- [ ] Link no `SidebarComponent` na secao "Administracao" (visivel apenas para ADMIN)

---

## Detalhes Tecnicos

**Arquivo novo:** `src/app/shared/layout/admin-layout.component.ts`

Implementar conforme proposta UX v2 secao 7.1. Template minimo:

```typescript
@Component({
  selector: 'app-admin-layout',
  standalone: true,
  imports: [RouterOutlet, HeaderComponent, TagModule],
  template: `
    <div class="min-h-screen surface-ground">
      <app-header (menuToggle)="mobileMenuOpen.set(true)"></app-header>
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

**Arquivo novo:** `src/app/guards/admin.guard.ts`

```typescript
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (auth.currentUser()?.tipoUsuario === 'ADMIN') {
    return true;
  }

  return router.createUrlTree(['/unauthorized']);
};
```

**Arquivo a modificar:** `src/app/app.routes.ts`

```typescript
// Importar AdminLayoutComponent
import { AdminLayoutComponent } from './shared/layout/admin-layout.component';
import { adminGuard } from './guards/admin.guard';

// ADICIONAR — rotas admin (adicionar antes do catch-all '**')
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

**Arquivo novo:** `src/app/core/services/api/admin-api.service.ts`

```typescript
@Injectable({ providedIn: 'root' })
export class AdminApiService {
  private http = inject(HttpClient);
  private baseUrl = `${environment.apiUrl}/admin/usuarios`;

  listar(page: number, size: number, search?: string, tipoUsuario?: string) {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size);
    if (search) params = params.set('search', search);
    if (tipoUsuario) params = params.set('tipoUsuario', tipoUsuario);

    return this.http.get<PageResponse<UsuarioAdmin>>(this.baseUrl, {
      params, withCredentials: true
    });
  }

  alterarTipoUsuario(id: number, novoTipo: string, novaRole?: string) {
    return this.http.put<UsuarioAdmin>(
      `${this.baseUrl}/${id}/tipo-usuario`,
      { novoTipo, novaRole },
      { withCredentials: true }
    );
  }

  alterarStatus(id: number, status: 'ATIVO' | 'BANIDO') {
    return this.http.put<UsuarioAdmin>(
      `${this.baseUrl}/${id}/status`,
      { status },
      { withCredentials: true }
    );
  }
}

export interface UsuarioAdmin {
  id: number;
  nome: string;
  email: string;
  imagemUrl?: string;
  tipoUsuario: 'USUARIO' | 'ADMIN' | null;
  role: 'MESTRE' | 'JOGADOR';
  status: 'ATIVO' | 'BANIDO';
  criadoEm: string;
}
```

**Arquivo novo:** `src/app/features/admin/pages/usuarios/admin-usuarios.component.ts`

Implementar conforme proposta UX v2 secoes 6.2 a 6.4. Pontos criticos:

- `p-table` com `[lazy]="true"` e `(onLazyLoad)="onLazyLoad($event)"`
- `signal<UsuarioAdmin[]>()` para dados, `signal<number>()` para total
- Campo de busca com `debounceTime(400)` usando `fromEvent` ou `Subject`
- Dialog de alterar tipo: `p-dialog` com `p-select` de opcoes. **Aguardar PA-027-01 para saber se ADMIN aparece como opcao**. Por ora, usar apenas MESTRE e JOGADOR no `tiposDisponiveis`.
- Dialog de banir: usar `p-confirmDialog` de servico (`ConfirmationService`) para confirmacao inline

**Modificacao em SidebarComponent e menu do avatar:**

Adicionar secao "Administracao" com link para `/admin/usuarios` visivel apenas quando `authService.currentUser()?.tipoUsuario === 'ADMIN'`.

---

## Endpoints envolvidos

| Metodo | Path | Quando e chamado |
|--------|------|-----------------|
| GET | `/api/v1/admin/usuarios` | Ao entrar na tela, ao paginar, ao filtrar |
| PUT | `/api/v1/admin/usuarios/{id}/tipo-usuario` | Ao confirmar dialog de alteracao |
| PUT | `/api/v1/admin/usuarios/{id}/status` | Ao confirmar dialog de banimento |

---

## Testes obrigatorios

- [ ] `AdminUsuariosComponent` renderiza tabela com dados mockados
- [ ] Filtro de busca chama a API apos debounce
- [ ] Dialog de alterar tipo exibe `p-message` de aviso ao mudar tipo
- [ ] Botao de acao desabilitado para o proprio usuario logado
- [ ] `adminGuard` redireciona para `/unauthorized` quando `tipoUsuario !== 'ADMIN'`
- [ ] `AdminLayoutComponent` exibe faixa vermelha com texto "Painel de Administracao"
