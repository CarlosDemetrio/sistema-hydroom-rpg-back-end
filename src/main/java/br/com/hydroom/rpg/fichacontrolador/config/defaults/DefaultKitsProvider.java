package br.com.hydroom.rpg.fichacontrolador.config.defaults;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Kits iniciais das classes padrão. Os nomes são os de {@link DefaultClassesProvider} e
 * {@link DefaultItensProvider}. Raças nascem sem kit: o catálogo padrão não tem item racial.
 */
@Component
public class DefaultKitsProvider {

    /** Grupo nulo é item fixo. */
    public record ItemDeKit(String classe, String item, Integer grupo, int quantidade) {}

    public List<ItemDeKit> getDefaultKits() {
        List<ItemDeKit> kits = new ArrayList<>();
        aventureiro(kits, "Guerreiro", fixo("Couro Batido"),
                grupo(1, "Espada Longa"), grupo(1, "Machado de Batalha"), grupo(1, "Martelo de Guerra"),
                grupo(2, "Escudo de Aço"), grupo(2, "Lança"));
        aventureiro(kits, "Arqueiro", fixo("Arco Curto"), fixo("Flecha Comum (20)"), fixo("Gibão de Couro"),
                grupo(1, "Adaga"), grupo(1, "Espada Curta"));
        aventureiro(kits, "Monge", fixo("Poção de Cura Menor", 2),
                grupo(1, "Cajado de Madeira"), grupo(1, "Lança"));
        aventureiro(kits, "Berserker", fixo("Gibão de Couro"),
                grupo(1, "Machado de Batalha"), grupo(1, "Machadinha", 2));
        aventureiro(kits, "Assassino", fixo("Adaga", 2), fixo("Gibão de Couro"),
                grupo(1, "Espada Curta"), grupo(1, "Lança"));
        aventureiro(kits, "Fauno (Herdeiro)", fixo("Gibão de Couro"),
                grupo(1, "Lança"), grupo(1, "Espada Curta"));
        aventureiro(kits, "Mago", fixo("Cajado de Madeira"), fixo("Tomo Arcano"),
                grupo(1, "Adaga"), grupo(1, "Lanterna Bullseye"));
        aventureiro(kits, "Feiticeiro", fixo("Cajado de Madeira"),
                grupo(1, "Tomo Arcano"), grupo(1, "Adaga"));
        aventureiro(kits, "Necromante", fixo("Tomo Arcano"),
                grupo(1, "Cajado de Madeira"), grupo(1, "Adaga"));
        juntar(kits, "Sacerdote", fixo("Kit de Curandeiro"), fixo("Gibão de Couro"),
                grupo(1, "Martelo de Guerra"), grupo(1, "Cajado de Madeira"));
        juntar(kits, "Ladrão", fixo("Kit de Ladrão"), fixo("Gibão de Couro"),
                grupo(1, "Adaga", 2), grupo(1, "Espada Curta"));
        aventureiro(kits, "Negociante", fixo("Adaga"), fixo("Lanterna Bullseye"),
                grupo(1, "Poção de Cura"), grupo(1, "Lança"));
        return kits;
    }

    private static ItemDeKit fixo(String item) {
        return fixo(item, 1);
    }

    private static ItemDeKit fixo(String item, int quantidade) {
        return new ItemDeKit(null, item, null, quantidade);
    }

    private static ItemDeKit grupo(int grupo, String item) {
        return grupo(grupo, item, 1);
    }

    private static ItemDeKit grupo(int grupo, String item, int quantidade) {
        return new ItemDeKit(null, item, grupo, quantidade);
    }

    private static void aventureiro(List<ItemDeKit> kits, String classe, ItemDeKit... itens) {
        juntar(kits, classe, itens);
        kits.add(new ItemDeKit(classe, "Kit de Aventureiro", null, 1));
    }

    private static void juntar(List<ItemDeKit> kits, String classe, ItemDeKit... itens) {
        for (ItemDeKit i : itens) {
            kits.add(new ItemDeKit(classe, i.item(), i.grupo(), i.quantidade()));
        }
    }
}
