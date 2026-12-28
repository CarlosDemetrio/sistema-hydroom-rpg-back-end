package br.com.hydroom.rpg.fichacontrolador.dto.response.mesa;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/** Com a mesa fechada vai só {@code aberta}. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MesaDoJogadorResponse(boolean aberta, String codigo, Boolean rolagemLivre, Boolean entrei,
                                    Boolean queroRolar, List<Pessoa> pessoas, List<ChamadaResponse> chamadas,
                                    List<JogadaResponse> jogadas, Boolean temMais) implements EstadoDaMesaResponse {

    public static final MesaDoJogadorResponse FECHADA =
            new MesaDoJogadorResponse(false, null, null, null, null, null, null, null, null);

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Pessoa(String nome, String imagem, String foto, boolean mestre, boolean eu, boolean fora) {
    }
}
