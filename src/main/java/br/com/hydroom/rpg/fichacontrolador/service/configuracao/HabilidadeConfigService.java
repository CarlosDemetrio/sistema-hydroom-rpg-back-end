package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo;
import br.com.hydroom.rpg.fichacontrolador.service.Tags;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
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

    private final ConfiguracaoClasseRepository classeRepository;
    private final AuthorizationService authz;

    public HabilidadeConfigService(HabilidadeConfigRepository repository,
                                   ConfiguracaoClasseRepository classeRepository, AuthorizationService authz) {
        super(repository, "HabilidadeConfig");
        this.classeRepository = classeRepository;
        this.authz = authz;
    }

    /**
     * Põe classe, nível e evolução, que o mapper deixa de fora. Nulo mantém o que está; lista vazia e
     * zero limpam. Só o Mestre muda.
     */
    public void ligar(HabilidadeConfig habilidade, Long jogoId, List<Long> classeIds, Integer nivelMinimo,
                      Long evoluiDeId) {
        List<Long> classes = classeIds == null ? habilidade.getClasseIds()
                : classeIds.stream().filter(Objects::nonNull).distinct()
                        .collect(Collectors.toCollection(ArrayList::new));
        Integer nivel = nivelMinimo == null ? habilidade.getNivelMinimo() : semZero(nivelMinimo);
        Long anteriorAtual = habilidade.getEvoluiDe() == null ? null : habilidade.getEvoluiDe().getId();
        Long anterior = evoluiDeId == null ? anteriorAtual : evoluiDeId == 0 ? null : evoluiDeId;

        boolean mudaAnterior = !Objects.equals(anterior, anteriorAtual);
        if (!mudaAnterior && Objects.equals(nivel, habilidade.getNivelMinimo())
                && Set.copyOf(classes).equals(Set.copyOf(habilidade.getClasseIds()))) {
            return;
        }
        if (!authz.isMestreNoJogo(jogoId)) {
            throw new ForbiddenException(ValidationMessages.Habilidade.SO_O_MESTRE_DEFINE);
        }
        classes.stream()
                .filter(id -> !habilidade.getClasseIds().contains(id))
                .forEach(id -> classeRepository.findById(id).filter(MesmoJogo.doJogo(jogoId))
                        .orElseThrow(() -> new ResourceNotFoundException("ClassePersonagem", id)));
        if (mudaAnterior) {
            habilidade.setEvoluiDe(anterior == null ? null : semVolta(habilidade, buscarDoJogo(anterior, jogoId)));
        }
        habilidade.setClasseIds(classes);
        habilidade.setNivelMinimo(nivel);
    }

    private static HabilidadeConfig semVolta(HabilidadeConfig habilidade, HabilidadeConfig anterior) {
        Set<Long> vistas = new HashSet<>();
        for (HabilidadeConfig a = anterior; a != null && vistas.add(a.getId()); a = a.getEvoluiDe()) {
            if (a.getId().equals(habilidade.getId())) {
                throw new BusinessException(ValidationMessages.Habilidade.EVOLUCAO_EM_CIRCULO);
            }
        }
        return anterior;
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
        copiarProgressao(atualizado, existente);
        if (atualizado.getOrdemExibicao() != null) {
            existente.setOrdemExibicao(atualizado.getOrdemExibicao());
        }
    }

    /** O restaurado preserva as coleções: sem isto as tags antigas voltariam. */
    @Override
    protected void copiarSubRegistros(HabilidadeConfig restaurado, HabilidadeConfig nova) {
        restaurado.setTags(nova.getTags());
        restaurado.setBadalares(nova.getBadalares());
        copiarProgressao(nova, restaurado);
    }

    private static void copiarProgressao(HabilidadeConfig de, HabilidadeConfig para) {
        para.setClasseIds(new ArrayList<>(de.getClasseIds()));
        para.setNivelMinimo(de.getNivelMinimo());
        para.setEvoluiDe(de.getEvoluiDe());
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
