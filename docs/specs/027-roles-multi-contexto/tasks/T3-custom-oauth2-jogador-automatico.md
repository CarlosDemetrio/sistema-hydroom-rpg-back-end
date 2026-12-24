# S027-T3 — CustomOAuth2UserService: JOGADOR automático + bypass ADMIN via tipoUsuario

**Area:** Backend
**Prioridade:** P0
**Depende de:** T2
**Desbloqueia:** T6 (GET /auth/eu pode retornar tipoUsuario corretamente)
**Estimativa:** Pequena (< 2h)

---

## Objetivo

Atualizar o `CustomOAuth2UserService` para:

1. **Novos usuarios:** atribuir `role = "JOGADOR"` automaticamente (ja e o padrao atual via `@Builder.Default`, mas o fluxo precisa ser explicito e garantido)
2. **Usuarios ADMIN (via tipoUsuario):** emitir `ROLE_ADMIN` nas authorities em vez de `ROLE_MESTRE`/`ROLE_JOGADOR`
3. **Usuarios BANIDOS:** lancar `OAuth2AuthenticationException` para impedir o login

**Decisao PO (RN-01):** nao existe mais `role=null` nem onboarding. Usuario novo entra direto como JOGADOR.

**Nota critica sobre o codigo atual:** `CustomOAuth2UserService.criarNovoUsuario()` usa `Usuario.builder()` que ja tem `@Builder.Default role = "JOGADOR"`. O comportamento atual JA esta correto para novos usuarios. Esta task e para:
- Adicionar o bypass ADMIN (novo comportamento)
- Adicionar verificacao de BANIDO (novo comportamento)
- Tornar o fluxo explicito e testado (clareza)

---

## Criterios de Aceite

- [ ] Usuario com `tipoUsuario = ADMIN` recebe authority `ROLE_ADMIN` (em vez de `ROLE_MESTRE` ou `ROLE_JOGADOR`)
- [ ] Usuario com `status = BANIDO` nao consegue logar — `OAuth2AuthenticationException` lancada
- [ ] Usuario com `tipoUsuario = null` ou `tipoUsuario = USUARIO`: usa `role` legado (`MESTRE` ou `JOGADOR`)
- [ ] Usuario novo (sem role no banco): atribuido `role = "JOGADOR"` automaticamente, `tipoUsuario = USUARIO`
- [ ] Testes de integracao cobrem os 3 cenarios (ADMIN, BANIDO, novo usuario)

---

## Detalhes Tecnicos

**Arquivo a modificar:** `src/main/java/br/com/hydroom/rpg/fichacontrolador/service/CustomOAuth2UserService.java`

**Metodo `loadUser()` — secao de authorities:**

```java
// Substituir o bloco de "Criar authorities" existente por:

// Verificar banimento antes de tudo
if (UsuarioStatus.BANIDO.equals(usuario.getStatus())) {
    log.warn("Login bloqueado — usuario banido: {}", email);
    throw new OAuth2AuthenticationException(
        new OAuth2Error("user_banned"),
        "Seu acesso foi suspenso. Entre em contato com o administrador.");
}

// Resolver role para authorities
String roleGlobal = resolveRoleGlobal(usuario);

Set<GrantedAuthority> authorities = new HashSet<>(oauth2User.getAuthorities());
authorities.add(new SimpleGrantedAuthority("ROLE_" + roleGlobal));

log.info("Authorities configuradas para {}: ROLE_{}", email, roleGlobal);
```

**Metodo novo `resolveRoleGlobal(Usuario usuario)`:**

```java
/**
 * Resolve qual ROLE_* o usuario deve receber nas authorities do Spring Security.
 *
 * Prioridade:
 * 1. ADMIN de plataforma (tipoUsuario == ADMIN) → ROLE_ADMIN
 * 2. Campo legado usuario.role → ROLE_MESTRE ou ROLE_JOGADOR
 * 3. Fallback: ROLE_JOGADOR (nunca null)
 */
private String resolveRoleGlobal(Usuario usuario) {
    if (TipoUsuario.ADMIN.equals(usuario.getTipoUsuario())) {
        return "ADMIN";
    }
    String roleLegado = usuario.getRole();
    if (roleLegado != null && !roleLegado.isBlank()) {
        return roleLegado;  // "MESTRE" ou "JOGADOR"
    }
    // Nunca deveria chegar aqui apos T3 — novo usuario ja tem role="JOGADOR"
    // mas protege contra dados inconsistentes de migracao
    log.warn("Usuario sem role definida, aplicando JOGADOR como fallback: {}", usuario.getEmail());
    return "JOGADOR";
}
```

**Metodo `criarNovoUsuario()` — ajustar para setar `tipoUsuario = USUARIO` explicitamente:**

```java
private Usuario criarNovoUsuario(String provider, String providerId,
                                  String email, String nome, String imagemUrl) {
    Usuario usuario = Usuario.builder()
        .provider(provider)
        .providerId(providerId)
        .email(email)
        .nome(nome)
        .imagemUrl(imagemUrl)
        .role("JOGADOR")            // explicito — padrao para novos usuarios
        .tipoUsuario(TipoUsuario.USUARIO)  // ADICIONAR — explicito, nao null
        .status(UsuarioStatus.ATIVO)       // ADICIONAR — padrao explicito
        .build();
    return usuarioRepository.save(usuario);
}
```

---

## Endpoints envolvidos

Nenhum endpoint novo. Alteracao interna do fluxo OAuth2.

---

## Testes obrigatorios

Criar ou adaptar testes em `CustomOAuth2UserServiceTest` (pode ser teste unitario com mocks):

- [ ] **Cenario ADMIN:** usuario com `tipoUsuario = ADMIN` → authority contem `ROLE_ADMIN`, nao contem `ROLE_MESTRE` nem `ROLE_JOGADOR`
- [ ] **Cenario BANIDO:** usuario com `status = BANIDO` → `OAuth2AuthenticationException` lancada
- [ ] **Cenario USUARIO comum:** usuario com `tipoUsuario = USUARIO, role = "MESTRE"` → authority `ROLE_MESTRE`
- [ ] **Cenario novo usuario:** `criarNovoUsuario()` → `role = "JOGADOR"`, `tipoUsuario = USUARIO`, `status = ATIVO`
- [ ] **Cenario null tipoUsuario:** usuario legado com `tipoUsuario = null, role = "MESTRE"` → authority `ROLE_MESTRE` (compatibilidade retroativa)
