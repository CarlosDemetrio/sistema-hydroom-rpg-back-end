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
 * Configuração: app.admin.seed-emails=email1@ex.com,email2@ex.com
 * Não roda no perfil "test".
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
            log.debug("AdminSeedRunner: app.admin.seed-emails nao configurado");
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
                            if (!"MESTRE".equals(usuario.getRole())) {
                                usuario.setRole("MESTRE");
                            }
                            usuarioRepository.save(usuario);
                            log.info("AdminSeedRunner: {} promovido para ADMIN", email);
                        } else {
                            log.debug("AdminSeedRunner: {} ja e ADMIN — sem alteracao", email);
                        }
                    },
                    () -> log.warn("AdminSeedRunner: {} nao encontrado. Precisa fazer login OAuth2 primeiro.", email)
                );
            });
    }
}
