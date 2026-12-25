package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Confere as condições de vantagens contra o que a ficha tem. */
@Component
@RequiredArgsConstructor
public class AvaliadorRequisitos {

    private final FichaVantagemRepository fichaVantagemRepository;
    private final FichaAtributoRepository fichaAtributoRepository;
    private final FichaAptidaoRepository fichaAptidaoRepository;
    private final PartesDoJogoService partesDoJogoService;
    private final VisibilidadeDeVantagens visibilidade;

    /** O que a ficha já tem, por id de configuração: lido uma vez para conferir os requisitos. */
    public record Situacao(Map<Long, Integer> vantagens, Map<Long, Integer> atributos,
                            Map<Long, Integer> aptidoes, boolean temAptidoes,
                            Supplier<VisibilidadeDeVantagens.Visao> visao) {}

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
                visibilidade.adiada(ficha.getJogo().getId()));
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
            case NIVEL -> "nível " + prereq.getValorMinimo() + " (você está no " + ficha.getNivel() + ")";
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
            case NIVEL -> ficha.getNivel() >= prereq.getValorMinimo();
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
            case NIVEL -> "nível";
        };
        return nome == null || nome.equals(ReferenciaExcluida.TEXTO);
    }

    /** Falso quando a ficha não tem o que se exige. */
    private boolean atende(Integer valor, Integer minimo) {
        return valor != null && valor >= minimo;
    }
}
