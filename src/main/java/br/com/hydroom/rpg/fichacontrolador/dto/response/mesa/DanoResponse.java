package br.com.hydroom.rpg.fichacontrolador.dto.response.mesa;

import br.com.hydroom.rpg.fichacontrolador.model.FichaAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.model.MesaDano;
import com.fasterxml.jackson.annotation.JsonInclude;

/** Um dano dado pela mesa, só para o Mestre. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DanoResponse(String acaoId, Long fichaId, String nome, int valor, boolean desfeito,
                           boolean podeDesfazer, String motivo) {

    /** {@code acao} nula: já apagada, não se desfaz mais. */
    public static DanoResponse de(MesaDano dano, FichaAcaoSessao acao, String motivo) {
        boolean desfeito = acao != null && acao.isDesfeita();
        boolean podeDesfazer = acao != null && !desfeito && !Boolean.TRUE.equals(acao.getRestaurada());
        return new DanoResponse(dano.getAcaoId(), dano.getFichaId(), dano.getNomeDaFicha(), dano.getValor(),
                desfeito, podeDesfazer, motivo);
    }
}
