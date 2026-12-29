package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemEfeitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemRequisitoRequest;
import br.com.hydroom.rpg.fichacontrolador.service.Tags;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;

import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.RaridadeItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.TipoItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RaridadeItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.TipoItemConfigRepository;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hydroom.rpg.fichacontrolador.service.CargaService;
import br.com.hydroom.rpg.fichacontrolador.service.ImagemDeCadastroService;
import java.util.List;
import java.util.Set;

/**
 * Service para gerenciamento de configurações de itens.
 *
 * <p>Valida unicidade de nome por jogo, que raridade e tipo pertencem ao mesmo jogo,
 * e gerencia o CRUD completo de ItemConfig.</p>
 */
@Service
@Transactional(readOnly = true)
@Slf4j
public class ItemConfigService extends AbstractConfiguracaoService<ItemConfig, ItemConfigRepository> {

    private final RaridadeItemConfigRepository raridadeRepository;
    private final TipoItemConfigRepository tipoRepository;
    private final CargaService cargaService;
    private final ImagemDeCadastroService imagens;
    private final ItemEfeitoService efeitoService;
    private final ItemRequisitoService requisitoService;
    private final RecalculoFichasService recalculoDoItem;

    public ItemConfigService(
            ItemConfigRepository repository,
            RaridadeItemConfigRepository raridadeRepository,
            TipoItemConfigRepository tipoRepository,
            CargaService cargaService,
            ImagemDeCadastroService imagens,
            ItemEfeitoService efeitoService,
            ItemRequisitoService requisitoService,
            RecalculoFichasService recalculoDoItem) {
        super(repository, "ItemConfig");
        this.cargaService = cargaService;
        this.raridadeRepository = raridadeRepository;
        this.tipoRepository = tipoRepository;
        this.imagens = imagens;
        this.efeitoService = efeitoService;
        this.requisitoService = requisitoService;
        this.recalculoDoItem = recalculoDoItem;
    }

    /**
     * O item do catálogo só mexe nas fichas quando o peso muda, e só onde o excesso penaliza.
     * Criar não recalcula (ninguém o carrega) nem excluir (o que está em uso não sai).
     */
    @Override
    protected boolean atualizacaoAfetaCalculo(ItemConfig existente, ItemConfig atualizado) {
        return atualizado.getPeso() != null
                && (existente.getPeso() == null || atualizado.getPeso().compareTo(existente.getPeso()) != 0)
                && cargaService.pesa(existente.getJogo().getId());
    }

    @Override
    public List<ItemConfig> listar(Long jogoId) {
        log.debug("Listando itens para jogo ID: {}", jogoId);
        return repository.findByJogoIdOrderByOrdemExibicao(jogoId);
    }

    /**
     * Cria um ItemConfig, preenchendo {@code ordemExibicao} automaticamente
     * como {@code MAX + 1} se o valor não for informado (null ou 0).
     */
    @Override
    @Transactional
    public ItemConfig criar(ItemConfig configuracao) {
        if (configuracao.getOrdemExibicao() == 0) {
            configuracao.setOrdemExibicao(
                calcularProximaOrdemExibicao(configuracao.getJogo().getId(), "ItemConfig"));
        }
        configuracao.setTags(Tags.limpar(configuracao.getTags()));
        return super.criar(configuracao);
    }

    /**
     * Cria o item já com efeitos e requisitos, numa transação só: um inválido desfaz tudo.
     * Lista nula fica como na criação simples. Lista informada é a do item, mesmo quando o
     * nome traz de volta um excluído.
     */
    @Transactional
    public ItemConfig criarCompleto(ItemConfig configuracao, List<ItemEfeitoRequest> efeitos,
                                    List<ItemRequisitoRequest> requisitos) {
        ItemConfig item = criar(configuracao);
        if (efeitos != null) {
            item.getEfeitos().clear();
            // Um recálculo só, no fim, e não um por efeito
            recalculoDoItem.umaVezSo(() -> efeitos.forEach(
                    efeito -> item.getEfeitos().add(efeitoService.adicionarEfeito(item.getId(), efeito))));
        }
        if (requisitos != null) {
            item.getRequisitos().clear();
            requisitos.forEach(requisito ->
                    item.getRequisitos().add(requisitoService.adicionarRequisito(item.getId(), requisito)));
        }
        Hibernate.initialize(item.getEfeitos());
        Hibernate.initialize(item.getRequisitos());
        return item;
    }

    /**
     * Busca ItemConfig por ID carregando efeitos e requisitos (evita LazyInitializationException).
     *
     * <p>Usa JOIN FETCH para efeitos e inicializa requisitos separadamente
     * para evitar MultipleBagFetchException.</p>
     */
    @Override
    public ItemConfig buscarPorId(Long id) {
        log.debug("Buscando ItemConfig ID: {}", id);
        ItemConfig item = repository.findByIdWithEfeitos(id)
            .orElseThrow(() -> new ResourceNotFoundException("ItemConfig", id));
        Hibernate.initialize(item.getRequisitos());
        return item;
    }

    /** Excluído fica sem imagem: recriar com o mesmo nome não traz a antiga. */
    @Override
    @Transactional
    public void deletar(Long id) {
        ItemConfig registro = imagens.travar(ItemConfig.class, id);
        super.deletar(id);
        imagens.soltar(ItemConfig.class, registro);
    }

    @Override
    protected void validarAntesCriar(ItemConfig configuracao) {
        if (repository.existsByJogoIdAndNomeIgnoreCase(configuracao.getJogo().getId(), configuracao.getNome())) {
            throw new ConflictException("Já existe um item com o nome '" + configuracao.getNome() + "' neste jogo");
        }
        validarRaridadeEhDoMesmoJogo(configuracao);
        validarTipoEhDoMesmoJogo(configuracao);
    }

    @Override
    protected void validarAntesAtualizar(ItemConfig existente, ItemConfig atualizado) {
        if (atualizado.getNome() != null && !existente.getNome().equalsIgnoreCase(atualizado.getNome())) {
            if (repository.existsByJogoIdAndNomeIgnoreCaseAndIdNot(
                    existente.getJogo().getId(), atualizado.getNome(), existente.getId())) {
                throw new ConflictException("Já existe um item com o nome '" + atualizado.getNome() + "' neste jogo");
            }
        }
        if (atualizado.getRaridade() != null) {
            validarRaridadeEhDoMesmoJogo(atualizado.getRaridade().getId(), existente.getJogo().getId());
        }
        if (atualizado.getTipo() != null) {
            validarTipoEhDoMesmoJogo(atualizado.getTipo().getId(), existente.getJogo().getId());
        }
    }

    @Override
    protected void atualizarCampos(ItemConfig existente, ItemConfig atualizado) {
        if (atualizado.getNome() != null) {
            existente.setNome(atualizado.getNome());
        }
        if (atualizado.getRaridade() != null) {
            existente.setRaridade(atualizado.getRaridade());
        }
        if (atualizado.getTipo() != null) {
            existente.setTipo(atualizado.getTipo());
        }
        if (atualizado.getPeso() != null) {
            existente.setPeso(atualizado.getPeso());
        }
        existente.setValor(atualizado.getValor());
        existente.setDuracaoPadrao(atualizado.getDuracaoPadrao());
        if (atualizado.getNivelMinimo() > 0) {
            existente.setNivelMinimo(atualizado.getNivelMinimo());
        }
        existente.setPropriedades(atualizado.getPropriedades());
        existente.setDescricao(atualizado.getDescricao());
        existente.setIcone(atualizado.getIcone());
        existente.setTags(Tags.limpar(atualizado.getTags()));
        if (atualizado.getOrdemExibicao() > 0) {
            existente.setOrdemExibicao(atualizado.getOrdemExibicao());
        }
    }

    /** O restaurado preserva as coleções: sem isto as tags antigas voltariam. */
    @Override
    protected void copiarSubRegistros(ItemConfig restaurado, ItemConfig nova) {
        restaurado.setTags(nova.getTags());
    }

    /**
     * Listagem paginada com filtros opcionais por nome, raridade e categoria.
     *
     * <p>O parâmetro {@code nomeQuery} é pré-processado aqui para evitar
     * {@code LOWER(null)} no PostgreSQL ({@code function lower(bytea) does not exist}).
     * Se nulo ou vazio, passa {@code null} ao repositório (sem filtro de nome).
     * Se informado, converte para {@code "%termo%"} em lowercase antes de passar.</p>
     */
    public Page<ItemConfig> listarComFiltros(
            Long jogoId, String nomeQuery, Long raridadeId, CategoriaItem categoriaItem, Pageable pageable) {
        return listarComFiltros(jogoId, nomeQuery, raridadeId, categoriaItem, Set.of(), pageable);
    }

    /** O filtro dos escondidos vai na consulta, para a contagem e as páginas baterem. */
    public Page<ItemConfig> listarComFiltros(
            Long jogoId, String nomeQuery, Long raridadeId, CategoriaItem categoriaItem,
            Set<Long> escondidos, Pageable pageable) {
        log.debug("Listando itens do jogo {} com filtros: nome={}, raridade={}, categoria={}",
            jogoId, nomeQuery, raridadeId, categoriaItem);
        String nomeLike = (nomeQuery != null && !nomeQuery.isBlank())
            ? "%" + nomeQuery.toLowerCase() + "%"
            : null;
        return repository.findByJogoIdWithFilters(jogoId, nomeLike, raridadeId, categoriaItem,
                escondidos.isEmpty() ? List.of(-1L) : escondidos, pageable);
    }

    /**
     * Busca RaridadeItemConfig por ID ou lança ResourceNotFoundException.
     */
    public RaridadeItemConfig buscarRaridade(Long raridadeId, Long jogoId) {
        return raridadeRepository.findById(raridadeId)
            .filter(doJogo(jogoId))
            .orElseThrow(() -> new ResourceNotFoundException("RaridadeItemConfig", raridadeId));
    }

    /**
     * Busca TipoItemConfig por ID ou lança ResourceNotFoundException.
     */
    public TipoItemConfig buscarTipo(Long tipoId, Long jogoId) {
        return tipoRepository.findById(tipoId)
            .filter(doJogo(jogoId))
            .orElseThrow(() -> new ResourceNotFoundException("TipoItemConfig", tipoId));
    }

    // ===== HELPERS PRIVADOS =====

    private void validarRaridadeEhDoMesmoJogo(ItemConfig configuracao) {
        if (configuracao.getRaridade() != null) {
            validarRaridadeEhDoMesmoJogo(configuracao.getRaridade().getId(), configuracao.getJogo().getId());
        }
    }

    private void validarRaridadeEhDoMesmoJogo(Long raridadeId, Long jogoId) {
        buscarRaridade(raridadeId, jogoId);
    }

    private void validarTipoEhDoMesmoJogo(ItemConfig configuracao) {
        if (configuracao.getTipo() != null) {
            validarTipoEhDoMesmoJogo(configuracao.getTipo().getId(), configuracao.getJogo().getId());
        }
    }

    private void validarTipoEhDoMesmoJogo(Long tipoId, Long jogoId) {
        buscarTipo(tipoId, jogoId);
    }
}
