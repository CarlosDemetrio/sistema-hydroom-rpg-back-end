package br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao;

import java.time.LocalDateTime;

public record MoedaConfigResponse(
        Long id,
        Long jogoId,
        String nome,
        String cor,
        int ordemExibicao,
        Long relacao,
        Long valorBase,
        boolean precoCatalogo,
        LocalDateTime dataCriacao,
        LocalDateTime dataUltimaAtualizacao
) {}
