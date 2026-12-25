package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.BaseEntity;
import br.com.hydroom.rpg.fichacontrolador.model.ConfiguracaoEntity;
import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Classe abstrata base para serviços de configuração.
 *
 * <p>Implementa a lógica comum de CRUD para todas as configurações do sistema.
 * Services específicas devem estender esta classe e implementar validações customizadas.</p>
 *
 * @param <T> Tipo da entidade de configuração
 * @param <R> Tipo do repositório
 * @author Ficha Controlador Team
 * @since 1.0
 */
@Slf4j
@Transactional(readOnly = true)
public abstract class AbstractConfiguracaoService<T extends BaseEntity & ConfiguracaoEntity, R extends JpaRepository<T, Long>>
        implements BaseConfiguracaoService<T> {

    protected final R repository;
    protected final String entityName;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    protected UsoConfiguracaoService usoConfiguracao;

    @Autowired
    private RegistrosExcluidos registrosExcluidos;

    @Autowired
    private RecalculoFichasService recalculoFichas;

    @Autowired
    private Eventos eventos;

    protected AbstractConfiguracaoService(R repository, String entityName) {
        this.repository = repository;
        this.entityName = entityName;
    }

    @Override
    public T buscarPorId(Long id) {
        log.debug("Buscando {} ID: {}", entityName, id);
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(entityName, id));
    }

    /** Para id citado no corpo de um pedido: o de outro jogo é o mesmo 404 do inexistente. */
    public T buscarDoJogo(Long id, Long jogoId) {
        return repository.findById(id)
                .filter(doJogo(jogoId))
                .orElseThrow(() -> new ResourceNotFoundException(entityName, id));
    }

    @Override
    @Transactional
    public T criar(T configuracao) {
        log.info("Criando {} '{}'", entityName, getEntityIdentifier(configuracao));

        validarAntesCriar(configuracao);
        T restaurado = registrosExcluidos.restaurar(configuracao);
        configuracao.restore();
        if (restaurado != null) {
            copiarSubRegistros(restaurado, configuracao);
        }

        T saved = repository.save(restaurado != null ? restaurado : configuracao);
        recalcularSeAfeta(saved);
        log.info("{} criado com sucesso: ID {}", entityName, saved.getId());
        eventos.regras(saved.getJogo().getId());
        return saved;
    }

    /** Para quem recebe sub-registros já no cadastro: passá-los ao registro restaurado. */
    protected void copiarSubRegistros(T restaurado, T nova) {
        // Default: a configuração não recebe sub-registros no cadastro
    }

    /**
     * Calcula a próxima ordem de exibição para o jogo informado.
     *
     * <p>Retorna {@code MAX(ordemExibicao) + 1}. Se não houver registros ainda, retorna 1.
     * Deve ser chamado pelo serviço concreto em {@link #validarAntesCriar} ou em override de
     * {@code criar()}, mas apenas para entidades que possuem o campo {@code ordemExibicao}.</p>
     *
     * @param jogoId            ID do jogo
     * @param entitySimpleName  Nome simples da classe JPA (ex: {@code "AtributoConfig"})
     * @return Próxima ordem de exibição disponível (sempre >= 1)
     */
    protected int calcularProximaOrdemExibicao(Long jogoId, String entitySimpleName) {
        Integer max = entityManager.createQuery(
                "SELECT MAX(e.ordemExibicao) FROM " + entitySimpleName + " e WHERE e.jogo.id = :jogoId",
                Integer.class)
            .setParameter("jogoId", jogoId)
            .getSingleResult();
        return max != null ? max + 1 : 1;
    }

    @Override
    @Transactional
    public T atualizar(Long id, T configuracaoAtualizada) {
        log.info("Atualizando {} ID: {}", entityName, id);

        // O controller altera a instância gerenciada: sem soltá-la, a busca devolve a mesma
        // e toda comparação "mudou?" responde que não.
        if (entityManager.contains(configuracaoAtualizada)) {
            entityManager.detach(configuracaoAtualizada);
        }
        T configuracao = buscarPorId(id);
        validarAntesAtualizar(configuracao, configuracaoAtualizada);
        // Antes de copiar os campos: depois, a consulta gravaria a mudança e bateria na chave única
        registrosExcluidos.liberar(configuracaoAtualizada);
        // Antes de copiar os campos, enquanto os valores antigos ainda estão lá
        boolean recalcula = atualizacaoAfetaCalculo(configuracao, configuracaoAtualizada);
        atualizarCampos(configuracao, configuracaoAtualizada);

        T saved = repository.save(configuracao);
        if (recalcula) {
            recalcularFichas(recalculoFichas, saved.getJogo().getId());
        }
        log.info("{} atualizado com sucesso: ID {}", entityName, saved.getId());
        eventos.regras(saved.getJogo().getId());
        return saved;
    }

    @Override
    @Transactional
    public void deletar(Long id) {
        log.info("Deletando {} ID: {}", entityName, id);

        T configuracao = buscarPorId(id);
        validarAntesExcluir(configuracao);
        configuracao.delete();
        repository.save(configuracao);
        recalcularSeAfeta(configuracao);

        log.info("{} deletado com sucesso: ID {}", entityName, id);
        eventos.regras(configuracao.getJogo().getId());
    }

    /** Recusa a exclusão do que ainda está em uso. */
    protected void validarAntesExcluir(T configuracao) {
        usoConfiguracao.exigirSemUso(configuracao);
    }

    /** {@code true} quando mudar esta configuração muda os números das fichas. */
    protected boolean afetaCalculo() {
        return false;
    }

    /** Para quem só muda os números das fichas quando um campo específico muda. */
    protected boolean atualizacaoAfetaCalculo(T existente, T atualizado) {
        return afetaCalculo();
    }

    private void recalcularSeAfeta(T configuracao) {
        if (afetaCalculo()) {
            recalcularFichas(recalculoFichas, configuracao.getJogo().getId());
        }
    }

    protected void recalcularFichas(RecalculoFichasService recalculo, Long jogoId) {
        recalculo.recalcular(jogoId);
    }

    /**
     * Obtém identificador da entidade para logs.
     * Subclasses podem sobrescrever para retornar informação mais específica.
     *
     * @param configuracao Configuração
     * @return String identificadora
     */
    protected String getEntityIdentifier(T configuracao) {
        return configuracao.getId() != null ? configuracao.getId().toString() : "nova";
    }

    /**
     * Valida a configuração antes de criar.
     * Subclasses devem sobrescrever para adicionar validações específicas.
     *
     * @param configuracao Configuração a ser validada
     * @throws ConflictException se houver conflito
     */
    protected void validarAntesCriar(T configuracao) {
        // Default: sem validação adicional
    }

    /**
     * Valida a configuração antes de atualizar.
     * Subclasses devem sobrescrever para adicionar validações específicas.
     *
     * @param configuracaoExistente Configuração existente no banco
     * @param configuracaoAtualizada Configuração com novos dados
     * @throws ConflictException se houver conflito
     */
    protected void validarAntesAtualizar(T configuracaoExistente, T configuracaoAtualizada) {
        // Default: sem validação adicional
    }

    /**
     * Atualiza os campos da entidade existente com os valores da entidade atualizada.
     * Subclasses DEVEM implementar este método.
     *
     * @param configuracaoExistente Configuração existente no banco
     * @param configuracaoAtualizada Configuração com novos dados
     */
    protected abstract void atualizarCampos(T configuracaoExistente, T configuracaoAtualizada);
}
