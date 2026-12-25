package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaCondicaoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.FichaCondicao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** Como as condições de uma ficha aparecem para quem as lê. */
@Component
@RequiredArgsConstructor
public class CondicoesDaFicha {

    public FichaCondicaoResponse responder(FichaCondicao fc, PartesDoJogo partes,
                                           Map<AlvoEfeito, Map<Long, String>> nomes, boolean mestre, boolean dono) {
        CondicaoConfig c = fc.getCondicao();
        int vezes = fc.getAcumulos();
        List<FichaCondicaoResponse.Efeito> efeitos = c.getEfeitos().stream()
                .filter(e -> {
                    ParteDoJogo parte = ParteDoJogo.doAlvo(e.getAlvo());
                    return parte == null || partes.ligada(parte);
                })
                .map(e -> new FichaCondicaoResponse.Efeito(nomeDoAlvo(e.getAlvo(), e.getAlvoConfigId(), nomes),
                        e.getValor() * vezes))
                .toList();
        return new FichaCondicaoResponse(fc.getId(), c.getId(), c.getNome(), c.getCor(), c.getDescricao(),
                fc.getDuracaoTipo(), fc.getRodadasRestantes(), vezes, efeitos,
                c.getDanoPorRodada() != null ? c.getDanoPorRodada() * vezes : null,
                mestre || (dono && c.getJogadorPodeAplicar()));
    }

    private static String nomeDoAlvo(AlvoEfeito alvo, Long id, Map<AlvoEfeito, Map<Long, String>> nomes) {
        return switch (alvo) {
            case VIDA -> "Vida";
            case ESSENCIA -> "Essência";
            case AMEACA -> "Ameaça";
            case ATRIBUTO, APTIDAO, BONUS -> nomes.get(alvo).getOrDefault(id, "(excluído)");
        };
    }
}
