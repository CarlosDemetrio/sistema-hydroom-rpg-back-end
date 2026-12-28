package br.com.hydroom.rpg.fichacontrolador.dto.response.mesa;

import br.com.hydroom.rpg.fichacontrolador.model.DadoDaJogada;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoJogada;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

/** A jogada à vista, como o jogador a recebe. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record JogadaDoJogadorResponse(String id, String quem, String titulo, TipoJogada tipo,
                                      List<DadoDaJogada> dados, int bonus, int ajuste, int total,
                                      LocalDateTime em, boolean fisico, boolean sorte, boolean minha,
                                      boolean anulada, String motivo) implements JogadaResponse {
}
