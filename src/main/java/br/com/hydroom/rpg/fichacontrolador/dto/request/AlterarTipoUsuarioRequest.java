package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record AlterarTipoUsuarioRequest(
        @NotNull(message = "Novo tipo de usuário é obrigatório")
        TipoUsuario novoTipo,

        @Pattern(regexp = "MESTRE|JOGADOR", message = "Role deve ser MESTRE ou JOGADOR")
        String novaRole
) {}
