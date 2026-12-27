package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.NivelConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoNivelRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

/**
 * Única comparação do XP de uma ficha com a tabela de níveis. Cada renascimento pede mais XP, em soma simples;
 * ascensão, NPC e companheiro não mudam. Ligar ou mudar a regra não abaixa o nível de ninguém.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class XpDoNivel {

    private final RenascimentoRegra renascimentoRegra;
    private final PartesDoJogoService partesDoJogoService;
    private final ConfiguracaoNivelRepository nivelConfigRepository;

    /** Totais acumulados, já ajustados. Nulos: o nível atual fora da tabela, ou o último nível. */
    public record Faixa(Long atual, Long proximo) {
    }

    /** Quanto a tabela sobe para esta ficha, por cento. */
    public int aMais(Ficha ficha) {
        int renascimentos = Objects.requireNonNullElse(ficha.getRenascimentos(), 0);
        Long jogoId = ficha.getJogo().getId();
        if (renascimentos == 0 || ficha.isNpc() || ficha.ehCompanheiro()
                || !partesDoJogoService.ligada(jogoId, ParteDoJogo.RENASCIMENTO)) {
            return 0;
        }
        return renascimentos * renascimentoRegra.doJogo(jogoId).renascerXpAMais();
    }

    public Faixa faixa(Ficha ficha) {
        int aMais = aMais(ficha);
        int nivel = Objects.requireNonNullElse(ficha.getNivel(), 1);
        var niveis = nivelConfigRepository.findByJogoIdOrderByNivel(ficha.getJogo().getId());
        return new Faixa(
                niveis.stream().filter(n -> n.getNivel() == nivel).findFirst()
                        .map(n -> necessario(n, aMais)).orElse(null),
                niveis.stream().filter(n -> n.getNivel() > nivel).min(Comparator.comparing(NivelConfig::getNivel))
                        .map(n -> necessario(n, aMais)).orElse(null));
    }

    /**
     * O nível depois de o XP mudar. Vazio: nenhum nível da tabela alcançado. Quem já estava acima do que o XP
     * pagava (a regra veio depois) só desce até onde desceria sem ela.
     */
    public Optional<Integer> aoMudar(Ficha ficha, long xpAntes, long xpDepois, int nivelAtual) {
        int aMais = aMais(ficha);
        boolean acima = aMais > 0 && nivelAtual > alcancado(ficha, xpAntes, aMais).orElse(0);
        return acima ? semPerder(ficha, xpDepois, nivelAtual) : alcancado(ficha, xpDepois, aMais);
    }

    /** O nível que este XP paga, sem que o acréscimo tire o que a tabela sozinha manteria. */
    public Optional<Integer> semPerder(Ficha ficha, long xp, int nivelAtual) {
        int aMais = aMais(ficha);
        Optional<Integer> pago = alcancado(ficha, xp, aMais);
        if (aMais == 0) {
            return pago;
        }
        return alcancado(ficha, xp, 0).map(daTabela -> Math.max(pago.orElse(0), Math.min(nivelAtual, daTabela)));
    }

    /** Tabela × (100 + a mais) ÷ 100, para cima. */
    private static long necessario(NivelConfig nivel, int aMais) {
        // O XP da tabela não tem máximo: a conta não pode estourar
        return BigDecimal.valueOf(nivel.getXpNecessaria()).multiply(BigDecimal.valueOf(100L + aMais))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.CEILING)
                .min(BigDecimal.valueOf(Long.MAX_VALUE)).longValue();
    }

    /** A mesma conta de {@link #necessario}, do outro lado: o maior valor da tabela que este XP paga. */
    private Optional<Integer> alcancado(Ficha ficha, long xp, int aMais) {
        long naTabela = aMais == 0 ? xp : Math.floorDiv(Math.multiplyExact(xp, 100L), 100L + aMais);
        return nivelConfigRepository.findNivelPorExperiencia(ficha.getJogo().getId(), naTabela)
                .map(NivelConfig::getNivel);
    }
}
