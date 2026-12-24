package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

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

    /** Consulta que conta quantos donos distintos (ficha, classe etc.) usam o id. */
    private record Uso(String singular, String plural, String jpql) {}

    private static Uso ficha(String entidade, String filtro) {
        return new Uso("ficha", "fichas", "select count(distinct e.ficha.id) from " + entidade
                + " e where e.ficha.deletedAt is null and e.deletedAt is null and " + filtro);
    }

    private static Uso escolhaDaFicha(String campo) {
        return new Uso("ficha", "fichas",
                "select count(e) from Ficha e where e.deletedAt is null and e." + campo + ".id = :id");
    }

    private static Uso classe(String entidade, String dono, String campo) {
        return new Uso("classe", "classes", "select count(distinct e." + dono + ".id) from " + entidade
                + " e where e." + dono + ".deletedAt is null and e.deletedAt is null and e." + campo + ".id = :id");
    }

    private static Uso raca(String entidade, String campo) {
        return new Uso("raça", "raças", "select count(distinct e.raca.id) from " + entidade
                + " e where e.raca.deletedAt is null and e.deletedAt is null and e." + campo + ".id = :id");
    }

    private static Uso preRequisito(String campo) {
        return new Uso("vantagem (como pré-requisito)", "vantagens (como pré-requisito)",
                "select count(distinct e.vantagem.id) from VantagemPreRequisito e where e.vantagem.deletedAt is null "
                        + "and e.deletedAt is null and e." + campo + ".id = :id");
    }

    private static Uso efeitoDeVantagem(String campo) {
        return new Uso("vantagem (como efeito)", "vantagens (como efeito)",
                "select count(distinct e.vantagemConfig.id) from VantagemEfeito e where e.vantagemConfig.deletedAt is null "
                        + "and e.deletedAt is null and e." + campo + ".id = :id");
    }

    private static Uso efeitoDeItem(String campo) {
        return new Uso("item (como efeito)", "itens (como efeito)",
                "select count(distinct e.itemConfig.id) from ItemEfeito e where e.itemConfig.deletedAt is null "
                        + "and e." + campo + ".id = :id");
    }

    private static Uso doJogo(String singular, String plural, String entidade, String campo) {
        return new Uso(singular, plural,
                "select count(e) from " + entidade + " e where e.deletedAt is null and e." + campo + ".id = :id");
    }

    private static final Map<Class<?>, List<Uso>> USOS = Map.ofEntries(
            Map.entry(AtributoConfig.class, List.of(
                    raca("RacaBonusAtributo", "atributo"),
                    efeitoDeVantagem("atributoAlvo"),
                    efeitoDeItem("atributoAlvo"),
                    preRequisito("atributo"),
                    new Uso("dificuldade de NPC", "dificuldades de NPC",
                            "select count(distinct e.npcDificuldadeConfig.id) from NpcDificuldadeAtributo e "
                                    + "where e.npcDificuldadeConfig.deletedAt is null and e.atributoConfig.id = :id"),
                    ficha("FichaAtributo", "e.atributoConfig.id = :id and (coalesce(e.base, 0) <> 0 "
                            + "or coalesce(e.nivel, 0) <> 0 or coalesce(e.outros, 0) <> 0)"))),
            Map.entry(AptidaoConfig.class, List.of(
                    classe("ClasseAptidaoBonus", "classe", "aptidao"),
                    efeitoDeVantagem("aptidaoAlvo"),
                    efeitoDeItem("aptidaoAlvo"),
                    preRequisito("aptidao"),
                    ficha("FichaAptidao", "e.aptidaoConfig.id = :id and (coalesce(e.base, 0) <> 0 "
                            + "or coalesce(e.sorte, 0) <> 0 or coalesce(e.classe, 0) <> 0 or coalesce(e.outros, 0) <> 0)"))),
            Map.entry(BonusConfig.class, List.of(
                    classe("ClasseBonus", "classe", "bonus"),
                    efeitoDeVantagem("bonusAlvo"),
                    efeitoDeItem("bonusAlvo"),
                    ficha("FichaBonus", "e.bonusConfig.id = :id and (coalesce(e.gloria, 0) <> 0 "
                            + "or coalesce(e.outros, 0) <> 0)"))),
            Map.entry(VantagemConfig.class, List.of(
                    classe("ClasseVantagemPreDefinida", "classePersonagem", "vantagemConfig"),
                    raca("RacaVantagemPreDefinida", "vantagemConfig"),
                    preRequisito("requisito"),
                    ficha("FichaVantagem", "e.vantagemConfig.id = :id"))),
            Map.entry(ClassePersonagem.class, List.of(
                    escolhaDaFicha("classe"),
                    raca("RacaClassePermitida", "classe"),
                    preRequisito("classe"))),
            Map.entry(Raca.class, List.of(escolhaDaFicha("raca"), preRequisito("raca"))),
            Map.entry(GeneroConfig.class, List.of(escolhaDaFicha("genero"))),
            Map.entry(IndoleConfig.class, List.of(escolhaDaFicha("indole"))),
            Map.entry(PresencaConfig.class, List.of(escolhaDaFicha("presenca"))),
            Map.entry(TipoAptidao.class, List.of(doJogo("aptidão", "aptidões", "AptidaoConfig", "tipoAptidao"))),
            Map.entry(CategoriaVantagem.class,
                    List.of(doJogo("vantagem", "vantagens", "VantagemConfig", "categoriaVantagem"))),
            Map.entry(MembroCorpoConfig.class, List.of(
                    efeitoDeVantagem("membroAlvo"),
                    ficha("FichaVidaMembro", "e.membroCorpoConfig.id = :id and coalesce(e.danoRecebido, 0) <> 0"))),
            Map.entry(DadoProspeccaoConfig.class, List.of(
                    ficha("FichaProspeccao", "e.dadoProspeccaoConfig.id = :id and coalesce(e.quantidade, 0) <> 0"))),
            Map.entry(ItemConfig.class, List.of(
                    classe("ClasseEquipamentoInicial", "classe", "itemConfig"),
                    ficha("FichaItem", "e.itemConfig.id = :id"))));

    private final EntityManager entityManager;

    public void exigirSemUso(ConfiguracaoEntity config) {
        List<String> ondeEstaEmUso = new ArrayList<>();
        for (Uso uso : USOS.getOrDefault(org.hibernate.Hibernate.getClass(config), List.of())) {
            long total = entityManager.createQuery(uso.jpql(), Long.class)
                    .setParameter("id", config.getId())
                    .getSingleResult();
            if (total > 0) {
                ondeEstaEmUso.add(total + " " + (total == 1 ? uso.singular() : uso.plural()));
            }
        }
        if (config instanceof AtributoConfig atributo) {
            List<String> bonus = bonusQueCitam(atributo.getJogo().getId(), atributo.getAbreviacao());
            if (!bonus.isEmpty()) {
                ondeEstaEmUso.add("fórmula dos bônus " + String.join(", ", bonus));
            }
        }
        if (!ondeEstaEmUso.isEmpty()) {
            throw new ConflictException("Não é possível excluir: está em uso em " + String.join("; ", ondeEstaEmUso)
                    + ". Troque ou remova nesses lugares e exclua de novo.");
        }
    }

    /** Nomes dos bônus do jogo cuja fórmula cita a sigla. */
    public List<String> bonusQueCitam(Long jogoId, String sigla) {
        if (sigla == null || sigla.isBlank()) {
            return List.of();
        }
        Pattern citacao = Pattern.compile(
                "(?<![A-Za-z0-9_])" + Pattern.quote(sigla) + "(?![A-Za-z0-9_])", Pattern.CASE_INSENSITIVE);
        return entityManager.createQuery(
                        "select b from BonusConfig b where b.jogo.id = :jogo and b.deletedAt is null "
                                + "order by b.ordemExibicao", BonusConfig.class)
                .setParameter("jogo", jogoId)
                .getResultList().stream()
                .filter(b -> b.getFormulaBase() != null && citacao.matcher(b.getFormulaBase()).find())
                .map(BonusConfig::getNome)
                .toList();
    }
}
