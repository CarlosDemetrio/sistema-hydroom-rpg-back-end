package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.SessaoDoJogoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.DadoProspeccaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.SessaoEncerrada;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.DadoProspeccaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.SessaoEncerradaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Só o encerramento é gravado: nenhuma ficha muda ao encerrar ou desfazer. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class SessaoDoJogoService {

    private final SessaoEncerradaRepository sessaoRepository;
    private final JogoRepository jogoRepository;
    private final FichaRepository fichaRepository;
    private final DadoProspeccaoConfigRepository dadoRepository;
    private final SaldoDaSessao saldoDaSessao;
    private final RenascimentoRegra renascimentoRegra;
    private final PartesDoJogoService partesDoJogoService;
    private final Eventos eventos;

    public SessaoDoJogoResponse buscar(Long jogoId) {
        SaldoDaSessao.Sessao sessao = saldoDaSessao.doJogo(jogoId);
        var ultima = sessaoRepository.findFirstByJogoIdAndDesfeitaFalseOrderByIdDesc(jogoId)
                .map(s -> new SessaoDoJogoResponse.Ultima(s.getId(), s.getCreatedAt()))
                .orElse(null);
        Map<Long, Ficha> fichas = emJogo(sessao, saldo -> saldo.daSessao() > 0);
        Map<Long, DadoProspeccaoConfig> dados = dadoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .collect(Collectors.toMap(DadoProspeccaoConfig::getId, Function.identity()));
        List<SessaoDoJogoResponse.Sobra> sobras = sessao.saldos().entrySet().stream()
                .filter(e -> e.getValue().daSessao() > 0 && fichas.containsKey(e.getKey().fichaId())
                        && dados.containsKey(e.getKey().dadoId()))
                .map(e -> new SessaoDoJogoResponse.Sobra(e.getKey().fichaId(),
                        fichas.get(e.getKey().fichaId()).getNome(), dados.get(e.getKey().dadoId()).getNome(),
                        e.getValue().daSessao()))
                .sorted(Comparator.comparing(SessaoDoJogoResponse.Sobra::nome)
                        .thenComparing(SessaoDoJogoResponse.Sobra::fichaId)
                        .thenComparing(SessaoDoJogoResponse.Sobra::dadoNome))
                .toList();
        return new SessaoDoJogoResponse(sessao.atual(), renascimentoRegra.doJogo(jogoId).perdeNoFim(), ultima, sobras,
                fichaRepository.existeRenascidoEmJogo(jogoId));
    }

    @Transactional
    public SessaoDoJogoResponse encerrar(Long jogoId, Long atual) {
        travar(jogoId);
        partesDoJogoService.exigir(jogoId, ParteDoJogo.PROSPECCAO);
        partesDoJogoService.exigir(jogoId, ParteDoJogo.RENASCIMENTO);
        // Já não é a sessão que a tela mostrava: alguém encerrou antes
        if (saldoDaSessao.atual(jogoId) != atual) {
            return buscar(jogoId);
        }
        Set<Long> comGanho = comGanho(saldoDaSessao.doJogo(jogoId));
        sessaoRepository.saveAndFlush(SessaoEncerrada.builder()
                .jogoId(jogoId)
                .perdeu(renascimentoRegra.doJogo(jogoId).perdeNoFim())
                .build());
        avisar(comGanho, "encerrou a sessão");
        return buscar(jogoId);
    }

    @Transactional
    public SessaoDoJogoResponse desfazer(Long jogoId, Long sessaoId) {
        travar(jogoId);
        SessaoEncerrada sessao = sessaoRepository.findById(sessaoId)
                .filter(s -> s.getJogoId().equals(jogoId))
                .orElseThrow(() -> new ResourceNotFoundException("Sessão não encontrada: " + sessaoId));
        if (sessao.isDesfeita()) {
            return buscar(jogoId);
        }
        if (saldoDaSessao.atual(jogoId) != sessaoId) {
            throw new BusinessException("Só dá para desfazer a última sessão encerrada.");
        }
        sessao.setDesfeita(true);
        sessaoRepository.saveAndFlush(sessao);
        avisar(comGanho(saldoDaSessao.doJogo(jogoId)), "reabriu a sessão");
        return buscar(jogoId);
    }

    private void travar(Long jogoId) {
        jogoRepository.findByIdParaAlterar(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
    }

    /** Quem tem ganho na sessão atual: são os únicos que veem a mudança. */
    private static Set<Long> comGanho(SaldoDaSessao.Sessao sessao) {
        return sessao.saldos().entrySet().stream()
                .filter(e -> e.getValue().ganhasNaSessao() > 0)
                .map(e -> e.getKey().fichaId())
                .collect(Collectors.toSet());
    }

    private void avisar(Set<Long> fichaIds, String oQue) {
        fichaRepository.findAllById(fichaIds).forEach(ficha -> eventos.ficha(ficha, Parte.PROSPECCAO, oQue));
    }

    private Map<Long, Ficha> emJogo(SaldoDaSessao.Sessao sessao, Predicate<SaldoDaSessao.Saldo> filtro) {
        Set<Long> ids = sessao.saldos().entrySet().stream()
                .filter(e -> filtro.test(e.getValue()))
                .map(e -> e.getKey().fichaId())
                .collect(Collectors.toSet());
        return fichaRepository.findAllById(ids).stream()
                .filter(f -> f.getStatus() != FichaStatus.MORTA && f.getStatus() != FichaStatus.ABANDONADA)
                .collect(Collectors.toMap(Ficha::getId, Function.identity()));
    }
}
