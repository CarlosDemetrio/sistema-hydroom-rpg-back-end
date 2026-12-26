package br.com.hydroom.rpg.fichacontrolador.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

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
            int item,
            /** Quanto o valor guardado mudou, só quando difere de {@code vida} (penalidade temporária). */
            @JsonInclude(JsonInclude.Include.NON_NULL) Integer vidaGuardada,
            @JsonInclude(JsonInclude.Include.NON_NULL) Integer essenciaGuardada,
            /* Quanto o dano da parte mudou, só quando difere de {@code membro} */
            @JsonInclude(JsonInclude.Include.NON_NULL) Integer membroGuardado,
            /* Só no "curar tudo" que curou alguma parte */
            @JsonInclude(JsonInclude.Include.NON_NULL) List<MembroCurado> membros
    ) {}

    public record MembroCurado(Long membroId, int valor) {}
}
