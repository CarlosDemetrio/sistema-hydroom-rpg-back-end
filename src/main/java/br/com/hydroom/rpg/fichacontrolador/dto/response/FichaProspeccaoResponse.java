package br.com.hydroom.rpg.fichacontrolador.dto.response;

public record FichaProspeccaoResponse(
        Long dadoProspeccaoConfigId,
        String dadoNome,
        Integer numeroFaces,
        /** As do Mestre mais as da sessão. */
        Integer quantidade,
        int daSessao,
        int ganhasNaSessao,
        /** Só no dado da etapa atual e com o 20 valendo. */
        Integer maximoNaSessao
) {}
