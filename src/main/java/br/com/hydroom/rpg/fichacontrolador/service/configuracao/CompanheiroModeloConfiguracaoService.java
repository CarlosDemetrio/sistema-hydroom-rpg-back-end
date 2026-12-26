package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;

import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloAtributo;
import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.CompanheiroModeloConfigRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Cadastro dos modelos de companheiro. */
@Service
@Transactional(readOnly = true)
@Slf4j
public class CompanheiroModeloConfiguracaoService
        extends AbstractConfiguracaoService<CompanheiroModeloConfig, CompanheiroModeloConfigRepository> {

    @Autowired
    private ConfiguracaoAtributoRepository atributoRepository;

    public CompanheiroModeloConfiguracaoService(CompanheiroModeloConfigRepository repository) {
        super(repository, "CompanheiroModeloConfig");
    }

    @Override
    public CompanheiroModeloConfig buscarPorId(Long id) {
        return repository.findByIdWithValores(id)
                .orElseThrow(() -> new ResourceNotFoundException("CompanheiroModeloConfig", id));
    }

    @Override
    public List<CompanheiroModeloConfig> listar(Long jogoId) {
        log.debug("Listando modelos de companheiro para jogo ID: {}", jogoId);
        return repository.findByJogoIdOrderByOrdemExibicao(jogoId);
    }

    /**
     * Cria um CompanheiroModeloConfig, preenchendo {@code ordemExibicao} automaticamente
     * como {@code MAX + 1} se o valor não for informado (null ou 0).
     */
    @Override
    @Transactional
    public CompanheiroModeloConfig criar(CompanheiroModeloConfig configuracao) {
        if (configuracao.getOrdemExibicao() == null || configuracao.getOrdemExibicao() == 0) {
            configuracao.setOrdemExibicao(
                calcularProximaOrdemExibicao(configuracao.getJogo().getId(), "CompanheiroModeloConfig"));
        }
        return super.criar(configuracao);
    }

    @Override
    protected void copiarSubRegistros(CompanheiroModeloConfig restaurado, CompanheiroModeloConfig nova) {
        copiarValores(restaurado, nova.getValoresAtributo());
    }

    @Override
    protected void validarAntesCriar(CompanheiroModeloConfig configuracao) {
        validateUniqueNome(configuracao.getNome(), configuracao.getJogo().getId());
    }

    @Override
    protected void validarAntesAtualizar(CompanheiroModeloConfig existente, CompanheiroModeloConfig atualizado) {
        if (atualizado.getNome() != null && !atualizado.getNome().equalsIgnoreCase(existente.getNome())) {
            validateUniqueNome(atualizado.getNome(), existente.getJogo().getId());
        }
    }

    @Override
    protected void atualizarCampos(CompanheiroModeloConfig existente, CompanheiroModeloConfig atualizado) {
        if (atualizado.getNome() != null) {
            existente.setNome(atualizado.getNome());
        }
        existente.setDescricao(atualizado.getDescricao());
        if (atualizado.getOrdemExibicao() != null) {
            existente.setOrdemExibicao(atualizado.getOrdemExibicao());
        }
        copiarValores(existente, atualizado.getValoresAtributo());
    }

    /**
     * Atualiza linha a linha por atributo. Apagar tudo e reinserir esbarra na chave única
     * (dificuldade, atributo), porque o Hibernate insere antes de excluir.
     */
    private void copiarValores(CompanheiroModeloConfig existente, List<CompanheiroModeloAtributo> novos) {
        java.util.Map<Long, CompanheiroModeloAtributo> porAtributo = new java.util.LinkedHashMap<>();
        novos.forEach(v -> porAtributo.put(v.getAtributoConfig().getId(), v));

        existente.getValoresAtributo().removeIf(v -> !porAtributo.containsKey(v.getAtributoConfig().getId()));
        existente.getValoresAtributo().forEach(v -> {
            CompanheiroModeloAtributo novo = porAtributo.remove(v.getAtributoConfig().getId());
            v.setValorBase(novo.getValorBase());
            v.setPorNivel(novo.getPorNivel());
        });
        porAtributo.forEach((atributoId, novo) -> existente.getValoresAtributo().add(CompanheiroModeloAtributo.builder()
            .companheiroModeloConfig(existente)
            .atributoConfig(buscarAtributo(atributoId, existente.getJogo().getId()))
            .valorBase(novo.getValorBase())
            .porNivel(novo.getPorNivel())
            .build()));
    }

    /** Troca a lista sem perder a referência que o Hibernate acompanha. */
    public void substituirValoresAtributo(CompanheiroModeloConfig config, List<CompanheiroModeloAtributo> novosValores) {
        config.getValoresAtributo().clear();
        config.getValoresAtributo().addAll(novosValores);
    }

    /**
     * Carrega AtributoConfig por ID, validando existência.
     */
    public AtributoConfig buscarAtributo(Long atributoId, Long jogoId) {
        return atributoRepository.findById(atributoId)
                .filter(doJogo(jogoId))
                .orElseThrow(() -> new ResourceNotFoundException("AtributoConfig", atributoId));
    }

    private void validateUniqueNome(String nome, Long jogoId) {
        if (repository.existsByJogoIdAndNomeIgnoreCase(jogoId, nome)) {
            throw new ConflictException("Já existe um modelo de companheiro com o nome '" + nome + "' neste jogo");
        }
    }
}
