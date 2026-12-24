package br.com.hydroom.rpg.fichacontrolador.model.enums;

public enum UsuarioStatus {
    ATIVO,
    BANIDO,
    /** Conta nova: só consulta a si mesma até o administrador aprovar. */
    PENDENTE
}
