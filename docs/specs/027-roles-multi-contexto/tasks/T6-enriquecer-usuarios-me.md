# S027-T6 — Enriquecer GET /api/v1/usuarios/me com tipoUsuario + status + jogos

**Area:** Backend
**Prioridade:** P0
**Depende de:** T2, T4
**Desbloqueia:** T9-FE (ContextService consome /usuarios/me enriquecido), T11-FE (guards verificam tipoUsuario)
**Estimativa:** Media (2-4h)

---

## Decisao PO (PA-027-03)

> "Nao faz sentido. Podemos usar a atual, nao vejo sentido em criar outra."

**NAO criar `/auth/eu`.** Em vez disso, enriquecer o endpoint existente `GET /api/v1/usuarios/me` para retornar `tipoUsuario`, `status` e a lista de `jogos` com roles por jogo. O frontend (T9) consome `/api/v1/usuarios/me` — sem quebrar compatibilidade com componentes existentes.

---

## Objetivo

Atualizar `UsuarioResponse` e `GET /api/v1/usuarios/me` para incluir:
- `tipoUsuario` (ADMIN | USUARIO | null para legados)
- `status` (ATIVO | BANIDO)
- `jogos` — lista de jogos em que o usuario participa com as roles por jogo

Isso transforma `/usuarios/me` na **fonte unica de verdade** para o `ContextService` do frontend, sem criar um novo endpoint.

---

## Criterios de Aceite

- [ ] `UsuarioResponse` ganha campos: `tipoUsuario`, `status`, `jogos: List<JogoContextoResponse>`
- [ ] `JogoContextoResponse` record criado com: `jogoId`, `jogoNome`, `roles: List<RoleJogo>`, `statusParticipacao`
- [ ] `GET /api/v1/usuarios/me` retorna os novos campos sem quebrar campos existentes
- [ ] Usuario com dual role (MESTRE + JOGADOR no mesmo jogo via T8) aparece com `roles: ["MESTRE", "JOGADOR"]` para esse jogo
- [ ] Usuario BANIDO que tiver sessao ativa: retorna 200 com `status: BANIDO` (frontend trata)
- [ ] Usuario sem participacao em jogos: `jogos: []`
- [ ] ADMIN sem participacao em jogos: `tipoUsuario: "ADMIN"`, `jogos: []`
- [ ] Todos os 796+ testes existentes continuam passando (campos novos sao adicionados, nao removidos)
- [ ] `PUT /api/v1/usuarios/me` (atualizar nome) NAO e afetado — sem alteracao no UsuarioController.atualizarMe()

---

## Detalhes Tecnicos

**Arquivo a modificar:** `src/main/java/br/com/hydroom/rpg/fichacontrolador/dto/response/UsuarioResponse.java`

Adicionar novos campos (nao remover nenhum existente — compatibilidade):

```java
// ADICIONAR — campos novos (nullable para compatibilidade)
private TipoUsuario tipoUsuario;         // ADMIN | USUARIO | null (legados)
private UsuarioStatus status;            // ATIVO | BANIDO
private List<JogoContextoResponse> jogos; // lista de jogos com roles

// Imports a adicionar:
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import java.util.List;
```

**Arquivo novo:** `src/main/java/br/com/hydroom/rpg/fichacontrolador/dto/response/JogoContextoResponse.java`

```java
package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;

import java.util.List;

/**
 * Contexto de participacao do usuario em um jogo, incluindo todas as roles ativas.
 * Suporta dual role (MESTRE + JOGADOR no mesmo jogo via Spec 027-T8).
 */
public record JogoContextoResponse(
    Long jogoId,
    String jogoNome,
    List<RoleJogo> roles,                       // ["MESTRE"] ou ["JOGADOR"] ou ["MESTRE","JOGADOR"]
    StatusParticipante statusParticipacao        // APROVADO | PENDENTE | BANIDO | REMOVIDO
) {}
```

**Arquivo a modificar:** `src/main/java/br/com/hydroom/rpg/fichacontrolador/mapper/UsuarioMapper.java`

Adicionar metodo de montagem dos jogos no mapper ou via service. Preferir service para manter mapper simples:

**Arquivo a modificar:** `src/main/java/br/com/hydroom/rpg/fichacontrolador/service/UsuarioService.java`

O metodo `buscarAtual()` existente retorna `Usuario`. Sobrescrever ou criar metodo `buscarAtualComContexto()` que retorna `UsuarioResponse` ja preenchido com jogos:

```java
// ADICIONAR em UsuarioService.java

private final JogoParticipanteRepository participanteRepository;

@Transactional(readOnly = true)
public UsuarioResponse buscarAtualComContexto() {
    Usuario usuario = buscarAtual();

    // Agrupar participacoes por jogoId (suporta dual role)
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

    return UsuarioResponse.builder()
        .id(usuario.getId())
        .email(usuario.getEmail())
        .nome(usuario.getNome())
        .imagemUrl(usuario.getImagemUrl())
        .fotoPerfil(usuario.getImagemUrl())
        .provider(usuario.getProvider())
        .ativo(!UsuarioStatus.BANIDO.equals(usuario.getStatus()))
        .role(usuario.getRole())
        .dataCriacao(usuario.getCreatedAt())
        .dataUltimaAtualizacao(usuario.getUpdatedAt())
        // NOVOS campos
        .tipoUsuario(usuario.getTipoUsuario())
        .status(usuario.getStatus())
        .jogos(jogos)
        .build();
}
```

**Arquivo a modificar:** `src/main/java/br/com/hydroom/rpg/fichacontrolador/controller/UsuarioController.java`

Alterar `getMe()` para usar o novo metodo com contexto:

```java
@GetMapping("/me")
@PreAuthorize("isAuthenticated()")
public ResponseEntity<UsuarioResponse> getMe() {
    var response = usuarioService.buscarAtualComContexto();  // ALTERAR
    return ResponseEntity.ok(response);
}
```

**Nota sobre findByUsuarioIdNotDeleted:** metodo JA EXISTE em `JogoParticipanteRepository`. Confirmar assinatura antes de usar.

---

## Endpoints afetados

| Metodo | Path | Antes | Depois |
|--------|------|-------|--------|
| GET | `/api/v1/usuarios/me` | id, nome, email, role... | + tipoUsuario, status, jogos |
| PUT | `/api/v1/usuarios/me` | sem alteracao | sem alteracao |

**Nenhum endpoint novo criado.**

---

## Testes obrigatorios

Adicionar ou adaptar testes existentes em `UsuarioControllerIntegrationTest` (ou criar):

- [ ] ADMIN sem jogos → `tipoUsuario: ADMIN`, `jogos: []`
- [ ] MESTRE com 2 jogos → `jogos` tem 2 entradas com `roles: ["MESTRE"]` cada
- [ ] Usuario com dual role no mesmo jogo → `roles: ["JOGADOR", "MESTRE"]` nesse jogo
- [ ] Usuario BANIDO (sessao ativa) → 200 com `status: BANIDO`
- [ ] Usuario sem jogos → `jogos: []`
- [ ] Campos existentes continuam presentes (id, nome, email, role, etc.) — sem regressao
