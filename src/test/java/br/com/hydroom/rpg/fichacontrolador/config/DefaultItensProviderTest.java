package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultItensProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultKitsProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.RaridadeItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.TipoItemConfigDefault;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Catálogo padrão de itens")
class DefaultItensProviderTest {

    private final DefaultItensProvider itens = new DefaultItensProvider();
    private final List<DefaultKitsProvider.ItemDeKit> kits = new DefaultKitsProvider().getDefaultKits();
    private final Map<String, ItemConfigDefault> porNome = itens.getItens().stream()
            .collect(Collectors.toMap(ItemConfigDefault::nome, Function.identity()));

    @Test
    @DisplayName("194 itens de nomes únicos, com tipo e raridade existentes")
    void itensValidos() {
        assertThat(itens.getItens()).hasSize(194);
        assertThat(porNome).hasSize(194);
        assertThat(itens.getTipos()).hasSize(32);
        assertThat(itens.getItens()).extracting(ItemConfigDefault::tipoNome)
                .isSubsetOf(itens.getTipos().stream().map(TipoItemConfigDefault::nome).toList());
        assertThat(itens.getItens()).extracting(ItemConfigDefault::raridadeNome)
                .isSubsetOf(itens.getRaridades().stream().map(RaridadeItemConfigDefault::nome).toList());
    }

    @Test
    @DisplayName("Item de kit existe, é Comum, de nível 1 e sem requisito")
    void kitsSoComItemSimples() {
        assertThat(kits).isNotEmpty().allSatisfy(linha -> {
            ItemConfigDefault item = porNome.get(linha.item());
            assertThat(item).as(linha.item()).isNotNull();
            assertThat(item.raridadeNome()).as(linha.item()).isEqualTo("Comum");
            assertThat(item.nivelMinimo()).as(linha.item()).isEqualTo(1);
            assertThat(item.requisitos()).as(linha.item()).isEmpty();
        });
    }

    @Test
    @DisplayName("Item mágico, fora poção e munição, não tem preço quebrado")
    void precoDosMagicos() {
        Map<String, List<Integer>> escada = Map.of("Incomum", List.of(80, 85, 100, 105, 110),
                "Raro", List.of(400, 650, 750, 800, 850), "Muito Raro", List.of(3600, 4000, 4200, 4500),
                "Épico", List.of(15_000, 20_000), "Lendário", List.of(100_000, 125_000));

        assertThat(itens.getItens())
                .filteredOn(i -> !i.raridadeNome().equals("Comum")
                        && !List.of("Poção", "Munição").contains(i.tipoNome()))
                .isNotEmpty()
                .allSatisfy(i -> assertThat(escada.get(i.raridadeNome()).stream().map(ouro -> ouro * 100))
                        .as(i.nome()).contains(i.valor()));
    }

    @Test
    @DisplayName("Todo item tem descrição, ícone, peso e valor")
    void itensCompletos() {
        assertThat(itens.getItens()).allSatisfy(item -> {
            assertThat(item.descricao()).as(item.nome()).isNotBlank();
            assertThat(item.icone()).as(item.nome()).matches("[a-z0-9-]+/[a-z0-9-]+");
            assertThat(item.peso()).as(item.nome()).isGreaterThanOrEqualTo(BigDecimal.ZERO);
            assertThat(item.valor()).as(item.nome()).isGreaterThanOrEqualTo(1);
        });
    }

    @Test
    @DisplayName("O equipamento de cada classe, com a opção mais pesada de cada grupo, cabe no limite")
    void pesoDoEquipamento() {
        Map<String, Integer> limites = Map.of("Guerreiro", 16, "Monge", 8, "Assassino", 8, "Fauno (Herdeiro)", 8,
                "Mago", 8, "Feiticeiro", 8, "Necromante", 8, "Sacerdote", 8, "Ladrão", 8, "Negociante", 8);

        limites.forEach((classe, limite) -> {
            List<DefaultKitsProvider.ItemDeKit> linhas = kits.stream().filter(k -> k.classe().equals(classe)).toList();
            BigDecimal fixos = linhas.stream().filter(k -> k.grupo() == null).map(this::peso)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal grupos = linhas.stream().filter(k -> k.grupo() != null)
                    .collect(Collectors.toMap(DefaultKitsProvider.ItemDeKit::grupo, this::peso, BigDecimal::max))
                    .values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            assertThat(linhas).as(classe).isNotEmpty();
            assertThat(fixos.add(grupos)).as(classe).isLessThanOrEqualTo(BigDecimal.valueOf(limite));
        });
    }

    private BigDecimal peso(DefaultKitsProvider.ItemDeKit linha) {
        return porNome.get(linha.item()).peso().multiply(BigDecimal.valueOf(linha.quantidade()));
    }
}
