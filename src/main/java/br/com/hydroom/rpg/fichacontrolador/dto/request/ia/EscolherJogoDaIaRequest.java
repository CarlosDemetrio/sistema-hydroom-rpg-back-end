package br.com.hydroom.rpg.fichacontrolador.dto.request.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EscolherJogoDaIaRequest(
        @NotBlank(message = "Falta o pedido de autorização.") String state,
        @NotNull(message = "Escolha o jogo.") Long jogoId,
        @NotNull(message = "Escolha se a IA só lê ou também propõe.") NivelConexaoIa nivel) {
}
