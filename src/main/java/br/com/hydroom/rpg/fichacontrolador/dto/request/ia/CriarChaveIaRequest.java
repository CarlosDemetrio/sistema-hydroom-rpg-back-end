package br.com.hydroom.rpg.fichacontrolador.dto.request.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.ConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** {@code dias}: 30, 90 (padrão) ou 180. */
public record CriarChaveIaRequest(
        @NotBlank(message = "Dê um nome à conexão")
        @Size(max = ConexaoIa.NOME_MAX, message = "O nome tem no máximo 60 caracteres")
        String nome,
        @NotNull(message = "Escolha se a IA só lê ou também propõe")
        NivelConexaoIa nivel,
        Integer dias
) {
    public CriarChaveIaRequest {
        dias = dias == null ? 90 : dias;
    }
}
