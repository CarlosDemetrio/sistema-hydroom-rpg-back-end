package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/**
 * Estado atual da ficha e o efeito real de cada ação, na ordem recebida.
 */
public record AcoesSessaoResponse(
        FichaEstadoCombateResponse estado,
        List<ResultadoAcaoResponse> resultados
) {

    /** {@code motivo} preenchido = ação não aplicada; o texto vai para a tela. */
    public record ResultadoAcaoResponse(
            String id,
            int vida,
            int essencia,
            Long membroId,
            int membro,
            String motivo,
            /** Valor do contador de restaurações quando a ação foi aplicada. */
            Integer restauracaoId,
            Long itemId,
            /** Efeito real na quantidade: negativo usou, positivo repôs. */
            int item
    ) {}
}
