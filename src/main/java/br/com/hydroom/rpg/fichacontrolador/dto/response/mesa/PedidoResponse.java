package br.com.hydroom.rpg.fichacontrolador.dto.response.mesa;

import br.com.hydroom.rpg.fichacontrolador.model.DadosLivres;
import br.com.hydroom.rpg.fichacontrolador.model.enums.SituacaoDaChamada;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoJogada;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

/** A chamada inteira, para o Mestre. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PedidoResponse(String id, String titulo, TipoJogada tipo, Long configId, DadosLivres livre, int ajuste,
                             Integer dificuldade, LocalDateTime em, List<Resposta> respostas) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Resposta(Long fichaId, String nome, SituacaoDaChamada situacao, String jogadaId) {
    }
}
