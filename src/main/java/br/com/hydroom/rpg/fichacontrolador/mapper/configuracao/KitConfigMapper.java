package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.PecasDoKit;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.KitItemRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ImagemCadastroResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.KitConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.KitConfig;
import br.com.hydroom.rpg.fichacontrolador.model.KitItem;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** À mão: os totais são somas das peças, que o MapStruct não faz. */
@Component
public class KitConfigMapper {

    /** Peças do pedido, só com o id do item: o service confere e carrega. Nulo continua nulo. */
    public List<KitItem> pecas(List<KitItemRequest> pedido) {
        return pedido == null ? null : pedido.stream()
                .map(p -> KitItem.builder().itemConfig(ItemConfig.builder().id(p.itemConfigId()).build())
                        .quantidade(p.quantidade()).build())
                .collect(Collectors.toList());
    }

    public KitConfigResponse toResponse(KitConfig kit) {
        List<KitItem> pecas = PecasDoKit.comItem(kit);
        BigDecimal peso = pecas.stream()
                .map(p -> p.getItemConfig().getPeso().multiply(BigDecimal.valueOf(p.getQuantidade())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Long valor = pecas.stream().map(p -> p.getItemConfig().getValor()).anyMatch(Objects::isNull) ? null
                : pecas.stream().mapToLong(p -> (long) p.getItemConfig().getValor() * p.getQuantidade()).sum();
        return new KitConfigResponse(kit.getId(), kit.getJogo().getId(), kit.getNome(), kit.getDescricao(),
                kit.getIcone(), kit.getOrdemExibicao(), peso, valor,
                !pecas.isEmpty() && pecas.stream().allMatch(p -> p.getItemConfig().getRaridade().isPodeJogadorAdicionar()
                        && !p.getItemConfig().soOMestreEntrega()),
                pecas.stream().map(this::peca).toList(), kit.getCreatedAt(), kit.getUpdatedAt());
    }

    private KitConfigResponse.Peca peca(KitItem peca) {
        ItemConfig item = peca.getItemConfig();
        return new KitConfigResponse.Peca(item.getId(), item.getNome(), item.getIcone(),
                ImagemCadastroResponse.de("itens", item.getId(), item.getImagem()),
                peca.getQuantidade(), item.getPeso(), item.getValor());
    }
}
