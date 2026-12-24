package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/**
 * De onde vem cada número da ficha. Lista {@code origens} vazia num número com total diferente
 * de zero quer dizer que as parcelas não fecham com o total gravado.
 */
public record OrigensFichaResponse(
        List<Numero> atributos,
        List<Numero> aptidoes,
        List<Numero> bonus,
        Numero vida,
        Numero essencia
) {

    /** {@code id} é o da linha na ficha; {@code configId}, o da configuração (nulo em vida e essência). */
    public record Numero(
            Long id,
            Long configId,
            String nome,
            int total,
            List<OrigemValorResponse> origens
    ) {}
}
