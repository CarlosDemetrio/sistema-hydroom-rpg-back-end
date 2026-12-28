package br.com.hydroom.rpg.fichacontrolador.dto.response.mesa;

import br.com.hydroom.rpg.fichacontrolador.model.DadoDaJogada;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoJogada;
import br.com.hydroom.rpg.fichacontrolador.model.enums.VisibilidadeJogada;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

/** A jogada completa, para o Mestre. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record JogadaDoMestreResponse(String id, String quem, String titulo, TipoJogada tipo,
                                     List<DadoDaJogada> dados, int bonus, int ajuste, int total,
                                     LocalDateTime em, boolean fisico, boolean sorte, boolean minha,
                                     boolean anulada, String motivo, VisibilidadeJogada visibilidade,
                                     Long fichaId, boolean npc, String pedidoId,
                                     List<DanoResponse> danos) implements JogadaResponse {
}
