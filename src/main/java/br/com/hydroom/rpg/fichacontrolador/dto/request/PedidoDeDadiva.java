package br.com.hydroom.rpg.fichacontrolador.dto.request;

/** Os campos do que um item dá, iguais no cadastro do item e no exemplar. */
public interface PedidoDeDadiva {
    Long vantagemAlvoId();
    Integer vantagemNivel();
    Long condicaoAlvoId();
    Long habilidadeAlvoId();
    String habilidadeNome();
    String habilidadeDano();
    String habilidadeDescricao();
    Integer habilidadeCusto();
}
