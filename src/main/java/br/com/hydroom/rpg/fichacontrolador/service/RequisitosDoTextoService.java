package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultVantagensProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.VantagemConfigDTO;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.VantagemPreRequisitoDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ExigirRenascimentoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RequisitoDoTextoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.BonusConfig;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Jogo criado antes destes requisitos: o Mestre escolhe o que passa a exigir o que o texto já diz. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RequisitosDoTextoService {

    private final JogoRepository jogoRepository;
    private final VantagemConfigRepository vantagemRepository;
    private final VantagemPreRequisitoRepository preRequisitoRepository;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final ConfiguracaoAtributoRepository atributoRepository;
    private final BonusConfigRepository bonusRepository;
    private final DefaultVantagensProvider vantagensDeFabrica;
    private final AvaliadorRequisitos avaliador;
    private final Eventos eventos;

    /** O que uma vantagem do jogo passaria a exigir. */
    private record Proposta(VantagemConfig vantagem, String antes, List<VantagemPreRequisito> exigencias) {}

    /** Devolve o que falta exigir; ao gravar, o que acabou de ser gravado. */
    @Transactional
    public List<RequisitoDoTextoResponse> exigir(Long jogoId, ExigirRenascimentoRequest pedido) {
        // Dois pedidos juntos não criam o requisito duas vezes
        jogoRepository.findByIdParaAlterar(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo", jogoId));
        Map<Long, Proposta> achadas = achar(jogoId);

        boolean simular = !Boolean.FALSE.equals(pedido.simular());
        Collection<Long> escolhidas = simular ? achadas.keySet() : escolhidas(pedido);
        // Repetir o pedido não duplica: quem já exige sai da lista sem recusar o pedido
        Set<Long> jaExigem = simular ? Set.of() : jaComRequisitoDoTexto(jogoId);
        // Antes de gravar a primeira: um id de fora recusa o pedido inteiro
        escolhidas.stream().filter(id -> !achadas.containsKey(id) && !jaExigem.contains(id)).findFirst()
                .ifPresent(id -> {
                    throw new ResourceNotFoundException("VantagemConfig", id);
                });
        List<Proposta> faltavam = escolhidas.stream().map(achadas::get).filter(Objects::nonNull).toList();
        List<RequisitoDoTextoResponse> resposta = responder(faltavam);

        if (!simular && !faltavam.isEmpty()) {
            preRequisitoRepository.saveAll(faltavam.stream().flatMap(p -> p.exigencias().stream()).toList());
            eventos.regras(jogoId);
        }
        return resposta;
    }

    /** Vantagens com a sigla de fábrica, a frase ainda na descrição, o alvo no jogo e sem requisito daquele tipo. */
    private Map<Long, Proposta> achar(Long jogoId) {
        Map<String, VantagemConfigDTO> fabrica = daFabrica();
        Map<String, AtributoConfig> atributos = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .collect(Collectors.toMap(AtributoConfig::getAbreviacao, Function.identity(), (a, b) -> a));
        Map<String, BonusConfig> bonus = bonusRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(b -> b.getSigla() != null)
                .collect(Collectors.toMap(BonusConfig::getSigla, Function.identity(), (a, b) -> a));
        Map<Long, Set<TipoPreRequisito>> exigidos = preRequisitoRepository.findByJogoId(jogoId).stream()
                .collect(Collectors.groupingBy(p -> p.getVantagem().getId(),
                        Collectors.mapping(VantagemPreRequisito::getTipo, Collectors.toSet())));

        Map<Long, Proposta> achadas = new LinkedHashMap<>();
        for (VantagemConfig vantagem : vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId)) {
            VantagemConfigDTO padrao = vantagem.getSigla() == null ? null : fabrica.get(vantagem.getSigla());
            if (padrao == null) {
                continue;
            }
            String frase = fraseDe(padrao);
            if (!Objects.requireNonNullElse(vantagem.getDescricao(), "").contains(frase)) {
                continue;
            }
            List<VantagemPreRequisito> exigencias = new ArrayList<>();
            for (VantagemPreRequisitoDefault pede : doTexto(padrao)) {
                AtributoConfig atributo = pede.tipo() == TipoPreRequisito.ATRIBUTO
                        ? atributos.get(pede.alvoSigla()) : null;
                BonusConfig derivado = pede.tipo() == TipoPreRequisito.BONUS ? bonus.get(pede.alvoSigla()) : null;
                boolean jaPede = exigidos.getOrDefault(vantagem.getId(), Set.of()).contains(pede.tipo());
                if ((atributo != null || derivado != null) && !jaPede) {
                    exigencias.add(VantagemPreRequisito.builder().vantagem(vantagem).tipo(pede.tipo())
                            .atributo(atributo).bonus(derivado).valorMinimo(pede.valorMinimo()).build());
                }
            }
            if (!exigencias.isEmpty()) {
                String antes = "Só no texto: " + frase.replaceFirst("^Requer ", "").replaceFirst("\\.$", "");
                achadas.put(vantagem.getId(), new Proposta(vantagem, antes, exigencias));
            }
        }
        return achadas;
    }

    /** A tabela é a própria fábrica: as vantagens que nascem pedindo atributo ou bônus. */
    private Map<String, VantagemConfigDTO> daFabrica() {
        return vantagensDeFabrica.getVantagens().stream()
                .filter(v -> !doTexto(v).isEmpty())
                .collect(Collectors.toMap(VantagemConfigDTO::getSigla, Function.identity()));
    }

    private static List<VantagemPreRequisitoDefault> doTexto(VantagemConfigDTO vantagem) {
        return Objects.requireNonNullElse(vantagem.getPreRequisitos(), List.<VantagemPreRequisitoDefault>of())
                .stream()
                .filter(p -> p.tipo() == TipoPreRequisito.ATRIBUTO || p.tipo() == TipoPreRequisito.BONUS)
                .toList();
    }

    /** A última frase da descrição de fábrica, a que diz o requisito. */
    private static String fraseDe(VantagemConfigDTO vantagem) {
        String descricao = vantagem.getDescricao();
        return descricao.substring(Math.max(descricao.lastIndexOf("Requer "),
                descricao.lastIndexOf("Desbloqueada ")));
    }

    private Set<Long> jaComRequisitoDoTexto(Long jogoId) {
        return preRequisitoRepository.findByJogoId(jogoId).stream()
                .filter(p -> p.getTipo() == TipoPreRequisito.ATRIBUTO || p.getTipo() == TipoPreRequisito.BONUS)
                .map(p -> p.getVantagem().getId())
                .collect(Collectors.toSet());
    }

    private List<RequisitoDoTextoResponse> responder(List<Proposta> propostas) {
        if (propostas.isEmpty()) {
            return List.of();
        }
        Map<Long, List<FichaVantagem>> quemTem = fichaVantagemRepository
                .findComFichaPorVantagens(propostas.stream().map(p -> p.vantagem().getId()).toList(),
                        List.of(FichaStatus.MORTA, FichaStatus.ABANDONADA))
                .stream().collect(Collectors.groupingBy(v -> v.getVantagemConfig().getId()));
        Map<Long, AvaliadorRequisitos.Situacao> situacoes = new HashMap<>();
        return propostas.stream().map(proposta -> {
            List<FichaVantagem> donos = quemTem.getOrDefault(proposta.vantagem().getId(), List.of());
            // O que o Mestre, a classe ou a raça deu não passa por requisito
            long naoCumprem = donos.stream().filter(FichaVantagemService::comprada)
                    .filter(v -> {
                        var situacao = situacoes.computeIfAbsent(v.getFicha().getId(),
                                id -> avaliador.situacaoDe(v.getFicha()));
                        return proposta.exigencias().stream()
                                .noneMatch(p -> avaliador.verificarPreRequisito(v.getFicha(), situacao, p));
                    })
                    .count();
            String depois = proposta.exigencias().stream()
                    .map(p -> (p.getAtributo() != null ? p.getAtributo().getNome() : p.getBonus().getNome())
                            + " " + p.getValorMinimo())
                    .collect(Collectors.joining(" ou "));
            return new RequisitoDoTextoResponse(proposta.vantagem().getId(), proposta.vantagem().getNome(),
                    proposta.antes(), depois, donos.size(), naoCumprem);
        }).toList();
    }

    private static Set<Long> escolhidas(ExigirRenascimentoRequest pedido) {
        if (pedido.vantagemIds() == null || pedido.vantagemIds().isEmpty()
                || pedido.vantagemIds().stream().anyMatch(Objects::isNull)) {
            throw new ValidationException("Escolha ao menos uma vantagem.");
        }
        return new LinkedHashSet<>(pedido.vantagemIds());
    }
}
