package br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao;

import java.time.LocalDateTime;

/**
 * Response para equipamento inicial de raça.
 */
public record RacaEquipamentoInicialResponse(
        Long id,
        Long racaId,
        String racaNome,
        Long itemConfigId,
        String itemConfigNome,
        String itemRaridade,
        String itemRaridadeCor,
        String itemCategoria,
        boolean obrigatorio,
        Integer grupoEscolha,
        int quantidade,
        LocalDateTime dataCriacao,
        ImagemCadastroResponse imagem
) {}
