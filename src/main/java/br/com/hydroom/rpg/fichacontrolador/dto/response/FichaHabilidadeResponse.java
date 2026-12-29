package br.com.hydroom.rpg.fichacontrolador.dto.response;

/** Na da lista, os valores são os do cadastro. */
public record FichaHabilidadeResponse(
        Long id,
        Long habilidadeConfigId,
        boolean propria,
        String nome,
        String danoEfeito,
        String descricao,
        Integer custoEssencia,
        /* Nomes do que esta habilidade já foi, do mais antigo ao mais novo */
        java.util.List<String> anteriores,
        boolean daClasse,
        /* Itens equipados que dão a habilidade; vazia no resto */
        java.util.List<String> pelosItens
) {}
