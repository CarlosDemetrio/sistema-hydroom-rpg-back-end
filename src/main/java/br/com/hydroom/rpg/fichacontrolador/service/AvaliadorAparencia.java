package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.AparenciaResponse.Violacao;
import br.com.hydroom.rpg.fichacontrolador.model.FichaDescricaoFisica;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** O que na aparência a raça não permite. Valor vazio e limite ou lista vazios nunca acusam. */
public final class AvaliadorAparencia {

    private AvaliadorAparencia() {}

    public static List<Violacao> violacoes(Raca raca, FichaDescricaoFisica descricao) {
        List<Violacao> violacoes = new ArrayList<>();
        if (raca == null || raca.isDeleted() || descricao == null) return violacoes;

        String nome = raca.getNome();
        faixa(violacoes, "altura", "Altura", nome, numero(descricao.getAltura()),
                numero(raca.getAlturaMin()), numero(raca.getAlturaMax()), "m");
        faixa(violacoes, "idade", "Idade", nome, numero(descricao.getIdade()),
                numero(raca.getIdadeMin()), numero(raca.getIdadeMax()), "anos");
        faixa(violacoes, "peso", "Peso", nome, descricao.getPeso(), raca.getPesoMin(), raca.getPesoMax(), "kg");
        cor(violacoes, "olhos", "Olhos", nome, descricao.getDescricaoOlhos(), raca.getCoresOlhos());
        cor(violacoes, "cabelo", "Cabelo", nome, descricao.getDescricaoCabelos(), raca.getCoresCabelo());
        cor(violacoes, "pele", "Pele", nome, descricao.getDescricaoPele(), raca.getCoresPele());
        return violacoes;
    }

    /** Forma de comparar cores: sem caixa, sem acento e sem espaço nas pontas. */
    public static String comparavel(String texto) {
        return texto == null ? null : Normalizer.normalize(texto.strip(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private static void faixa(List<Violacao> violacoes, String campo, String rotulo, String raca,
                              BigDecimal valor, BigDecimal minimo, BigDecimal maximo, String unidade) {
        if (valor == null) return;
        boolean abaixo = minimo != null && valor.compareTo(minimo) < 0;
        boolean acima = maximo != null && valor.compareTo(maximo) > 0;
        if (!abaixo && !acima) return;

        String limites = minimo == null ? "até " + escrever(maximo, unidade)
                : maximo == null ? "a partir de " + escrever(minimo, unidade)
                : "de " + soNumero(minimo, unidade) + " a " + escrever(maximo, unidade);
        violacoes.add(new Violacao(campo,
                rotulo + " " + escrever(valor, unidade) + " fora da faixa de " + raca + ": " + limites));
    }

    private static void cor(List<Violacao> violacoes, String campo, String rotulo, String raca,
                            String valor, List<String> opcoes) {
        if (valor == null || valor.isBlank() || opcoes == null || opcoes.isEmpty()) return;
        String procurada = comparavel(valor);
        if (opcoes.stream().anyMatch(o -> comparavel(o).equals(procurada))) return;

        violacoes.add(new Violacao(campo, rotulo + " \"" + valor + "\" não existe em " + raca
                + ". Opções: " + String.join(", ", opcoes)));
    }

    private static BigDecimal numero(Integer valor) {
        return valor == null ? null : BigDecimal.valueOf(valor);
    }

    /** A altura é guardada em centímetros e escrita em metros. */
    private static String soNumero(BigDecimal valor, String unidade) {
        BigDecimal escrito = unidade.equals("m")
                ? valor.movePointLeft(2).setScale(2)
                : valor.stripTrailingZeros();
        return escrito.toPlainString().replace('.', ',');
    }

    private static String escrever(BigDecimal valor, String unidade) {
        return soNumero(valor, unidade) + " " + unidade;
    }
}
