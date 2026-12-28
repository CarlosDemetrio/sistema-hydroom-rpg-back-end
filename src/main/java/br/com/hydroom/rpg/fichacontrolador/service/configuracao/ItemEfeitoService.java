package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.FormulaValidationResult;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.service.RegraEfeitoItem;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemEfeitoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.AptidaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.BonusConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.BonusConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemEfeitoRepository;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Dadiva;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.CondicaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Service para gerenciamento de efeitos de itens.
 *
 * <p>Valida os campos condicionais obrigatórios conforme o tipoEfeito,
 * a pertinência dos alvos ao mesmo jogo do item e a validade de fórmulas customizadas.</p>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ItemEfeitoService {

    private final ItemEfeitoRepository efeitoRepository;
    private final ItemConfigRepository itemConfigRepository;
    private final ConfiguracaoAtributoRepository atributoRepository;
    private final ConfiguracaoAptidaoRepository aptidaoRepository;
    private final BonusConfigRepository bonusRepository;
    private final RegraEfeitoItem regraEfeitoItem;
    private final RecalculoFichasService recalculoFichas;
    private final Eventos eventos;
    private final VantagemConfigRepository vantagemRepository;
    private final CondicaoConfigRepository condicaoRepository;
    private final HabilidadeConfigRepository habilidadeRepository;
    private final PartesDoJogoService partes;

    /**
     * Lista todos os efeitos de um item.
     */
    public List<ItemEfeito> listarEfeitos(Long itemConfigId) {
        if (!itemConfigRepository.existsById(itemConfigId)) {
            throw new ResourceNotFoundException("ItemConfig", itemConfigId);
        }
        return efeitoRepository.findByItemConfigId(itemConfigId);
    }

    /**
     * Adiciona um novo efeito a um item.
     */
    @Transactional
    public ItemEfeito adicionarEfeito(Long itemConfigId, ItemEfeitoRequest request) {
        ItemConfig item = itemConfigRepository.findById(itemConfigId)
            .orElseThrow(() -> new ResourceNotFoundException("ItemConfig", itemConfigId));

        Long jogoId = item.getJogo().getId();

        ItemEfeito efeito = ItemEfeito.builder()
            .itemConfig(item)
            .tipoEfeito(request.tipoEfeito())
            .valorFixo(request.valorFixo())
            .formula(request.formula())
            .descricaoEfeito(request.descricaoEfeito())
            .alvoFormula(request.alvoFormula())
            .dadoNome(request.dadoNome())
            .dadoFaces(request.dadoFaces())
            .dadoQuantidade(request.dadoQuantidade())
            .build();

        if (request.tipoEfeito().daAlgo()) {
            partes.exigir(jogoId, ParteDoJogo.ITENS_QUE_DAO);
        }

        resolverAlvo(efeito, request, jogoId);
        validarCamposObrigatorios(efeito, jogoId);

        log.debug("Adicionando efeito {} ao item ID: {}", request.tipoEfeito(), itemConfigId);
        ItemEfeito salvo = efeitoRepository.save(efeito);
        recalculoFichas.recalcular(jogoId);
        eventos.regras(jogoId);
        return salvo;
    }

    /**
     * Atualiza um efeito existente de um item.
     */
    @Transactional
    public ItemEfeito atualizarEfeito(Long itemConfigId, Long efeitoId, ItemEfeitoRequest request) {
        ItemEfeito efeito = efeitoRepository.findById(efeitoId)
            .orElseThrow(() -> new ResourceNotFoundException("ItemEfeito", efeitoId));

        if (!efeito.getItemConfig().getId().equals(itemConfigId)) {
            throw new ValidationException("O efeito não pertence ao item informado");
        }

        Long jogoId = efeito.getItemConfig().getJogo().getId();

        // Com a parte desligada não nasce efeito novo, mas o que já existe continua editável
        if (request.tipoEfeito().daAlgo() && !efeito.getTipoEfeito().daAlgo()) {
            partes.exigir(jogoId, ParteDoJogo.ITENS_QUE_DAO);
        }

        efeito.setTipoEfeito(request.tipoEfeito());
        efeito.setValorFixo(request.valorFixo());
        efeito.setFormula(request.formula());
        efeito.setDescricaoEfeito(request.descricaoEfeito());
        efeito.setAlvoFormula(request.alvoFormula());
        efeito.setDadoNome(request.dadoNome());
        efeito.setDadoFaces(request.dadoFaces());
        efeito.setDadoQuantidade(request.dadoQuantidade());
        efeito.setAtributoAlvo(null);
        efeito.setAptidaoAlvo(null);
        efeito.setBonusAlvo(null);
        efeito.setDadiva(null);

        resolverAlvo(efeito, request, jogoId);
        validarCamposObrigatorios(efeito, jogoId);

        log.debug("Atualizando efeito ID: {} do item ID: {}", efeitoId, itemConfigId);
        ItemEfeito salvo = efeitoRepository.save(efeito);
        recalculoFichas.recalcular(jogoId);
        eventos.regras(jogoId);
        return salvo;
    }

    /**
     * Remove fisicamente um efeito de um item (sem soft delete).
     */
    @Transactional
    public void removerEfeito(Long itemConfigId, Long efeitoId) {
        ItemEfeito efeito = efeitoRepository.findById(efeitoId)
            .orElseThrow(() -> new ResourceNotFoundException("ItemEfeito", efeitoId));

        if (!efeito.getItemConfig().getId().equals(itemConfigId)) {
            throw new ValidationException("O efeito não pertence ao item informado");
        }

        Long jogoId = efeito.getItemConfig().getJogo().getId();
        efeitoRepository.delete(efeito);
        recalculoFichas.recalcular(jogoId);
        log.debug("Efeito ID: {} removido do item ID: {}", efeitoId, itemConfigId);
        eventos.regras(jogoId);
    }

    // ===== HELPERS PRIVADOS =====

    private void resolverAlvo(ItemEfeito efeito, ItemEfeitoRequest request, Long jogoId) {
        switch (request.tipoEfeito()) {
            case BONUS_ATRIBUTO -> {
                if (request.atributoAlvoId() == null) {
                    throw new ValidationException("Escolha o atributo que recebe o bônus.");
                }
                AtributoConfig atributo = atributoRepository.findById(request.atributoAlvoId())
                    .filter(doJogo(jogoId))
                    .orElseThrow(() -> new ResourceNotFoundException("AtributoConfig", request.atributoAlvoId()));
                efeito.setAtributoAlvo(atributo);
            }
            case BONUS_APTIDAO -> {
                if (request.aptidaoAlvoId() == null) {
                    throw new ValidationException("Escolha a aptidão que recebe o bônus.");
                }
                AptidaoConfig aptidao = aptidaoRepository.findById(request.aptidaoAlvoId())
                    .filter(doJogo(jogoId))
                    .orElseThrow(() -> new ResourceNotFoundException("AptidaoConfig", request.aptidaoAlvoId()));
                efeito.setAptidaoAlvo(aptidao);
            }
            case BONUS_DERIVADO -> {
                if (request.bonusAlvoId() == null) {
                    throw new ValidationException("Escolha o bônus que recebe o valor.");
                }
                BonusConfig bonus = bonusRepository.findById(request.bonusAlvoId())
                    .filter(doJogo(jogoId))
                    .orElseThrow(() -> new ResourceNotFoundException("BonusConfig", request.bonusAlvoId()));
                efeito.setBonusAlvo(bonus);
            }
            case FORMULA_CUSTOMIZADA -> {
                // Os três alvos são opcionais aqui: validarFormula confere que há exatamente um
                if (request.atributoAlvoId() != null) {
                    efeito.setAtributoAlvo(atributoRepository.findById(request.atributoAlvoId())
                        .filter(doJogo(jogoId))
                        .orElseThrow(() -> new ResourceNotFoundException("AtributoConfig", request.atributoAlvoId())));
                }
                if (request.aptidaoAlvoId() != null) {
                    efeito.setAptidaoAlvo(aptidaoRepository.findById(request.aptidaoAlvoId())
                        .filter(doJogo(jogoId))
                        .orElseThrow(() -> new ResourceNotFoundException("AptidaoConfig", request.aptidaoAlvoId())));
                }
                if (request.bonusAlvoId() != null) {
                    efeito.setBonusAlvo(bonusRepository.findById(request.bonusAlvoId())
                        .filter(doJogo(jogoId))
                        .orElseThrow(() -> new ResourceNotFoundException("BonusConfig", request.bonusAlvoId())));
                }
            }
            case BONUS_VIDA, BONUS_ESSENCIA, BONUS_CARGA, EFEITO_DADO -> {
                // Sem alvo
            }
            case DA_VANTAGEM -> efeito.setDadiva(daVantagem(request, jogoId));
            case DA_CONDICAO -> efeito.setDadiva(daCondicao(request, jogoId));
            case DA_HABILIDADE -> efeito.setDadiva(daHabilidade(request, jogoId));
        }
    }

    private void validarCamposObrigatorios(ItemEfeito efeito, Long jogoId) {
        // Campos de um tipo ficam em branco nos outros
        if (efeito.getTipoEfeito() != TipoItemEfeito.FORMULA_CUSTOMIZADA) {
            efeito.setFormula(null);
            efeito.setAlvoFormula(null);
        }
        if (efeito.getTipoEfeito() != TipoItemEfeito.EFEITO_DADO) {
            efeito.setDadoNome(null);
            efeito.setDadoFaces(null);
            efeito.setDadoQuantidade(null);
        }
        switch (efeito.getTipoEfeito()) {
            case FORMULA_CUSTOMIZADA -> validarFormula(efeito, jogoId);
            case EFEITO_DADO -> validarDado(efeito);
            case DA_VANTAGEM, DA_CONDICAO, DA_HABILIDADE -> {
                efeito.setValorFixo(null);
                recusarRepetido(efeito);
            }
            default -> {
                if (efeito.getValorFixo() == null) {
                    throw new ValidationException(
                        "Informe o valor do efeito."
                    );
                }
            }
        }
    }

    private Dadiva daVantagem(ItemEfeitoRequest request, Long jogoId) {
        if (request.vantagemAlvoId() == null) {
            throw new ValidationException("Escolha a vantagem que o item dá.");
        }
        VantagemConfig vantagem = vantagemRepository.findById(request.vantagemAlvoId())
            .filter(doJogo(jogoId))
            .orElseThrow(() -> new ResourceNotFoundException("VantagemConfig", request.vantagemAlvoId()));
        if (vantagem.getTipoVantagem() == TipoVantagem.TITULO) {
            throw new ValidationException("Título não pode vir de item.");
        }
        Integer nivel = request.vantagemNivel();
        if (nivel == null || nivel < 1 || nivel > vantagem.getNivelMaximo()) {
            throw new ValidationException("O nível vai de 1 a " + vantagem.getNivelMaximo() + ".");
        }
        return Dadiva.builder().vantagemAlvo(vantagem).vantagemNivel(nivel).build();
    }

    private Dadiva daCondicao(ItemEfeitoRequest request, Long jogoId) {
        if (request.condicaoAlvoId() == null) {
            throw new ValidationException("Escolha a condição que o item dá.");
        }
        CondicaoConfig condicao = condicaoRepository.findById(request.condicaoAlvoId())
            .filter(doJogo(jogoId))
            .orElseThrow(() -> new ResourceNotFoundException("CondicaoConfig", request.condicaoAlvoId()));
        return Dadiva.builder().condicaoAlvo(condicao).build();
    }

    /** Da lista do jogo, ou escrita só neste item: a segunda mora no efeito, não no cadastro. */
    private Dadiva daHabilidade(ItemEfeitoRequest request, Long jogoId) {
        String nome = preenchido(request.habilidadeNome());
        if ((request.habilidadeAlvoId() == null) == (nome == null)) {
            throw new ValidationException("Escolha uma habilidade da lista ou escreva uma só deste item.");
        }
        if (request.habilidadeAlvoId() != null) {
            HabilidadeConfig habilidade = habilidadeRepository.findById(request.habilidadeAlvoId())
                .filter(doJogo(jogoId))
                .orElseThrow(() -> new ResourceNotFoundException("HabilidadeConfig", request.habilidadeAlvoId()));
            return Dadiva.builder().habilidadeAlvo(habilidade).build();
        }
        if (request.habilidadeCusto() != null && request.habilidadeCusto() < 0) {
            throw new ValidationException("O custo de essência não pode ser negativo.");
        }
        return Dadiva.builder().habilidadeNome(nome)
            .habilidadeDano(preenchido(request.habilidadeDano()))
            .habilidadeDescricao(preenchido(request.habilidadeDescricao()))
            .habilidadeCusto(request.habilidadeCusto())
            .build();
    }

    private static String preenchido(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    private void recusarRepetido(ItemEfeito efeito) {
        Object alvo = alvoDaDadiva(efeito);
        boolean repetido = efeitoRepository.findByItemConfigId(efeito.getItemConfig().getId()).stream()
            .filter(outro -> !outro.getId().equals(efeito.getId()) && outro.getTipoEfeito() == efeito.getTipoEfeito())
            .anyMatch(outro -> Objects.equals(alvoDaDadiva(outro), alvo));
        if (repetido) {
            throw new ValidationException("Este item já dá isso.");
        }
    }

    /** O id do cadastro, ou o nome em minúsculas da habilidade escrita só no item. */
    private static Object alvoDaDadiva(ItemEfeito efeito) {
        Dadiva dadiva = efeito.dadivaOuVazia();
        if (dadiva.getVantagemAlvo() != null) {
            return dadiva.getVantagemAlvo().getId();
        }
        if (dadiva.getCondicaoAlvo() != null) {
            return dadiva.getCondicaoAlvo().getId();
        }
        if (dadiva.getHabilidadeAlvo() != null) {
            return dadiva.getHabilidadeAlvo().getId();
        }
        return dadiva.getHabilidadeNome() == null ? null : dadiva.getHabilidadeNome().toLowerCase(Locale.ROOT);
    }

    private void validarFormula(ItemEfeito efeito, Long jogoId) {
        efeito.setValorFixo(null);
        AlvoEfeito alvo = efeito.getAlvoFormula();
        if (!RegraEfeitoItem.temUmAlvo(efeito)
                || alvo != null && alvo != AlvoEfeito.VIDA && alvo != AlvoEfeito.ESSENCIA) {
            throw new BusinessException("Escolha onde a fórmula soma.");
        }
        FormulaValidationResult resultado = regraEfeitoItem.validar(efeito.getFormula(), jogoId);
        if (!resultado.valid()) {
            throw new BusinessException(resultado.erroSintaxe() != null ? resultado.erroSintaxe()
                    : "Fórmula usa siglas que não existem: " + String.join(", ", resultado.variaveisInvalidas()));
        }
    }

    private void validarDado(ItemEfeito efeito) {
        efeito.setValorFixo(null);
        if (efeito.getDadoFaces() == null || efeito.getDadoFaces() < 2 || efeito.getDadoFaces() > 100) {
            throw new BusinessException("Informe as faces do dado, de 2 a 100.");
        }
        if (efeito.getDadoQuantidade() == null) {
            efeito.setDadoQuantidade(1);
        }
        if (efeito.getDadoQuantidade() < 1 || efeito.getDadoQuantidade() > 20) {
            throw new BusinessException("A quantidade de dados vai de 1 a 20.");
        }
    }
}
