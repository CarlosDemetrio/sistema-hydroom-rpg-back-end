package br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao;

public record CompanheiroModeloAtributoResponse(
    Long id,
    Long atributoId,
    String atributoNome,
    Integer valorBase,
    Integer porNivel,
    String atributoAbreviacao
) {}
