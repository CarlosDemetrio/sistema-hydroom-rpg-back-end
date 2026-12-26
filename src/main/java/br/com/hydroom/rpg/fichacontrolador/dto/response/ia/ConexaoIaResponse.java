package br.com.hydroom.rpg.fichacontrolador.dto.response.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoConexaoIa;

import java.time.LocalDateTime;

/** Uma IA conectada. Da chave, só os quatro últimos caracteres. */
public record ConexaoIaResponse(
        Long id,
        String nome,
        Long jogoId,
        String jogoNome,
        NivelConexaoIa nivel,
        TipoConexaoIa tipo,
        String final4,
        LocalDateTime expiraEm,
        LocalDateTime ultimoUso,
        LocalDateTime dataCriacao
) {
}
