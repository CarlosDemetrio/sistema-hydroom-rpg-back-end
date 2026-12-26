package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.SessaoEncerrada;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaProspeccaoGanhoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ProspeccaoUsoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.SessaoEncerradaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * As prospecções da sessão. Só o encerramento é gravado: o saldo é conta sobre ganhos e usos.
 * A comparação é sempre {@code >=}, para o que foi ganho depois de um encerramento desfeito continuar.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class SaldoDaSessao {

    private static final String CORTE = "(select coalesce(max(s.id), 0L) from SessaoEncerrada s "
            + "where s.jogoId = g.ficha.jogo.id and s.desfeita = false and s.perdeu = true)";

    /** Em JPQL, sobre um ganho {@code g}: o dado dele ainda tem saldo nesta ficha. */
    public static final String GANHO_COM_SALDO = "coalesce(g.desfeito, false) = false and g.sessao >= " + CORTE
            + " and (select count(o) from FichaProspeccaoGanho o where o.ficha = g.ficha "
            + "and o.dadoProspeccaoConfig = g.dadoProspeccaoConfig and coalesce(o.desfeito, false) = false "
            + "and o.sessao >= " + CORTE + ") > (select count(u) from ProspeccaoUso u "
            + "where u.fichaProspeccao.ficha = g.ficha "
            + "and u.fichaProspeccao.dadoProspeccaoConfig = g.dadoProspeccaoConfig and u.sessao >= " + CORTE
            + " and u.status <> br.com.hydroom.rpg.fichacontrolador.model.enums.ProspeccaoUsoStatus.REVERTIDO)";

    public record Chave(Long fichaId, Long dadoId) {
    }

    public record Saldo(int ganhasNaSessao, int daSessao) {
        static final Saldo NADA = new Saldo(0, 0);
    }

    /** {@code atual}: última sessão encerrada; {@code corte}: a última que fez perder o que sobrou. */
    public record Sessao(long atual, long corte, Map<Chave, Saldo> saldos) {
        public Saldo de(Long fichaId, Long dadoId) {
            return saldos.getOrDefault(new Chave(fichaId, dadoId), Saldo.NADA);
        }
    }

    private final SessaoEncerradaRepository sessaoRepository;
    private final FichaProspeccaoGanhoRepository ganhoRepository;
    private final ProspeccaoUsoRepository usoRepository;
    private final PartesDoJogoService partesDoJogoService;

    public long atual(Long jogoId) {
        return sessaoRepository.findFirstByJogoIdAndDesfeitaFalseOrderByIdDesc(jogoId)
                .map(SessaoEncerrada::getId).orElse(0L);
    }

    public long corte(Long jogoId) {
        return sessaoRepository.corte(jogoId);
    }

    public Sessao daFicha(Long jogoId, Long fichaId) {
        return ler(jogoId, fichaId);
    }

    public Sessao doJogo(Long jogoId) {
        return ler(jogoId, 0L);
    }

    private Sessao ler(Long jogoId, long fichaId) {
        long atual = atual(jogoId);
        long corte = corte(jogoId);
        Map<Chave, Saldo> saldos = new HashMap<>();
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        if (partes.ligada(ParteDoJogo.RENASCIMENTO) && partes.ligada(ParteDoJogo.PROSPECCAO)) {
            for (Object[] linha : ganhoRepository.somar(jogoId, fichaId, atual, corte)) {
                saldos.put(new Chave((Long) linha[0], (Long) linha[1]),
                        new Saldo(((Number) linha[2]).intValue(), ((Number) linha[3]).intValue()));
            }
            for (Object[] linha : usoRepository.somarDaSessao(jogoId, fichaId, corte)) {
                saldos.computeIfPresent(new Chave((Long) linha[0], (Long) linha[1]), (chave, saldo) -> new Saldo(
                        saldo.ganhasNaSessao(), Math.max(0, saldo.daSessao() - ((Number) linha[2]).intValue())));
            }
        }
        return new Sessao(atual, corte, saldos);
    }
}
