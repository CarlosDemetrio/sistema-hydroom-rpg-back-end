package br.com.hydroom.rpg.fichacontrolador.service;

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

    private final FichaCondicaoRepository fichaCondicaoRepository;
    private final CondicaoConfigRepository condicaoRepository;
    private final NomesDosAlvos nomesDosAlvos;

    static final List<FichaStatus> EM_JOGO = List.of(FichaStatus.ATIVA, FichaStatus.COMPLETA);

    public List<FichaCondicaoResponse> daFicha(Ficha ficha, PartesDoJogo partes, boolean mestre, boolean dono) {
        if (!partes.ligada(ParteDoJogo.CONDICOES)) {
            return List.of();
        }
        List<FichaCondicao> condicoes = fichaCondicaoRepository.daFicha(ficha.getId());
        if (condicoes.isEmpty()) {
            return List.of();
        }
        Map<AlvoEfeito, Map<Long, String>> nomes = nomesDosAlvos.doJogo(ficha.getJogo().getId());
        boolean emJogo = EM_JOGO.contains(ficha.getStatus());
        return condicoes.stream().map(c -> responder(c, partes, nomes, mestre, dono, emJogo)).toList();
    }

    /** O que este usuário pode aplicar nesta ficha agora. */
    public List<CondicaoAplicavelResponse> aplicaveis(Ficha ficha, PartesDoJogo partes, boolean mestre,
                                                      boolean dono) {
        if (!partes.ligada(ParteDoJogo.CONDICOES) || !EM_JOGO.contains(ficha.getStatus()) || !mestre && !dono) {
            return List.of();
        }
        return condicaoRepository.findByJogoIdOrderByOrdemExibicao(ficha.getJogo().getId()).stream()
                .filter(c -> mestre || c.getJogadorPodeAplicar())
                .map(c -> new CondicaoAplicavelResponse(c.getId(), c.getNome()))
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
                                           boolean emJogo) {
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
                // De personagem morto ou abandonado, só o Mestre retira
                mestre || (emJogo && dono && c.getJogadorPodeAplicar()), List.of());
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
