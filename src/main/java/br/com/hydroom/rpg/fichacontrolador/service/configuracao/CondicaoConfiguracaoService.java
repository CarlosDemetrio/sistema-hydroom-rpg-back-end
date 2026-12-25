package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultCondicoesProvider;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.EfeitoAlvo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.CondicaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import jakarta.persistence.EntityManager;
import br.com.hydroom.rpg.fichacontrolador.service.NomesDosAlvos;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional(readOnly = true)
public class CondicaoConfiguracaoService
        extends AbstractConfiguracaoService<CondicaoConfig, CondicaoConfigRepository> {

    private static final int VALOR_MAXIMO = 999;
    private static final int RODADAS_MAXIMAS = 99;
    private static final int EFEITOS_MAXIMOS = 30;

    private final NomesDosAlvos nomesDosAlvos;
    private final PartesDoJogoService partesDoJogoService;
    private final FichaRepository fichaRepository;
    private final EntityManager entityManager;

    public CondicaoConfiguracaoService(CondicaoConfigRepository repository, NomesDosAlvos nomesDosAlvos,
                                       PartesDoJogoService partesDoJogoService,
                                       FichaRepository fichaRepository, EntityManager entityManager) {
        super(repository, "Condição");
        this.nomesDosAlvos = nomesDosAlvos;
        this.partesDoJogoService = partesDoJogoService;
        this.fichaRepository = fichaRepository;
        this.entityManager = entityManager;
    }

    @Override
    public List<CondicaoConfig> listar(Long jogoId) {
        return repository.findByJogoIdOrderByOrdemExibicao(jogoId);
    }

    @Override
    @Transactional
    public CondicaoConfig criar(CondicaoConfig configuracao) {
        if (configuracao.getOrdemExibicao() == null || configuracao.getOrdemExibicao() == 0) {
            configuracao.setOrdemExibicao(
                    calcularProximaOrdemExibicao(configuracao.getJogo().getId(), "CondicaoConfig"));
        }
        return super.criar(configuracao);
    }

    @Override
    @Transactional
    public CondicaoConfig atualizar(Long id, CondicaoConfig atualizada) {
        // Solta antes das consultas: a instância do controller, já alterada, seria gravada antes das travas
        if (entityManager.contains(atualizada)) {
            entityManager.detach(atualizada);
        }
        // Mesma ordem de quem aplica: as fichas primeiro, a condição depois
        repository.jogoDaCondicao(id).ifPresent(jogoId -> fichaRepository.travarDoJogo(jogoId,
                List.of(FichaStatus.MORTA, FichaStatus.ABANDONADA)));
        repository.travarParaMudar(id);
        return super.atualizar(id, atualizada);
    }

    @Override
    @Transactional
    public void deletar(Long id) {
        // Antes de conferir o uso: quem está aplicando termina primeiro
        repository.travarParaMudar(id);
        super.deletar(id);
    }

    /**
     * As condições padrão que o jogo ainda não tem, pelo nome, sem gravar. Efeito cujo alvo não existe no
     * jogo fica de fora.
     */
    public List<CondicaoConfig> padraoQueFalta(Jogo jogo) {
        Map<AlvoEfeito, Map<Long, String>> nomes = nomesDosAlvos.doJogo(jogo.getId());
        return DefaultCondicoesProvider.condicoes().stream()
                .filter(c -> !repository.existsByJogoIdAndNomeIgnoreCase(jogo.getId(), c.nome()))
                .map(c -> CondicaoConfig.builder()
                        .jogo(jogo)
                        .nome(c.nome())
                        .descricao(c.descricao())
                        .cor(c.cor())
                        .duracaoTipo(c.duracao())
                        .duracaoRodadas(c.rodadas())
                        .acumula(c.acumula())
                        .danoPorRodada(c.danoPorRodada())
                        .jogadorPodeAplicar(c.jogadorPodeAplicar())
                        .efeitos(c.efeitos().stream()
                                .map(e -> efeitoPadrao(c.nome(), e, nomes))
                                .filter(Objects::nonNull)
                                .collect(Collectors.toCollection(ArrayList::new)))
                        .build())
                .toList();
    }

    /** Para jogo criado antes das condições, ou que excluiu alguma do padrão. */
    @Transactional
    public List<CondicaoConfig> criarPadrao(Jogo jogo) {
        return padraoQueFalta(jogo).stream().map(this::criar).toList();
    }

    private static EfeitoAlvo efeitoPadrao(String condicao, DefaultCondicoesProvider.Efeito efeito,
                                           Map<AlvoEfeito, Map<Long, String>> nomes) {
        for (AlvoEfeito alvo : List.of(AlvoEfeito.ATRIBUTO, AlvoEfeito.BONUS, AlvoEfeito.APTIDAO)) {
            for (var registro : nomes.get(alvo).entrySet()) {
                if (registro.getValue().equalsIgnoreCase(efeito.alvo())) {
                    return new EfeitoAlvo(alvo, registro.getKey(), efeito.valor());
                }
            }
        }
        log.warn("Condição padrão '{}': o jogo não tem '{}', efeito pulado", condicao, efeito.alvo());
        return null;
    }

    @Override
    protected void validarAntesCriar(CondicaoConfig configuracao) {
        if (repository.existsByJogoIdAndNomeIgnoreCase(configuracao.getJogo().getId(), configuracao.getNome())) {
            throw new ConflictException(
                    "Já existe uma condição com o nome '" + configuracao.getNome() + "' neste jogo");
        }
        conferir(configuracao);
        exigirPartes(configuracao.getJogo().getId(), configuracao.getEfeitos(), List.of());
    }

    @Override
    protected void validarAntesAtualizar(CondicaoConfig existente, CondicaoConfig atualizado) {
        if (atualizado.getNome() != null && !existente.getNome().equalsIgnoreCase(atualizado.getNome())
                && repository.existsByJogoIdAndNomeIgnoreCaseAndIdNot(
                        existente.getJogo().getId(), atualizado.getNome(), existente.getId())) {
            throw new ConflictException(
                    "Já existe uma condição com o nome '" + atualizado.getNome() + "' neste jogo");
        }
        conferir(atualizado);
        // Efeito que já estava continua valendo: senão a condição não se edita com a parte desligada
        exigirPartes(existente.getJogo().getId(), atualizado.getEfeitos(), existente.getEfeitos());
    }

    @Override
    protected boolean atualizacaoAfetaCalculo(CondicaoConfig existente, CondicaoConfig atualizado) {
        return !List.copyOf(existente.getEfeitos()).equals(List.copyOf(atualizado.getEfeitos()));
    }

    @Override
    protected void atualizarCampos(CondicaoConfig existente, CondicaoConfig atualizado) {
        existente.setNome(atualizado.getNome());
        existente.setDescricao(atualizado.getDescricao());
        existente.setCor(atualizado.getCor());
        existente.setDuracaoTipo(atualizado.getDuracaoTipo());
        existente.setDuracaoRodadas(atualizado.getDuracaoRodadas());
        existente.setAcumula(atualizado.getAcumula());
        existente.setJogadorPodeAplicar(atualizado.getJogadorPodeAplicar());
        existente.setDanoPorRodada(atualizado.getDanoPorRodada());
        existente.setOrdemExibicao(atualizado.getOrdemExibicao());
        if (!existente.getEfeitos().equals(atualizado.getEfeitos())) {
            List<EfeitoAlvo> novos = new ArrayList<>(atualizado.getEfeitos());
            existente.getEfeitos().clear();
            existente.getEfeitos().addAll(novos);
        }
    }

    @Override
    protected void copiarSubRegistros(CondicaoConfig restaurada, CondicaoConfig nova) {
        // A lista antiga já saiu do banco em RegistrosExcluidos
        restaurada.getEfeitos().clear();
        restaurada.getEfeitos().addAll(nova.getEfeitos());
    }

    /**
     * Confere e acerta o que vale para cadastro, edição e arquivo importado: apaga as rodadas fora de
     * RODADAS e o alvo de configuração em vida, essência e ameaça.
     */
    public void conferir(CondicaoConfig c) {
        // O mapper entrega nulo quando o pedido não traz a lista
        if (c.getEfeitos() == null) {
            c.setEfeitos(new ArrayList<>());
        }
        if (c.getNome() == null || c.getNome().isBlank() || c.getNome().length() > 50) {
            throw new BusinessException(ValidationMessages.Condicao.NOME_INVALIDO);
        }
        if (c.getDescricao() != null && c.getDescricao().length() > 500) {
            throw new BusinessException(ValidationMessages.Condicao.DESCRICAO_TAMANHO);
        }
        if (c.getCor() == null || !c.getCor().matches("#[0-9A-Fa-f]{6}")) {
            throw new BusinessException(ValidationMessages.Condicao.COR_FORMATO);
        }
        if (c.getDuracaoTipo() == null) {
            throw new BusinessException(ValidationMessages.Condicao.DURACAO_OBRIGATORIA);
        }
        if (c.getDuracaoTipo() != DuracaoCondicao.RODADAS) {
            c.setDuracaoRodadas(null);
        } else if (c.getDuracaoRodadas() == null || c.getDuracaoRodadas() < 1
                || c.getDuracaoRodadas() > RODADAS_MAXIMAS) {
            throw new BusinessException(ValidationMessages.Condicao.RODADAS_OBRIGATORIAS);
        }
        if (c.getDanoPorRodada() != null && (c.getDanoPorRodada() < 0 || c.getDanoPorRodada() > VALOR_MAXIMO)) {
            throw new BusinessException(ValidationMessages.Condicao.DANO_FAIXA);
        }
        if (c.getDanoPorRodada() != null && c.getDanoPorRodada() == 0) {
            c.setDanoPorRodada(null);
        }
        if (c.getAcumula() == null) {
            c.setAcumula(false);
        }
        if (c.getJogadorPodeAplicar() == null) {
            c.setJogadorPodeAplicar(false);
        }
        conferirEfeitos(c);
    }

    private void conferirEfeitos(CondicaoConfig c) {
        List<EfeitoAlvo> efeitos = c.getEfeitos();
        if (efeitos.size() > EFEITOS_MAXIMOS) {
            throw new BusinessException(ValidationMessages.Condicao.EFEITOS_DEMAIS);
        }
        if (efeitos.isEmpty()) {
            return;
        }
        Map<AlvoEfeito, Map<Long, String>> nomes = nomesDosAlvos.doJogo(c.getJogo().getId());
        Set<String> alvos = new HashSet<>();
        for (EfeitoAlvo efeito : efeitos) {
            if (efeito == null || efeito.getAlvo() == null) {
                throw new BusinessException(ValidationMessages.Condicao.EFEITO_SEM_ALVO);
            }
            if (efeito.getValor() == 0 || efeito.getValor() < -VALOR_MAXIMO || efeito.getValor() > VALOR_MAXIMO) {
                throw new BusinessException(ValidationMessages.Condicao.EFEITO_VALOR_ZERO);
            }
            if (!efeito.getAlvo().temConfig()) {
                efeito.setAlvoConfigId(null);
            } else if (efeito.getAlvoConfigId() == null
                    || !nomes.get(efeito.getAlvo()).containsKey(efeito.getAlvoConfigId())) {
                throw new BusinessException(ValidationMessages.Condicao.EFEITO_ALVO_INEXISTENTE);
            }
            if (!alvos.add(efeito.getAlvo() + ":" + efeito.getAlvoConfigId())) {
                throw new BusinessException(ValidationMessages.Condicao.EFEITO_ALVO_REPETIDO);
            }
        }
    }

    private void exigirPartes(Long jogoId, List<EfeitoAlvo> efeitos, List<EfeitoAlvo> jaEstavam) {
        for (EfeitoAlvo efeito : efeitos) {
            ParteDoJogo parte = ParteDoJogo.doAlvo(efeito.getAlvo());
            if (parte != null && jaEstavam.stream().noneMatch(a -> a.getAlvo() == efeito.getAlvo())) {
                partesDoJogoService.exigir(jogoId, parte);
            }
        }
    }
}
