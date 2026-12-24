package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;

import java.time.LocalDateTime;

public record UsuarioAdminResponse(
        Long id,
        String nome,
        String email,
        String imagemUrl,
        TipoUsuario tipoUsuario,
        String role,
        UsuarioStatus status,
        LocalDateTime criadoEm
) {}
