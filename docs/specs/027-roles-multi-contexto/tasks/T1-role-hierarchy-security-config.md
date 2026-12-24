# S027-T1 — RoleHierarchy + MethodSecurityExpressionHandler no SecurityConfig

**Area:** Backend
**Prioridade:** P0
**Depende de:** —
**Desbloqueia:** T3, T5, T6 (qualquer endpoint que usa `@PreAuthorize("hasRole('ADMIN')")`)
**Estimativa:** Pequena (< 2h)

---

## Objetivo

Registrar `RoleHierarchy(ADMIN > MESTRE > JOGADOR)` e o `MethodSecurityExpressionHandler` estatico no `SecurityConfig`. Isso faz os 224 `@PreAuthorize` existentes reconhecerem ADMIN automaticamente — sem tocar nenhum controller.

Este e o gate tecnico que desbloqueia toda a spec: sem `RoleHierarchy`, um usuario com `ROLE_ADMIN` receberia 403 em qualquer rota que exige `hasRole('MESTRE')`.

---

## Criterios de Aceite

- [ ] `RoleHierarchyImpl.fromHierarchy("ROLE_ADMIN > ROLE_MESTRE\nROLE_MESTRE > ROLE_JOGADOR")` declarado como `@Bean`
- [ ] `DefaultMethodSecurityExpressionHandler` com `.setRoleHierarchy(roleHierarchy)` declarado como `@Bean static`
- [ ] `@EnableMethodSecurity` explicitamente presente na classe (nao depender do default do Spring Boot)
- [ ] `SecurityRoleHierarchyIntegrationTest` com 3 cenarios passando (ver secao Testes)
- [ ] Os 796 testes existentes continuam passando sem nenhuma alteracao nos testes existentes

---

## Detalhes Tecnicos

**Arquivo a modificar:** `src/main/java/br/com/hydroom/rpg/fichacontrolador/config/SecurityConfig.java`

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity  // ADICIONAR — necessario para instalar expressionHandler customizado
@RequiredArgsConstructor
public class SecurityConfig {

    // ... campos existentes mantidos ...

    // ADICIONAR — bean de hierarquia
    @Bean
    RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.fromHierarchy("""
            ROLE_ADMIN > ROLE_MESTRE
            ROLE_MESTRE > ROLE_JOGADOR
        """);
    }

    // ADICIONAR — expressionHandler STATIC (obrigatorio Spring Security 6+)
    // static garante inicializacao antes dos advisors de @PreAuthorize
    @Bean
    static MethodSecurityExpressionHandler methodSecurityExpressionHandler(
            RoleHierarchy roleHierarchy) {
        DefaultMethodSecurityExpressionHandler handler =
            new DefaultMethodSecurityExpressionHandler();
        handler.setRoleHierarchy(roleHierarchy);
        return handler;
    }

    // filterChain() existente: sem alteracao
}
```

**Imports necessarios:**
```java
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.access.expression.method.DefaultMethodSecurityExpressionHandler;
import org.springframework.security.access.expression.method.MethodSecurityExpressionHandler;
```

**Armadilha critica:** o `MethodSecurityExpressionHandler` DEVE ser `static`. Sem `static`, o Spring cria o bean fora do ciclo correto de advisors e a hierarquia nao e aplicada aos `@PreAuthorize`. Isso e documentado na referencia oficial do Spring Security 6.2+.

---

## Endpoints envolvidos

Nenhum endpoint novo. Efeito transversal nos 224 `@PreAuthorize` existentes.

---

## Testes obrigatorios

**Arquivo novo:** `src/test/java/.../config/SecurityRoleHierarchyIntegrationTest.java`

```java
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityRoleHierarchyIntegrationTest {

    @Autowired MockMvc mockMvc;

    @Test
    @DisplayName("ADMIN acessa rota restrita a MESTRE — deve retornar 2xx, nao 403")
    @WithMockUser(roles = "ADMIN")
    void adminAcessaRotaDeMestre() throws Exception {
        // Qualquer rota com @PreAuthorize("hasRole('MESTRE')")
        // Usar rota de atributos (simples, sem body complexo)
        mockMvc.perform(get("/api/v1/jogos"))
            .andExpect(status().isOk());  // nao 403
    }

    @Test
    @DisplayName("MESTRE acessa rota de JOGADOR — deve retornar 2xx, nao 403")
    @WithMockUser(roles = "MESTRE")
    void mestreAcessaRotaDeJogador() throws Exception {
        mockMvc.perform(get("/api/v1/jogos"))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("JOGADOR nao acessa rota restrita a MESTRE — deve retornar 403")
    @WithMockUser(roles = "JOGADOR")
    void jogadorNaoAcessaRotaDeMestre() throws Exception {
        // Rota com @PreAuthorize("hasRole('MESTRE')") — POST em configuracao
        // Usar endpoint de criacao de jogo ou qualquer POST de config
        mockMvc.perform(post("/api/v1/jogos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Teste\",\"descricao\":\"desc\"}"))
            .andExpect(status().isForbidden());
    }
}
```

**Nota sobre dados:** o teste de ADMIN/MESTRE com GET /jogos pode retornar 200 (lista vazia) — isso e correto. O teste valida apenas que nao e 403.
