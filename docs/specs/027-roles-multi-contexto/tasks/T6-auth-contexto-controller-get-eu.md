# S027-T6 — AuthContextoController + GET /api/v1/auth/eu + DTOs

**Area:** Backend
**Prioridade:** P0
**Depende de:** T2, T4
**Desbloqueia:** T9-FE (ContextService consome este endpoint), T11-FE (guards verificam tipoUsuario)
**Estimativa:** Media (2-4h)

---

## Objetivo

Criar o endpoint `GET /api/v1/auth/eu` que retorna o contexto completo do usuario autenticado: seus dados pessoais, `tipoUsuario`, `role` legado, e a lista de jogos em que participa com as roles por jogo. Este endpoint e a **fonte unica de verdade** para o `ContextService` do frontend.

**Diferenca do `/auth/me` existente:** `/auth/me` retorna apenas dados basicos do usuario. `/auth/eu` retorna tambem os jogos + roles, necessario para o seletor de contexto.

**Compatibilidade:** o `/auth/me` existente NAO e removido. Fica como endpoint legado enquanto ha codigo frontend que o consome. O `/auth/eu` e o novo padrao.

---

## Criterios de Aceite

- [ ] `GET /api/v1/auth/eu` acessivel por qualquer usuario autenticado (sem `@PreAuthorize` de role)
- [ ] Retorna `UsuarioContextoResponse` com id, nome, email, imagemUrl, tipoUsuario, roleGlobal (campo legado), jogos
- [ ] `jogos` e lista de `JogoContextoResponse`: jogoId, nome, roles (array de RoleJogo), status
- [ ] Usuario com dual role (MESTRE + JOGADOR no mesmo jogo via Spec 027-T8) aparece com `roles: ["MESTRE", "JOGADOR"]` para esse jogo
- [ ] Usuario BANIDO que estiver autenticado (sessao ativa antes do banimento) ainda consegue chamar `/auth/eu` → sistema retorna dados mas o frontend deve tratar `status=BANIDO` exibindo mensagem de bloqueio
- [ ] Usuario sem participacao em nenhum jogo: `jogos: []`
- [ ] ADMIN sem participacao em jogos: `tipoUsuario: "ADMIN"`, `jogos: []`

---

## Detalhes Tecnicos

**Endpoint:**

| Metodo | Path | Auth | Response |
|--------|------|------|----------|
| GET | `/api/v1/auth/eu` | Autenticado (sem role obrigatoria) | `UsuarioContextoResponse` |

**DTOs (records):**

```java
// Response principal
public record UsuarioContextoResponse(
    Long id,
    String nome,
    String email,
    String imagemUrl,
    TipoUsuario tipoUsuario,         // USUARIO | ADMIN | null (usuarios legados)
    String roleGlobal,               // "MESTRE" | "JOGADOR" (campo legado Usuario.role)
    UsuarioStatus status,            // ATIVO | BANIDO
    List<JogoContextoResponse> jogos
) {}

// Contexto por jogo
public record JogoContextoResponse(
    Long jogoId,
    String jogoNome,
    List<RoleJogo> roles,            // ["MESTRE"] ou ["JOGADOR"] ou ["MESTRE","JOGADOR"]
    StatusParticipante statusParticipacao  // APROVADO | PENDENTE | etc
) {}
```

**Controller:**

```java
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth - Contexto")
public class AuthContextoController {

    private final AuthContextoService authContextoService;

    /**
     * Retorna o contexto completo do usuario autenticado.
     * Sem @PreAuthorize — o filterChain do SecurityConfig ja garante autenticacao.
     */
    @GetMapping("/eu")
    public UsuarioContextoResponse eu(
        @AuthenticationPrincipal OAuth2User principal) {
        String email = principal.getAttribute("email");
        return authContextoService.montarContexto(email);
    }
}
```

**Service:**

```java
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AuthContextoService {

    private final UsuarioRepository usuarioRepository;
    private final JogoParticipanteRepository participanteRepository;

    public UsuarioContextoResponse montarContexto(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado: " + email));

        // Agrupar participacoes por jogoId
        List<JogoParticipante> participacoes =
            participanteRepository.findByUsuarioIdNotDeleted(usuario.getId());

        Map<Long, List<JogoParticipante>> porJogo = participacoes.stream()
            .collect(Collectors.groupingBy(p -> p.getJogo().getId()));

        List<JogoContextoResponse> jogos = porJogo.entrySet().stream()
            .map(entry -> {
                List<JogoParticipante> grupo = entry.getValue();
                JogoParticipante primeiro = grupo.get(0);
                List<RoleJogo> roles = grupo.stream()
                    .map(JogoParticipante::getRole)
                    .sorted(Comparator.comparing(RoleJogo::name))
                    .toList();
                return new JogoContextoResponse(
                    entry.getKey(),
                    primeiro.getJogo().getNome(),
                    roles,
                    primeiro.getStatus()
                );
            })
            .toList();

        return new UsuarioContextoResponse(
            usuario.getId(),
            usuario.getNome(),
            usuario.getEmail(),
            usuario.getImagemUrl(),
            usuario.getTipoUsuario(),
            usuario.getRole(),
            usuario.getStatus(),
            jogos
        );
    }
}
```

**Nota sobre findByUsuarioIdNotDeleted:** este metodo JA EXISTE em `JogoParticipanteRepository` (confirmado no codigo atual). Reusar sem alteracao.

---

## Endpoints envolvidos

| Metodo | Path | Consome | Auth |
|--------|------|---------|------|
| GET | `/api/v1/auth/eu` | — | Autenticado (qualquer role) |

---

## Testes obrigatorios

- [ ] Usuario ADMIN sem jogos → `tipoUsuario: ADMIN`, `jogos: []`
- [ ] Usuario MESTRE com 2 jogos → `jogos` tem 2 entradas com `roles: ["MESTRE"]` cada
- [ ] Usuario com dual role (MESTRE + JOGADOR no mesmo jogo) → `roles: ["JOGADOR", "MESTRE"]` para esse jogo
- [ ] Usuario BANIDO autenticado → retorna 200 com `status: BANIDO` (nao bloqueia na API — frontend trata)
- [ ] Nao autenticado → 401 (garantido pelo SecurityConfig, nao precisa de teste especifico aqui)
- [ ] Email nao encontrado no banco → 404 (caso de inconsistencia)
