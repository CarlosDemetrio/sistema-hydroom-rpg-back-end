# S027-T8 — JogoParticipante: relaxar constraint + endpoints entrar/sair-como-jogador

**Area:** Backend
**Prioridade:** P1
**Depende de:** T4
**Desbloqueia:** T12-FE (banner de "simulando como Jogador" + switch no seletor)
**Estimativa:** Media (2-4h)

---

## Objetivo

Permitir que um MESTRE tenha dois registros em `jogo_participantes` para o mesmo jogo: um com `role=MESTRE` e outro com `role=JOGADOR`. Isso habilita o MESTRE a testar a experiencia de jogador no proprio jogo, com autenticacao real (nao apenas flag visual).

Duas mudancas necessarias:
1. Relaxar a unique constraint de `(jogo_id, usuario_id)` para `(jogo_id, usuario_id, role)`
2. Criar endpoints `POST` e `DELETE` para o MESTRE se auto-inscrever/remover como JOGADOR

**Decisao arquitetural (proposta v2 secao 4):** Opcao A (backend dual role) foi escolhida sobre Opcao B (apenas flag visual) porque testa a autorizacao real do backend, nao apenas oculta elementos de UI.

---

## Criterios de Aceite

- [ ] Unique constraint `uk_jogo_usuario` removida e substituida por `uk_jogo_usuario_role` em `(jogo_id, usuario_id, role)`
- [ ] `findByJogoIdAndUsuarioId` (retorna `Optional<JogoParticipante>`) ainda existe mas agora retorna o registro de MESTRE quando chamado (manter para compatibilidade)
- [ ] `POST /api/v1/jogos/{jogoId}/entrar-como-jogador` cria `JP(role=JOGADOR, status=APROVADO)` para o MESTRE autenticado
- [ ] Endpoint e idempotente: se JP(JOGADOR) ja existe para esse par `(jogo, usuario)`, retorna 200 com o existente
- [ ] `DELETE /api/v1/jogos/{jogoId}/sair-como-jogador` remove APENAS o JP(role=JOGADOR); JP(role=MESTRE) intocado
- [ ] Apenas o MESTRE do proprio jogo pode usar esses endpoints (ADMIN tambem pode via bypass de `@authz.isMestreNoJogo`)
- [ ] `GET /api/v1/auth/eu` (T6) retorna `roles: ["MESTRE", "JOGADOR"]` para o jogo quando dual role ativo
- [ ] Testes de integracao cobrem: criar dual role, idempotencia, remocao parcial, usuario sem permissao (403)

---

## Detalhes Tecnicos

### 1. Relaxar unique constraint em JogoParticipante.java

```java
@Table(
    name = "jogo_participantes",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_jogo_usuario_role",    // RENOMEAR de uk_jogo_usuario
        columnNames = {"jogo_id", "usuario_id", "role"}  // ADICIONAR "role"
    ),
    indexes = {
        @Index(name = "idx_jp_usuario_status",
               columnList = "usuario_id, status"),
        @Index(name = "idx_jp_usuario_jogo_role",
               columnList = "usuario_id, jogo_id, role")  // NOVO INDEX
    }
)
```

**ATENCAO — ddl-auto=update NAO remove constraints automaticamente.** E necessario script SQL idempotente executado no startup:

```java
// ADICIONAR CommandLineRunner em ConstraintMigrationRunner.java
// OU adicionar ao proprio AdminSeedRunner (cuidado com responsabilidades)

@Component
@RequiredArgsConstructor
@Slf4j
@Profile("!test")
public class JogoParticipanteConstraintMigrationRunner implements ApplicationRunner {

    @Autowired
    private DataSource dataSource;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (var conn = dataSource.getConnection();
             var stmt = conn.createStatement()) {

            // Remover constraint antiga se existir
            stmt.execute("""
                DO $$
                BEGIN
                    IF EXISTS (
                        SELECT 1 FROM pg_constraint
                        WHERE conname = 'uk_jogo_usuario'
                    ) THEN
                        ALTER TABLE jogo_participantes
                            DROP CONSTRAINT uk_jogo_usuario;
                        RAISE NOTICE 'Constraint uk_jogo_usuario removida';
                    END IF;
                END $$;
            """);

            // Criar nova constraint se nao existir
            stmt.execute("""
                DO $$
                BEGIN
                    IF NOT EXISTS (
                        SELECT 1 FROM pg_constraint
                        WHERE conname = 'uk_jogo_usuario_role'
                    ) THEN
                        ALTER TABLE jogo_participantes
                            ADD CONSTRAINT uk_jogo_usuario_role
                            UNIQUE (jogo_id, usuario_id, role);
                        RAISE NOTICE 'Constraint uk_jogo_usuario_role criada';
                    END IF;
                END $$;
            """);

            log.info("JogoParticipante constraint migration: OK");
        } catch (Exception e) {
            log.error("Falha na migration de constraint de jogo_participantes: {}", e.getMessage(), e);
            // Nao lancar exception — deixar a aplicacao subir; verificar manualmente
        }
    }
}
```

**Nota para testes H2:** H2 nao suporta `DO $$ ... $$` (PL/pgSQL). O runner usa `@Profile("!test")` para evitar falha nos testes de integracao. A constraint no H2 sera gerenciada via `@Table` diretamente (o `ddl-auto=create-drop` recria a estrutura correta).

### 2. Endpoints novos

```java
// Adicionar ao JogoParticipanteController existente OU criar JogoContextoController

@PostMapping("/api/v1/jogos/{jogoId}/entrar-como-jogador")
@PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
public ResponseEntity<JogoParticipanteResponse> entrarComoJogador(
    @PathVariable Long jogoId,
    @AuthenticationPrincipal OAuth2User principal) {
    String email = principal.getAttribute("email");
    return ResponseEntity.ok(service.entrarComoJogador(jogoId, email));
}

@DeleteMapping("/api/v1/jogos/{jogoId}/sair-como-jogador")
@PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
public ResponseEntity<Void> sairComoJogador(
    @PathVariable Long jogoId,
    @AuthenticationPrincipal OAuth2User principal) {
    String email = principal.getAttribute("email");
    service.sairComoJogador(jogoId, email);
    return ResponseEntity.noContent().build();
}
```

**Service — metodos novos em JogoParticipanteService:**

```java
@Transactional
public JogoParticipanteResponse entrarComoJogador(Long jogoId, String emailMestre) {
    Usuario usuario = usuarioRepository.findByEmail(emailMestre)
        .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado"));

    // Verificar se JP(JOGADOR) ja existe — idempotente
    Optional<JogoParticipante> existente = participanteRepository
        .findByJogoIdAndUsuarioIdAndRole(jogoId, usuario.getId(), RoleJogo.JOGADOR);

    if (existente.isPresent()) {
        return mapper.toResponse(existente.get());
    }

    Jogo jogo = jogoRepository.findById(jogoId)
        .orElseThrow(() -> new ResourceNotFoundException("Jogo", jogoId));

    JogoParticipante novoJP = JogoParticipante.builder()
        .jogo(jogo)
        .usuario(usuario)
        .role(RoleJogo.JOGADOR)
        .status(StatusParticipante.APROVADO)
        .build();

    return mapper.toResponse(participanteRepository.save(novoJP));
}

@Transactional
public void sairComoJogador(Long jogoId, String emailMestre) {
    Usuario usuario = usuarioRepository.findByEmail(emailMestre)
        .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado"));

    participanteRepository.findByJogoIdAndUsuarioIdAndRole(
        jogoId, usuario.getId(), RoleJogo.JOGADOR)
        .ifPresent(jp -> jp.delete());  // soft delete — BaseEntity.delete()
    // Se JP(JOGADOR) nao existe: no-op (idempotente)
}
```

**Repository — metodos novos em JogoParticipanteRepository:**

```java
// ADICIONAR — busca especifica por role (necessario para dual-role)
Optional<JogoParticipante> findByJogoIdAndUsuarioIdAndRole(
    @Param("jogoId") Long jogoId,
    @Param("usuarioId") Long usuarioId,
    @Param("role") RoleJogo role);
```

**Impacto no `findByJogoIdAndUsuarioId` existente:** com dual role, este metodo retorna apenas UM dos dois registros (o primeiro encontrado). Verificar todos os usos no codigo e substituir por `findByJogoIdAndUsuarioIdAndRole` onde a role e relevante. Os usos identificados no codigo atual sao em:
- `JogoParticipanteService` (linhas 179, 190) — verificar se precisam de role especifica
- Os demais servicos usam `existsByJogoIdAndUsuarioIdAndRole` (JA corretamente tipado)

---

## Endpoints envolvidos

| Metodo | Path | Consome | Auth |
|--------|------|---------|------|
| POST | `/api/v1/jogos/{jogoId}/entrar-como-jogador` | — | MESTRE do jogo (via `@authz`) |
| DELETE | `/api/v1/jogos/{jogoId}/sair-como-jogador` | — | MESTRE do jogo (via `@authz`) |

---

## Testes obrigatorios

- [ ] MESTRE usa `POST /entrar-como-jogador` → JP(JOGADOR) criado, status=APROVADO
- [ ] MESTRE usa `POST /entrar-como-jogador` duas vezes → idempotente, retorna JP existente
- [ ] MESTRE usa `DELETE /sair-como-jogador` → JP(JOGADOR) removido, JP(MESTRE) intocado
- [ ] `DELETE /sair-como-jogador` quando sem JP(JOGADOR) → 204 sem erro
- [ ] JOGADOR comum tenta `POST /entrar-como-jogador` → 403
- [ ] `GET /auth/eu` apos dual role ativo → `roles: ["JOGADOR", "MESTRE"]` para o jogo
