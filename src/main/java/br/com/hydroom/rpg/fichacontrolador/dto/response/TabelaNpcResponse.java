package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/** Nível x etapa; as células de cada linha vêm na ordem das etapas. */
public record TabelaNpcResponse(List<Etapa> etapas, List<Linha> linhas) {

    public record Etapa(int renascimentos, int ascensoes) {
    }

    public record Linha(int nivel, List<Celula> celulas) {
    }

    public record Celula(int atributos, int gloria, int atributosPadrao, int gloriaPadrao) {
    }
}
