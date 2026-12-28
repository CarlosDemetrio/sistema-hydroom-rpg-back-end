package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.EscadaPadrao;
import br.com.hydroom.rpg.fichacontrolador.model.DadoProspeccaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.EtapaRenascimento;
import br.com.hydroom.rpg.fichacontrolador.model.RegrasJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRenascimento;
import br.com.hydroom.rpg.fichacontrolador.repository.DadoProspeccaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RegrasJogoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** A escada de renascimento e ascensão do jogo, com os padrões já aplicados. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RenascimentoRegra {

    public record Dado(Long id, String nome, int faces) {
    }

    /** Dado nulo: etapa sem dado. {@code maximo} sem valor gravado é o número de faces; sem dado, nulo. */
    public record Etapa(Dado dado, Integer maximo) {
    }

    public record Escada(List<Etapa> renascimento, List<Etapa> ascensao, boolean padrao,
                         int gloriaPorCiclo, int gloriaParaAscender,
                         boolean ganhaCom20, boolean perdeNoFim,
                         int renascerDadoBase, int renascerPontosVantagem, int renascerPontosOutros,
                         /* Fora do padrao: vale 0 em jogo antigo e 10 em jogo novo */
                         int renascerXpAMais,
                         int ameacaPorRenascimento, int ameacaPorAscensao,
                         int npcAtributosPorRenascimento, int npcBonusPorRenascimento) {
    }

    private final RegrasJogoRepository regrasJogoRepository;
    private final DadoProspeccaoConfigRepository dadoRepository;

    public Escada doJogo(Long jogoId) {
        RegrasJogo regras = regrasJogoRepository.findByJogoId(jogoId).orElseGet(RegrasJogo::new);
        List<DadoProspeccaoConfig> dados = dadoRepository.findByJogoIdOrderByOrdemExibicao(jogoId);
        return new Escada(etapas(regras.getEtapasRenascimento(), dados), etapas(regras.getEtapasAscensao(), dados),
                regras.getEtapasRenascimento() == null && regras.getEtapasAscensao() == null
                        && regras.getGloriaPorCiclo() == null && regras.getGloriaParaAscender() == null
                        && regras.getGanhaCom20() == null && regras.getPerdeNoFim() == null
                        && regras.getRenascerDadoBase() == null && regras.getRenascerPontosVantagem() == null
                        && regras.getRenascerPontosOutros() == null && regras.getAmeacaPorRenascimento() == null
                        && regras.getAmeacaPorAscensao() == null && regras.getNpcAtributosPorRenascimento() == null
                        && regras.getNpcBonusPorRenascimento() == null,
                Objects.requireNonNullElse(regras.getGloriaPorCiclo(), EscadaPadrao.GLORIA_POR_CICLO),
                Objects.requireNonNullElse(regras.getGloriaParaAscender(), EscadaPadrao.GLORIA_PARA_ASCENDER),
                !Boolean.FALSE.equals(regras.getGanhaCom20()), !Boolean.FALSE.equals(regras.getPerdeNoFim()),
                Objects.requireNonNullElse(regras.getRenascerDadoBase(), EscadaPadrao.RENASCER_DADO_BASE),
                Objects.requireNonNullElse(regras.getRenascerPontosVantagem(), EscadaPadrao.RENASCER_PONTOS_VANTAGEM),
                Objects.requireNonNullElse(regras.getRenascerPontosOutros(), EscadaPadrao.RENASCER_PONTOS_OUTROS),
                Objects.requireNonNullElse(regras.getRenascerXpAMais(), 0),
                Objects.requireNonNullElse(regras.getAmeacaPorRenascimento(), EscadaPadrao.AMEACA_POR_RENASCIMENTO),
                Objects.requireNonNullElse(regras.getAmeacaPorAscensao(), EscadaPadrao.AMEACA_POR_ASCENSAO),
                Objects.requireNonNullElse(regras.getNpcAtributosPorRenascimento(),
                        EscadaPadrao.NPC_ATRIBUTOS_POR_RENASCIMENTO),
                Objects.requireNonNullElse(regras.getNpcBonusPorRenascimento(),
                        EscadaPadrao.NPC_BONUS_POR_RENASCIMENTO));
    }

    /** Etapa n, de 1 em diante. Acima da última vale a última: encurtar a escada não tira o dado de quem já passou. 0 ou escada vazia: nulo. */
    public static Etapa etapa(List<Etapa> etapas, int n) {
        return n < 1 || etapas.isEmpty() ? null : etapas.get(Math.min(n, etapas.size()) - 1);
    }

    /** O próximo passo; nulo no fim da escada. */
    public static TipoRenascimento proximo(Escada escada, int renascimentos, int ascensoes) {
        if (renascimentos < escada.renascimento().size()) {
            return TipoRenascimento.RENASCIMENTO;
        }
        return ascensoes < escada.ascensao().size() ? TipoRenascimento.ASCENSAO : null;
    }

    private static List<Etapa> etapas(List<EtapaRenascimento> gravadas, List<DadoProspeccaoConfig> dados) {
        if (gravadas == null) {
            return EscadaPadrao.FACES.stream()
                    .map(faces -> etapaCom(dados.stream()
                            .filter(d -> faces.equals(d.getNumeroFaces()))
                            .findFirst().map(RenascimentoRegra::dado).orElse(null), null))
                    .toList();
        }
        Map<Long, Dado> porId = dados.stream().map(RenascimentoRegra::dado)
                .collect(Collectors.toMap(Dado::id, Function.identity()));
        // Dado apagado: a etapa fica sem dado
        return gravadas.stream()
                .map(e -> etapaCom(e.dadoId() == null ? null : porId.get(e.dadoId()), e.maximo()))
                .toList();
    }

    private static Etapa etapaCom(Dado dado, Integer maximo) {
        return new Etapa(dado, maximo != null || dado == null ? maximo : Integer.valueOf(dado.faces()));
    }

    private static Dado dado(DadoProspeccaoConfig config) {
        return new Dado(config.getId(), config.getNome(), config.getNumeroFaces());
    }
}
