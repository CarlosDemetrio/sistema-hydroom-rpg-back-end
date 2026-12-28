package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.function.Supplier;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Dadiva;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Como os efeitos de um item do catálogo aparecem na tela. */
final class TextoEfeitoItem {

    private TextoEfeitoItem() {
    }

    record Dado(String nome, String dado) {}

    /** Como {@link #descrever}, sem nomear o Insólitus que a pessoa não conhece. */
    static String descrever(ItemEfeito efeito, Supplier<VisibilidadeDeVantagens.Visao> visao) {
        VantagemConfig dada = efeito.getTipoEfeito() == TipoItemEfeito.DA_VANTAGEM
                ? efeito.dadivaOuVazia().getVantagemAlvo() : null;
        return dada != null && !visao.get().ve(dada.getId())
                ? VisibilidadeDeVantagens.SO_O_MESTRE_CONCEDE : descrever(efeito);
    }

    /** "+1 Defesa", "Defesa: nivel * 2", "Dado: 2D6 Fogo"; o que não dá para escrever usa a descrição. */
    static String descrever(ItemEfeito efeito) {
        if (efeito.getTipoEfeito().daAlgo()) {
            String texto = emprestimo(efeito.getTipoEfeito(), efeito.dadivaOuVazia());
            return texto != null ? texto : efeito.getDescricaoEfeito();
        }
        String alvo = switch (efeito.getTipoEfeito()) {
            case BONUS_ATRIBUTO -> efeito.getAtributoAlvo() == null ? null : efeito.getAtributoAlvo().getNome();
            case BONUS_APTIDAO -> efeito.getAptidaoAlvo() == null ? null : efeito.getAptidaoAlvo().getNome();
            case BONUS_DERIVADO -> efeito.getBonusAlvo() == null ? null : efeito.getBonusAlvo().getNome();
            case BONUS_VIDA -> "de vida";
            case BONUS_ESSENCIA -> "de essência";
            case BONUS_CARGA -> "kg de carga máxima";
            case FORMULA_CUSTOMIZADA -> alvoDaFormula(efeito);
            case EFEITO_DADO, DA_VANTAGEM, DA_CONDICAO, DA_HABILIDADE -> null;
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

    /** "Dá a condição Enfurecido"; nulo quando o alvo não está mais lá. */
    static String emprestimo(TipoItemEfeito tipo, Dadiva dadiva) {
        if (tipo == TipoItemEfeito.DA_VANTAGEM) {
            return dadiva.getVantagemAlvo() == null ? null : "Dá a vantagem " + dadiva.getVantagemAlvo().getNome()
                    + ", nível " + dadiva.getVantagemNivel();
        }
        if (tipo == TipoItemEfeito.DA_CONDICAO) {
            return dadiva.getCondicaoAlvo() == null ? null : "Dá a condição " + dadiva.getCondicaoAlvo().getNome();
        }
        HabilidadeConfig daLista = dadiva.getHabilidadeAlvo();
        String nome = daLista != null ? daLista.getNome() : dadiva.getHabilidadeNome();
        if (nome == null) {
            return null;
        }
        String dano = daLista != null ? daLista.getDanoEfeito() : dadiva.getHabilidadeDano();
        Integer custo = daLista != null ? daLista.getCustoEssencia() : dadiva.getHabilidadeCusto();
        String partes = Stream.of(dano == null || dano.isBlank() ? null : dano + " de dano",
                        custo == null || custo == 0 ? null : custo + " de essência")
                .filter(Objects::nonNull)
                .collect(Collectors.joining(", "));
        return "Dá a habilidade " + nome + (partes.isEmpty() ? "" : ": " + partes);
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
