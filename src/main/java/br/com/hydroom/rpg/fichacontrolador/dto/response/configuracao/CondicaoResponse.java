package br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;

import java.time.LocalDateTime;
import java.util.List;

public record CondicaoResponse(
        Long id,
        Long jogoId,
        String nome,
        String descricao,
        String cor,
        DuracaoCondicao duracaoTipo,
        Integer duracaoRodadas,
        Boolean acumula,
        Boolean jogadorPodeAplicar,
        Integer danoPorRodada,
        Integer ordemExibicao,
        List<Efeito> efeitos,
        LocalDateTime dataCriacao,
        LocalDateTime dataUltimaAtualizacao
) {
    public record Efeito(AlvoEfeito alvo, Long alvoConfigId, int valor) {}
}
