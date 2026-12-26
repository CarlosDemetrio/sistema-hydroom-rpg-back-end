package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoFichaBusca;

import java.time.LocalDateTime;
import java.util.List;

/** @param total quantos achados há; {@code resultados} traz no máximo 50 deles */
public record BuscaAnotacoesResponse(int total, List<Achado> resultados) {

    /** @param anotacaoId nulo quando o achado é a descrição da ficha */
    public record Achado(Long fichaId, String fichaNome, TipoFichaBusca tipoFicha, Long anotacaoId,
                         String titulo, String trecho, String pasta, LocalDateTime atualizadaEm) {
    }
}
