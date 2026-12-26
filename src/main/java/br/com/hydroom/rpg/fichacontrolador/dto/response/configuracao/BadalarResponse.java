package br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoBadalar;

import java.time.LocalDateTime;

public record BadalarResponse(
        Long id,
        Long jogoId,
        String nome,
        String descricao,
        TipoBadalar tipo,
        Integer custoAtivacao,
        Integer custoTurno,
        String bonusUsados,
        String bonusConcedido,
        String efeitoEscala,
        String contramedida,
        String treino,
        Integer ordemExibicao,
        LocalDateTime dataCriacao,
        LocalDateTime dataUltimaAtualizacao
) {}
