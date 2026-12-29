package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.stream.Stream;
import java.util.stream.Collectors;
import java.util.Set;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaCondicaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.CondicaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CondicaoAplicavelResponse;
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

    private final ItensQueDao itensQueDao;
    private final FichaCondicaoRepository fichaCondicaoRepository;
    private final CondicaoConfigRepository condicaoRepository;
    private final NomesDosAlvos nomesDosAlvos;

    static final List<FichaStatus> EM_JOGO = List.of(FichaStatus.ATIVA, FichaStatus.COMPLETA);

    public List<FichaCondicaoResponse> daFicha(Ficha ficha, PartesDoJogo partes, boolean mestre, boolean dono) {
        if (!partes.ligada(ParteDoJogo.CONDICOES)) {
            return List.of();
        }
        List<FichaCondicao> postas = fichaCondicaoRepository.daFicha(ficha.getId());
        List<ItensQueDao.Condicao> dosItens = itensQueDao.condicoes(ficha.getId());
        if (postas.isEmpty() && dosItens.isEmpty()) {
            return List.of();
        }
        Map<AlvoEfeito, Map<Long, String>> nomes = nomesDosAlvos.doJogo(ficha.getJogo().getId());
        return juntar(postas, dosItens, partes, nomes, mestre, dono, EM_JOGO.contains(ficha.getStatus()));
    }

    /** As postas à mão e, depois, as que só vêm de item. A mesma nas duas é uma linha, a gravada. */
    public List<FichaCondicaoResponse> juntar(List<FichaCondicao> postas, List<ItensQueDao.Condicao> dosItens,
                                              PartesDoJogo partes, Map<AlvoEfeito, Map<Long, String>> nomes,
                                              boolean mestre, boolean dono, boolean emJogo) {
        Map<Long, List<String>> itensPorCondicao = dosItens.stream()
                .collect(Collectors.toMap(c -> c.condicao().getId(), ItensQueDao.Condicao::itens));
        Set<Long> jaPostas = postas.stream().map(c -> c.getCondicao().getId()).collect(Collectors.toSet());
        return Stream.concat(
                        postas.stream().map(c -> responder(c, partes, nomes, mestre, dono, emJogo,
                                itensPorCondicao.getOrDefault(c.getCondicao().getId(), List.of()))),
                        dosItens.stream()
                                .filter(c -> !jaPostas.contains(c.condicao().getId()))
                                .map(c -> doItem(c, partes, nomes)))
                .toList();
    }

    /** Sai ao desequipar: não conta rodada, não sai no descanso e ninguém a retira. */
    private static FichaCondicaoResponse doItem(ItensQueDao.Condicao dada, PartesDoJogo partes,
                                                Map<AlvoEfeito, Map<Long, String>> nomes) {
        CondicaoConfig c = dada.condicao();
        return new FichaCondicaoResponse(-c.getId(), c.getId(), c.getNome(), c.getCor(), c.getDescricao(),
                DuracaoCondicao.ATE_RETIRAR, null, 1, efeitos(c, 1, partes, nomes), c.getDanoPorRodada(), false,
                dada.itens());
    }

    private static List<FichaCondicaoResponse.Efeito> efeitos(CondicaoConfig c, int vezes, PartesDoJogo partes,
                                                             Map<AlvoEfeito, Map<Long, String>> nomes) {
        return c.getEfeitos().stream()
                .filter(e -> {
                    ParteDoJogo parte = ParteDoJogo.doAlvo(e.getAlvo());
                    return parte == null || partes.ligada(parte);
                })
                .map(e -> new FichaCondicaoResponse.Efeito(nomeDoAlvo(e.getAlvo(), e.getAlvoConfigId(), nomes),
                        e.getValor() * vezes))
                .toList();
    }

    /** O que este usuário pode aplicar nesta ficha agora. */
    public List<CondicaoAplicavelResponse> aplicaveis(Ficha ficha, PartesDoJogo partes, boolean mestre,
                                                      boolean dono) {
        if (!partes.ligada(ParteDoJogo.CONDICOES) || !EM_JOGO.contains(ficha.getStatus()) || !mestre && !dono) {
            return List.of();
        }
        Map<AlvoEfeito, Map<Long, String>> nomes = nomesDosAlvos.doJogo(ficha.getJogo().getId());
        return condicaoRepository.findByJogoIdOrderByOrdemExibicao(ficha.getJogo().getId()).stream()
                .filter(c -> mestre || c.getJogadorPodeAplicar())
                .map(c -> new CondicaoAplicavelResponse(c.getId(), c.getNome(), c.getDescricao(), c.getDuracaoTipo(),
                        c.getDuracaoRodadas(), c.getDanoPorRodada(), efeitos(c, 1, partes, nomes)))
                .toList();
    }

    /**
     * O descanso encerra as de rodadas e as de até descansar. Com a parte desligada ou a ficha encerrada,
     * ficam guardadas.
     *
     * @return se saiu alguma, para quem chama recalcular antes de encher a vida
     */
    public boolean encerrarComODescanso(Ficha ficha, PartesDoJogo partes) {
        if (!partes.ligada(ParteDoJogo.CONDICOES) || !EM_JOGO.contains(ficha.getStatus())) {
            return false;
        }
        List<FichaCondicao> saem = fichaCondicaoRepository.daFicha(ficha.getId()).stream()
                .filter(c -> c.getDuracaoTipo() != DuracaoCondicao.ATE_RETIRAR)
                .toList();
        saem.forEach(FichaCondicao::delete);
        fichaCondicaoRepository.saveAllAndFlush(saem);
        return !saem.isEmpty();
    }

    public FichaCondicaoResponse responder(FichaCondicao fc, PartesDoJogo partes,
                                           Map<AlvoEfeito, Map<Long, String>> nomes, boolean mestre, boolean dono,
                                           boolean emJogo, List<String> pelosItens) {
        CondicaoConfig c = fc.getCondicao();
        int vezes = fc.getAcumulos();
        return new FichaCondicaoResponse(fc.getId(), c.getId(), c.getNome(), c.getCor(), c.getDescricao(),
                fc.getDuracaoTipo(), fc.getRodadasRestantes(), vezes, efeitos(c, vezes, partes, nomes),
                c.getDanoPorRodada() != null ? c.getDanoPorRodada() * vezes : null,
                // De personagem morto ou abandonado, só o Mestre retira
                mestre || (emJogo && dono && c.getJogadorPodeAplicar()), pelosItens);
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
