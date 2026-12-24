# Spec 027 v2 — Proposta Arquitetural Consolidada: Roles Multi-Contexto + ADMIN

> Substitui: `proposta-arquitetura-backend.md` (Spec 027 v1) e a extinta Spec 010.
> Autor: Java Tech Lead — 2026-04-16.
> Premissa: zero mudança em linha nos 224 `@PreAuthorize` existentes nos 34 controllers.

---

## 0. TL;DR

1. **`RoleHierarchy` do Spring Security** resolve o problema das 224 anotações: declarar `ROLE_ADMIN > ROLE_MESTRE > ROLE_JOGADOR` faz `hasRole('MESTRE')` aceitar ADMIN automaticamente. Zero refactor massivo.
2. **Autorização contextual por jogo** permanece no bean `@authz` (proposto na v1), com **bypass automático** para ADMIN dentro dos métodos do serviço.
3. **ADMIN vira atributo global do `Usuario`** via novo enum `TipoUsuario { USUARIO, ADMIN }`. O campo `Usuario.role` atual (String) evolui para enum `TipoUsuario` mantendo compatibilidade via migration in-place (`ddl-auto=update`).
4. **MESTRE como JOGADOR no próprio jogo** é resolvido permitindo **dois `JogoParticipante`** (role=MESTRE e role=JOGADOR) para o mesmo par `(jogo, usuario)`. Isso exige mudar a unique constraint de `(jogo_id, usuario_id)` para `(jogo_id, usuario_id, role)`.
5. **Switch de role no frontend** consulta `GET /api/v1/auth/eu` e lista os contextos disponíveis (ADMIN global + cada par `jogo×role`).
6. **Zero mudança em controllers existentes nesta fase.** Novos endpoints apenas em `UsuarioAdminController` e `AuthContextoController`. Os 224 `@PreAuthorize` migrados para `@authz.*` ficam em fase separada (opcional).

---

## 1. Eliminação do problema das 224 `@PreAuthorize`

### 1.1. Estado atual (confirmado no código)

- 224 ocorrências em 34 controllers (incluindo `@PreAuthorize("hasRole('MESTRE')")` e `@PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")`).
- `CustomOAuth2UserService:79` faz `new SimpleGrantedAuthority("ROLE_" + usuario.getRole())`. Hoje só grava `ROLE_MESTRE` ou `ROLE_JOGADOR`.
- `SecurityConfig` **não declara** `@EnableMethodSecurity` explicitamente. Spring Boot 4 + Spring Security 7 autoconfigura, mas torná-lo explícito faz parte desta proposta (clareza + controle do `MethodSecurityExpressionHandler`).

### 1.2. Solução: `RoleHierarchy` + `MethodSecurityExpressionHandler`

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity  // explícito — necessário para instalar o expressionHandler customizado
@RequiredArgsConstructor
public class SecurityConfig {

    @Bean
    RoleHierarchy roleHierarchy() {
        // Hierarquia: ADMIN herda tudo de MESTRE; MESTRE herda tudo de JOGADOR.
        // Qualquer hasRole('JOGADOR') passa para MESTRE e ADMIN automaticamente.
        return RoleHierarchyImpl.fromHierarchy("""
            ROLE_ADMIN > ROLE_MESTRE
            ROLE_MESTRE > ROLE_JOGADOR
        """);
    }

    @Bean
    static MethodSecurityExpressionHandler methodSecurityExpressionHandler(RoleHierarchy roleHierarchy) {
        DefaultMethodSecurityExpressionHandler handler = new DefaultMethodSecurityExpressionHandler();
        handler.setRoleHierarchy(roleHierarchy);
        return handler;
    }

    // Para URL-level (http.authorizeHttpRequests), o Spring aplica o mesmo bean RoleHierarchy automaticamente.
}
```

### 1.3. Por que isso funciona sem tocar os controllers

O Spring Security traduz `hasRole('MESTRE')` em *"o usuário tem `ROLE_MESTRE` **ou qualquer role reachable na hierarquia**"*. Com `ROLE_ADMIN > ROLE_MESTRE`, um usuário com `ROLE_ADMIN` satisfaz qualquer `hasRole('MESTRE')` **ou** `hasAnyRole('MESTRE','JOGADOR')` — transparente, sem refactor.

### 1.4. Garantia de não-regressão

O `MethodSecurityExpressionHandler` **static** (requerido pelo Spring Security 6+) é registrado antes dos advisors de `@PreAuthorize`. Isso foi verificado na documentação oficial (Spring Security 6.2+) — é o mesmo padrão usado no [exemplo oficial de roleHierarchy](https://docs.spring.io/spring-security/reference/servlet/authorization/architecture.html#authz-hierarchical-roles).

**Importante:** não basta declarar o bean `RoleHierarchy` isoladamente. Sem o `MethodSecurityExpressionHandler` **estático**, o `@PreAuthorize` ignora a hierarquia. Essa é a pegadinha mais comum e precisa estar garantida em teste de integração.

---

## 2. Modelo de Dados — ADMIN + contexto por jogo

### 2.1. Tabela `usuarios`

```java
@Entity
@Table(name = "usuarios")
public class Usuario extends BaseEntity {
    // ...
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_usuario", nullable = true, length = 20)
    private TipoUsuario tipoUsuario;  // null durante onboarding
}

public enum TipoUsuario {
    USUARIO,  // usuário comum (MESTRE ou JOGADOR por jogo)
    ADMIN     // administrador de plataforma
}
```

**Decisão crítica sobre `Usuario.role`:** o campo `String role` atual **fica obsoleto** conceitualmente, mas sua remoção exige migration de dados (String → enum) e reescrita de `CustomOAuth2UserService`. Proposta:

| Fase | Estado de `Usuario.role` |
|------|-------------------------|
| Fase 1 (esta spec) | Mantido. Usado para alimentar `ROLE_*` do Spring Security. Pode valer `"ADMIN"`, `"MESTRE"` ou `"JOGADOR"`. |
| Fase 2 (opcional) | Migração in-place: `role` vira derivado de `tipoUsuario` + existência de `JogoParticipante(MESTRE)`. |
| Fase 3 (futura) | Remover coluna `role` após uma release estável com os dois campos populados. |

Em **Fase 1**, o `CustomOAuth2UserService` passa a resolver a role global assim:

```java
private String resolveGlobalRole(Usuario usuario) {
    if (usuario.getTipoUsuario() == TipoUsuario.ADMIN) return "ADMIN";
    // fallback ao campo legado enquanto coexiste
    if (usuario.getRole() != null && !usuario.getRole().isBlank()) return usuario.getRole();
    // novo usuário sem role definida → onboarding
    return null;  // sem ROLE_* → só autenticado
}
```

Quando `resolveGlobalRole` retorna `null`, **nenhuma `ROLE_*`** é adicionada às authorities. Qualquer `@PreAuthorize("hasRole(...)")` nega 403. A controller `AuthContextoController` permite GET sem role (baseado em `isAuthenticated()`) e o frontend redireciona para `/onboarding`.

### 2.2. Tabela `jogo_participantes` — permitir MESTRE+JOGADOR no mesmo jogo

**Mudança estrutural:** relaxar a unique constraint existente.

```java
// JogoParticipante.java
@Table(
    name = "jogo_participantes",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_jogo_usuario_role",
        columnNames = {"jogo_id", "usuario_id", "role"}  // antes: {"jogo_id", "usuario_id"}
    ),
    indexes = {
        @Index(name = "idx_jp_usuario_status", columnList = "usuario_id, status"),
        @Index(name = "idx_jp_usuario_jogo_role", columnList = "usuario_id, jogo_id, role")
    }
)
```

**Impacto:** `ddl-auto=update` não derruba unique constraints existentes automaticamente. A alteração exige:

1. Script SQL idempotente em `CommandLineRunner` (Fase 1) ou manual em produção:
   ```sql
   ALTER TABLE jogo_participantes DROP CONSTRAINT IF EXISTS uk_jogo_usuario;
   ALTER TABLE jogo_participantes ADD CONSTRAINT uk_jogo_usuario_role
     UNIQUE (jogo_id, usuario_id, role);
   ```
2. Repository: ajustar `findByJogoIdAndUsuarioId` para retornar `List<JogoParticipante>` (múltiplos). Manter `findByJogoIdAndUsuarioIdAndRole` já existente — esse vira o método canônico.

### 2.3. Por que não usar `tipoUsuario` unificado com `role`?

Considerei unificar: `Usuario.tipoUsuario` com 3 valores (`USUARIO`, `MESTRE`, `ADMIN`). Rejeitado porque:

- Colide com `JogoParticipante.role` (que também tem MESTRE). Mantém a confusão atual.
- Torna impossível modelar o requisito "MESTRE também é JOGADOR no próprio jogo".
- A role global `MESTRE` hoje é **herdada automaticamente** — qualquer usuário que crie um jogo vira MESTRE daquele jogo via `JogoParticipante`. O campo global é redundante.

**Decisão:** `Usuario.tipoUsuario` responde apenas "é ADMIN de plataforma?". MESTRE/JOGADOR são **sempre** contextuais (por jogo) via `JogoParticipante`.

---

## 3. Autorização Contextual (`@authz`) — integração com `RoleHierarchy`

### 3.1. Como os dois mecanismos se complementam

| Anotação | Avaliação |
|---|---|
| `@PreAuthorize("hasRole('MESTRE')")` | ADMIN passa via `RoleHierarchy`. Usuário comum passa se tiver `ROLE_MESTRE` global. **Não verifica jogo.** |
| `@PreAuthorize("@authz.isMestreNoJogo(#jogoId)")` | Verifica `JogoParticipante(role=MESTRE, status=APROVADO)`. ADMIN recebe bypass dentro do método. |

Na prática: as **anotações existentes ficam como estão**. Conforme controllers forem tocados por outras specs, migram para `@authz.*` — sem pressa.

### 3.2. Bean `AuthorizationService`

```java
@Component("authz")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthorizationService {

    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final FichaRepository fichaRepository;

    public boolean isAdmin() {
        return hasAuthority("ROLE_ADMIN");
    }

    public boolean isMestreNoJogo(Long jogoId) {
        if (isAdmin()) return true;  // bypass global
        Long userId = currentUserId();
        if (userId == null || jogoId == null) return false;
        return participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
            jogoId, userId, RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    public boolean isParticipanteNoJogo(Long jogoId) {
        if (isAdmin()) return true;
        Long userId = currentUserId();
        if (userId == null || jogoId == null) return false;
        return participanteRepository.existsByJogoIdAndUsuarioIdAndStatus(
            jogoId, userId, StatusParticipante.APROVADO);
    }

    public boolean isMestreDaFicha(Long fichaId) {
        return fichaRepository.findJogoIdById(fichaId)
            .map(this::isMestreNoJogo).orElse(false);
    }

    public boolean isDonoDaFicha(Long fichaId) {
        if (isAdmin()) return true;
        Long userId = currentUserId();
        return fichaRepository.existsByIdAndJogadorId(fichaId, userId);
    }

    public boolean isAutenticado() {
        return currentUserId() != null;
    }

    private boolean hasAuthority(String authority) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return false;
        return auth.getAuthorities().stream()
            .anyMatch(a -> authority.equals(a.getAuthority()));
    }

    private Long currentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        Object principal = auth.getPrincipal();
        String email = principal instanceof OAuth2User u ? u.getAttribute("email")
                     : principal instanceof String s ? s : null;
        return email == null ? null : usuarioRepository.findByEmail(email).map(Usuario::getId).orElse(null);
    }
}
```

**Nota sobre cache:** antes da v1 usava `@RequestScope` para memoização por request. Descartado nesta v2 porque `@PreAuthorize` pode instanciar o bean fora do ciclo HTTP clássico (pontos problemáticos na integração com `WebSocket` e testes). Uso de `@Cacheable` local com TTL de 30s no repository é a opção segura se virar gargalo — só mexer quando métricas indicarem.

### 3.3. Novos métodos de repository necessários

```java
// JogoParticipanteRepository
boolean existsByJogoIdAndUsuarioIdAndRoleAndStatus(
    Long jogoId, Long usuarioId, RoleJogo role, StatusParticipante status);

// (já existe: existsByJogoIdAndUsuarioIdAndStatus)

// FichaRepository
@Query("SELECT f.jogo.id FROM Ficha f WHERE f.id = :fichaId AND f.deletedAt IS NULL")
Optional<Long> findJogoIdById(@Param("fichaId") Long fichaId);

boolean existsByIdAndJogadorId(Long fichaId, Long jogadorId);
```

---

## 4. MESTRE como JOGADOR no próprio jogo

### 4.1. Análise das duas abordagens

| Abordagem | Backend | Frontend | Custos |
|---|---|---|---|
| **A) Backend dual-role** — permitir `JogoParticipante(MESTRE)` **e** `JogoParticipante(JOGADOR)` para o mesmo par `(jogo, usuario)` | Mudança na unique constraint + endpoint novo | Menu mostra o mesmo jogo duas vezes (uma com badge MESTRE, outra JOGADOR) | Real isolamento de contexto |
| **B) Frontend "Visualizar como Jogador"** — apenas flag visual | Zero | `ContextService` oculta ferramentas de Mestre | Não testa a camada de autorização; vazamentos se o FE falhar |

**Recomendação: A (backend dual-role).** Argumentos:

1. **Teste real:** o Mestre quer validar que o Jogador não acessa determinada tela. Se for só flag visual, o backend continua respondendo como MESTRE e o teste é falso-positivo.
2. **Consistência arquitetural:** toda a Spec 027 é baseada em "role é uma propriedade do `JogoParticipante`". Fingir dois contextos apenas no FE viola esse invariante.
3. **Custo marginal baixo:** uma unique constraint e um endpoint.
4. **Futuro-prova:** se um dia um co-Mestre quiser ter uma ficha de jogador secundária, já está suportado.

### 4.2. Endpoint

```java
@PostMapping("/api/v1/jogos/{jogoId}/entrar-como-jogador")
@PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
public ResponseEntity<JogoParticipanteResponse> entrarComoJogador(
    @PathVariable Long jogoId,
    @AuthenticationPrincipal OAuth2User principal) {
    // Cria JogoParticipante(role=JOGADOR, status=APROVADO) para o mestre atual
    // Idempotente: se já existe, retorna 200 com o existente
}
```

Regras de negócio:

- Só o MESTRE do próprio jogo pode se auto-registrar como JOGADOR (`@authz.isMestreNoJogo(#jogoId)`).
- Idempotente: retorna 200 se já existir registro de JOGADOR para esse usuário nesse jogo.
- Um único endpoint reverso: `DELETE /api/v1/jogos/{jogoId}/sair-como-jogador` — remove apenas o `JogoParticipante(role=JOGADOR)`. Não toca no registro de MESTRE.

### 4.3. Impacto em serviços que usam `findByJogoIdAndUsuarioId`

Busca abaixo identifica todos os pontos afetados:

```bash
# esperado: ajustar todos para usar findByJogoIdAndUsuarioIdAndRole ou retornar List
grep -r "findByJogoIdAndUsuarioId\b" src/main/java
```

Quem não precisa filtrar por role (ex: checagem de participação) já usa `existsByJogoIdAndUsuarioId` — esse continua correto. Quem busca role específica precisa usar o método com role.

---

## 5. Endpoints de gestão ADMIN

```java
@RestController
@RequestMapping("/api/v1/admin/usuarios")
@PreAuthorize("hasRole('ADMIN')")  // funciona por RoleHierarchy; ADMIN global passa
@RequiredArgsConstructor
public class UsuarioAdminController {

    private final UsuarioAdminService service;
    private final UsuarioAdminMapper mapper;

    @GetMapping
    public PagedResponse<UsuarioAdminResponse> listar(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) TipoUsuario tipoUsuario) {
        return service.listar(page, size, search, tipoUsuario).map(mapper::toResponse);
    }

    @PutMapping("/{id}/tipo-usuario")
    public UsuarioAdminResponse alterarTipoUsuario(
        @PathVariable Long id,
        @Valid @RequestBody AlterarTipoUsuarioRequest req,
        @AuthenticationPrincipal OAuth2User admin) {
        return mapper.toResponse(service.alterarTipoUsuario(id, req.tipoUsuario(), emailDe(admin)));
    }

    @PutMapping("/{id}/role-global")  // compat com campo legado Usuario.role
    public UsuarioAdminResponse alterarRoleGlobal(
        @PathVariable Long id, @Valid @RequestBody AlterarRoleGlobalRequest req) {
        return mapper.toResponse(service.alterarRoleGlobal(id, req.role()));
    }
}

public record AlterarTipoUsuarioRequest(@NotNull TipoUsuario tipoUsuario) {}
public record AlterarRoleGlobalRequest(@NotBlank @Pattern(regexp = "MESTRE|JOGADOR") String role) {}
```

### 5.1. Regras de invariante no service

```java
@Service
@Transactional
public class UsuarioAdminService {
    // ...
    public Usuario alterarTipoUsuario(Long id, TipoUsuario novo, String emailAdminAtuante) {
        Usuario alvo = usuarioRepository.findById(id).orElseThrow(...);
        if (novo == TipoUsuario.USUARIO && alvo.getTipoUsuario() == TipoUsuario.ADMIN) {
            // Proteger contra auto-revogação do último ADMIN
            long totalAdmins = usuarioRepository.countByTipoUsuario(TipoUsuario.ADMIN);
            if (totalAdmins <= 1) {
                throw new BusinessRuleException("Não é possível revogar o último ADMIN do sistema");
            }
        }
        alvo.setTipoUsuario(novo);
        auditLog.log(emailAdminAtuante, "USUARIO_TIPO_ALTERADO", id, Map.of("novo", novo));
        return usuarioRepository.save(alvo);
    }
}
```

### 5.2. Seed do primeiro ADMIN

Propriedade de configuração (já existe padrão no projeto):

```properties
# application.properties
app.admin.seed-emails=carlos@exemplo.com,outro@exemplo.com
```

`CommandLineRunner` idempotente:

```java
@Component
@RequiredArgsConstructor
public class AdminSeedRunner implements ApplicationRunner {
    @Value("${app.admin.seed-emails:}") String seedEmails;
    private final UsuarioRepository repo;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (seedEmails.isBlank()) return;
        Arrays.stream(seedEmails.split(","))
            .map(String::trim).filter(s -> !s.isBlank())
            .forEach(email -> repo.findByEmail(email).ifPresent(u -> {
                if (u.getTipoUsuario() != TipoUsuario.ADMIN) {
                    u.setTipoUsuario(TipoUsuario.ADMIN);
                    repo.save(u);
                    log.info("ADMIN seed: {} promovido", email);
                }
            }));
    }
}
```

---

## 6. Onboarding de novo usuário

Usuário OAuth2 novo chega sem role global (Fase 1). Estado esperado:

| Campo | Novo usuário |
|---|---|
| `tipoUsuario` | null |
| `role` (legado) | null |

Fluxo:

1. Login OAuth2 com Google → `CustomOAuth2UserService` cria `Usuario` com `role=null` e `tipoUsuario=null`.
2. `CustomOAuth2UserService.resolveGlobalRole` retorna null → Authentication sem `ROLE_*`.
3. Frontend chama `GET /api/v1/auth/eu` → response com `roleGlobal: null`.
4. Frontend redireciona para `/onboarding`.
5. Usuário escolhe `MESTRE` ou `JOGADOR` (não pode escolher ADMIN).
6. `POST /api/v1/usuarios/me/role { role: "MESTRE" }` → 200 ou 409 (já tem role).

```java
@PostMapping("/api/v1/usuarios/me/role")
@PreAuthorize("@authz.isAutenticado()")
public UsuarioResponse definirRoleInicial(
    @Valid @RequestBody DefinirRoleInicialRequest req,
    @AuthenticationPrincipal OAuth2User principal) {
    // Se usuário já tem role → 409 Conflict
    // Senão: grava role no banco e força re-login (re-avalia authorities)
}

public record DefinirRoleInicialRequest(
    @NotBlank @Pattern(regexp = "MESTRE|JOGADOR") String role
) {}
```

**Nota sobre re-login:** mudar authorities de uma sessão ativa exige refresh do `SecurityContext`. Soluções aceitas:

- **Solução A (simples):** retornar no 200 uma flag `requerReautenticacao: true` e o FE força logout/login. Menos elegante mas zero surpresa.
- **Solução B (mais complexa):** invalidar a sessão via `SessionRegistry` + reconstituir authorities. Maior risco, adiar para pós-MVP.

Recomendação: **Solução A**.

---

## 7. `GET /api/v1/auth/eu`

```java
@RestController
@RequiredArgsConstructor
public class AuthContextoController {

    private final AuthContextoService service;

    @GetMapping("/api/v1/auth/eu")
    // sem @PreAuthorize — autenticado é suficiente (já filtrado pelo SecurityConfig)
    public UsuarioContextoResponse eu(@AuthenticationPrincipal OAuth2User principal) {
        return service.montarContexto((String) principal.getAttribute("email"));
    }
}

public record UsuarioContextoResponse(
    Long id,
    String nome,
    String email,
    String imagemUrl,
    TipoUsuario tipoUsuario,      // USUARIO | ADMIN | null (onboarding pendente)
    String roleGlobal,             // "MESTRE" | "JOGADOR" | null (Fase 1 compat)
    List<JogoMembroResponse> jogos
) {}

public record JogoMembroResponse(
    Long jogoId,
    String nome,
    List<RoleJogo> roles,          // [MESTRE], [JOGADOR] ou [MESTRE, JOGADOR]
    StatusParticipante status
) {}
```

Agregação dos `JogoParticipante` do usuário por `jogoId`:

```java
public UsuarioContextoResponse montarContexto(String email) {
    Usuario u = usuarioRepository.findByEmail(email).orElseThrow(...);
    Map<Long, List<JogoParticipante>> porJogo = participanteRepository
        .findByUsuarioIdNotDeleted(u.getId())
        .stream()
        .collect(Collectors.groupingBy(p -> p.getJogo().getId()));

    List<JogoMembroResponse> jogos = porJogo.entrySet().stream()
        .map(e -> {
            var primeiro = e.getValue().get(0);
            return new JogoMembroResponse(
                e.getKey(),
                primeiro.getJogo().getNome(),
                e.getValue().stream().map(JogoParticipante::getRole).sorted().toList(),
                primeiro.getStatus());
        })
        .toList();

    return new UsuarioContextoResponse(
        u.getId(), u.getNome(), u.getEmail(), u.getImagemUrl(),
        u.getTipoUsuario(), u.getRole(), jogos);
}
```

---

## 8. Plano Incremental Faseado

| Fase | Task | Descrição | Rollback |
|---|---|---|---|
| **1a** | S027-T01 | `TipoUsuario` enum + coluna `tipo_usuario` em `usuarios` (nullable) + `AdminSeedRunner` | Drop column |
| **1b** | S027-T02 | `RoleHierarchy` + `MethodSecurityExpressionHandler` + `@EnableMethodSecurity` explícito | Remover beans |
| **1c** | S027-T03 | Teste de integração: `SecurityRoleHierarchyIntegrationTest` (ADMIN acessa rotas MESTRE e JOGADOR) | — |
| **2a** | S027-T04 | `AuthorizationService` (@authz) + repository methods + testes unitários | Remover bean |
| **2b** | S027-T05 | `UsuarioAdminController` + `UsuarioAdminService` (endpoints GET, PUT tipo-usuario, PUT role-global) | Remover arquivos |
| **2c** | S027-T06 | `AuthContextoController` + `GET /auth/eu` + DTOs | — |
| **2d** | S027-T07 | `POST /api/v1/usuarios/me/role` (onboarding) | — |
| **3a** | S027-T08 | Relaxar unique constraint `uk_jogo_usuario` → `uk_jogo_usuario_role` (SQL em `CommandLineRunner`) | Script reverso |
| **3b** | S027-T09 | Endpoint `POST /jogos/{id}/entrar-como-jogador` + `DELETE .../sair-como-jogador` | Remover endpoints |
| **4** | S027-T10 | (Opcional) Migrar `JogoController` + `FichaController` para `@authz.*` | Reverter commits |
| **5** | S027-T11 | (Futuro) Migrar 13 CRUDs de configuração para `@authz.*` | Reverter commits |

**Gate de Fase 1 → 2:** testes passando (796 baseline), `SecurityRoleHierarchyIntegrationTest` verde.
**Gate de Fase 2 → 3:** ADMIN consegue listar/alterar usuários via Swagger manual.
**Gate de Fase 3 → 4:** MESTRE consegue entrar-como-jogador e acessar `/fichas` como JOGADOR no seu próprio jogo.

Fases 4 e 5 são **opcionais** — só fazer se houver necessidade real de auditoria granular por jogo nas anotações. A hierarquia resolve 95% dos casos.

---

## 9. Impacto nos 796 testes existentes

### 9.1. Testes `@WithMockUser(roles = "MESTRE")`

**Continuam funcionando sem mudança.** `RoleHierarchy` é transparente: um teste que mocka `MESTRE` continua autorizando rotas `hasRole('MESTRE')`.

### 9.2. `BaseConfiguracaoServiceIntegrationTest`

Não testa camada HTTP (apenas service). Sem impacto.

### 9.3. Novos testes obrigatórios

```java
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityRoleHierarchyIntegrationTest {

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminAcessaRotaDeMestre() throws Exception {
        mockMvc.perform(post("/api/v1/jogos/1/atributos")
                .contentType(APPLICATION_JSON).content("{...}"))
            .andExpect(status().isCreated());  // não 403
    }

    @Test
    @WithMockUser(roles = "MESTRE")
    void mestreAcessaRotaDeJogador() throws Exception {
        mockMvc.perform(get("/api/v1/jogos/1/atributos"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "JOGADOR")
    void jogadorNaoAcessaRotaDeMestre() throws Exception {
        mockMvc.perform(post("/api/v1/jogos/1/atributos")
                .contentType(APPLICATION_JSON).content("{...}"))
            .andExpect(status().isForbidden());
    }
}
```

### 9.4. Testes de `@authz`

Isolados — mocam `JogoParticipanteRepository` e `SecurityContextHolder`:

```java
@ExtendWith(MockitoExtension.class)
class AuthorizationServiceTest {
    @Test
    void adminSempreTemAcesso() { /* authorities = [ROLE_ADMIN] */ }
    @Test
    void mestreNoJogoCertoTemAcesso() { /* repository.exists... = true */ }
    @Test
    void mestreEmOutroJogoNaoTemAcesso() { /* repository.exists... = false */ }
}
```

---

## 10. Arquivos a tocar

### Novos

| Arquivo | Propósito |
|---|---|
| `model/enums/TipoUsuario.java` | Enum `USUARIO | ADMIN` |
| `service/AuthorizationService.java` | Bean `@authz` |
| `controller/UsuarioAdminController.java` | Gestão ADMIN de usuários |
| `service/UsuarioAdminService.java` | Regras de negócio (invariante último ADMIN) |
| `mapper/UsuarioAdminMapper.java` | MapStruct |
| `controller/AuthContextoController.java` | `GET /auth/eu` |
| `service/AuthContextoService.java` | Agregação `JogoParticipante` por jogo |
| `dto/response/UsuarioContextoResponse.java` | Record |
| `dto/response/JogoMembroResponse.java` | Record |
| `dto/response/UsuarioAdminResponse.java` | Record |
| `dto/request/AlterarTipoUsuarioRequest.java` | Record |
| `dto/request/AlterarRoleGlobalRequest.java` | Record |
| `dto/request/DefinirRoleInicialRequest.java` | Record |
| `config/AdminSeedRunner.java` | Seed do primeiro ADMIN |

### Modificados (mínimo possível)

| Arquivo | Mudança |
|---|---|
| `config/SecurityConfig.java` | `@EnableMethodSecurity`, beans `RoleHierarchy` e `MethodSecurityExpressionHandler` |
| `model/Usuario.java` | `@Enumerated TipoUsuario tipoUsuario` (nullable) |
| `model/JogoParticipante.java` | Unique constraint `uk_jogo_usuario_role` (Fase 3) |
| `service/CustomOAuth2UserService.java` | `resolveGlobalRole()` — priorizar `tipoUsuario=ADMIN`, aceitar `role=null` |
| `repository/JogoParticipanteRepository.java` | `existsByJogoIdAndUsuarioIdAndRoleAndStatus`, `existsByJogoIdAndUsuarioIdAndStatus` |
| `repository/UsuarioRepository.java` | `countByTipoUsuario`, paginação com filtros (Specification ou query) |
| `repository/FichaRepository.java` | `findJogoIdById`, `existsByIdAndJogadorId` |
| `controller/UsuarioController.java` | `POST /usuarios/me/role` (endpoint de onboarding) |

### Não tocados nesta spec

- Nenhum dos 34 controllers com `@PreAuthorize` existente.
- `JogoParticipanteController`, `FichaController`, CRUDs de configuração — migração opcional, Fases 4 e 5.

---

## 11. Pontos de atenção para o PO

1. **ADMIN pode criar/editar jogos como se fosse dono?** Sim, via `RoleHierarchy`. Se PO quiser restringir (ADMIN só para moderação), adicionar `&& !isAdmin()` em alguns endpoints específicos — mas isso contradiz o spirit da hierarquia.
2. **MESTRE auto-inscrito como JOGADOR testa sua própria ficha?** Sim. Precisa-se confirmar se ele aparece na lista de jogadores para os outros jogadores (visibilidade) ou se fica oculto.
3. **Campo `Usuario.role` legado:** manter por uma release estável, depois remover. Documentar deprecation em CHANGELOG.
4. **Seed de ADMIN em produção:** definir `app.admin.seed-emails` como Secret no GCP (Cloud Run). Valor inicial sugerido: email do dono do produto.
5. **Auditoria de alterações de role:** o service já prepara log. Se PO quiser endpoint de consulta de histórico, criar tabela `usuario_role_audit` — fora do escopo desta spec.

---

## 12. Diferença resumida vs v1

| Aspecto | v1 | v2 |
|---|---|---|
| Mudança nos 224 `@PreAuthorize` | ~60-80 (migração obrigatória) | 0 (hierarquia resolve) |
| ADMIN | Não contemplado | `TipoUsuario` + bypass via hierarquia |
| MESTRE como JOGADOR | Não suportado | Unique constraint + endpoint dedicado |
| Switch de contexto FE | Implícito por `jogoId` no path | Mesmo — mais endpoint `/auth/eu` listando contextos múltiplos |
| Risco de regressão | Alto (refactor 60+ controllers) | Baixo (config isolada + novos endpoints) |
| Esforço total | ~8 tasks, ~5-7 dias | 9 tasks Fase 1-3, ~3-4 dias; Fase 4-5 opcional |

---

**Última atualização:** 2026-04-16
**Próximo passo:** BA cria as 9 tasks Fase 1-3 e valida com PO os pontos 1-2 de "atenção".
