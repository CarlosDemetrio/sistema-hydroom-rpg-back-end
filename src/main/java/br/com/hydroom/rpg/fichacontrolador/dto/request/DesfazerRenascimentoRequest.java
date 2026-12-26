package br.com.hydroom.rpg.fichacontrolador.dto.request;

public record DesfazerRenascimentoRequest(
        /** true: mostra o que mudaria e não grava nada. */
        Boolean simular) {
}
