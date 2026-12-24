package br.com.hydroom.rpg.fichacontrolador.dto.response;

public record FichaProspeccaoResponse(
        Long dadoProspeccaoConfigId,
        String dadoNome,
        Integer numeroFaces,
        Integer quantidade
) {}
