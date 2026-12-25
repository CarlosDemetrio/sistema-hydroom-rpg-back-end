package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.FormulaValidationResult;
import br.com.hydroom.rpg.fichacontrolador.service.RegraEfeitoItem;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CriarVantagemEfeitoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.service.DadosVantagemService;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.AptidaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.BonusConfig;
import br.com.hydroom.rpg.fichacontrolador.model.MembroCorpoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.BonusConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MembroCorpoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemEfeitoRepository;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service para gerenciamento de efeitos de vantagem.
 *
 * <p>Cada vantagem pode ter múltiplos efeitos (BONUS_ATRIBUTO, BONUS_APTIDAO, etc.).
 * Este service valida que os alvos pertencem ao mesmo jogo e que os campos obrigatórios
 * estão presentes conforme o tipoEfeito.</p>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class VantagemEfeitoService {

    private final VantagemEfeitoRepository efeitoRepository;
    private final VantagemConfigRepository vantagemRepository;
    private final ConfiguracaoAtributoRepository atributoRepository;
    private final ConfiguracaoAptidaoRepository aptidaoRepository;
    private final BonusConfigRepository bonusRepository;
    private final MembroCorpoConfigRepository membroRepository;
    private final RecalculoFichasService recalculoFichas;
    private final RegraEfeitoItem regraEfeitoItem;
    private final Eventos eventos;

    /**
     * Lista todos os efeitos de uma vantagem.
     */
    public List<VantagemEfeito> listarPorVantagem(Long vantagemConfigId) {
        // Valida que a vantagem existe
        if (!vantagemRepository.existsById(vantagemConfigId)) {
            throw new ResourceNotFoundException("VantagemConfig", vantagemConfigId);
        }
        return efeitoRepository.findByVantagemConfigId(vantagemConfigId);
    }

    /**
     * Cria um novo efeito para uma vantagem.
     *
     * <p>Valida:</p>
     * <ul>
     *   <li>Que a vantagem pertence ao jogoId informado</li>
     *   <li>Que o alvo (atributo/aptidão/bônus/membro) pertence ao mesmo jogo</li>
     *   <li>Que tipoEfeito tem os campos corretos preenchidos</li>
     * </ul>
     */
    @Transactional
    public VantagemEfeito criar(Long vantagemConfigId, Long jogoId, CriarVantagemEfeitoRequest request) {
        VantagemConfig vantagem = vantagemRepository.findById(vantagemConfigId)
            .orElseThrow(() -> new ResourceNotFoundException("VantagemConfig", vantagemConfigId));

        if (!vantagem.getJogo().getId().equals(jogoId)) {
            throw new ValidationException("A vantagem não pertence ao jogo informado");
        }

        VantagemEfeito efeito = VantagemEfeito.builder()
            .vantagemConfig(vantagem)
            .tipoEfeito(request.tipoEfeito())
            .valorFixo(request.valorFixo())
            .valorPorNivel(request.valorPorNivel())
            .formula(request.formula())
            .descricaoEfeito(request.descricaoEfeito())
            .build();

        preencherDado(efeito, request);
        resolverAlvo(efeito, request, jogoId);
        validarCamposObrigatorios(efeito, jogoId);

        log.debug("Criando efeito {} para vantagem ID: {}", request.tipoEfeito(), vantagemConfigId);
        VantagemEfeito salvo = efeitoRepository.save(efeito);
        recalculoFichas.recalcular(jogoId);
        eventos.regras(jogoId);
        return salvo;
    }

    /**
     * Deleta um efeito de vantagem.
     */
    @Transactional
    public void deletar(Long efeitoId, Long vantagemId, Long jogoId) {
        VantagemEfeito efeito = efeitoRepository.findById(efeitoId)
            .orElseThrow(() -> new ResourceNotFoundException("VantagemEfeito", efeitoId));

        if (!efeito.getVantagemConfig().getId().equals(vantagemId)
                || !efeito.getVantagemConfig().getJogo().getId().equals(jogoId)) {
            throw new ResourceNotFoundException("VantagemEfeito", efeitoId);
        }

        efeitoRepository.delete(efeito);
        recalculoFichas.recalcular(jogoId);
        log.debug("Efeito ID {} deletado", efeitoId);
        eventos.regras(jogoId);
    }

    // ===== HELPERS PRIVADOS =====

    /** Os campos do dado só existem em DADO_UP. */
    private void preencherDado(VantagemEfeito efeito, CriarVantagemEfeitoRequest request) {
        if (request.tipoEfeito() != TipoEfeito.DADO_UP) {
            return;
        }
        if (request.dadoNome() != null && !request.dadoNome().isBlank()) {
            efeito.setDadoNome(request.dadoNome().trim());
        }
        if (request.dadoFaces() != null && !request.dadoFaces().isBlank()) {
            List<Integer> faces = DadosVantagemService.lerFaces(request.dadoFaces())
                    .orElseThrow(() -> new BusinessException(
                            "As faces do dado são de 1 a 20 números de 2 a 100, separados por vírgula."));
            efeito.setDadoFaces(faces.stream().map(String::valueOf).collect(Collectors.joining(",")));
        }
        efeito.setDadoReinicia(request.dadoReinicia());
    }

    /**
     * Resolve a FK de alvo conforme o tipoEfeito, validando que pertence ao mesmo jogo.
     */
    private void resolverAlvo(VantagemEfeito efeito, CriarVantagemEfeitoRequest request, Long jogoId) {
        switch (request.tipoEfeito()) {
            case BONUS_ATRIBUTO -> {
                if (request.atributoAlvoId() == null) {
                    throw new ValidationException("atributoAlvoId é obrigatório para BONUS_ATRIBUTO");
                }
                AtributoConfig atributo = atributoRepository.findById(request.atributoAlvoId())
                    .filter(doJogo(jogoId))
                    .orElseThrow(() -> new ResourceNotFoundException("AtributoConfig", request.atributoAlvoId()));
                efeito.setAtributoAlvo(atributo);
            }
            case BONUS_APTIDAO -> {
                if (request.aptidaoAlvoId() == null) {
                    throw new ValidationException("aptidaoAlvoId é obrigatório para BONUS_APTIDAO");
                }
                AptidaoConfig aptidao = aptidaoRepository.findById(request.aptidaoAlvoId())
                    .filter(doJogo(jogoId))
                    .orElseThrow(() -> new ResourceNotFoundException("AptidaoConfig", request.aptidaoAlvoId()));
                efeito.setAptidaoAlvo(aptidao);
            }
            case BONUS_DERIVADO -> {
                if (request.bonusAlvoId() == null) {
                    throw new ValidationException("bonusAlvoId é obrigatório para BONUS_DERIVADO");
                }
                BonusConfig bonus = bonusRepository.findById(request.bonusAlvoId())
                    .filter(doJogo(jogoId))
                    .orElseThrow(() -> new ResourceNotFoundException("BonusConfig", request.bonusAlvoId()));
                efeito.setBonusAlvo(bonus);
            }
            case BONUS_VIDA_MEMBRO -> {
                if (request.membroAlvoId() == null) {
                    throw new ValidationException("membroAlvoId é obrigatório para BONUS_VIDA_MEMBRO");
                }
                MembroCorpoConfig membro = membroRepository.findById(request.membroAlvoId())
                    .filter(doJogo(jogoId))
                    .orElseThrow(() -> new ResourceNotFoundException("MembroCorpoConfig", request.membroAlvoId()));
                efeito.setMembroAlvo(membro);
            }
            case FORMULA_CUSTOMIZADA -> {
                // Alvo opcional: sem ele o efeito é só descrição
                if (request.atributoAlvoId() != null) {
                    efeito.setAtributoAlvo(atributoRepository.findById(request.atributoAlvoId())
                        .filter(doJogo(jogoId))
                        .orElseThrow(() -> new ResourceNotFoundException("AtributoConfig", request.atributoAlvoId())));
                }
                if (request.bonusAlvoId() != null) {
                    efeito.setBonusAlvo(bonusRepository.findById(request.bonusAlvoId())
                        .filter(doJogo(jogoId))
                        .orElseThrow(() -> new ResourceNotFoundException("BonusConfig", request.bonusAlvoId())));
                }
            }
            case BONUS_VIDA, BONUS_ESSENCIA, DADO_UP -> {
                // Sem FK de alvo necessária — a validação de campos numéricos é feita em validarCamposObrigatorios
            }
        }
    }

    /**
     * Valida campos obrigatórios conforme o tipoEfeito.
     */
    private void validarCamposObrigatorios(VantagemEfeito efeito, Long jogoId) {
        switch (efeito.getTipoEfeito()) {
            case FORMULA_CUSTOMIZADA -> {
                if (efeito.getFormula() == null || efeito.getFormula().isBlank()) {
                    throw new ValidationException("formula é obrigatória para FORMULA_CUSTOMIZADA");
                }
                validarFormulaComAlvo(efeito, jogoId);
            }
            case DADO_UP -> {
                // DADO_UP não usa valor numérico — incremento implícito de +1 face
            }
            default -> {
                if (efeito.getValorFixo() == null && efeito.getValorPorNivel() == null) {
                    throw new ValidationException(
                        "Ao menos valorFixo ou valorPorNivel deve ser informado para o tipo " + efeito.getTipoEfeito()
                    );
                }
            }
        }
    }

    /** Só a fórmula que entra na conta é conferida; sem alvo é texto. */
    private void validarFormulaComAlvo(VantagemEfeito efeito, Long jogoId) {
        if (efeito.getAtributoAlvo() == null && efeito.getBonusAlvo() == null) {
            return;
        }
        if (efeito.getAtributoAlvo() != null && efeito.getBonusAlvo() != null) {
            throw new BusinessException("Escolha onde a fórmula soma.");
        }
        FormulaValidationResult resultado = regraEfeitoItem.validar(efeito.getFormula(), jogoId, "nivel_vantagem");
        if (!resultado.valid()) {
            throw new BusinessException(resultado.erroSintaxe() != null ? resultado.erroSintaxe()
                    : "Fórmula usa siglas que não existem: " + String.join(", ", resultado.variaveisInvalidas()));
        }
    }
}
