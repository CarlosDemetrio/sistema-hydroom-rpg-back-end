# S027-T7 — AdminSeedRunner (seed do primeiro ADMIN via properties)

**Area:** Backend
**Prioridade:** P0
**Depende de:** T2
**Desbloqueia:** —
**Estimativa:** Pequena (< 2h)

---

## Objetivo

Criar um `CommandLineRunner` idempotente que promove usuarios a ADMIN na inicializacao da aplicacao, com base em emails configurados via `application.properties`. Isso garante que o primeiro ADMIN seja provisionado sem acesso direto ao banco.

**Decisao PO (RN-05):** seed do primeiro ADMIN e via email em properties. Nao ha outro caminho para criar o primeiro ADMIN.

---

## Criterios de Aceite

- [ ] `AdminSeedRunner` implementa `ApplicationRunner` (nao `CommandLineRunner` — `ApplicationRunner` e o padrao Spring Boot 4)
- [ ] Property `app.admin.seed-emails` aceita lista de emails separados por virgula
- [ ] Se o email existir no banco: atribui `tipoUsuario = ADMIN` e `role = "MESTRE"` se ainda nao for ADMIN (idempotente)
- [ ] Se o email NAO existir no banco: nao faz nada (usuario precisa fazer o primeiro login OAuth2 antes)
- [ ] Se `app.admin.seed-emails` estiver vazio ou nao configurado: runner e no-op (sem erro)
- [ ] Runner e idempotente: executar multiplas vezes nao gera inconsistencias
- [ ] Log informativo em cada promocao
- [ ] `ddl-auto=update` em producao: runner roda APOS a aplicacao inicializar (nao depende de migration)

---

## Detalhes Tecnicos

**Arquivo novo:** `src/main/java/br/com/hydroom/rpg/fichacontrolador/config/AdminSeedRunner.java`

```java
package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;

/**
 * Seed idempotente do primeiro ADMIN.
 *
 * Configuracao (application.properties ou Secret no GCP):
 *   app.admin.seed-emails=admin@exemplo.com,outro@exemplo.com
 *
 * Comportamento:
 * - Somente atualiza usuarios existentes no banco (precisa ter feito login OAuth2 antes).
 * - Se o email nao existe, ignorado silenciosamente.
 * - Idempotente: executar varias vezes nao duplica nem gera erro.
 *
 * Nao roda no perfil "test" para nao interferir nos testes de integracao.
 */
@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class AdminSeedRunner implements ApplicationRunner {

    @Value("${app.admin.seed-emails:}")
    private String seedEmails;

    private final UsuarioRepository usuarioRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (seedEmails == null || seedEmails.isBlank()) {
            log.debug("AdminSeedRunner: app.admin.seed-emails nao configurado — nenhuma promocao realizada");
            return;
        }

        Arrays.stream(seedEmails.split(","))
            .map(String::trim)
            .filter(email -> !email.isBlank())
            .forEach(email -> {
                usuarioRepository.findByEmail(email).ifPresentOrElse(
                    usuario -> {
                        if (usuario.getTipoUsuario() != TipoUsuario.ADMIN) {
                            usuario.setTipoUsuario(TipoUsuario.ADMIN);
                            // Sincronizar role legada: ADMIN implica MESTRE
                            if (!"MESTRE".equals(usuario.getRole())) {
                                usuario.setRole("MESTRE");
                            }
                            usuarioRepository.save(usuario);
                            log.info("AdminSeedRunner: {} promovido para ADMIN", email);
                        } else {
                            log.debug("AdminSeedRunner: {} ja e ADMIN — sem alteracao", email);
                        }
                    },
                    () -> log.warn(
                        "AdminSeedRunner: email {} nao encontrado no banco. " +
                        "O usuario precisa fazer login OAuth2 primeiro.", email)
                );
            });
    }
}
```

**Configuracao de properties:**

```properties
# application.properties (adicionar)
# Emails separados por virgula. Promovidos a ADMIN na inicializacao.
# Em producao, configurar via Secret Manager no GCP Cloud Run.
app.admin.seed-emails=

# application-local.properties (exemplo para dev)
# app.admin.seed-emails=seuemail@gmail.com
```

**Nota GCP:** em producao (Cloud Run), configurar como variavel de ambiente ou Secret:
```
APP_ADMIN_SEED_EMAILS=seuemail@gmail.com
```
O Spring Boot converte `APP_ADMIN_SEED_EMAILS` → `app.admin.seed-emails` automaticamente.

---

## Endpoints envolvidos

Nenhum. Runner interno, sem endpoint.

---

## Testes obrigatorios

- [ ] Teste de integracao: usuario existente com `tipoUsuario=null` → apos seed → `tipoUsuario=ADMIN`
- [ ] Teste: email inexistente no banco → sem erro, sem usuario criado
- [ ] Teste: `seedEmails` vazio → sem alteracao no banco
- [ ] Teste: runner rodado duas vezes com mesmo email → idempotente (segundo run nao altera nada, nao lanca excecao)

**Nota:** usar `@ActiveProfiles("test")` nos testes — o runner tem `@Profile("!test")` e NAO roda automaticamente. Para testar, instanciar o runner diretamente ou remover o `@Profile` no perfil de teste.
