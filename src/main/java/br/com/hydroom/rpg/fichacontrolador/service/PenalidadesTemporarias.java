package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.FichaAtributo;
import br.com.hydroom.rpg.fichacontrolador.model.FichaEssencia;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVida;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;

import java.util.List;

/**
 * Quanto os efeitos temporários negativos tiram da vida e da essência, somados à parte dos
 * positivos. Penalidade temporária não tira o atual: o teto dele é o total sem ela.
 */
record PenalidadesTemporarias(int vida, int essencia, int vigor, int sabedoria) {

    static final PenalidadesTemporarias NENHUMA = new PenalidadesTemporarias(0, 0, 0, 0);

    static PenalidadesTemporarias de(List<FichaAtributo> atributos, List<EfeitoTemporario> efeitos) {
        return new PenalidadesTemporarias(
                soma(efeitos, AlvoEfeito.VIDA, null),
                soma(efeitos, AlvoEfeito.ESSENCIA, null),
                doAtributo(atributos, efeitos, "VIG"),
                doAtributo(atributos, efeitos, "SAB"));
    }

    /** O total de vida que a ficha teria sem as penalidades. */
    int vidaSemElas(FichaVida fichaVida) {
        return valor(fichaVida.getVidaTotal()) + vida + vigor;
    }

    int essenciaSemElas(FichaEssencia fichaEssencia, List<FichaAtributo> atributos) {
        int vigorTotal = total(atributos, "VIG");
        int sabedoriaTotal = total(atributos, "SAB");
        return valor(fichaEssencia.getTotal()) + essencia
                + base(vigorTotal + vigor, sabedoriaTotal + sabedoria) - base(vigorTotal, sabedoriaTotal);
    }

    static int base(int vigorTotal, int sabedoriaTotal) {
        return Math.floorDiv(vigorTotal + sabedoriaTotal, 2);
    }

    private static int soma(List<EfeitoTemporario> efeitos, AlvoEfeito alvo, Long configId) {
        return efeitos.stream()
                .filter(e -> e.alvo() == alvo && e.valor() < 0
                        && (configId == null || configId.equals(e.alvoConfigId())))
                .mapToInt(e -> -e.valor())
                .sum();
    }

    private static int doAtributo(List<FichaAtributo> atributos, List<EfeitoTemporario> efeitos, String sigla) {
        return atributos.stream()
                .filter(a -> ehDaSigla(a, sigla))
                .mapToInt(a -> soma(efeitos, AlvoEfeito.ATRIBUTO, a.getAtributoConfig().getId()))
                .sum();
    }

    private static int total(List<FichaAtributo> atributos, String sigla) {
        return atributos.stream().filter(a -> ehDaSigla(a, sigla))
                .mapToInt(a -> valor(a.getTotal())).findFirst().orElse(0);
    }

    private static boolean ehDaSigla(FichaAtributo atributo, String sigla) {
        return atributo.getAtributoConfig() != null
                && sigla.equalsIgnoreCase(atributo.getAtributoConfig().getAbreviacao());
    }

    private static int valor(Integer numero) {
        return numero != null ? numero : 0;
    }
}
