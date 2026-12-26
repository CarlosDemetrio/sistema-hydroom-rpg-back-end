package br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao;

import java.time.LocalDateTime;
import java.util.List;

public record CompanheiroModeloConfigResponse(
    Long id,
    Long jogoId,
    String nome,
    String descricao,
    Integer ordemExibicao,
    List<CompanheiroModeloAtributoResponse> valoresAtributo,
    LocalDateTime dataCriacao,
    LocalDateTime dataUltimaAtualizacao
) {}
