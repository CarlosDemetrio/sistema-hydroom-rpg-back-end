package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record AlterarStatusUsuarioRequest(
        @NotNull(message = "Status é obrigatório")
        UsuarioStatus status,

        /** Só na aprovação (PENDENTE para ATIVO); sem ele o papel fica como está */
        @Pattern(regexp = "MESTRE|JOGADOR", message = "O papel deve ser Mestre ou Jogador")
        String novaRole
) {}
