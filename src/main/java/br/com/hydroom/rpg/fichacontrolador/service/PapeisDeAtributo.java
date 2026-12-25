package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAtributo;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Ids dos atributos de vida, essência e carga. O único lugar que diz qual atributo faz cada papel:
 * o escolhido pelo Mestre e, sem escolha, o da sigla.
 */
public record PapeisDeAtributo(Long vida, Long essencia, Long carga) {

    public static final PapeisDeAtributo PELA_SIGLA = new PapeisDeAtributo(null, null, null);

    public enum Papel {
        VIDA("VIG", "Vigor", "vida"),
        ESSENCIA("SAB", "Sabedoria", "essência"),
        CARGA("FOR", "Força", "carga");

        private final String sigla;
        private final String nome;
        private final String rotulo;

        Papel(String sigla, String nome, String rotulo) {
            this.sigla = sigla;
            this.nome = nome;
            this.rotulo = rotulo;
        }

        public String rotulo() {
            return rotulo;
        }
    }

    public Long escolhido(Papel papel) {
        return switch (papel) {
            case VIDA -> vida;
            case ESSENCIA -> essencia;
            case CARGA -> carga;
        };
    }

    public Optional<AtributoConfig> config(Papel papel, Stream<AtributoConfig> atributos) {
        return atributos.filter(a -> faz(papel, a)).findFirst();
    }

    /** O id que vale em cada papel; nulo se o jogo não tem escolha nem a sigla. */
    public PapeisDeAtributo efetivos(List<AtributoConfig> doJogo) {
        return new PapeisDeAtributo(id(Papel.VIDA, doJogo), id(Papel.ESSENCIA, doJogo), id(Papel.CARGA, doJogo));
    }

    public Optional<FichaAtributo> daFicha(Papel papel, List<FichaAtributo> atributos) {
        return atributos.stream()
                .filter(a -> a.getAtributoConfig() != null && faz(papel, a.getAtributoConfig()))
                .findFirst();
    }

    public int total(Papel papel, List<FichaAtributo> atributos) {
        return daFicha(papel, atributos).map(a -> a.getTotal() != null ? a.getTotal() : 0).orElse(0);
    }

    public String nome(Papel papel, List<FichaAtributo> atributos) {
        return daFicha(papel, atributos).map(a -> a.getAtributoConfig().getNome()).orElse(papel.nome);
    }

    /** A sigla que aparece na origem dos números. */
    public String sigla(Papel papel, List<FichaAtributo> atributos) {
        if (escolhido(papel) == null) {
            return papel.sigla;
        }
        return daFicha(papel, atributos).map(a -> a.getAtributoConfig().getAbreviacao()).orElse(papel.sigla);
    }

    private Long id(Papel papel, List<AtributoConfig> doJogo) {
        return config(papel, doJogo.stream()).map(AtributoConfig::getId).orElse(null);
    }

    private boolean faz(Papel papel, AtributoConfig atributo) {
        Long id = escolhido(papel);
        return id != null ? id.equals(atributo.getId()) : papel.sigla.equalsIgnoreCase(atributo.getAbreviacao());
    }
}
