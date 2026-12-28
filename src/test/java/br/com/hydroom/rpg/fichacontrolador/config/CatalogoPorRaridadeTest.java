package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.CatalogoPadraoDeItens;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultAptidoesProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultAtributosProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultBonusProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultItensProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemEfeitoDefault;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRequisito;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Catálogo padrão: o que cada raridade pode dar")
class CatalogoPorRaridadeTest {

    private static final Pattern ESPECIAL =
            Pattern.compile("(?:^|\\n\\n)Efeito especial · ([^:\\n]{1,40}): ([^\\n]+)");

    /** Atributo mínimo dos novos (nulo: livre), bônus, vida, essência e aptidão. */
    private record Teto(Integer nivel, int bonus, int vida, int essencia, int aptidao) {}

    private static final Map<String, Teto> TETOS = Map.of(
            "Incomum", new Teto(null, 1, 5, 2, 4),
            "Raro", new Teto(7, 2, 8, 4, 5),
            "Muito Raro", new Teto(12, 3, 12, 6, 6),
            "Épico", new Teto(20, 4, 16, 9, 8),
            "Lendário", new Teto(null, 5, 25, 12, 10));

    /** O que a peça comum mais forte de cada tipo já dá. */
    private static final Map<String, Map<String, Integer>> PECA_COMUM = Map.of(
            "Armadura Leve", Map.of("Defesa", 2),
            "Armadura Média", Map.of("Defesa", 4, "Bloqueio", 1, "Furtividade", -1),
            "Armadura Pesada", Map.of("Defesa", 6, "Bloqueio", 2, "Furtividade", -3, "Esquiva", -1),
            "Escudo", Map.of("Bloqueio", 3),
            "Elmo", Map.of("Defesa", 1));

    private final List<ItemConfigDefault> itens = new DefaultItensProvider().getItens();
    private final Map<String, ItemConfigDefault> anteriores = CatalogoPadraoDeItens.itensAnteriores().stream()
            .collect(Collectors.toMap(ItemConfigDefault::nome, Function.identity()));

    @Test
    @DisplayName("Nenhum item pronto dá atributo")
    void semAtributo() {
        assertThat(itens).allSatisfy(i -> assertThat(i.efeitos()).as(i.nome())
                .extracting(ItemEfeitoDefault::tipoEfeito).doesNotContain(TipoItemEfeito.BONUS_ATRIBUTO));
    }

    @Test
    @DisplayName("Os 101 Comuns de antes só trocam nível por atributo; os 11 novos são de classe ou raça; nenhum tem efeito especial")
    void comum() {
        var comuns = itens.stream().filter(i -> i.raridadeNome().equals("Comum")).toList();
        assertThat(comuns).allSatisfy(i -> assertThat(i.descricao()).doesNotContain("Efeito especial"));
        assertThat(comuns).filteredOn(i -> anteriores.containsKey(i.nome())).hasSize(101)
                .allSatisfy(i -> assertThat(i).usingRecursiveComparison()
                        .ignoringFields("nivelMinimo", "requisitos").isEqualTo(anteriores.get(i.nome())));
        assertThat(comuns).filteredOn(i -> !anteriores.containsKey(i.nome())).hasSize(11)
                .allSatisfy(i -> assertThat(i.requisitos()).as(i.nome())
                        .anyMatch(r -> r.tipo() == TipoRequisito.CLASSE || r.tipo() == TipoRequisito.RACA));
    }

    @Test
    @DisplayName("Os bônus de cada raridade ficam dentro do teto")
    void tetos() {
        assertThat(itens).filteredOn(i -> !i.raridadeNome().equals("Comum") && !i.raridadeNome().equals("Único")
                && !List.of("Poção", "Munição").contains(i.tipoNome())).isNotEmpty().allSatisfy(i -> {
            Teto teto = TETOS.get(i.raridadeNome());
            if (teto.nivel() != null && !anteriores.containsKey(i.nome())) {
                assertThat(atributo(i)).as(i.nome()).isGreaterThanOrEqualTo(teto.nivel());
            }
            Map<String, Integer> alem = new HashMap<>();
            for (ItemEfeitoDefault e : i.efeitos()) {
                String alvo = switch (e.tipoEfeito()) {
                    case BONUS_DERIVADO -> e.bonusAlvoNome();
                    case BONUS_APTIDAO -> e.aptidaoAlvoNome();
                    case BONUS_VIDA -> "vida";
                    case BONUS_ESSENCIA -> "essencia";
                    default -> null;
                };
                if (alvo != null) {
                    alem.merge(alvo, e.valorFixo(), Integer::sum);
                }
            }
            PECA_COMUM.getOrDefault(i.tipoNome(), Map.of()).forEach((alvo, v) -> alem.merge(alvo, -v, Integer::sum));
            i.efeitos().stream().filter(e -> e.tipoEfeito() == TipoItemEfeito.BONUS_DERIVADO)
                    .forEach(e -> assertThat(alem.get(e.bonusAlvoNome())).as(i.nome() + " " + e.bonusAlvoNome())
                            .isLessThanOrEqualTo(teto.bonus()));
            i.efeitos().stream().filter(e -> e.tipoEfeito() == TipoItemEfeito.BONUS_APTIDAO)
                    .forEach(e -> assertThat(alem.get(e.aptidaoAlvoNome())).as(i.nome())
                            .isLessThanOrEqualTo(teto.aptidao()));
            assertThat(alem.getOrDefault("vida", 0)).as(i.nome()).isLessThanOrEqualTo(teto.vida());
            assertThat(alem.getOrDefault("essencia", 0)).as(i.nome()).isLessThanOrEqualTo(teto.essencia());
            if (!i.raridadeNome().equals("Épico")) {
                // Penalidade é valor negativo que passa do que a peça comum já tira
                assertThat(i.efeitos()).as(i.nome()).filteredOn(e -> e.valorFixo() != null && e.valorFixo() < 0)
                        .allMatch(e -> alem.get(e.tipoEfeito() == TipoItemEfeito.BONUS_APTIDAO ? e.aptidaoAlvoNome()
                                : e.tipoEfeito() == TipoItemEfeito.BONUS_DERIVADO ? e.bonusAlvoNome()
                                : e.tipoEfeito() == TipoItemEfeito.BONUS_VIDA ? "vida" : "essencia") >= 0);
            }
        });
    }

    @Test
    @DisplayName("De Raro para cima há um efeito especial de nome próprio; Épico tem contrapartida")
    void efeitoEspecial() {
        List<String> nomes = new ArrayList<>();
        assertThat(itens).allSatisfy(i -> {
            var casa = ESPECIAL.matcher(i.descricao());
            List<String> achados = casa.results().map(r -> r.group(1)).toList();
            if (List.of("Raro", "Muito Raro", "Épico", "Lendário").contains(i.raridadeNome())) {
                assertThat(achados).as(i.nome()).hasSize(1);
                nomes.addAll(achados);
            } else if (i.raridadeNome().equals("Incomum")) {
                assertThat(achados).as(i.nome()).isEmpty();
            }
            assertThat(i.descricao().contains("Contrapartida: ")).as(i.nome())
                    .isEqualTo(i.raridadeNome().equals("Épico"));
        });
        assertThat(nomes).isNotEmpty().doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("Os 150 de antes só mudam descrição, efeitos e o nível que virou atributo")
    void antigosPreservados() {
        assertThat(anteriores).hasSize(150);
        assertThat(itens).extracting(ItemConfigDefault::nome).containsAll(anteriores.keySet());
        assertThat(itens).filteredOn(i -> anteriores.containsKey(i.nome())).allSatisfy(i ->
                assertThat(i).usingRecursiveComparison().ignoringFields("descricao", "efeitos", "nivelMinimo", "requisitos")
                        .isEqualTo(anteriores.get(i.nome())));
    }

    @Test
    @DisplayName("Nenhum item pronto pede nível; o que pedia passa a pedir um atributo, no mínimo desse valor")
    void nivelViraAtributo() {
        var siglas = new DefaultAtributosProvider().get().stream().map(c -> c.getAbreviacao()).toList();
        var porNome = itens.stream().collect(Collectors.toMap(ItemConfigDefault::nome, Function.identity()));

        assertThat(itens).allSatisfy(i -> assertThat(i.nivelMinimo()).as(i.nome()).isLessThanOrEqualTo(1));
        assertThat(itens).flatExtracting(ItemConfigDefault::requisitos)
                .filteredOn(r -> r.tipo() == TipoRequisito.ATRIBUTO || r.tipo() == TipoRequisito.NIVEL)
                .isNotEmpty().allSatisfy(r -> assertThat(siglas).contains(r.alvo()));
        assertThat(CatalogoPadraoDeItens.itensPorNivel()).hasSize(202).allSatisfy(antes -> {
            var agora = porNome.get(antes.nome());
            var atributos = agora.requisitos().stream().filter(r -> r.tipo() == TipoRequisito.ATRIBUTO).toList();
            assertThat(agora.requisitos()).as(antes.nome()).containsAll(antes.requisitos().stream()
                    .filter(r -> r.tipo() != TipoRequisito.ATRIBUTO).toList());
            if (agora.tipoNome().equals("Poção")) {
                assertThat(atributos).as(antes.nome()).isEmpty();
                return;
            }
            var pedia = antes.requisitos().stream().filter(r -> r.tipo() == TipoRequisito.ATRIBUTO).findFirst();
            assertThat(atributos).as(antes.nome()).singleElement().satisfies(r -> {
                assertThat(r.valorMinimo()).isEqualTo(
                        Math.max(antes.nivelMinimo(), pedia.map(p -> p.valorMinimo()).orElse(0)));
                pedia.ifPresent(p -> assertThat(r.alvo()).isEqualTo(p.alvo()));
            });
        });
    }

    private static int atributo(ItemConfigDefault item) {
        return item.requisitos().stream().filter(r -> r.tipo() == TipoRequisito.ATRIBUTO)
                .mapToInt(r -> r.valorMinimo()).max().orElse(0);
    }

    @Test
    @DisplayName("Todo alvo de efeito existe no jogo padrão")
    void alvosExistem() {
        var bonus = new DefaultBonusProvider().get().stream().map(c -> c.nome()).toList();
        var aptidoes = new DefaultAptidoesProvider().get().stream().map(c -> c.getNome()).toList();
        assertThat(itens).flatExtracting(ItemConfigDefault::efeitos).allSatisfy(e -> {
            switch (e.tipoEfeito()) {
                case BONUS_DERIVADO -> assertThat(bonus).contains(e.bonusAlvoNome());
                case BONUS_APTIDAO -> assertThat(aptidoes).contains(e.aptidaoAlvoNome());
                default -> { }
            }
        });
    }
}
