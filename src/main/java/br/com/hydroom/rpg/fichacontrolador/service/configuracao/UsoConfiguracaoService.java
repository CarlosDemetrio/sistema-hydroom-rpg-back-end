package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.SaldoDaSessao;
import java.util.stream.Stream;
import java.util.Objects;
import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.model.RegrasJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Impede excluir uma configuração que outra configuração ou alguma ficha ainda usa.
 * A mensagem é lida pelo Mestre: diz onde está em uso e o que fazer.
 */
@Component
@RequiredArgsConstructor
public class UsoConfiguracaoService {

    /** Quem usa o id: o nome de cada dono distinto (ficha, classe etc.). */
    private record Uso(String singular, String plural, String jpql) {}

    private static final int NOMES_CITADOS = 3;

    private static Uso uso(String singular, String plural, String dono, String ids) {
        return new Uso(singular, plural, "select d.nome from " + dono + " d where d.deletedAt is null "
                + "and d.id in (" + ids + ") order by d.nome");
    }

    private static Uso ficha(String entidade, String filtro) {
        return uso("ficha", "fichas", "Ficha",
                "select e.ficha.id from " + entidade + " e where e.deletedAt is null and " + filtro);
    }

    private static Uso dinheiroInicial(String singular, String plural, String dono, String campo) {
        return uso(singular, plural, dono,
                "select e." + campo + " from DinheiroInicial e where e.moedaId = :id");
    }

    private static Uso escolhaDaFicha(String campo) {
        return uso("ficha", "fichas", "Ficha", "select e.id from Ficha e where e." + campo + ".id = :id");
    }

    private static Uso classe(String entidade, String dono, String campo) {
        return uso("classe", "classes", "ClassePersonagem",
                "select e." + dono + ".id from " + entidade + " e where e.deletedAt is null and e." + campo + ".id = :id");
    }

    private static Uso raca(String entidade, String campo) {
        return uso("raça", "raças", "Raca",
                "select e.raca.id from " + entidade + " e where e.deletedAt is null and e." + campo + ".id = :id");
    }

    private static Uso preRequisito(String campo) {
        return uso("vantagem (como pré-requisito)", "vantagens (como pré-requisito)", "VantagemConfig",
                "select e.vantagem.id from VantagemPreRequisito e where e.deletedAt is null and e." + campo + ".id = :id");
    }

    private static Uso requisitoDeAptidao(String campo) {
        return uso("aptidão (como requisito)", "aptidões (como requisito)", "AptidaoConfig",
                "select e.aptidaoConfig.id from AptidaoRequisito e where e.deletedAt is null and e." + campo + ".id = :id");
    }

    private static Uso efeitoDeVantagem(String campo) {
        return uso("vantagem (como efeito)", "vantagens (como efeito)", "VantagemConfig",
                "select e.vantagemConfig.id from VantagemEfeito e where e.deletedAt is null and e." + campo + ".id = :id");
    }

    private static Uso efeitoDeItem(String campo) {
        return uso("item (como efeito)", "itens (como efeito)", "ItemConfig",
                "select e.itemConfig.id from ItemEfeito e where e." + campo + ".id = :id");
    }

    /** O que o Mestre deu a um exemplar: cita a ficha. */
    private static Uso dadivaDeExemplar(String campo) {
        return uso("ficha (num item dela)", "fichas (num item delas)", "Ficha",
                "select e.fichaItem.ficha.id from FichaItemDadiva e where e.deletedAt is null "
                        + "and e.fichaItem.deletedAt is null and e.dadiva." + campo + ".id = :id");
    }

    private static Uso efeitoDeCondicao(AlvoEfeito alvo) {
        return uso("condição (como efeito)", "condições (como efeito)", "CondicaoConfig",
                "select c.id from CondicaoConfig c join c.efeitos e where e.alvo = "
                        + AlvoEfeito.class.getName() + "." + alvo.name() + " and e.alvoConfigId = :id");
    }

    private static Uso doJogo(String singular, String plural, String entidade, String campo) {
        return uso(singular, plural, entidade, "select e.id from " + entidade + " e where e." + campo + ".id = :id");
    }

    private static final Map<Class<?>, List<Uso>> USOS = Map.ofEntries(
            Map.entry(AtributoConfig.class, List.of(
                    raca("RacaBonusAtributo", "atributo"),
                    efeitoDeVantagem("atributoAlvo"),
                    efeitoDeItem("atributoAlvo"),
                    efeitoDeCondicao(AlvoEfeito.ATRIBUTO),
                    preRequisito("atributo"),
                    requisitoDeAptidao("atributo"),
                    ficha("FichaAtributo", "e.atributoConfig.id = :id and (coalesce(e.base, 0) <> 0 "
                            + "or coalesce(e.nivel, 0) <> 0 or coalesce(e.outros, 0) <> 0 or coalesce(e.ajuste, 0) <> 0)"))),
            Map.entry(AptidaoConfig.class, List.of(
                    classe("ClasseAptidaoBonus", "classe", "aptidao"),
                    efeitoDeVantagem("aptidaoAlvo"),
                    efeitoDeItem("aptidaoAlvo"),
                    efeitoDeCondicao(AlvoEfeito.APTIDAO),
                    preRequisito("aptidao"),
                    requisitoDeAptidao("aptidao"),
                    ficha("FichaAptidao", "e.aptidaoConfig.id = :id and (coalesce(e.base, 0) <> 0 "
                            + "or coalesce(e.sorte, 0) <> 0 or coalesce(e.classe, 0) <> 0 or coalesce(e.outros, 0) <> 0)"))),
            Map.entry(BonusConfig.class, List.of(
                    classe("ClasseBonus", "classe", "bonus"),
                    efeitoDeVantagem("bonusAlvo"),
                    efeitoDeItem("bonusAlvo"),
                    efeitoDeCondicao(AlvoEfeito.BONUS),
                    preRequisito("bonus"),
                    ficha("FichaBonus", "e.bonusConfig.id = :id and (coalesce(e.gloria, 0) <> 0 "
                            + "or coalesce(e.outros, 0) <> 0)"))),
            Map.entry(VantagemConfig.class, List.of(
                    classe("ClasseVantagemPreDefinida", "classePersonagem", "vantagemConfig"),
                    raca("RacaVantagemPreDefinida", "vantagemConfig"),
                    preRequisito("requisito"),
                    requisitoDeAptidao("requisito"),
                    efeitoDeItem("dadiva.vantagemAlvo"),
                    dadivaDeExemplar("vantagemAlvo"),
                    ficha("FichaVantagem", "e.vantagemConfig.id = :id"))),
            Map.entry(ClassePersonagem.class, List.of(
                    escolhaDaFicha("classe"),
                    raca("RacaClassePermitida", "classe"),
                    preRequisito("classe"), requisitoDeAptidao("classe"))),
            Map.entry(Raca.class, List.of(escolhaDaFicha("raca"), preRequisito("raca"), requisitoDeAptidao("raca"))),
            Map.entry(GeneroConfig.class, List.of(escolhaDaFicha("genero"))),
            Map.entry(IndoleConfig.class, List.of(escolhaDaFicha("indole"))),
            Map.entry(PresencaConfig.class, List.of(escolhaDaFicha("presenca"))),
            Map.entry(TipoAptidao.class, List.of(doJogo("aptidão", "aptidões", "AptidaoConfig", "tipoAptidao"))),
            Map.entry(CategoriaVantagem.class,
                    List.of(doJogo("vantagem", "vantagens", "VantagemConfig", "categoriaVantagem"))),
            Map.entry(MembroCorpoConfig.class, List.of(
                    efeitoDeVantagem("membroAlvo"),
                    ficha("FichaVidaMembro", "e.membroCorpoConfig.id = :id and coalesce(e.danoRecebido, 0) <> 0"))),
            Map.entry(HabilidadeConfig.class, List.of(
                    efeitoDeItem("dadiva.habilidadeAlvo"),
                    dadivaDeExemplar("habilidadeAlvo"),
                    ficha("FichaHabilidade", "e.habilidadeConfig.id = :id"),
                    doJogo("habilidade", "habilidades", "HabilidadeConfig", "evoluiDe"))),
            Map.entry(DadoProspeccaoConfig.class, List.of(
                    ficha("FichaProspeccao", "e.dadoProspeccaoConfig.id = :id and coalesce(e.quantidade, 0) <> 0"),
                    uso("ficha", "fichas", "Ficha", "select g.ficha.id from FichaProspeccaoGanho g "
                            + "where g.dadoProspeccaoConfig.id = :id and " + SaldoDaSessao.GANHO_COM_SALDO))),
            Map.entry(MoedaConfig.class, List.of(
                    uso("ficha", "fichas", "Ficha",
                            "select e.fichaId from FichaMoeda e where e.moedaId = :id and e.quantidade <> 0"),
                    dinheiroInicial("classe", "classes", "ClassePersonagem", "classeId"),
                    dinheiroInicial("raça", "raças", "Raca", "racaId"))),
            Map.entry(RaridadeItemConfig.class, List.of(
                    ficha("FichaItem", "e.raridade.id = :id"))),
            Map.entry(CondicaoConfig.class, List.of(
                    efeitoDeItem("dadiva.condicaoAlvo"),
                    dadivaDeExemplar("condicaoAlvo"),
                    ficha("FichaCondicao", "e.condicao.id = :id"))),
            Map.entry(ItemConfig.class, List.of(
                    classe("ClasseEquipamentoInicial", "classe", "itemConfig"),
                    raca("RacaEquipamentoInicial", "itemConfig"),
                    uso("kit", "kits", "KitConfig", "select e.kit.id from KitItem e where e.itemConfig.id = :id"),
                    ficha("FichaItem", "e.itemConfig.id = :id"))));

    private final EntityManager entityManager;
    private final AuthorizationService authorizationService;

    public void exigirSemUso(ConfiguracaoEntity config) {
        List<String> ondeEstaEmUso = new ArrayList<>();
        for (Uso uso : USOS.getOrDefault(org.hibernate.Hibernate.getClass(config), List.of())) {
            List<String> nomes = entityManager.createQuery(uso.jpql(), String.class)
                    .setParameter("id", config.getId())
                    .getResultList();
            if (!nomes.isEmpty()) {
                ondeEstaEmUso.add(nomes.size() + " " + (nomes.size() == 1 ? uso.singular() : uso.plural())
                        + " (" + citar(nomes) + ")");
            }
        }
        if (config instanceof AtributoConfig atributo) {
            ondeEstaEmUso.addAll(formulasQueCitam(atributo.getJogo().getId(), atributo.getAbreviacao()));
        }
        papeisEscolhidos(config).forEach(papel ->
                ondeEstaEmUso.add("atributo de " + papel + " (Regras do jogo)"));
        if (usadoEmFaixaDeCarga(config)) {
            ondeEstaEmUso.add("faixas de peso (Regras do jogo)");
        }
        if (usadoEmEscada(config)) {
            ondeEstaEmUso.add("escada de renascimento (Regras do jogo)");
        }
        if (!ondeEstaEmUso.isEmpty()) {
            // Habilidade o Jogador também exclui: nome ou quantidade revelariam um NPC escondido
            if (config instanceof HabilidadeConfig habilidade
                    && !authorizationService.isMestreNoJogo(habilidade.getJogo().getId())) {
                throw new ConflictException(ValidationMessages.Habilidade.EM_USO_SEM_NOMES);
            }
            throw new ConflictException("Não é possível excluir: está em uso em " + String.join("; ", ondeEstaEmUso)
                    + ". Troque ou remova nesses lugares e exclua de novo.");
        }
    }

    private List<String> papeisEscolhidos(ConfiguracaoEntity config) {
        if (!(config instanceof AtributoConfig)) {
            return List.of();
        }
        return entityManager.createQuery("select r from RegrasJogo r where r.jogo.id = :jogo", RegrasJogo.class)
                .setParameter("jogo", config.getJogo().getId())
                .getResultList().stream()
                .flatMap(r -> Stream.of(
                        papel(r.getAtributoVida(), config, "vida"),
                        papel(r.getAtributoEssencia(), config, "essência"),
                        papel(r.getAtributoCarga(), config, "carga")))
                .filter(Objects::nonNull)
                .toList();
    }

    private static String papel(AtributoConfig escolhido, ConfiguracaoEntity config, String nome) {
        return escolhido != null && escolhido.getId().equals(config.getId()) ? nome : null;
    }

    private boolean usadoEmFaixaDeCarga(ConfiguracaoEntity config) {
        AlvoEfeito alvo = config instanceof AtributoConfig ? AlvoEfeito.ATRIBUTO
                : config instanceof AptidaoConfig ? AlvoEfeito.APTIDAO
                : config instanceof BonusConfig ? AlvoEfeito.BONUS : null;
        if (alvo == null) {
            return false;
        }
        return entityManager.createQuery("select r from RegrasJogo r where r.jogo.id = :jogo", RegrasJogo.class)
                .setParameter("jogo", config.getJogo().getId())
                .getResultList().stream()
                .flatMap(r -> r.getFaixasCarga().stream())
                .flatMap(f -> f.penalidades().stream())
                .anyMatch(p -> p.alvo() == alvo && config.getId().equals(p.alvoConfigId()));
    }

    /** Só a escada gravada segura o dado; a padrão é refeita com o que o jogo tiver. */
    private boolean usadoEmEscada(ConfiguracaoEntity config) {
        if (!(config instanceof DadoProspeccaoConfig)) {
            return false;
        }
        return entityManager.createQuery("select r from RegrasJogo r where r.jogo.id = :jogo", RegrasJogo.class)
                .setParameter("jogo", config.getJogo().getId())
                .getResultList().stream()
                .flatMap(r -> Stream.of(r.getEtapasRenascimento(), r.getEtapasAscensao()))
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .anyMatch(e -> config.getId().equals(e.dadoId()));
    }

    /** "A", "A e B", "A, B e C" ou "A, B, C e mais 2". */
    private static String citar(List<String> nomes) {
        if (nomes.size() > NOMES_CITADOS) {
            return String.join(", ", nomes.subList(0, NOMES_CITADOS)) + " e mais " + (nomes.size() - NOMES_CITADOS);
        }
        int ultimo = nomes.size() - 1;
        return ultimo == 0 ? nomes.get(0) : String.join(", ", nomes.subList(0, ultimo)) + " e " + nomes.get(ultimo);
    }

    /**
     * Onde as fórmulas do jogo citam a sigla de um atributo, um trecho por tipo de dono. Só as fórmulas
     * que aceitam siglas: bônus e efeito com alvo de vantagem ou de item. Custo de vantagem e ímpeto não
     * aceitam, e nenhuma fórmula aceita sigla de bônus ou de vantagem.
     */
    public List<String> formulasQueCitam(Long jogoId, String sigla) {
        if (sigla == null || sigla.isBlank()) {
            return List.of();
        }
        Pattern citacao = Pattern.compile(
                "(?<![\\p{L}0-9_])" + Pattern.quote(sigla) + "(?![\\p{L}0-9_])",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        List<String> trechos = new ArrayList<>();
        citando(trechos, "fórmula dos bônus ", citacao, jogoId,
                "select b.nome, b.formulaBase from BonusConfig b where b.jogo.id = :jogo and b.deletedAt is null "
                        + "order by b.ordemExibicao");
        citando(trechos, "fórmula de efeito das vantagens ", citacao, jogoId,
                "select v.nome, e.formula from VantagemEfeito e join e.vantagemConfig v "
                        + "where v.jogo.id = :jogo and v.deletedAt is null and e.deletedAt is null "
                        + "and e.tipoEfeito = " + TipoEfeito.class.getName() + ".FORMULA_CUSTOMIZADA "
                        + "and (e.atributoAlvo is not null or e.bonusAlvo is not null) order by v.nome");
        citando(trechos, "fórmula de efeito dos itens ", citacao, jogoId,
                "select i.nome, e.formula from ItemEfeito e join e.itemConfig i "
                        + "where i.jogo.id = :jogo and i.deletedAt is null "
                        + "and e.tipoEfeito = " + TipoItemEfeito.class.getName() + ".FORMULA_CUSTOMIZADA "
                        + "and (e.atributoAlvo is not null or e.aptidaoAlvo is not null "
                        + "or e.bonusAlvo is not null or e.alvoFormula is not null) order by i.nome");
        return trechos;
    }

    private void citando(List<String> trechos, String onde, Pattern citacao, Long jogoId, String jpql) {
        List<String> nomes = entityManager.createQuery(jpql, Object[].class)
                .setParameter("jogo", jogoId)
                .getResultList().stream()
                .filter(linha -> linha[1] != null && citacao.matcher((String) linha[1]).find())
                .map(linha -> (String) linha[0])
                .distinct()
                .toList();
        if (!nomes.isEmpty()) {
            trechos.add(onde + citar(nomes));
        }
    }
}
