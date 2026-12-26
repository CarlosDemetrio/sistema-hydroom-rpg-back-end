package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Lote de ações da sessão, aplicado na ordem recebida. Em {@code valor}, negativo tira e
 * positivo devolve.
 */
public record AcoesSessaoRequest(
        @NotNull @Size(min = 1, max = 50) List<@NotNull @Valid AcaoSessaoRequest> acoes
) {

    public record AcaoSessaoRequest(
            @NotNull @Pattern(regexp = "[A-Za-z0-9-]{8,40}") String id,
            @NotNull TipoAcaoSessao tipo,
            Integer valor,
            Long membroId,
            String alvo,
            Long itemId,
            /** Id da habilidade na ficha; o custo quem lê é o servidor. */
            Long habilidadeId
    ) {
        public AcaoSessaoRequest(String id, TipoAcaoSessao tipo, Integer valor, Long membroId, String alvo,
                                 Long itemId) {
            this(id, tipo, valor, membroId, alvo, itemId, null);
        }

        public AcaoSessaoRequest(String id, TipoAcaoSessao tipo, Integer valor, Long membroId, String alvo) {
            this(id, tipo, valor, membroId, alvo, null);
        }
    }

    public enum TipoAcaoSessao {
        VIDA, MEMBRO, ESSENCIA, DESFAZER, RESTAURAR, ITEM, HABILIDADE, CURAR_TUDO
    }
}
