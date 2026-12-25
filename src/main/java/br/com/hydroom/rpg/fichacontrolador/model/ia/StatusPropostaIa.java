package br.com.hydroom.rpg.fichacontrolador.model.ia;

/** EXPIRADA quase nunca está gravada: quem vence é a proposta pendente, ver {@link PropostaIa#situacao}. */
public enum StatusPropostaIa {
    PENDENTE, APLICADA, RECUSADA, DESFEITA, EXPIRADA, FALHOU
}
