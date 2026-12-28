package br.com.hydroom.rpg.fichacontrolador.dto.response.mesa;

import br.com.hydroom.rpg.fichacontrolador.model.DadosLivres;
import br.com.hydroom.rpg.fichacontrolador.model.enums.SituacaoDaChamada;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoJogada;
import com.fasterxml.jackson.annotation.JsonInclude;

/** A chamada como o chamado a vê: sem a dificuldade e sem os outros. A situação é só a dele. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChamadaResponse(String id, Long fichaId, String titulo, TipoJogada tipo, Long configId, int ajuste,
                              DadosLivres livre, SituacaoDaChamada situacao) {
}
