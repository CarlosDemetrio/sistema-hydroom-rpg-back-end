package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.ConfiguracaoEntity;

import java.util.function.Predicate;

/**
 * Conferência única de todo id citado no corpo de um pedido: o registro tem de ser do jogo do registro
 * alterado. Usada como filtro da busca, para o de outro jogo responder o mesmo 404 do que não existe.
 */
public final class MesmoJogo {

    private MesmoJogo() {}

    public static Predicate<ConfiguracaoEntity> doJogo(Long jogoId) {
        return registro -> registro.getJogo().getId().equals(jogoId);
    }
}
