package br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao;

import java.util.List;
import java.time.LocalDateTime;

/**
 * Response DTO para HabilidadeConfig.
 */
public record HabilidadeConfigResponse(
    Long id,
    Long jogoId,
    String nome,
    String descricao,
    String danoEfeito,
    Integer ordemExibicao,
    Integer custoEssencia,
    LocalDateTime dataCriacao,
    LocalDateTime dataUltimaAtualizacao,
    List<String> tags,
    List<String> badalares,
    List<Long> classeIds,
    Integer nivelMinimo,
    Long evoluiDeId
) {}
