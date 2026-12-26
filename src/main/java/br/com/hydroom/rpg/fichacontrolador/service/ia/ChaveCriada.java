package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.ConexaoIa;

/** A única vez em que a chave existe fora da IA do Mestre. */
public record ChaveCriada(ConexaoIa conexao, String chave) {

    /** A chave não pode ir para log. */
    @Override
    public String toString() {
        return "ChaveCriada[conexao=" + conexao.getId() + "]";
    }
}
