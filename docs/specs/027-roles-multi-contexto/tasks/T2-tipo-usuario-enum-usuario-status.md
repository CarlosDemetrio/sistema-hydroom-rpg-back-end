# S027-T2 — TipoUsuario enum + UsuarioStatus enum + campos em Usuario.java

**Area:** Backend
**Prioridade:** P0
**Depende de:** —
**Desbloqueia:** T3, T4, T5, T6, T7
**Estimativa:** Pequena (< 2h)

---

## Objetivo

Adicionar dois novos enums (`TipoUsuario` e `UsuarioStatus`) e dois novos campos na entidade `Usuario`:

- `tipoUsuario` — identifica se o usuario e administrador de plataforma (ADMIN) ou usuario comum (USUARIO)
- `status` — controla banimento: ATIVO (padrao) ou BANIDO

O campo `role` String existente e **mantido** nesta fase para compatibilidade com `CustomOAuth2UserService` e os 796 testes. Sera deprecado em fase futura.

**Estado atual do `Usuario.java`:** `role` e String com `@Builder.Default = "JOGADOR"`.

---

## Criterios de Aceite

- [ ] Enum `TipoUsuario { USUARIO, ADMIN }` criado em `model/enums/`
- [ ] Enum `UsuarioStatus { ATIVO, BANIDO }` criado em `model/enums/`
- [ ] Campo `tipoUsuario` em `Usuario.java`: `@Enumerated(EnumType.STRING)`, nullable, length=20
- [ ] Campo `status` em `Usuario.java`: `@Enumerated(EnumType.STRING)`, nullable=false, default=ATIVO
- [ ] `ddl-auto=update` cria as colunas sem perda de dados (colunas novas, sem remover nada)
- [ ] Testes existentes (796) continuam passando sem alteracao
- [ ] Nenhuma `@NotNull` nos campos novos — `tipoUsuario` pode ser null para usuarios legados

---

## Detalhes Tecnicos

**Arquivo novo:** `src/main/java/br/com/hydroom/rpg/fichacontrolador/model/enums/TipoUsuario.java`

```java
package br.com.hydroom.rpg.fichacontrolador.model.enums;

/**
 * Define se o usuario e um administrador de plataforma.
 * ADMIN tem hierarquia superior a MESTRE e JOGADOR via RoleHierarchy.
 * USUARIO = usuario comum (MESTRE ou JOGADOR em jogos especificos via JogoParticipante).
 *
 * Nota: null e valido para usuarios existentes antes desta spec.
 * CustomOAuth2UserService atribui USUARIO a novos usuarios automaticamente (Spec 027 T3).
 */
public enum TipoUsuario {
    USUARIO,
    ADMIN
}
```

**Arquivo novo:** `src/main/java/br/com/hydroom/rpg/fichacontrolador/model/enums/UsuarioStatus.java`

```java
package br.com.hydroom.rpg.fichacontrolador.model.enums;

/**
 * Status do usuario no sistema.
 * BANIDO: usuario nao consegue autenticar nem acessar nenhum recurso.
 * Banimento e reversivel pelo ADMIN via PUT /admin/usuarios/{id}/status.
 */
public enum UsuarioStatus {
    ATIVO,
    BANIDO
}
```

**Arquivo a modificar:** `src/main/java/br/com/hydroom/rpg/fichacontrolador/model/Usuario.java`

Adicionar APENAS os novos campos ao final da classe, antes do fechamento `}`:

```java
// ADICIONAR — campo para identificar ADMIN de plataforma
// null = usuario existente antes da Spec 027 (tratado como USUARIO)
@Enumerated(EnumType.STRING)
@Column(name = "tipo_usuario", nullable = true, length = 20)
private TipoUsuario tipoUsuario;

// ADICIONAR — status de banimento
// ATIVO por padrao; BANIDO impede acesso ao sistema
@Builder.Default
@Enumerated(EnumType.STRING)
@Column(nullable = false, length = 20)
private UsuarioStatus status = UsuarioStatus.ATIVO;
```

**Imports a adicionar em Usuario.java:**
```java
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
```

**Schema esperado apos update:**
```sql
-- Colunas adicionadas automaticamente por ddl-auto=update:
ALTER TABLE usuarios ADD COLUMN tipo_usuario VARCHAR(20);
ALTER TABLE usuarios ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ATIVO';
```

**Compatibilidade:** usuarios existentes terao `tipo_usuario = NULL` e `status = 'ATIVO'`. Isso e valido: `CustomOAuth2UserService` (T3) resolve `null` como `USUARIO` (sem ROLE_ADMIN).

---

## Endpoints envolvidos

Nenhum endpoint novo. Alteracao de modelo de dados apenas.

---

## Testes obrigatorios

- [ ] Verificar que os 796 testes continuam passando apos a adicao dos campos
- [ ] Teste unitario simples: `Usuario.builder().build()` deve ter `status = ATIVO` e `tipoUsuario = null`

```java
@Test
@DisplayName("Usuario novo deve ter status ATIVO e tipoUsuario null por padrao")
void usuarioPadraoDeveTerStatusAtivoETipoNull() {
    Usuario u = Usuario.builder()
        .email("test@test.com").nome("Test")
        .provider("GOOGLE").providerId("123")
        .build();

    assertThat(u.getStatus()).isEqualTo(UsuarioStatus.ATIVO);
    assertThat(u.getTipoUsuario()).isNull();
}
```
