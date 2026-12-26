package br.com.hydroom.rpg.fichacontrolador.mapper;

import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.KitConfig;
import br.com.hydroom.rpg.fichacontrolador.model.KitItem;

import java.util.List;

/** A exclusão do item em uso é recusada; isto cobre o excluído por fora, que o kit não pode mostrar. */
public final class PecasDoKit {

    private PecasDoKit() {}

    public static List<KitItem> comItem(KitConfig kit) {
        return kit.getPecas().stream()
                .filter(peca -> {
                    String nome = ReferenciaExcluida.ler(peca.getItemConfig(), ItemConfig::getNome);
                    return nome != null && !ReferenciaExcluida.TEXTO.equals(nome) && peca.getItemConfig().isActive();
                })
                .toList();
    }
}
