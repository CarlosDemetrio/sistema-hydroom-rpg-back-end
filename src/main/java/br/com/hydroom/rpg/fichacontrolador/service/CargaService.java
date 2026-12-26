package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.CargaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FaixaCargaResponse;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoOrigem;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.metricas.Medidas;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** Peso, limite de carga e a penalidade de quem passa dele. Nada disto é gravado. */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CargaService {

    public static final String ORIGEM = "Excesso de peso";

    private final RegrasJogoRepository regrasJogoRepository;
    private final FichaItemRepository fichaItemRepository;
    private final FichaAtributoRepository fichaAtributoRepository;
    private final ConfiguracaoAtributoRepository atributoRepository;
    private final ConfiguracaoAptidaoRepository aptidaoRepository;
    private final BonusConfigRepository bonusRepository;
    private final PartesDoJogoService partesDoJogoService;
    private final FormulaEvaluatorService formulaEvaluatorService;
    private final List<FonteEfeitosTemporarios> fontes;

    public List<FaixaCarga> faixas(Long jogoId) {
        return regrasJogoRepository.findByJogoId(jogoId).map(RegrasJogo::getFaixasCarga).orElse(List.of());
    }

    /** O peso mexe nos números das fichas: parte ligada e ao menos uma faixa. */
    public boolean pesa(Long jogoId) {
        return !faixas(jogoId).isEmpty() && partesDoJogoService.ligada(jogoId, ParteDoJogo.PESO_CARGA);
    }

    /** As faixas do jogo com o nome de cada alvo; alvo excluído não aparece. */
    public List<FaixaCargaResponse> faixasComNome(Long jogoId) {
        Map<AlvoEfeito, Map<Long, String>> nomes = nomesDosAlvos(jogoId);
        return faixas(jogoId).stream()
                .sorted(Comparator.comparingInt(FaixaCarga::aPartirDe))
                .map(f -> responder(f, nomes))
                .toList();
    }

    /** Peso do inventário inteiro, equipado ou não. */
    public BigDecimal pesoTotal(List<FichaItem> itens) {
        return itens.stream()
                .map(item -> pesoDe(item).multiply(BigDecimal.valueOf(item.getQuantidade())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal pesoDe(FichaItem item) {
        if (item.getPeso() != null) {
            return item.getPeso();
        }
        if (item.getItemConfig() != null && item.getItemConfig().getPeso() != null) {
            return item.getItemConfig().getPeso();
        }
        return BigDecimal.ZERO;
    }

    /**
     * Limite em kg: a fórmula de ímpeto do atributo de carga, que o Mestre edita, sobre o total sem a
     * penalidade de peso, para não haver laço, mais os {@code BONUS_CARGA} dos itens equipados.
     * Zero é sem limite: sem limite fica sem limite, e o bônus negativo nunca passa de 1 kg.
     */
    public BigDecimal limite(Long fichaId, List<FichaAtributo> atributos) {
        BigDecimal daFormula = atributos.stream()
                .map(FichaAtributo::getAtributoConfig)
                .filter(Objects::nonNull)
                .findFirst()
                .flatMap(config -> partesDoJogoService.doJogo(config.getJogo().getId()).papeis()
                        .daFicha(PapeisDeAtributo.Papel.CARGA, atributos))
                .map(a -> pela(a.getAtributoConfig().getFormulaImpeto(), totalSemPenalidadeDePeso(fichaId, a)))
                .orElse(BigDecimal.ZERO);
        if (daFormula.signum() <= 0) {
            return daFormula;
        }
        int dosItens = cargaDosItens(fichaId, atributos.getFirst().getAtributoConfig().getJogo().getId());
        return dosItens == 0 ? daFormula : daFormula.add(BigDecimal.valueOf(dosItens)).max(BigDecimal.ONE);
    }

    /** Mesma regra dos outros efeitos de item: equipado, e não quebrado com a durabilidade ligada. */
    private int cargaDosItens(Long fichaId, Long jogoId) {
        boolean itemQuebra = partesDoJogoService.ligada(jogoId, ParteDoJogo.DURABILIDADE);
        return fichaItemRepository.findByFichaIdWithDetails(fichaId).stream()
                .filter(i -> i.isEquipado() && i.getItemConfig() != null)
                .filter(i -> !(itemQuebra && Integer.valueOf(0).equals(i.getDuracaoAtual())))
                .flatMap(i -> i.getItemConfig().getEfeitos().stream())
                .filter(e -> e.getTipoEfeito() == TipoItemEfeito.BONUS_CARGA)
                .mapToInt(e -> ouZero(e.getValorFixo()))
                .sum();
    }

    public BigDecimal limite(Long fichaId) {
        return limite(fichaId, fichaAtributoRepository.findByFichaIdWithConfig(fichaId));
    }

    /** O que o excesso de peso tira desta ficha agora. */
    public List<EfeitoTemporario> efeitos(Ficha ficha, List<FichaAtributo> atributos) {
        Long jogoId = ficha.getJogo().getId();
        List<FaixaCarga> faixas = faixas(jogoId);
        if (faixas.isEmpty() || !partesDoJogoService.ligada(jogoId, ParteDoJogo.PESO_CARGA)) {
            return List.of();
        }
        BigDecimal peso = pesoTotal(fichaItemRepository.findByFichaIdWithDetails(ficha.getId()));
        return alcancada(faixas, peso, limite(ficha.getId(), atributos))
                .map(faixa -> faixa.penalidades().stream()
                        .map(p -> new EfeitoTemporario(p.alvo(), p.alvoConfigId(), -p.valor(),
                                TipoOrigem.CONDICAO, ORIGEM))
                        .toList())
                .orElse(List.of());
    }

    /** Nulo com Peso e carga desligada. */
    public CargaResponse situacao(Ficha ficha) {
        Long jogoId = ficha.getJogo().getId();
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        if (!partes.ligada(ParteDoJogo.PESO_CARGA)) {
            return null;
        }
        BigDecimal peso = pesoTotal(fichaItemRepository.findByFichaIdWithDetails(ficha.getId()));
        BigDecimal limite = limite(ficha.getId());
        List<FaixaCarga> faixas = faixas(jogoId);
        Optional<FaixaCarga> alcancada = alcancada(faixas, peso, limite);
        return new CargaResponse(peso, limite, !faixas.isEmpty(),
                alcancada.map(f -> {
                    FaixaCargaResponse comNome = responder(f, nomesDosAlvos(jogoId));
                    return new FaixaCargaResponse(comNome.aPartirDe(), comNome.penalidades().stream()
                            .filter(p -> ligado(partes, p.alvo()))
                            .toList());
                }).orElse(null),
                alcancada.map(f -> peso.subtract(corte(f, limite))).orElse(null));
    }

    /** Só a faixa mais alta vale, e só acima dela: carregar exatamente o limite não penaliza. */
    private static Optional<FaixaCarga> alcancada(List<FaixaCarga> faixas, BigDecimal peso, BigDecimal limite) {
        if (limite.signum() <= 0) {
            return Optional.empty();
        }
        return faixas.stream()
                .filter(f -> peso.compareTo(corte(f, limite)) > 0)
                .max(Comparator.comparingInt(FaixaCarga::aPartirDe));
    }

    private static BigDecimal corte(FaixaCarga faixa, BigDecimal limite) {
        return limite.multiply(BigDecimal.valueOf(faixa.aPartirDe())).movePointLeft(2);
    }

    private int totalSemPenalidadeDePeso(Long fichaId, FichaAtributo forca) {
        int temporarios = fontes.stream()
                .flatMap(fonte -> fonte.daFicha(fichaId).stream())
                .filter(e -> e.alvo() == AlvoEfeito.ATRIBUTO
                        && forca.getAtributoConfig().getId().equals(e.alvoConfigId()))
                .mapToInt(EfeitoTemporario::valor)
                .sum();
        // O total gravado pode já ter a penalidade de peso: troca o ajuste pelo que vem das fontes
        return ouZero(forca.getTotal()) - ouZero(forca.getAjuste()) + temporarios;
    }

    private static int ouZero(Integer valor) {
        return valor != null ? valor : 0;
    }

    private BigDecimal pela(String formula, int forca) {
        if (formula == null || formula.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            double carga = formulaEvaluatorService.calcularImpeto(formula, forca);
            return BigDecimal.valueOf(Math.max(0, carga)).setScale(2, RoundingMode.HALF_UP);
        } catch (RuntimeException e) {
            Medidas.falhaDeCalculo(Medidas.Calculo.CARGA);
            log.warn("Fórmula de carga inválida: {}", e.getClass().getSimpleName());
            return BigDecimal.ZERO;
        }
    }

    private static boolean ligado(PartesDoJogo partes, AlvoEfeito alvo) {
        return switch (alvo) {
            case APTIDAO -> partes.ligada(ParteDoJogo.APTIDOES);
            case ESSENCIA -> partes.ligada(ParteDoJogo.ESSENCIA);
            case AMEACA -> partes.ligada(ParteDoJogo.AMEACA);
            case ATRIBUTO, BONUS, VIDA -> true;
        };
    }

    public Map<AlvoEfeito, Map<Long, String>> nomesDosAlvos(Long jogoId) {
        Map<Long, String> atributos = new HashMap<>();
        atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId)
                .forEach(c -> atributos.put(c.getId(), c.getNome()));
        Map<Long, String> aptidoes = new HashMap<>();
        aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId)
                .forEach(c -> aptidoes.put(c.getId(), c.getNome()));
        Map<Long, String> bonus = new HashMap<>();
        bonusRepository.findByJogoIdOrderByOrdemExibicao(jogoId)
                .forEach(c -> bonus.put(c.getId(), c.getNome()));
        return Map.of(AlvoEfeito.ATRIBUTO, atributos, AlvoEfeito.APTIDAO, aptidoes, AlvoEfeito.BONUS, bonus);
    }

    private static FaixaCargaResponse responder(FaixaCarga faixa, Map<AlvoEfeito, Map<Long, String>> nomes) {
        return new FaixaCargaResponse(faixa.aPartirDe(), faixa.penalidades().stream()
                .map(p -> {
                    String nome = switch (p.alvo()) {
                        case VIDA -> "Vida";
                        case ESSENCIA -> "Essência";
                        case AMEACA -> "Ameaça";
                        case ATRIBUTO, APTIDAO, BONUS -> nomes.get(p.alvo()).get(p.alvoConfigId());
                    };
                    return new FaixaCargaResponse.Penalidade(p.alvo(), p.alvoConfigId(), nome, p.valor());
                })
                .filter(p -> p.alvoNome() != null)
                .toList());
    }
}
