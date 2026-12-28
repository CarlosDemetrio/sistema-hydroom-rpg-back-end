package br.com.hydroom.rpg.fichacontrolador.model.enums;

/**
 * Tipos de efeito que um item pode conceder ao personagem que o equipa.
 */
public enum TipoItemEfeito {
    BONUS_ATRIBUTO,
    BONUS_APTIDAO,
    BONUS_DERIVADO,
    BONUS_VIDA,
    BONUS_ESSENCIA,
    FORMULA_CUSTOMIZADA,
    EFEITO_DADO,
    /** Carga máxima em kg, com sinal; sem alvo. */
    BONUS_CARGA,
    /** Empresta enquanto o item está equipado; o alvo fica na dádiva do efeito. */
    DA_VANTAGEM,
    DA_CONDICAO,
    DA_HABILIDADE;

    /** O item empresta algo, em vez de mudar um número. */
    public boolean daAlgo() {
        return this == DA_VANTAGEM || this == DA_CONDICAO || this == DA_HABILIDADE;
    }
}
