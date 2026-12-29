package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;

/** Uma condição sobre a ficha, exigida por uma vantagem ou por uma aptidão. */
public interface Requisito {

    TipoPreRequisito getTipo();

    VantagemConfig getRequisito();

    Integer getNivelMinimo();

    Raca getRaca();

    ClassePersonagem getClasse();

    AtributoConfig getAtributo();

    AptidaoConfig getAptidao();

    BonusConfig getBonus();

    Integer getValorMinimo();
}
