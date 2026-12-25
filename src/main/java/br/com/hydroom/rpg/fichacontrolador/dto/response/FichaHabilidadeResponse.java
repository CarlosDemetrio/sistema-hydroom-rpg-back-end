package br.com.hydroom.rpg.fichacontrolador.dto.response;

/** Na da lista, os valores são os do cadastro. */
public record FichaHabilidadeResponse(
        Long id,
        Long habilidadeConfigId,
        boolean propria,
        String nome,
        String danoEfeito,
        String descricao,
        Integer custoEssencia
) {}
