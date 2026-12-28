package br.com.hydroom.rpg.fichacontrolador.model;

import java.util.List;

/** Dados escolhidos na hora. Os limites são conferidos no serviço, para o erro ter o texto certo. */
public record DadosLivres(List<Grupo> grupos, int soma) {

    public record Grupo(int faces, int quantos) {
    }
}
