# S027-T5 — UsuarioAdminController + UsuarioAdminService (listar, alterar tipo, banir)

**Area:** Backend
**Prioridade:** P0
**Depende de:** T2, T4
**Desbloqueia:** T10-FE (tela /admin/usuarios precisa desses endpoints)
**Estimativa:** Media (2-4h)

---

## Objetivo

Criar os endpoints de gestao de usuarios exclusivos para ADMIN:

1. `GET /api/v1/admin/usuarios` — listagem paginada com busca e filtro por tipo
2. `PUT /api/v1/admin/usuarios/{id}/tipo-usuario` — alterar `TipoUsuario` (USUARIO/ADMIN) e atualizar `role` legada (MESTRE/JOGADOR)
3. `PUT /api/v1/admin/usuarios/{id}/status` — banir ou desbanir usuario

Todos os endpoints sao protegidos com `@PreAuthorize("hasRole('ADMIN')")` — funciona via `RoleHierarchy` de T1.

---

## Criterios de Aceite

- [ ] `GET /api/v1/admin/usuarios` retorna lista paginada com campos: id, nome, email, imagemUrl, tipoUsuario, role, status, criadoEm
- [ ] Filtros funcionando: `search` (nome ou email, case-insensitive), `tipoUsuario` (USUARIO|ADMIN)
- [ ] `PUT /admin/usuarios/{id}/tipo-usuario` com `{ "novoTipo": "ADMIN" }` promove usuario e atualiza `role` para "MESTRE" (ADMIN implica poder de MESTRE)
- [ ] `PUT /admin/usuarios/{id}/tipo-usuario` com `{ "novoTipo": "USUARIO", "novaRole": "MESTRE"|"JOGADOR" }` retrocede tipoUsuario para USUARIO e atualiza role
- [ ] `PUT /admin/usuarios/{id}/status` com `{ "status": "BANIDO" }` bane o usuario
- [ ] `PUT /admin/usuarios/{id}/status` com `{ "status": "ATIVO" }` desbane o usuario
- [ ] ADMIN nao pode alterar o proprio tipo para USUARIO se for o ultimo ADMIN (409)
- [ ] ADMIN nao pode banir a si mesmo (409)
- [ ] Usuario {id} inexistente → 404
- [ ] Testes de integracao com `@WithMockUser(roles="ADMIN")` e `@WithMockUser(roles="MESTRE")` (deve retornar 403 para nao-ADMIN)

---

## Detalhes Tecnicos

**Endpoints:**

| Metodo | Path | Auth | Response |
|--------|------|------|----------|
| GET | `/api/v1/admin/usuarios` | ADMIN | `Page<UsuarioAdminResponse>` |
| PUT | `/api/v1/admin/usuarios/{id}/tipo-usuario` | ADMIN | `UsuarioAdminResponse` |
| PUT | `/api/v1/admin/usuarios/{id}/status` | ADMIN | `UsuarioAdminResponse` |

**DTOs (records):**

```java
// Request — alterar tipo de usuario
public record AlterarTipoUsuarioRequest(
    @NotNull TipoUsuario novoTipo,
    // Obrigatorio quando novoTipo=USUARIO, ignorado quando novoTipo=ADMIN
    @Pattern(regexp = "MESTRE|JOGADOR") String novaRole
) {}

// Request — banir/desbanir
public record AlterarStatusUsuarioRequest(
    @NotNull UsuarioStatus status
) {}

// Response — usuario na visao do ADMIN
public record UsuarioAdminResponse(
    Long id,
    String nome,
    String email,
    String imagemUrl,
    TipoUsuario tipoUsuario,
    String role,              // campo legado — "MESTRE" ou "JOGADOR"
    UsuarioStatus status,
    LocalDateTime criadoEm
) {}
```

**Controller:**

```java
@RestController
@RequestMapping("/api/v1/admin/usuarios")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Admin - Usuarios")
public class UsuarioAdminController {

    private final UsuarioAdminService service;
    private final UsuarioAdminMapper mapper;

    @GetMapping
    public Page<UsuarioAdminResponse> listar(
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
        @AuthenticationPrincipal OAuth2User adminPrincipal) {
        String emailAdmin = adminPrincipal.getAttribute("email");
        return mapper.toResponse(service.alterarTipoUsuario(id, req, emailAdmin));
    }

    @PutMapping("/{id}/status")
    public UsuarioAdminResponse alterarStatus(
        @PathVariable Long id,
        @Valid @RequestBody AlterarStatusUsuarioRequest req,
        @AuthenticationPrincipal OAuth2User adminPrincipal) {
        String emailAdmin = adminPrincipal.getAttribute("email");
        return mapper.toResponse(service.alterarStatus(id, req.status(), emailAdmin));
    }
}
```

**Service — regras criticas:**

```java
@Service
@Transactional
@RequiredArgsConstructor
public class UsuarioAdminService {

    private final UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public Page<Usuario> listar(int page, int size, String search, TipoUsuario tipo) {
        // Usar Specification ou @Query com LIKE para search em nome/email
        // Se search null/blank: sem filtro de texto
        // Se tipo null: sem filtro de tipo
    }

    public Usuario alterarTipoUsuario(Long id, AlterarTipoUsuarioRequest req, String emailAdmin) {
        Usuario alvo = findOrThrow(id);
        String emailAlvo = usuarioRepository.findByEmail(emailAdmin)
            .map(Usuario::getEmail).orElseThrow();

        // Proteger contra remocao do ultimo ADMIN
        if (req.novoTipo() == TipoUsuario.USUARIO
                && alvo.getTipoUsuario() == TipoUsuario.ADMIN) {
            // Verificar se o proprio ADMIN esta se rebaixando
            if (alvo.getEmail().equals(emailAdmin)) {
                long totalAdmins = usuarioRepository.countByTipoUsuario(TipoUsuario.ADMIN);
                if (totalAdmins <= 1) {
                    throw new BusinessRuleException(
                        "Não é possível revogar o único ADMIN do sistema");
                }
            }
        }

        alvo.setTipoUsuario(req.novoTipo());

        // Atualizar role legada
        if (req.novoTipo() == TipoUsuario.ADMIN) {
            alvo.setRole("MESTRE"); // ADMIN herda MESTRE; role legada sincronizada
        } else if (req.novaRole() != null) {
            alvo.setRole(req.novaRole());
        }

        return usuarioRepository.save(alvo);
    }

    public Usuario alterarStatus(Long id, UsuarioStatus novoStatus, String emailAdmin) {
        Usuario alvo = findOrThrow(id);

        // ADMIN nao pode banir a si mesmo
        if (alvo.getEmail().equals(emailAdmin) && novoStatus == UsuarioStatus.BANIDO) {
            throw new BusinessRuleException("Não é possível banir a própria conta");
        }

        alvo.setStatus(novoStatus);
        return usuarioRepository.save(alvo);
    }

    private Usuario findOrThrow(Long id) {
        return usuarioRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Usuario", id));
    }
}
```

**Repository — metodos novos em UsuarioRepository:**

```java
// ADICIONAR — contagem de ADMINs (para proteger ultimo ADMIN)
long countByTipoUsuario(TipoUsuario tipoUsuario);

// ADICIONAR — paginacao com Specification (busca + filtro tipo)
// Usar JpaSpecificationExecutor<Usuario> na interface do repository
// Ou @Query com JPQL se Specification for excessivo
Page<Usuario> findByNomeContainingIgnoreCaseOrEmailContainingIgnoreCase(
    String nome, String email, Pageable pageable);
```

---

## Endpoints envolvidos

| Metodo | Path | Consome | Auth |
|--------|------|---------|------|
| GET | `/api/v1/admin/usuarios` | — | `ROLE_ADMIN` |
| PUT | `/api/v1/admin/usuarios/{id}/tipo-usuario` | `AlterarTipoUsuarioRequest` | `ROLE_ADMIN` |
| PUT | `/api/v1/admin/usuarios/{id}/status` | `AlterarStatusUsuarioRequest` | `ROLE_ADMIN` |

---

## Testes obrigatorios

- [ ] `GET /admin/usuarios` com `@WithMockUser(roles="ADMIN")` → 200 com lista
- [ ] `GET /admin/usuarios` com `@WithMockUser(roles="MESTRE")` → 403
- [ ] `PUT /admin/usuarios/{id}/tipo-usuario` promovendo USUARIO → ADMIN → 200, campo atualizado
- [ ] `PUT /admin/usuarios/{id}/tipo-usuario` rebaixando ultimo ADMIN → 409
- [ ] `PUT /admin/usuarios/{id}/status` banindo usuario → 200, status=BANIDO
- [ ] `PUT /admin/usuarios/{id}/status` ADMIN tentando banir a si mesmo → 409
- [ ] `PUT /admin/usuarios/{id}/status` com id inexistente → 404
