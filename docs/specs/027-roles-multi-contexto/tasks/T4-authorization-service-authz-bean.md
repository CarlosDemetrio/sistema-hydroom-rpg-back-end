# S027-T4 — AuthorizationService (@authz bean) + novos repository methods

**Area:** Backend
**Prioridade:** P0
**Depende de:** T2
**Desbloqueia:** T5, T6, T8
**Estimativa:** Media (2-4h)

---

## Objetivo

Criar o bean `AuthorizationService` com nome de bean `authz`, disponivel para uso em `@PreAuthorize("@authz.isMestreNoJogo(#jogoId)")` em qualquer controller futuro. O bean centraliza a logica de autorizacao contextual (por jogo) e inclui bypass automatico para ADMIN.

Adicionalmente, adicionar os metodos de repository necessarios para suportar as consultas do bean.

**Esta task NAO migra os controllers existentes.** Apenas cria a infraestrutura. Migracao e opcional (Fases 4-5, fora do escopo MVP).

---

## Criterios de Aceite

- [ ] Bean `@Component("authz")` com `@Transactional(readOnly = true)` criado
- [ ] `isAdmin()` retorna `true` se usuario tem `ROLE_ADMIN` nas authorities
- [ ] `isMestreNoJogo(jogoId)` retorna `true` para ADMIN (bypass) e para usuarios com JP(MESTRE,APROVADO) no jogo
- [ ] `isParticipanteNoJogo(jogoId)` retorna `true` para ADMIN (bypass) e para usuarios com qualquer JP(status=APROVADO) no jogo
- [ ] `isMestreDaFicha(fichaId)` usa `findJogoIdById` no FichaRepository para resolver jogoId
- [ ] `isDonoDaFicha(fichaId)` retorna `true` para ADMIN (bypass) e para dono da ficha
- [ ] Novo metodo `JogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus()` adicionado
- [ ] Novo metodo `FichaRepository.findJogoIdById()` adicionado
- [ ] Novo metodo `FichaRepository.existsByIdAndJogadorId()` adicionado
- [ ] Testes unitarios cobrem: ADMIN bypass, MESTRE no jogo certo, MESTRE em outro jogo (sem acesso), nao autenticado

---

## Detalhes Tecnicos

**Arquivo novo:** `src/main/java/br/com/hydroom/rpg/fichacontrolador/service/AuthorizationService.java`

```java
package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bean de autorizacao contextual. Uso via SpEL:
 *   @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
 *   @PreAuthorize("@authz.isDonoDaFicha(#fichaId)")
 *
 * ADMIN tem bypass total em todos os metodos de jogo/ficha.
 */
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
        if (isAdmin()) return true;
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
            .map(this::isMestreNoJogo)
            .orElse(false);
    }

    public boolean isDonoDaFicha(Long fichaId) {
        if (isAdmin()) return true;
        Long userId = currentUserId();
        if (userId == null || fichaId == null) return false;
        return fichaRepository.existsByIdAndJogadorId(fichaId, userId);
    }

    public boolean isAutenticado() {
        return currentUserId() != null;
    }

    // ============================================================
    // Metodos privados
    // ============================================================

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
        String email = switch (principal) {
            case OAuth2User u -> u.getAttribute("email");
            case String s -> s;
            default -> null;
        };
        return email == null ? null
            : usuarioRepository.findByEmail(email).map(u -> u.getId()).orElse(null);
    }
}
```

**Arquivo a modificar:** `repository/JogoParticipanteRepository.java`

Adicionar o metodo com role + status (existsByJogoIdAndUsuarioIdAndRole JA existe, falta o com status):

```java
// ADICIONAR — usado por AuthorizationService.isMestreNoJogo()
boolean existsByJogoIdAndUsuarioIdAndRoleAndStatus(
    @Param("jogoId") Long jogoId,
    @Param("usuarioId") Long usuarioId,
    @Param("role") RoleJogo role,
    @Param("status") StatusParticipante status);
```

**Arquivo a modificar:** `repository/FichaRepository.java`

```java
// ADICIONAR — resolve jogoId a partir de fichaId (para isMestreDaFicha)
@Query("SELECT f.jogo.id FROM Ficha f WHERE f.id = :fichaId AND f.deletedAt IS NULL")
Optional<Long> findJogoIdById(@Param("fichaId") Long fichaId);

// ADICIONAR — verifica se ficha pertence ao jogador
boolean existsByIdAndJogadorId(Long fichaId, Long jogadorId);
```

---

## Endpoints envolvidos

Nenhum endpoint novo. Infraestrutura de autorizacao apenas.

---

## Testes obrigatorios

**Arquivo novo:** `test/.../service/AuthorizationServiceTest.java` (teste unitario com Mockito)

- [ ] `isAdmin()` com `ROLE_ADMIN` na authority → `true`
- [ ] `isAdmin()` com `ROLE_MESTRE` na authority → `false`
- [ ] `isMestreNoJogo(jogoId)` com ADMIN → `true` sem consultar repository
- [ ] `isMestreNoJogo(jogoId)` com MESTRE no jogo correto (repo retorna true) → `true`
- [ ] `isMestreNoJogo(jogoId)` com MESTRE em outro jogo (repo retorna false) → `false`
- [ ] `isMestreNoJogo(null)` → `false` (nao lanca NullPointerException)
- [ ] `isDonoDaFicha(fichaId)` com ADMIN → `true` sem consultar repository
- [ ] `isDonoDaFicha(fichaId)` com jogador dono (repo true) → `true`
- [ ] `isDonoDaFicha(fichaId)` com jogador nao dono (repo false) → `false`
- [ ] Nao autenticado (auth == null) → `false` em todos os metodos
