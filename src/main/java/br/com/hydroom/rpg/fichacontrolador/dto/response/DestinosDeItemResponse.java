package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/** Para quem os itens desta ficha podem ir. {@code podePassar} falso: a tela não oferece. */
public record DestinosDeItemResponse(boolean podePassar, List<Destino> destinos) {

    public record Destino(Long id, String nome, Tipo tipo) {
    }

    public enum Tipo {
        PERSONAGEM, COMPANHEIRO, NPC
    }
}
