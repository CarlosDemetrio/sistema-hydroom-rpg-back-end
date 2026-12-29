package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import java.util.List;

/** O que a condição faz, para ler antes de aplicar; efeitos e dano de um acúmulo. */
public record CondicaoAplicavelResponse(Long condicaoId, String nome, String descricao,
                                        DuracaoCondicao duracaoTipo, Integer duracaoRodadas,
                                        Integer danoPorRodada, List<FichaCondicaoResponse.Efeito> efeitos) {}
