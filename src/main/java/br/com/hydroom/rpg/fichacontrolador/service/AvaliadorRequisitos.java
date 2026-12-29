package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.RequisitoDaFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaBonusRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Confere as condições de vantagens e aptidões contra o que a ficha tem. */
@Component
@RequiredArgsConstructor
public class AvaliadorRequisitos {

    private static final String EXCLUIDO = "um requisito excluído pelo Mestre";
    private static final String SECRETO = "um requisito que só o Mestre conhece";

    private final FichaVantagemRepository fichaVantagemRepository;
    private final FichaAtributoRepository fichaAtributoRepository;
    private final FichaAptidaoRepository fichaAptidaoRepository;
    private final FichaBonusRepository fichaBonusRepository;
    private final PartesDoJogoService partesDoJogoService;
    private final VisibilidadeDeVantagens visibilidade;

    /** O que a ficha já tem, por id de configuração: lido uma vez para conferir os requisitos. */
    public record Situacao(Map<Long, Integer> vantagens, Map<Long, Integer> atributos,
                            Map<Long, Integer> aptidoes, boolean temAptidoes,
                            Supplier<VisibilidadeDeVantagens.Visao> visao, Map<Long, Integer> bonus) {}

    public Situacao situacaoDe(Ficha ficha) {
        Long fichaId = ficha.getId();
        return new Situacao(
                fichaVantagemRepository.findByFichaIdWithConfig(fichaId).stream().collect(Collectors.toMap(
                        v -> v.getVantagemConfig().getId(), FichaVantagem::getNivelAtual)),
                fichaAtributoRepository.findByFichaIdWithConfig(fichaId).stream().collect(Collectors.toMap(
                        a -> a.getAtributoConfig().getId(),
                        // o valor que o jogador vê sem vantagem, item e "outros"
                        a -> a.getBase() + a.getNivel())),
                fichaAptidaoRepository.findByFichaIdWithConfig(fichaId).stream().collect(Collectors.toMap(
                        a -> a.getAptidaoConfig().getId(), FichaAptidao::getBase)),
                partesDoJogoService.ligada(ficha.getJogo().getId(), ParteDoJogo.APTIDOES),
                visibilidade.adiada(ficha.getJogo().getId()),
                fichaBonusRepository.findByFichaIdWithConfig(fichaId).stream().collect(Collectors.toMap(
                        b -> b.getBonusConfig().getId(),
                        // sem item nem efeito passageiro: o que é emprestado ou acaba não libera a compra
                        b -> b.getTotal() - Objects.requireNonNullElse(b.getItens(), 0)
                                - Objects.requireNonNullElse(b.getAjuste(), 0))));
    }

    /** O que o pré-requisito pede e quanto a ficha tem. */
    public String descrever(Ficha ficha, Situacao situacao, Requisito prereq) {
        return switch (prereq.getTipo()) {
            case VANTAGEM -> prereq.getRequisito().getNome() + " nível " + prereq.getNivelMinimo()
                    + " (você tem " + situacao.vantagens().getOrDefault(prereq.getRequisito().getId(), 0) + ")";
            case ATRIBUTO -> prereq.getAtributo().getNome() + " " + prereq.getValorMinimo()
                    + " (você tem " + situacao.atributos().getOrDefault(prereq.getAtributo().getId(), 0) + ")";
            case APTIDAO -> prereq.getAptidao().getNome() + " " + prereq.getValorMinimo()
                    + " (você tem " + situacao.aptidoes().getOrDefault(prereq.getAptidao().getId(), 0) + ")";
            case BONUS -> prereq.getBonus().getNome() + " " + prereq.getValorMinimo()
                    + " (você tem " + situacao.bonus().getOrDefault(prereq.getBonus().getId(), 0) + ")";
            case NIVEL -> "nível " + prereq.getValorMinimo() + " (você está no " + ficha.getNivel() + ")";
            case RENASCIMENTO -> contagem(prereq.getValorMinimo(), "renascimento", "renascimentos")
                    + " (você tem " + renascimentos(ficha) + ")";
            case ASCENSAO -> contagem(prereq.getValorMinimo(), "ascensão", "ascensões")
                    + " (você tem " + ascensoes(ficha) + ")";
            case RACA -> "raça " + prereq.getRaca().getNome();
            case CLASSE -> "classe " + prereq.getClasse().getNome();
        };
    }

    public boolean verificarPreRequisito(Ficha ficha, Situacao situacao, Requisito prereq) {
        if (excluido(prereq)) {
            return false;
        }
        return switch (prereq.getTipo()) {
            case VANTAGEM -> atende(situacao.vantagens().get(prereq.getRequisito().getId()), prereq.getNivelMinimo());
            case ATRIBUTO -> atende(situacao.atributos().get(prereq.getAtributo().getId()), prereq.getValorMinimo());
            // Sem aptidões no jogo, o requisito conta como atendido: senão ninguém compraria
            case APTIDAO -> !situacao.temAptidoes()
                    || atende(situacao.aptidoes().get(prereq.getAptidao().getId()), prereq.getValorMinimo());
            case RACA -> ficha.getRaca() != null && ficha.getRaca().getId().equals(prereq.getRaca().getId());
            case CLASSE -> ficha.getClasse() != null && ficha.getClasse().getId().equals(prereq.getClasse().getId());
            // Ficha sem a linha do bônus conta como 0
            case BONUS -> situacao.bonus().getOrDefault(prereq.getBonus().getId(), 0) >= prereq.getValorMinimo();
            case NIVEL -> ficha.getNivel() >= prereq.getValorMinimo();
            case RENASCIMENTO -> renascimentos(ficha) >= prereq.getValorMinimo();
            case ASCENSAO -> ascensoes(ficha) >= prereq.getValorMinimo();
        };
    }

    /**
     * O Mestre apagou o que o pré-requisito pede (ou a referência ficou nula): conta como não
     * atendido. Ler o nome de um excluído lança exceção, por isso passa por {@link ReferenciaExcluida}.
     */
    public boolean excluido(Requisito prereq) {
        String nome = switch (prereq.getTipo()) {
            case VANTAGEM -> ReferenciaExcluida.ler(prereq.getRequisito(), VantagemConfig::getNome);
            case ATRIBUTO -> ReferenciaExcluida.ler(prereq.getAtributo(), AtributoConfig::getNome);
            case APTIDAO -> ReferenciaExcluida.ler(prereq.getAptidao(), AptidaoConfig::getNome);
            case RACA -> ReferenciaExcluida.ler(prereq.getRaca(), Raca::getNome);
            case CLASSE -> ReferenciaExcluida.ler(prereq.getClasse(), ClassePersonagem::getNome);
            case BONUS -> ReferenciaExcluida.ler(prereq.getBonus(), BonusConfig::getNome);
            case NIVEL -> "nível";
            case RENASCIMENTO -> "renascimento";
            case ASCENSAO -> "ascensão";
        };
        return nome == null || nome.equals(ReferenciaExcluida.TEXTO);
    }

    private static String contagem(int quantas, String uma, String varias) {
        return quantas + " " + (quantas == 1 ? uma : varias);
    }

    private static int renascimentos(Ficha ficha) {
        return Objects.requireNonNullElse(ficha.getRenascimentos(), 0);
    }

    private static int ascensoes(Ficha ficha) {
        return Objects.requireNonNullElse(ficha.getAscensoes(), 0);
    }

    /** Falso quando a ficha não tem o que se exige. */
    private boolean atende(Integer valor, Integer minimo) {
        return valor != null && valor >= minimo;
    }

    /** Um grupo por {@code grupo}, inclusive os cumpridos. */
    public List<RequisitoDaFichaResponse> conferir(Ficha ficha, Situacao situacao, List<AptidaoRequisito> requisitos) {
        return porGrupo(requisitos).stream()
                .map(grupo -> new RequisitoDaFichaResponse(
                        grupo.stream().map(r -> alternativa(ficha, situacao, r)).toList()))
                .toList();
    }

    /** A frase do que falta para subir a aptidão, ou {@code null} se todos os grupos estão atendidos. */
    public String recusa(Ficha ficha, Situacao situacao, String aptidao, List<AptidaoRequisito> requisitos) {
        List<String> faltam = new ArrayList<>();
        for (List<AptidaoRequisito> grupo : porGrupo(requisitos)) {
            if (grupo.stream().noneMatch(r -> verificarPreRequisito(ficha, situacao, r))) {
                faltam.add(grupo.stream()
                        .map(r -> comQuantoTem(r, alternativa(ficha, situacao, r)))
                        .collect(Collectors.joining(" ou ")));
            }
        }
        return faltam.isEmpty() ? null : aptidao + " requer " + String.join("; e também ", faltam) + ".";
    }

    private static Collection<List<AptidaoRequisito>> porGrupo(List<AptidaoRequisito> requisitos) {
        return requisitos.stream()
                .collect(Collectors.groupingBy(AptidaoRequisito::getGrupo, TreeMap::new, Collectors.toList()))
                .values();
    }

    private RequisitoDaFichaResponse.Alternativa alternativa(Ficha ficha, Situacao situacao, Requisito r) {
        if (excluido(r)) {
            return new RequisitoDaFichaResponse.Alternativa(EXCLUIDO, null, false, null, null);
        }
        boolean atendido = verificarPreRequisito(ficha, situacao, r);
        return switch (r.getTipo()) {
            case VANTAGEM -> {
                Long id = r.getRequisito().getId();
                if (!situacao.visao().get().ve(id)) {
                    yield new RequisitoDaFichaResponse.Alternativa(SECRETO, null, atendido, null, null);
                }
                String nivel = r.getNivelMinimo() > 1 ? " nível " + r.getNivelMinimo() : "";
                yield new RequisitoDaFichaResponse.Alternativa(r.getRequisito().getNome() + nivel,
                        situacao.vantagens().getOrDefault(id, 0), atendido, null, null);
            }
            case ATRIBUTO -> new RequisitoDaFichaResponse.Alternativa(
                    r.getAtributo().getNome() + " " + r.getValorMinimo(),
                    situacao.atributos().getOrDefault(r.getAtributo().getId(), 0), atendido, null, null);
            case APTIDAO -> new RequisitoDaFichaResponse.Alternativa(
                    r.getAptidao().getNome() + " " + r.getValorMinimo(),
                    situacao.aptidoes().getOrDefault(r.getAptidao().getId(), 0), atendido,
                    r.getAptidao().getId(), r.getValorMinimo());
            case BONUS -> new RequisitoDaFichaResponse.Alternativa(
                    r.getBonus().getNome() + " " + r.getValorMinimo(),
                    situacao.bonus().getOrDefault(r.getBonus().getId(), 0), atendido, null, null);
            case NIVEL -> new RequisitoDaFichaResponse.Alternativa(
                    "nível " + r.getValorMinimo(), ficha.getNivel(), atendido, null, null);
            case RENASCIMENTO -> new RequisitoDaFichaResponse.Alternativa(
                    contagem(r.getValorMinimo(), "renascimento", "renascimentos"),
                    renascimentos(ficha), atendido, null, null);
            case ASCENSAO -> new RequisitoDaFichaResponse.Alternativa(
                    contagem(r.getValorMinimo(), "ascensão", "ascensões"), ascensoes(ficha), atendido, null, null);
            case RACA -> new RequisitoDaFichaResponse.Alternativa(
                    "raça " + r.getRaca().getNome(), null, atendido, null, null);
            case CLASSE -> new RequisitoDaFichaResponse.Alternativa(
                    "classe " + r.getClasse().getNome(), null, atendido, null, null);
        };
    }

    private static String comQuantoTem(Requisito r, RequisitoDaFichaResponse.Alternativa a) {
        if (a.tem() == null || r.getTipo() == TipoPreRequisito.VANTAGEM && r.getNivelMinimo() <= 1) {
            return a.texto();
        }
        String antes = r.getTipo() == TipoPreRequisito.NIVEL ? " (você está no " : " (você tem ";
        return a.texto() + antes + a.tem() + ")";
    }
}
