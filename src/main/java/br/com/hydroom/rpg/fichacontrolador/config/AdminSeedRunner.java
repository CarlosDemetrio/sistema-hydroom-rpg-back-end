package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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

    private final UsuarioRepository usuarioRepository;
    private final AdminSeeds adminSeeds;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminSeeds.emails().isEmpty()) {
            log.debug("AdminSeedRunner: app.admin.seed-emails nao configurado");
            return;
        }

        adminSeeds.emails().forEach(email -> {
            var contas = usuarioRepository.findAllByEmailIgnoreCase(email);
            if (contas.isEmpty()) {
                log.warn("AdminSeedRunner: e-mail configurado ainda sem conta; nasce ADMIN no primeiro login.");
            }
            contas.forEach(this::promover);
        });
    }

    private void promover(Usuario usuario) {
        if (Boolean.FALSE.equals(usuario.getEmailVerificado())) {
            log.warn("AdminSeedRunner: usuario ID {} com e-mail nao verificado; nao promovido", usuario.getId());
            return;
        }
        if (usuario.getTipoUsuario() == TipoUsuario.ADMIN && usuario.getStatus() == UsuarioStatus.ATIVO) {
            return;
        }
        usuario.tornarAdminAtivo();
        usuarioRepository.save(usuario);
        log.info("AdminSeedRunner: usuario ID {} promovido para ADMIN ativo", usuario.getId());
    }
}
