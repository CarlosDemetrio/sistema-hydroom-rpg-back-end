package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaItemResponse.EfeitoProprio;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.BonusConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.stream.Collectors;

/** As configurações do jogo que um efeito pode mudar, pelo id. */
@Component
@RequiredArgsConstructor
public class NomesDosAlvos {

    private final ConfiguracaoAtributoRepository atributoRepository;
    private final ConfiguracaoAptidaoRepository aptidaoRepository;
    private final BonusConfigRepository bonusRepository;

    public Map<AlvoEfeito, Map<Long, String>> doJogo(Long jogoId) {
        return Map.of(
                AlvoEfeito.ATRIBUTO, atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                        .collect(Collectors.toMap(c -> c.getId(), c -> c.getNome())),
                AlvoEfeito.APTIDAO, aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                        .collect(Collectors.toMap(c -> c.getId(), c -> c.getNome())),
                AlvoEfeito.BONUS, bonusRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                        .collect(Collectors.toMap(c -> c.getId(), c -> c.getNome())));
    }

    public static EfeitoProprio responder(FichaItemEfeito e, Map<AlvoEfeito, Map<Long, String>> nomes) {
        String alvoNome = switch (e.getAlvo()) {
            case VIDA -> "Vida";
            case ESSENCIA -> "Essência";
            case AMEACA -> "Ameaça";
            case ATRIBUTO, APTIDAO, BONUS -> nomes.get(e.getAlvo()).getOrDefault(e.getAlvoConfigId(), "(excluído)");
        };
        return new EfeitoProprio(e.getId(), e.getAlvo(), e.getAlvoConfigId(), alvoNome, e.getValor(), e.getNome());
    }
}
