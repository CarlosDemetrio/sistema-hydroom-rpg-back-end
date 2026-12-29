package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.stream.Stream;
import java.util.stream.Collectors;
import java.util.Set;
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

    private final ItensQueDao itensQueDao;
    private final FichaCondicaoRepository condicaoRepository;
    private final PartesDoJogoService partesDoJogoService;

    @Override
    public List<EfeitoTemporario> daFicha(Long fichaId) {
        List<FichaCondicao> postas = condicaoRepository.daFicha(fichaId);
        if (!postas.isEmpty() && !partesDoJogoService.ligada(
                postas.getFirst().getCondicao().getJogo().getId(), ParteDoJogo.CONDICOES)) {
            return List.of();
        }
        Set<Long> jaPostas = postas.stream().map(c -> c.getCondicao().getId()).collect(Collectors.toSet());
        // A do item entra uma vez, e não soma com a mesma posta à mão
        return Stream.concat(
                        postas.stream().flatMap(c -> c.getCondicao().getEfeitos().stream()
                                .map(e -> new EfeitoTemporario(e.getAlvo(), e.getAlvoConfigId(),
                                        e.getValor() * c.getAcumulos(), TipoOrigem.CONDICAO, nomeCom(c)))),
                        itensQueDao.condicoes(fichaId).stream()
                                .map(ItensQueDao.Condicao::condicao)
                                .filter(c -> !jaPostas.contains(c.getId()))
                                .flatMap(c -> c.getEfeitos().stream()
                                        .map(e -> new EfeitoTemporario(e.getAlvo(), e.getAlvoConfigId(),
                                                e.getValor(), TipoOrigem.CONDICAO, c.getNome()))))
                .toList();
    }

    private static String nomeCom(FichaCondicao c) {
        String nome = c.getCondicao().getNome();
        return c.getAcumulos() > 1 ? nome + " ×" + c.getAcumulos() : nome;
    }
}
