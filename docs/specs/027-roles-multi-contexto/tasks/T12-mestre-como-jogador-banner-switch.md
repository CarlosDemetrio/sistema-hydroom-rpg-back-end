# S027-T12 — MESTRE como JOGADOR: banner + switch no seletor de contexto

**Area:** Frontend
**Prioridade:** P1
**Depende de:** T8-BE (endpoints entrar/sair-como-jogador existem), T9-FE (ContextService com isSimulatingJogador)
**Desbloqueia:** —
**Estimativa:** Media (2-4h)

---

## Objetivo

Implementar a experiencia completa de "MESTRE testando como Jogador" no frontend:

1. Quando MESTRE seleciona no seletor de contexto a opcao `{jogoId}-JOGADOR`, o sistema chama `POST /jogos/{id}/entrar-como-jogador` para criar o registro backend (se nao existir) e muda o contexto ativo para JOGADOR
2. O `MestreLayoutComponent` exibe um banner laranja "Voce esta visualizando como Jogador neste jogo"
3. Botao "Voltar para Mestre" no banner chama `DELETE /jogos/{id}/sair-como-jogador` e restaura contexto MESTRE

**Contexto de quando isso acontece:** o MESTRE abre o seletor de contexto no header. Se ele ja tiver feito `entrar-como-jogador` anteriormente (JP dual role existe), a opcao `Jogo X — JOGADOR` ja aparece no seletor. Se nao tiver feito ainda, ele precisa chamar o endpoint primeiro para criar o JP.

**Solucao para UX:** ao selecionar `{jogoId}-JOGADOR` pela primeira vez (opcao nao existe no seletor), oferecer botao "Entrar como Jogador neste jogo" em algum local acessivel ao MESTRE. OU: o `ContextService` chama o endpoint automaticamente ao tentar selecionar este contexto.

**Decisao de implementacao:** o `ContextService.switchContext()` chama `POST /entrar-como-jogador` automaticamente quando o usuario tenta mudar para contexto JOGADOR em um jogo onde ele nao tem JP(JOGADOR) ainda. Isso e transparente para o usuario.

---

## Criterios de Aceite

- [ ] Seletor de contexto exibe `{jogoNome} — JOGADOR` para jogos onde o MESTRE ja tem dual role (JP(JOGADOR) existente)
- [ ] Ao selecionar contexto JOGADOR pela primeira vez em um jogo: `ContextService` chama `POST /jogos/{id}/entrar-como-jogador`, atualiza `GET /auth/eu` e recarrega contextOptions
- [ ] Apos switch para JOGADOR: `ContextService.isSimulatingJogador()` retorna `true`
- [ ] `MestreLayoutComponent` exibe banner laranja quando `isSimulatingJogador() === true`
- [ ] Banner exibe texto "Voce esta visualizando como Jogador neste jogo" com botao "Voltar para Mestre"
- [ ] Ao clicar "Voltar para Mestre": `ContextService.switchContext('{jogoId}-MESTRE')` (sem chamar DELETE — o JP(JOGADOR) permanece para reuso)
- [ ] Botao "Sair de jogador" (remover JP(JOGADOR)) disponivel em algum local — pode ser no dialog de gestao do jogo ou opcao no seletor de contexto (ver PA-027-05)
- [ ] Em modo JOGADOR: sidebar mostra itens de JOGADOR (nao de MESTRE)
- [ ] Em modo JOGADOR: header mostra badge "ADM" (se ADMIN) ou badge contextual

---

## Detalhes Tecnicos

**Arquivo a modificar:** `src/app/core/services/context.service.ts`

Adicionar injecao de `AdminApiService` (ou criar `JogoContextoApiService`) para chamar os endpoints:

```typescript
// Adicionar ao ContextService

private jogoContextoApi = inject(JogoContextoApiService);

switchContext(key: string) {
  const option = this.contextOptions().find(o => o.key === key);

  // Se opcao JOGADOR nao existe no seletor mas MESTRE quer entrar como jogador
  // (cenario: primeira vez, JP(JOGADOR) nao existe ainda)
  if (!option && key.endsWith('-JOGADOR')) {
    const jogoId = parseInt(key.split('-')[0]);
    this.entrarComoJogador(jogoId, key);
    return;
  }

  if (!option) return;

  // ... resto da logica existente de switchContext ...
}

private entrarComoJogador(jogoId: number, targetKey: string) {
  this.jogoContextoApi.entrarComoJogador(jogoId).subscribe({
    next: () => {
      // Recarregar contexto do backend para atualizar contextOptions
      this.authService.getUserInfo().subscribe(() => {
        // Agora a opcao deve existir no seletor
        this.switchContext(targetKey);
      });
    },
    error: () => {
      this.toastService.error('Nao foi possivel entrar como Jogador neste jogo');
    }
  });
}
```

**Arquivo novo:** `src/app/core/services/api/jogo-contexto-api.service.ts`

```typescript
@Injectable({ providedIn: 'root' })
export class JogoContextoApiService {
  private http = inject(HttpClient);
  private baseUrl = environment.apiUrl;

  entrarComoJogador(jogoId: number): Observable<void> {
    return this.http.post<void>(
      `${this.baseUrl}/jogos/${jogoId}/entrar-como-jogador`,
      {},
      { withCredentials: true }
    );
  }

  sairComoJogador(jogoId: number): Observable<void> {
    return this.http.delete<void>(
      `${this.baseUrl}/jogos/${jogoId}/sair-como-jogador`,
      { withCredentials: true }
    );
  }
}
```

**Arquivo a modificar:** `src/app/features/mestre/mestre-layout.component.ts`

```html
<!-- ADICIONAR — banner de simulacao de jogador -->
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
      (onClick)="voltarParaMestre()"
      class="ml-auto">
    </p-button>
  </div>
}
```

```typescript
// Adicionar ao MestreLayoutComponent
private contextService = inject(ContextService);

voltarParaMestre() {
  const jogoId = this.contextService.activeContext().jogoId;
  if (jogoId) {
    this.contextService.switchContext(`${jogoId}-MESTRE`);
  }
}
```

**Ponto em aberto PA-027-05:** onde o MESTRE pode remover o JP(JOGADOR) permanentemente (chamar `DELETE /sair-como-jogador`)? Opcoes: (a) no seletor de contexto, opcao com icone de lixeira ao lado do item JOGADOR; (b) nas configuracoes do jogo; (c) nao expor — o JP(JOGADOR) e mantido indefinidamente. Aguardar decisao do PO.

---

## Endpoints envolvidos

| Metodo | Path | Quando e chamado |
|--------|------|-----------------|
| POST | `/api/v1/jogos/{jogoId}/entrar-como-jogador` | Ao selecionar contexto JOGADOR pela primeira vez |
| DELETE | `/api/v1/jogos/{jogoId}/sair-como-jogador` | Ao confirmar remocao do JP(JOGADOR) (quando implementado via PA-027-05) |

---

## Testes obrigatorios

- [ ] `ContextService.switchContext('{jogoId}-JOGADOR')` chama `entrarComoJogador()` quando opcao nao existe no seletor
- [ ] Apos `entrarComoJogador()`, `getUserInfo()` e chamado para atualizar contextOptions
- [ ] `isSimulatingJogador()` retorna `true` quando tipo ativo = JOGADOR e tipoUsuario do auth = MESTRE (ou ADMIN)
- [ ] Banner exibido no `MestreLayoutComponent` quando `isSimulatingJogador() === true`
- [ ] Botao "Voltar para Mestre" chama `switchContext('{jogoId}-MESTRE')`
- [ ] Em modo JOGADOR simulado: sidebar exibe items de JOGADOR (nao de MESTRE)
