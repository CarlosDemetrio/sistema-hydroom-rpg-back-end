package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.FichaCondicao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoOrigem;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaCondicaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/** Só leitura, para o cálculo não depender de quem aplica as condições. */
@Component
@RequiredArgsConstructor
public class CondicoesDaFichaFonte implements FonteEfeitosTemporarios {

    private final FichaCondicaoRepository condicaoRepository;
    private final PartesDoJogoService partesDoJogoService;

    @Override
    public List<EfeitoTemporario> daFicha(Long fichaId) {
        List<FichaCondicao> condicoes = condicaoRepository.daFicha(fichaId);
        if (condicoes.isEmpty() || !partesDoJogoService.ligada(
                condicoes.getFirst().getCondicao().getJogo().getId(), ParteDoJogo.CONDICOES)) {
            return List.of();
        }
        return condicoes.stream()
                .flatMap(c -> c.getCondicao().getEfeitos().stream()
                        .map(e -> new EfeitoTemporario(e.getAlvo(), e.getAlvoConfigId(),
                                e.getValor() * c.getAcumulos(), TipoOrigem.CONDICAO, nomeCom(c))))
                .toList();
    }

    private static String nomeCom(FichaCondicao c) {
        String nome = c.getCondicao().getNome();
        return c.getAcumulos() > 1 ? nome + " ×" + c.getAcumulos() : nome;
    }
}
