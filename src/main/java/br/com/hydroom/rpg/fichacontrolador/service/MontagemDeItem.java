package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemEfeitoDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemRequisitoDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.RaridadeItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.TipoItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Monta as entidades do catálogo padrão de itens. Usado pelo jogo novo e por quem traz itens para um jogo
 * que já existe. Alvo de efeito ou de requisito só vale pelo nome ou sigla exata.
 */
@Component
public class MontagemDeItem {

    /** Os alvos do jogo: atributo pela sigla; bônus e aptidão pelo nome. */
    public record Alvos(Map<String, BonusConfig> bonus, Map<String, AtributoConfig> atributos,
                        Map<String, AptidaoConfig> aptidoes) {}

    public RaridadeItemConfig raridade(Jogo jogo, RaridadeItemConfigDefault dto) {
        return RaridadeItemConfig.builder()
                .jogo(jogo)
                .nome(dto.nome())
                .cor(dto.cor())
                .ordemExibicao(dto.ordemExibicao())
                .podeJogadorAdicionar(dto.podeJogadorAdicionar())
                .bonusAtributoMin(dto.bonusAtributoMin())
                .bonusAtributoMax(dto.bonusAtributoMax())
                .bonusDerivadoMin(dto.bonusDerivadoMin())
                .bonusDerivadoMax(dto.bonusDerivadoMax())
                .descricao(dto.descricao())
                .build();
    }

    public TipoItemConfig tipo(Jogo jogo, TipoItemConfigDefault dto) {
        return TipoItemConfig.builder()
                .jogo(jogo)
                .nome(dto.nome())
                .categoria(dto.categoria())
                .subcategoria(dto.subcategoria())
                .requerDuasMaos(dto.requerDuasMaos())
                .ordemExibicao(dto.ordemExibicao())
                .build();
    }

    /**
     * Item com efeitos e requisitos. O que aponta para algo que o jogo não tem fica de fora e é dito em
     * {@code avisos}.
     */
    public ItemConfig item(Jogo jogo, ItemConfigDefault dto, RaridadeItemConfig raridade, TipoItemConfig tipo,
                           Alvos alvos, List<String> avisos) {
        ItemConfig item = ItemConfig.builder()
                .jogo(jogo)
                .nome(dto.nome())
                .raridade(raridade)
                .tipo(tipo)
                .peso(dto.peso())
                .valor(dto.valor())
                .duracaoPadrao(dto.duracaoPadrao())
                .nivelMinimo(dto.nivelMinimo())
                .propriedades(dto.propriedades())
                .descricao(dto.descricao())
                .icone(dto.icone())
                .ordemExibicao(dto.ordemExibicao())
                .build();

        List<ItemRequisito> requisitos = new ArrayList<>();
        for (ItemRequisitoDefault r : dto.requisitos()) {
            if (temAlvo(r, alvos)) {
                requisitos.add(ItemRequisito.builder().itemConfig(item).tipo(r.tipo()).alvo(r.alvo())
                        .valorMinimo(r.valorMinimo()).build());
            } else {
                avisos.add("Entra sem o requisito de " + r.alvo() + ": o jogo não tem esse alvo.");
            }
        }
        item.setRequisitos(requisitos);

        List<ItemEfeito> efeitos = new ArrayList<>();
        for (ItemEfeitoDefault efeito : dto.efeitos()) {
            ItemEfeito montado = efeito(efeito, item, alvos, avisos);
            if (montado != null) {
                efeitos.add(montado);
            }
        }
        item.setEfeitos(efeitos);
        return item;
    }

    private static boolean temAlvo(ItemRequisitoDefault r, Alvos alvos) {
        return switch (r.tipo()) {
            case ATRIBUTO -> alvos.atributos().containsKey(r.alvo());
            case BONUS -> alvos.bonus().containsKey(r.alvo());
            case APTIDAO -> alvos.aptidoes().containsKey(r.alvo());
            default -> true;
        };
    }

    private static ItemEfeito efeito(ItemEfeitoDefault dto, ItemConfig item, Alvos alvos, List<String> avisos) {
        ItemEfeito.ItemEfeitoBuilder builder = ItemEfeito.builder()
                .itemConfig(item)
                .tipoEfeito(dto.tipoEfeito())
                .valorFixo(dto.valorFixo())
                .alvoFormula(dto.alvoFormula())
                .dadoNome(dto.dadoNome())
                .dadoFaces(dto.dadoFaces())
                .dadoQuantidade(dto.dadoQuantidade());

        // BONUS_VIDA, BONUS_ESSENCIA, BONUS_CARGA e dado não têm alvo
        String alvo = null;
        boolean achou = true;
        switch (dto.tipoEfeito()) {
            case BONUS_DERIVADO -> {
                alvo = dto.bonusAlvoNome();
                achou = alvos.bonus().containsKey(alvo);
                builder.bonusAlvo(alvos.bonus().get(alvo));
            }
            case BONUS_ATRIBUTO -> {
                alvo = dto.atributoAlvoNome();
                achou = alvos.atributos().containsKey(alvo);
                builder.atributoAlvo(alvos.atributos().get(alvo));
            }
            case BONUS_APTIDAO -> {
                alvo = dto.aptidaoAlvoNome();
                achou = alvos.aptidoes().containsKey(alvo);
                builder.aptidaoAlvo(alvos.aptidoes().get(alvo));
            }
            default -> { }
        }
        if (!achou) {
            avisos.add("Entra sem o bônus em " + alvo + ": o jogo não tem esse alvo.");
            return null;
        }
        return builder.build();
    }
}
