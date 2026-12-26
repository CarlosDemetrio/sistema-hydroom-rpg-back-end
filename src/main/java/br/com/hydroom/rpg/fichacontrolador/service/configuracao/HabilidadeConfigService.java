package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.Tags;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service para gerenciamento de configurações de habilidades.
 *
 * <p>Habilidades podem ser criadas, editadas e deletadas por MESTRE e JOGADOR.</p>
 */
@Service
@Transactional(readOnly = true)
@Slf4j
public class HabilidadeConfigService
        extends AbstractConfiguracaoService<HabilidadeConfig, HabilidadeConfigRepository> {

    public HabilidadeConfigService(HabilidadeConfigRepository repository) {
        super(repository, "HabilidadeConfig");
    }

    @Override
    public List<HabilidadeConfig> listar(Long jogoId) {
        log.debug("Listando habilidades para jogo ID: {}", jogoId);
        return repository.findByJogoIdOrderByOrdemExibicao(jogoId);
    }

    /**
     * Cria um HabilidadeConfig, preenchendo {@code ordemExibicao} automaticamente
     * como {@code MAX + 1} se o valor não for informado (null ou 0).
     */
    @Override
    @Transactional
    public HabilidadeConfig criar(HabilidadeConfig configuracao) {
        configuracao.setCustoEssencia(semZero(configuracao.getCustoEssencia()));
        if (configuracao.getOrdemExibicao() == null || configuracao.getOrdemExibicao() == 0) {
            configuracao.setOrdemExibicao(
                calcularProximaOrdemExibicao(configuracao.getJogo().getId(), "HabilidadeConfig"));
        }
        configuracao.setTags(Tags.limpar(configuracao.getTags()));
        configuracao.setBadalares(nomes(configuracao.getBadalares()));
        return super.criar(configuracao);
    }

    @Override
    protected void validarAntesCriar(HabilidadeConfig configuracao) {
        if (repository.existsByJogoIdAndNomeIgnoreCase(
                configuracao.getJogo().getId(), configuracao.getNome())) {
            throw new ConflictException(
                "Já existe uma habilidade com o nome '" + configuracao.getNome() + "' neste jogo");
        }
    }

    @Override
    protected void validarAntesAtualizar(HabilidadeConfig existente, HabilidadeConfig atualizado) {
        if (atualizado.getNome() != null && !existente.getNome().equalsIgnoreCase(atualizado.getNome())) {
            if (repository.existsByJogoIdAndNomeIgnoreCase(
                    existente.getJogo().getId(), atualizado.getNome())) {
                throw new ConflictException(
                    "Já existe uma habilidade com o nome '" + atualizado.getNome() + "' neste jogo");
            }
        }
    }

    @Override
    protected void atualizarCampos(HabilidadeConfig existente, HabilidadeConfig atualizado) {
        if (atualizado.getNome() != null) {
            existente.setNome(atualizado.getNome());
        }
        existente.setDescricao(atualizado.getDescricao());
        existente.setTags(Tags.limpar(atualizado.getTags()));
        existente.setBadalares(nomes(atualizado.getBadalares()));
        existente.setDanoEfeito(atualizado.getDanoEfeito());
        existente.setCustoEssencia(semZero(atualizado.getCustoEssencia()));
        if (atualizado.getOrdemExibicao() != null) {
            existente.setOrdemExibicao(atualizado.getOrdemExibicao());
        }
    }

    /** O restaurado preserva as coleções: sem isto as tags antigas voltariam. */
    @Override
    protected void copiarSubRegistros(HabilidadeConfig restaurado, HabilidadeConfig nova) {
        restaurado.setTags(nova.getTags());
        restaurado.setBadalares(nova.getBadalares());
    }

    /** Um nome por linha na coluna: sem quebra dentro do nome e sem repetido. */
    public static List<String> nomes(List<String> nomes) {
        return nomes == null ? new ArrayList<>() : nomes.stream()
                .filter(n -> n != null && !n.isBlank())
                .map(n -> n.replaceAll("\\s+", " ").strip())
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /** Custo zero é o mesmo que não gastar. */
    public static Integer semZero(Integer custo) {
        return custo != null && custo == 0 ? null : custo;
    }
}
