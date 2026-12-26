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

    private final List<ItemDeKit> kits = montar(CatalogoPadraoDeItens.ler().kitsDeClasse());

    public List<ItemDeKit> getDefaultKits() {
        return kits;
    }

    private static List<ItemDeKit> montar(List<CatalogoPadraoDeItens.Kit> classes) {
        List<ItemDeKit> kits = new ArrayList<>();
        for (CatalogoPadraoDeItens.Kit kit : classes) {
            kit.fixos().forEach(l -> kits.add(new ItemDeKit(kit.classe(), l.item(), null, l.quantidade())));
            for (int i = 0; i < kit.grupos().size(); i++) {
                int grupo = i + 1;
                kit.grupos().get(i).forEach(l -> kits.add(
                        new ItemDeKit(kit.classe(), l.item(), grupo, l.quantidade())));
            }
        }
        return List.copyOf(kits);
    }
}
