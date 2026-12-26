package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultBadalaresProvider;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.BadalarConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.repository.BadalarConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class BadalarConfigService extends AbstractConfiguracaoService<BadalarConfig, BadalarConfigRepository> {

    private final DefaultBadalaresProvider padrao;

    public BadalarConfigService(BadalarConfigRepository repository, DefaultBadalaresProvider padrao) {
        super(repository, "BadalarConfig");
        this.padrao = padrao;
    }

    @Override
    public List<BadalarConfig> listar(Long jogoId) {
        return repository.findByJogoIdOrderByOrdemExibicao(jogoId);
    }

    @Override
    @Transactional
    public BadalarConfig criar(BadalarConfig badalar) {
        badalar.setCustoAtivacao(HabilidadeConfigService.semZero(badalar.getCustoAtivacao()));
        badalar.setCustoTurno(HabilidadeConfigService.semZero(badalar.getCustoTurno()));
        if (badalar.getOrdemExibicao() == null || badalar.getOrdemExibicao() == 0) {
            badalar.setOrdemExibicao(calcularProximaOrdemExibicao(badalar.getJogo().getId(), "BadalarConfig"));
        }
        return super.criar(badalar);
    }

    /** Os de fábrica que o jogo ainda não tem, por nome, sem gravar. */
    public List<BadalarConfig> padraoQueFalta(Jogo jogo) {
        List<BadalarConfig> faltam = new ArrayList<>();
        var doPadrao = padrao.get();
        for (int i = 0; i < doPadrao.size(); i++) {
            var b = doPadrao.get(i);
            if (!repository.existsByJogoIdAndNomeIgnoreCase(jogo.getId(), b.nome())) {
                faltam.add(BadalarConfig.builder()
                        .jogo(jogo)
                        .nome(b.nome())
                        .tipo(b.tipo())
                        .custoAtivacao(b.custoAtivacao())
                        .custoTurno(b.custoTurno())
                        .descricao(b.descricao())
                        .bonusUsados(b.bonusUsados())
                        .bonusConcedido(b.bonusConcedido())
                        .efeitoEscala(b.efeitoEscala())
                        .contramedida(b.contramedida())
                        .treino(b.treino())
                        .ordemExibicao(i + 1)
                        .build());
            }
        }
        return faltam;
    }

    /** Para jogo que já existia: traz os que faltam, sem mexer nos outros. */
    @Transactional
    public List<BadalarConfig> criarPadrao(Jogo jogo) {
        return padraoQueFalta(jogo).stream().map(this::criar).toList();
    }

    @Override
    protected void validarAntesCriar(BadalarConfig badalar) {
        if (repository.existsByJogoIdAndNomeIgnoreCase(badalar.getJogo().getId(), badalar.getNome())) {
            throw new ConflictException("Já existe um Badalar com o nome '" + badalar.getNome() + "' neste jogo");
        }
    }

    @Override
    protected void validarAntesAtualizar(BadalarConfig existente, BadalarConfig atualizado) {
        if (atualizado.getNome() != null && repository.existsByJogoIdAndNomeIgnoreCaseAndIdNot(
                existente.getJogo().getId(), atualizado.getNome(), existente.getId())) {
            throw new ConflictException("Já existe um Badalar com o nome '" + atualizado.getNome() + "' neste jogo");
        }
    }

    @Override
    protected void atualizarCampos(BadalarConfig existente, BadalarConfig atualizado) {
        existente.setNome(atualizado.getNome());
        existente.setDescricao(atualizado.getDescricao());
        existente.setTipo(atualizado.getTipo());
        existente.setCustoAtivacao(HabilidadeConfigService.semZero(atualizado.getCustoAtivacao()));
        existente.setCustoTurno(HabilidadeConfigService.semZero(atualizado.getCustoTurno()));
        existente.setBonusUsados(atualizado.getBonusUsados());
        existente.setBonusConcedido(atualizado.getBonusConcedido());
        existente.setEfeitoEscala(atualizado.getEfeitoEscala());
        existente.setContramedida(atualizado.getContramedida());
        existente.setTreino(atualizado.getTreino());
        existente.setOrdemExibicao(atualizado.getOrdemExibicao());
    }
}
