package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.time.LocalDateTime;

public record AvisoResponse(
        Long id,
        String titulo,
        String conteudo,
        boolean fixado,
        String autorNome,
        LocalDateTime criadoEm,
        LocalDateTime publicadoEm,
        boolean novo
) {}
