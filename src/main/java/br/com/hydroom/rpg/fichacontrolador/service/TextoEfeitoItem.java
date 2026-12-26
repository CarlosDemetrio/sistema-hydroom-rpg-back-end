package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.ItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;

import java.util.List;

/** Como os efeitos de um item do catálogo aparecem na tela. */
final class TextoEfeitoItem {

    private TextoEfeitoItem() {
    }

    record Dado(String nome, String dado) {}

    /** "+1 Defesa", "Defesa: nivel * 2", "Dado: 2D6 Fogo"; o que não dá para escrever usa a descrição. */
    static String descrever(ItemEfeito efeito) {
        String alvo = switch (efeito.getTipoEfeito()) {
            case BONUS_ATRIBUTO -> efeito.getAtributoAlvo() == null ? null : efeito.getAtributoAlvo().getNome();
            case BONUS_APTIDAO -> efeito.getAptidaoAlvo() == null ? null : efeito.getAptidaoAlvo().getNome();
            case BONUS_DERIVADO -> efeito.getBonusAlvo() == null ? null : efeito.getBonusAlvo().getNome();
            case BONUS_VIDA -> "de vida";
            case BONUS_ESSENCIA -> "de essência";
            case BONUS_CARGA -> "kg de carga máxima";
            case FORMULA_CUSTOMIZADA -> alvoDaFormula(efeito);
            case EFEITO_DADO -> null;
        };
        if (efeito.getTipoEfeito() == TipoItemEfeito.EFEITO_DADO && efeito.getDadoFaces() != null) {
            String nome = efeito.getDadoNome() == null || efeito.getDadoNome().isBlank()
                    ? "" : " " + efeito.getDadoNome();
            return "Dado: " + dado(efeito) + nome;
        }
        if (efeito.getTipoEfeito() == TipoItemEfeito.FORMULA_CUSTOMIZADA) {
            return alvo == null ? efeito.getDescricaoEfeito() : alvo + ": " + efeito.getFormula();
        }
        if (alvo == null || efeito.getValorFixo() == null) {
            return efeito.getDescricaoEfeito();
        }
        return String.format("%+d %s", efeito.getValorFixo(), alvo);
    }

    /** Um por efeito de dado do catálogo, sem somar. */
    static List<Dado> dados(FichaItem item) {
        if (item.getItemConfig() == null) {
            return List.of();
        }
        return item.getItemConfig().getEfeitos().stream()
                .filter(e -> e.getTipoEfeito() == TipoItemEfeito.EFEITO_DADO && e.getDadoFaces() != null)
                .map(e -> new Dado(e.getDadoNome() == null || e.getDadoNome().isBlank()
                        ? item.getNome() : e.getDadoNome(), dado(e)))
                .toList();
    }

    private static String dado(ItemEfeito efeito) {
        int quantidade = efeito.getDadoQuantidade() == null ? 1 : efeito.getDadoQuantidade();
        return quantidade + "D" + efeito.getDadoFaces();
    }

    private static String alvoDaFormula(ItemEfeito efeito) {
        if (!RegraEfeitoItem.temUmAlvo(efeito)) {
            return null;
        }
        if (efeito.getAlvoFormula() != null) {
            return efeito.getAlvoFormula() == AlvoEfeito.VIDA ? "Vida" : "Essência";
        }
        if (efeito.getAtributoAlvo() != null) {
            return efeito.getAtributoAlvo().getNome();
        }
        return efeito.getAptidaoAlvo() != null ? efeito.getAptidaoAlvo().getNome() : efeito.getBonusAlvo().getNome();
    }
}
