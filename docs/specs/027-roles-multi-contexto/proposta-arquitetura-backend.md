# Spec 027 — BUG-018: Roles Multi-Contexto por Jogo

> Produzido pelo Java Tech Lead em 2026-04-17 a partir de análise do código real.

---

## 1. Diagnóstico do Modelo Atual

### 1.1. Por que falha

O modelo atual tem **duas fontes de verdade conflitantes** para "role":

| Fonte | Onde | Escopo | Usado por |
|---|---|---|---|
| `Usuario.role` (String) | tabela `usuarios` | **Global** (1 role por pessoa) | `CustomOAuth2UserService` → `GrantedAuthority` → `@PreAuthorize` |
| `JogoParticipante.role` (enum `RoleJogo`) | tabela `jogo_participantes` | **Por jogo** | Nenhum consumidor no Spring Security hoje |

O dado contextual **já existe** (`JogoParticipante.role`), mas o Spring Security lê apenas a versão global.

### 1.2. Sintomas concretos

- Usuário com `role=MESTRE` faz write em qualquer jogo, mesmo onde é `JOGADOR` no `JogoParticipante` → **vazamento de autoridade**
- Usuário com `role=JOGADOR` não administra o próprio jogo mesmo sendo `MESTRE` no `JogoParticipante`
- Trocar de contexto exige logout/login

### 1.3. Conclusão

O modelo canônico passa a ser: **a role depende do `jogoId` da requisição**. Sem contexto de jogo, o usuário é apenas "autenticado". Com `jogoId`, é `MESTRE` ou `JOGADOR` *daquele jogo*.

---

## 2. Proposta de Novo Modelo de Dados

### 2.1. Decisão-chave: deslocar autoridade, não recriar

`JogoParticipante.role` já existe e é suficiente. Nenhuma tabela nova necessária.

| Campo | Hoje | Proposta |
|---|---|---|
| `Usuario.role` (String) | fonte de autoridade | **Deprecar** → renomear para `tipoUsuario` (enum `USUARIO`, `ADMIN`) |
| `JogoParticipante.role` (RoleJogo) | não usado pelo Security | **Fonte única de verdade** por jogo |
| `Jogo.mestreOriginalId` | não existe | Novo FK `usuario_id` — criador do jogo |

### 2.2. Identificação do Mestre

Quem tiver `JogoParticipante.role = MESTRE AND status = APROVADO` naquele jogo.
`Jogo.mestreOriginalId` é apenas histórico (quem criou) e seed do primeiro `JogoParticipante(MESTRE)`.

### 2.3. DDL via `ddl-auto=update`

```java
// Usuario.java
@Enumerated(EnumType.STRING)
@Column(name = "tipo_usuario", nullable = false, length = 20)
@Builder.Default
private TipoUsuario tipoUsuario = TipoUsuario.USUARIO;

@Deprecated
@Column(length = 20)
private String role; // mantido 1 release
```

```java
// Jogo.java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "mestre_original_id")
private Usuario mestreOriginal;
```

```java
// Novo enum
public enum TipoUsuario { USUARIO, ADMIN }
```

### 2.4. Índices críticos em JogoParticipante

```java
@Table(indexes = {
    @Index(name = "idx_jp_usuario_status", columnList = "usuario_id, status"),
    @Index(name = "idx_jp_usuario_jogo_role", columnList = "usuario_id, jogo_id, role")
})
```

O índice composto é **crítico** — `AuthorizationService` é chamado em toda rota com `@PreAuthorize`.

---

## 3. Mudança no Spring Security

### 3.1. Estratégia escolhida: SecurityContext minimalista + SpEL contextual

Sessão guarda apenas "autenticado + userId". Autorização granular via bean customizado no SpEL, consultando `JogoParticipante` no momento do request.

### 3.2. Bean `@authz`

```java
@Component("authz")
@RequestScope  // uma instância por request — memoiza internamente
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthorizationService {

    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioService usuarioService;

    public boolean isMestreNoJogo(Long jogoId) {
        Long userId = currentUserId();
        if (userId == null || jogoId == null) return false;
        return participanteRepository
            .existsByUsuarioIdAndJogoIdAndRoleAndStatus(
                userId, jogoId, RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    public boolean isParticipanteNoJogo(Long jogoId) {
        Long userId = currentUserId();
        if (userId == null || jogoId == null) return false;
        return participanteRepository
            .existsByUsuarioIdAndJogoIdAndStatus(userId, jogoId, StatusParticipante.APROVADO);
    }

    public boolean isAutenticado() {
        return currentUserId() != null;
    }

    // Para rotas sem jogoId no path
    public boolean isMestreDaFicha(Long fichaId) {
        Long userId = currentUserId();
        return fichaRepository.findJogoIdById(fichaId)
            .map(jogoId -> isMestreNoJogo(jogoId))
            .orElse(false);
    }

    public boolean isDonoDaFicha(Long fichaId) { ... }

    private Long currentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        return usuarioService.buscarIdPorEmail((String) auth.getPrincipal()).orElse(null);
    }
}
```

### 3.3. Novo padrão de `@PreAuthorize`

```java
// Writes de configuração
@PostMapping("/api/v1/jogos/{jogoId}/atributos")
@PreAuthorize("@authz.isMestreNoJogo(#jogoId)")

// Reads
@GetMapping("/api/v1/jogos/{jogoId}/atributos")
@PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")

// Criar jogo (qualquer autenticado)
@PostMapping("/api/v1/jogos")
@PreAuthorize("@authz.isAutenticado()")

// Fichas (sem jogoId no path)
@PreAuthorize("@authz.isMestreDaFicha(#fichaId) or @authz.isDonoDaFicha(#fichaId)")
```

---

## 4. Endpoint de Troca de Contexto

**Não precisamos.** Com a abordagem por `jogoId` no path, o contexto é implícito. O mesmo usuário, no mesmo login, acessa `/jogos/1/...` como MESTRE e `/jogos/2/...` como JOGADOR transparentemente.

### 4.1. Endpoint auxiliar: `GET /api/v1/auth/eu`

```java
public record UsuarioContextoResponse(
    Long id,
    String nome,
    String email,
    TipoUsuario tipoUsuario,
    List<JogoMembroResponse> jogos  // [{jogoId, nome, role, status}]
) {}
```

Frontend chama após login para saber quais jogos o usuário é Mestre vs Jogador → popula roteamento e menu.

---

## 5. Compatibilidade

### 5.1. Mapeamento de `@PreAuthorize` (estimativa: ~60-80 ocorrências)

| Hoje | Depois |
|---|---|
| `hasRole('MESTRE')` em writes com `jogoId` | `@authz.isMestreNoJogo(#jogoId)` |
| `hasAnyRole('MESTRE','JOGADOR')` em reads com `jogoId` | `@authz.isParticipanteNoJogo(#jogoId)` |
| `hasRole('MESTRE')` em POST /jogos | `@authz.isAutenticado()` |
| writes em fichas | `@authz.isMestreDaFicha(#fichaId)` |

### 5.2. Impacto nos testes

`BaseConfiguracaoServiceIntegrationTest.@BeforeEach` precisa criar `JogoParticipante(role=MESTRE)` além do `Usuario`. Impacto direto: ~50-80 testes com mock de role explícito.

---

## 6. Plano de Implementação Incremental

### Fase 0 — Preparação (zero impacto em prod)
- T1: `AuthorizationService` + testes unitários + novos `existsBy...` no repository + índices

### Fase 1 — Backfill de dados
- T2: Rotina idempotente para criar `JogoParticipante(MESTRE)` para jogos existentes

### Fase 2 — Migração de controllers (paralela)
- T3: `JogoController` + `JogoParticipanteController`
- T4: 13 controllers de configuração (batch)
- T5: `FichaController` + sub-recursos

### Fase 3 — Frontend
- T6: Endpoint `GET /auth/eu` + DTO
- T7: FE consome `/auth/eu`, atualiza roteamento e menu

### Fase 4 — Limpeza
- T8: Deprecar `Usuario.role` da `Authentication`, introduzir `TipoUsuario`

---

## 7. Pontos de Atenção para o PO/BA

1. **Co-mestres:** modelo já suporta múltiplos MESTRE no mesmo jogo. PO confirmar se desejado.
2. **Transferência de mestrado:** DELETE de `JogoParticipante` do mestre deve validar que resta pelo menos 1 MESTRE APROVADO.
3. **Criar jogo:** proposta é abrir para qualquer autenticado (não apenas `MESTRE` global). Confirmar com PO.
4. **ADMIN:** `TipoUsuario` já comporta o caso futuro (Spec 010 foi cortada mas pode ressurgir).

---

## 8. Arquivos a tocar

- `model/Usuario.java` — `tipoUsuario`, depreciar `role`
- `model/Jogo.java` — `mestreOriginal`
- `model/JogoParticipante.java` — índices
- `service/CustomOAuth2UserService.java` — remover atribuição de roles globais (Fase 4)
- Novos: `service/AuthorizationService.java`, `controller/AuthContextoController.java`, `dto/response/UsuarioContextoResponse.java`, `dto/response/JogoMembroResponse.java`, `model/enums/TipoUsuario.java`
- `repository/JogoParticipanteRepository.java` — novos `existsBy...`
- ~15 controllers — atualizar `@PreAuthorize`
- `BaseConfiguracaoServiceIntegrationTest` — ajuste do `@BeforeEach`

---

## 9. Tasks para a BA

| Task | Área | Fase |
|------|------|------|
| S027-T1 | BE | `AuthorizationService` + testes + repository + índices |
| S027-T2 | BE | Rotina de backfill idempotente |
| S027-T3 | BE | Migrar `JogoController` + `JogoParticipanteController` |
| S027-T4 | BE | Migrar 13 CRUDs de configuração |
| S027-T5 | BE | Migrar `FichaController` + sub-recursos |
| S027-T6 | BE | `GET /auth/eu` + `UsuarioContextoResponse` |
| S027-T7 | FE | Consumir `/auth/eu`, atualizar roteamento/menu |
| S027-T8 | BE | Remover `Usuario.role` da `Authentication`, `TipoUsuario` |

Paralelização: T1 → T2 → (T3 + T4 + T5) → T6 → T7 → T8
