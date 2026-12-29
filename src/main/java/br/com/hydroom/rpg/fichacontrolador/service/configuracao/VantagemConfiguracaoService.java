package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.VantagemPreRequisitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.FormulaValidationResult;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.AptidaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.BonusConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaItemDadivaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemEfeitoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.BonusConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemPreRequisitoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.FormulaEvaluatorService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.SiglaValidationService.TipoSigla;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Service para gerenciamento de configurações de Vantagens.
 *
 * <p>Vantagens são habilidades especiais que personagens podem adquirir</p>
 *
 * @author Ficha Controlador Team
 * @since 1.0
 */
@Service
@Transactional(readOnly = true)
@Slf4j
public class VantagemConfiguracaoService extends AbstractConfiguracaoService<VantagemConfig, VantagemConfigRepository> {

    @Autowired
    private SiglaValidationService siglaValidationService;

    @Autowired
    private FormulaEvaluatorService formulaEvaluatorService;

    @Autowired
    private VantagemPreRequisitoRepository prerequisitoRepository;

    @Autowired
    private ConfiguracaoRacaRepository racaRepository;

    @Autowired
    private ConfiguracaoClasseRepository classeRepository;

    @Autowired
    private ConfiguracaoAtributoRepository atributoRepository;

    @Autowired
    private BonusConfigRepository bonusRepository;

    @Autowired
    private ConfiguracaoAptidaoRepository aptidaoRepository;

    @Autowired
    private Eventos eventos;

    @Autowired
    private AptidaoRequisitoService aptidaoRequisitoService;

    @Autowired
    private FichaVantagemRepository fichaVantagemRepository;

    @Autowired
    private ItemEfeitoRepository itemEfeitoRepository;

    @Autowired
    private FichaItemDadivaRepository fichaItemDadivaRepository;

    public VantagemConfiguracaoService(VantagemConfigRepository repository) {
        super(repository, "Vantagem");
    }

    @Override
    public VantagemConfig buscarPorId(Long id) {
        return repository.findByIdWithPreRequisitos(id)
            .orElseThrow(() -> new ResourceNotFoundException("Vantagem", id));
    }

    @Override
    public List<VantagemConfig> listar(Long jogoId) {
        log.debug("Listando vantagens para jogo ID: {}", jogoId);
        return repository.findByJogoIdOrderByOrdemExibicao(jogoId);
    }

    /**
     * Cria um VantagemConfig, preenchendo {@code ordemExibicao} automaticamente
     * como {@code MAX + 1} se o valor não for informado (null ou 0).
     */
    @Override
    @Transactional
    public VantagemConfig criar(VantagemConfig configuracao) {
        if (configuracao.getOrdemExibicao() == null || configuracao.getOrdemExibicao() == 0) {
            configuracao.setOrdemExibicao(
                calcularProximaOrdemExibicao(configuracao.getJogo().getId(), "VantagemConfig"));
        }
        return super.criar(configuracao);
    }

    public List<VantagemConfig> listar(Long jogoId, String nome) {
        if (nome != null && !nome.isBlank()) {
            return repository.findByJogoIdAndNomeContainingIgnoreCaseOrderByOrdemExibicao(jogoId, nome);
        }
        return listar(jogoId);
    }

    @Override
    protected void validarAntesCriar(VantagemConfig configuracao) {
        if (repository.existsByJogoIdAndNomeIgnoreCase(configuracao.getJogo().getId(), configuracao.getNome())) {
            throw new ConflictException("Já existe uma vantagem com o nome '" + configuracao.getNome() + "' neste jogo");
        }
        siglaValidationService.validarSiglaDisponivel(
            configuracao.getSigla(),
            configuracao.getJogo().getId(),
            null,
            TipoSigla.VANTAGEM
        );
        ajustarAoTipo(configuracao, configuracao.getTipoVantagem());
        validarFormulaCusto(configuracao.getFormulaCusto());
    }

    @Override
    protected void validarAntesAtualizar(VantagemConfig configuracaoExistente, VantagemConfig configuracaoAtualizada) {
        if (!configuracaoExistente.getNome().equalsIgnoreCase(configuracaoAtualizada.getNome())) {
            if (repository.existsByJogoIdAndNomeIgnoreCase(configuracaoExistente.getJogo().getId(), configuracaoAtualizada.getNome())) {
                throw new ConflictException("Já existe uma vantagem com o nome '" + configuracaoAtualizada.getNome() + "' neste jogo");
            }
        }
        String siglaNova = configuracaoAtualizada.getSigla();
        if (siglaNova != null && !siglaNova.equalsIgnoreCase(configuracaoExistente.getSigla())) {
            siglaValidationService.validarSiglaDisponivel(
                siglaNova,
                configuracaoExistente.getJogo().getId(),
                configuracaoExistente.getId(),
                TipoSigla.VANTAGEM
            );
        }
        TipoVantagem tipoAtual = configuracaoExistente.getTipoVantagem();
        TipoVantagem tipoNovo = configuracaoAtualizada.getTipoVantagem() != null
                ? configuracaoAtualizada.getTipoVantagem() : tipoAtual;
        if (tipoAtual != tipoNovo
                && (mudaDeRegra(tipoAtual) || mudaDeRegra(tipoNovo))
                && fichaVantagemRepository.existsByVantagemConfigId(configuracaoExistente.getId())) {
            throw new ConflictException("'" + configuracaoExistente.getNome()
                    + "' está em ficha: retire das fichas antes de mudar o tipo");
        }
        if (tipoAtual != tipoNovo && tipoNovo == TipoVantagem.TITULO
                && (itemEfeitoRepository.algumItemDaAVantagem(configuracaoExistente.getId())
                || fichaItemDadivaRepository.algumItemDaAVantagem(configuracaoExistente.getId()))) {
            throw new ConflictException("'" + configuracaoExistente.getNome()
                    + "' é dada por um item: tire do item antes de mudar para Título");
        }
        ajustarAoTipo(configuracaoAtualizada, tipoNovo);

        if (configuracaoAtualizada.getFormulaCusto().isBlank()
                && configuracaoExistente.getTipoVantagem() == TipoVantagem.INSOLITUS) {
            configuracaoAtualizada.setFormulaCusto("0");
        }
        if (configuracaoAtualizada.getFormulaCusto().isBlank()) {
            throw new ValidationException("A fórmula de custo é obrigatória");
        }
        validarFormulaCusto(configuracaoAtualizada.getFormulaCusto());
    }

    /** O nível que um item empresta é limitado pelo máximo, e o tipo decide se ele empresta. */
    @Override
    protected boolean atualizacaoAfetaCalculo(VantagemConfig existente, VantagemConfig atualizado) {
        return !Objects.equals(existente.getNivelMaximo(), atualizado.getNivelMaximo())
                || atualizado.getTipoVantagem() != null
                && atualizado.getTipoVantagem() != existente.getTipoVantagem();
    }

    /** Tipos com regra própria de custo: quem os tem em ficha não muda de tipo. */
    private static boolean mudaDeRegra(TipoVantagem tipo) {
        return tipo == TipoVantagem.DESVANTAGEM || tipo == TipoVantagem.TITULO;
    }

    /**
     * Desvantagem não tem custo; título não tem custo e tem um nível só. Os outros tipos não devolvem
     * ponto nem são escolhidos como desvantagem.
     */
    private void ajustarAoTipo(VantagemConfig configuracao, TipoVantagem tipo) {
        if (tipo == TipoVantagem.DESVANTAGEM) {
            configuracao.setFormulaCusto("0");
            configuracao.setPermiteEscolhaJogador(Boolean.TRUE.equals(configuracao.getPermiteEscolhaJogador()));
            configuracao.setPontosDevolvidos(Objects.requireNonNullElse(configuracao.getPontosDevolvidos(), 0));
        } else {
            configuracao.setPermiteEscolhaJogador(false);
            configuracao.setPontosDevolvidos(0);
        }
        if (tipo == TipoVantagem.TITULO) {
            configuracao.setFormulaCusto("0");
            configuracao.setNivelMaximo(1);
        }
    }

    /**
     * Adiciona um pré-requisito polimórfico a uma vantagem.
     *
     * <p>Delega para o método específico com base no {@code request.tipo()}.</p>
     */
    @Transactional
    public VantagemPreRequisito adicionarPreRequisito(Long vantagemId, VantagemPreRequisitoRequest request) {
        VantagemConfig vantagem = buscarPorId(vantagemId);
        Long jogoId = vantagem.getJogo().getId();

        eventos.regras(jogoId);
        return switch (request.tipo()) {
            case VANTAGEM -> adicionarPreRequisitoVantagem(vantagem, jogoId, request);
            case RACA -> adicionarPreRequisitoRaca(vantagem, jogoId, request);
            case CLASSE -> adicionarPreRequisitoClasse(vantagem, jogoId, request);
            case ATRIBUTO -> adicionarPreRequisitoAtributo(vantagem, jogoId, request);
            case NIVEL -> adicionarPreRequisitoNivel(vantagem, request);
            case RENASCIMENTO, ASCENSAO -> adicionarPreRequisitoDeEtapa(vantagem, request);
            case APTIDAO -> adicionarPreRequisitoAptidao(vantagem, jogoId, request);
            case BONUS -> adicionarPreRequisitoBonus(vantagem, jogoId, request);
        };
    }

    /**
     * Sobrecarga para compatibilidade retroativa com o tipo VANTAGEM.
     * Mantida para testes existentes que passam os parâmetros diretamente.
     */
    @Transactional
    public VantagemPreRequisito adicionarPreRequisito(Long vantagemId, Long requisitoId, Integer nivelMinimo) {
        VantagemConfig vantagem = buscarPorId(vantagemId);
        VantagemConfig requisito = buscarPorId(requisitoId);

        if (!vantagem.getJogo().getId().equals(requisito.getJogo().getId())) {
            throw new ValidationException(ValidationMessages.VantagemPreRequisito.JOGOS_DIFERENTES);
        }
        if (prerequisitoRepository.existsByVantagemIdAndRequisitoId(vantagemId, requisitoId)) {
            throw new ConflictException(ValidationMessages.VantagemPreRequisito.JA_EXISTE);
        }
        verificarCiclo(vantagemId, requisitoId);

        VantagemPreRequisito pr = VantagemPreRequisito.builder()
            .vantagem(vantagem)
            .tipo(TipoPreRequisito.VANTAGEM)
            .requisito(requisito)
            .nivelMinimo(nivelMinimo != null ? nivelMinimo : 1)
            .build();
        aptidaoRequisitoService.exigirVantagemAlcancavel(vantagem, pr);
        eventos.regras(vantagem.getJogo().getId());
        return prerequisitoRepository.save(pr);
    }

    private VantagemPreRequisito adicionarPreRequisitoVantagem(VantagemConfig vantagem, Long jogoId,
                                                               VantagemPreRequisitoRequest request) {
        if (request.requisitoId() == null) {
            throw new ValidationException("Escolha a vantagem exigida.");
        }
        VantagemConfig requisito = buscarDoJogo(request.requisitoId(), jogoId);
        if (prerequisitoRepository.existsByVantagemIdAndRequisitoId(vantagem.getId(), request.requisitoId())) {
            throw new ConflictException(ValidationMessages.VantagemPreRequisito.JA_EXISTE);
        }
        verificarCiclo(vantagem.getId(), request.requisitoId());

        return salvarSeAlcancavel(vantagem, VantagemPreRequisito.builder()
            .vantagem(vantagem)
            .tipo(TipoPreRequisito.VANTAGEM)
            .requisito(requisito)
            .nivelMinimo(request.nivelMinimo() != null ? request.nivelMinimo() : 1)
            .build());
    }

    private VantagemPreRequisito adicionarPreRequisitoRaca(VantagemConfig vantagem, Long jogoId,
                                                           VantagemPreRequisitoRequest request) {
        if (request.racaId() == null) {
            throw new ValidationException("Escolha a raça exigida.");
        }
        Raca raca = racaRepository.findById(request.racaId())
            .filter(doJogo(jogoId))
            .orElseThrow(() -> new ResourceNotFoundException("Raça", request.racaId()));

        if (prerequisitoRepository.existsByVantagemIdAndRacaId(vantagem.getId(), raca.getId())) {
            throw new ConflictException(ValidationMessages.VantagemPreRequisito.JA_EXISTE);
        }

        return prerequisitoRepository.save(VantagemPreRequisito.builder()
            .vantagem(vantagem)
            .tipo(TipoPreRequisito.RACA)
            .raca(raca)
            .build());
    }

    private VantagemPreRequisito adicionarPreRequisitoClasse(VantagemConfig vantagem, Long jogoId,
                                                             VantagemPreRequisitoRequest request) {
        if (request.classeId() == null) {
            throw new ValidationException("Escolha a classe exigida.");
        }
        ClassePersonagem classe = classeRepository.findById(request.classeId())
            .filter(doJogo(jogoId))
            .orElseThrow(() -> new ResourceNotFoundException("Classe", request.classeId()));

        if (prerequisitoRepository.existsByVantagemIdAndClasseId(vantagem.getId(), classe.getId())) {
            throw new ConflictException(ValidationMessages.VantagemPreRequisito.JA_EXISTE);
        }

        return prerequisitoRepository.save(VantagemPreRequisito.builder()
            .vantagem(vantagem)
            .tipo(TipoPreRequisito.CLASSE)
            .classe(classe)
            .build());
    }

    private VantagemPreRequisito adicionarPreRequisitoAtributo(VantagemConfig vantagem, Long jogoId,
                                                               VantagemPreRequisitoRequest request) {
        if (request.atributoId() == null) {
            throw new ValidationException("Escolha o atributo exigido.");
        }
        if (request.valorMinimo() == null) {
            throw new ValidationException("Informe o valor mínimo do atributo.");
        }
        AtributoConfig atributo = atributoRepository.findById(request.atributoId())
            .filter(doJogo(jogoId))
            .orElseThrow(() -> new ResourceNotFoundException("AtributoConfig", request.atributoId()));

        return prerequisitoRepository.save(VantagemPreRequisito.builder()
            .vantagem(vantagem)
            .tipo(TipoPreRequisito.ATRIBUTO)
            .atributo(atributo)
            .valorMinimo(request.valorMinimo())
            .build());
    }

    private VantagemPreRequisito adicionarPreRequisitoBonus(VantagemConfig vantagem, Long jogoId,
                                                           VantagemPreRequisitoRequest request) {
        if (request.bonusId() == null) {
            throw new ValidationException("Escolha o bônus exigido.");
        }
        if (request.valorMinimo() == null) {
            throw new ValidationException("Informe o valor mínimo do bônus.");
        }
        BonusConfig bonus = bonusRepository.findById(request.bonusId())
            .filter(doJogo(jogoId))
            .orElseThrow(() -> new ResourceNotFoundException("BonusConfig", request.bonusId()));

        return prerequisitoRepository.save(VantagemPreRequisito.builder()
            .vantagem(vantagem)
            .tipo(TipoPreRequisito.BONUS)
            .bonus(bonus)
            .valorMinimo(request.valorMinimo())
            .build());
    }

    private VantagemPreRequisito adicionarPreRequisitoNivel(VantagemConfig vantagem,
                                                            VantagemPreRequisitoRequest request) {
        if (request.valorMinimo() == null) {
            throw new ValidationException("Informe o nível mínimo exigido.");
        }

        return prerequisitoRepository.save(VantagemPreRequisito.builder()
            .vantagem(vantagem)
            .tipo(TipoPreRequisito.NIVEL)
            .valorMinimo(request.valorMinimo())
            .build());
    }

    private VantagemPreRequisito adicionarPreRequisitoDeEtapa(VantagemConfig vantagem,
                                                              VantagemPreRequisitoRequest request) {
        String recusa = request.tipo().recusaDaQuantidade(request.valorMinimo());
        if (recusa != null) {
            throw new ValidationException(recusa);
        }

        return prerequisitoRepository.save(VantagemPreRequisito.builder()
            .vantagem(vantagem)
            .tipo(request.tipo())
            .valorMinimo(request.valorMinimo())
            .build());
    }

    private VantagemPreRequisito adicionarPreRequisitoAptidao(VantagemConfig vantagem, Long jogoId,
                                                              VantagemPreRequisitoRequest request) {
        if (request.aptidaoId() == null) {
            throw new ValidationException("Escolha a aptidão exigida.");
        }
        if (request.valorMinimo() == null) {
            throw new ValidationException("Informe o valor mínimo da aptidão.");
        }
        AptidaoConfig aptidao = aptidaoRepository.findById(request.aptidaoId())
            .filter(doJogo(jogoId))
            .orElseThrow(() -> new ResourceNotFoundException("AptidaoConfig", request.aptidaoId()));

        return salvarSeAlcancavel(vantagem, VantagemPreRequisito.builder()
            .vantagem(vantagem)
            .tipo(TipoPreRequisito.APTIDAO)
            .aptidao(aptidao)
            .valorMinimo(request.valorMinimo())
            .build());
    }

    private VantagemPreRequisito salvarSeAlcancavel(VantagemConfig vantagem, VantagemPreRequisito pr) {
        aptidaoRequisitoService.exigirVantagemAlcancavel(vantagem, pr);
        return prerequisitoRepository.save(pr);
    }

    /**
     * Lista pré-requisitos de uma vantagem.
     */
    public List<VantagemPreRequisito> listarPreRequisitos(Long vantagemId) {
        buscarPorId(vantagemId);
        return prerequisitoRepository.findByVantagemId(vantagemId);
    }

    /**
     * Remove um pré-requisito (hard delete).
     */
    @Transactional
    public void removerPreRequisito(Long vantagemId, Long prId) {
        VantagemPreRequisito pr = prerequisitoRepository.findById(prId)
            .filter(p -> p.getVantagem().getId().equals(vantagemId))
            .orElseThrow(() -> new ResourceNotFoundException("VantagemPreRequisito", prId));
        prerequisitoRepository.delete(pr);
        eventos.regras(pr.getVantagem().getJogo().getId());
    }

    private void verificarCiclo(Long vantagemId, Long requisitoId) {
        if (vantagemId.equals(requisitoId)) {
            throw new ConflictException(ValidationMessages.VantagemPreRequisito.AUTO_REFERENCIA);
        }

        // DFS: percorre transitivamente o que 'requisitoId' exige
        Set<Long> visitados = new HashSet<>();
        Deque<Long> fila = new ArrayDeque<>();
        fila.push(requisitoId);

        while (!fila.isEmpty()) {
            Long atual = fila.pop();
            if (!visitados.add(atual)) continue;

            List<Long> requisitosDoAtual = prerequisitoRepository.findByVantagemId(atual)
                .stream()
                .filter(p -> p.getTipo() == TipoPreRequisito.VANTAGEM && p.getRequisito() != null)
                .map(p -> p.getRequisito().getId())
                .toList();

            for (Long req : requisitosDoAtual) {
                if (req.equals(vantagemId)) {
                    throw new ConflictException(ValidationMessages.VantagemPreRequisito.CICLO_DETECTADO);
                }
                fila.push(req);
            }
        }
    }

    private void validarFormulaCusto(String formula) {
        if (formula == null || formula.isBlank()) return;
        FormulaValidationResult result = formulaEvaluatorService.validarFormula(
            formula, Set.of("custo_base", "nivel_vantagem", "nivel")
        );
        if (!result.valid()) {
            String msg = result.erroSintaxe() != null
                ? ValidationMessages.VantagemConfig.FORMULA_CUSTO_SINTAXE_INVALIDA + ": " + result.erroSintaxe()
                : ValidationMessages.VantagemConfig.FORMULA_CUSTO_VARIAVEIS_INVALIDAS
                    .formatted(String.join(", ", result.variaveisInvalidas()));
            throw new ValidationException(msg);
        }
    }

    @Override
    protected void atualizarCampos(VantagemConfig existente, VantagemConfig atualizado) {
        existente.setNome(atualizado.getNome());
        existente.setSigla(atualizado.getSigla());
        existente.setDescricao(atualizado.getDescricao());
        existente.setOrdemExibicao(atualizado.getOrdemExibicao());
        existente.setNivelMaximo(atualizado.getNivelMaximo());
        existente.setFormulaCusto(atualizado.getFormulaCusto());
        existente.setDescricaoEfeito(atualizado.getDescricaoEfeito());
        existente.setCategoriaVantagem(atualizado.getCategoriaVantagem());
        if (atualizado.getTipoVantagem() != null) {
            existente.setTipoVantagem(atualizado.getTipoVantagem());
        }
        existente.setPermiteEscolhaJogador(atualizado.getPermiteEscolhaJogador());
        existente.setPontosDevolvidos(atualizado.getPontosDevolvidos());
        existente.setSoDeItem(atualizado.getSoDeItem());
    }
}
