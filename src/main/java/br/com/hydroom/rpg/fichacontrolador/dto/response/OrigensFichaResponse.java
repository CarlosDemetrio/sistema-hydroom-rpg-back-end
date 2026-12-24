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
        Numero essencia,
        Numero ameaca
) {

    /** {@code id} é o da linha na ficha; {@code configId}, o da configuração (nulo em vida, essência e ameaça). */
    public record Numero(
            Long id,
            Long configId,
            String nome,
            int total,
            List<OrigemValorResponse> origens
    ) {
        private Numero semParcelas() {
            return new Numero(id, configId, nome, total, List.of());
        }
    }

    /** Os mesmos números e totais, sem dizer de onde vêm. */
    public OrigensFichaResponse semParcelas() {
        return new OrigensFichaResponse(
                atributos.stream().map(Numero::semParcelas).toList(),
                aptidoes.stream().map(Numero::semParcelas).toList(),
                bonus.stream().map(Numero::semParcelas).toList(),
                vida.semParcelas(),
                essencia != null ? essencia.semParcelas() : null,
                ameaca != null ? ameaca.semParcelas() : null);
    }
}
