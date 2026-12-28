package br.com.hydroom.rpg.fichacontrolador.dto.response.mesa;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/** Só o total: sem dados, bônus, título nem ficha. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record JogadaSoTotalResponse(String id, String quem, int total, LocalDateTime em, boolean soTotal,
                                    boolean anulada, String motivo) implements JogadaResponse {
}
