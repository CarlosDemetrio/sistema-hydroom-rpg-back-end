package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Tags: limpeza e limites")
class TagsTest {

    @Test
    @DisplayName("Apara, junta espaços e quebras de linha, descarta vazias e mantém a ordem")
    void limpeza() {
        assertThat(Tags.limpar(Arrays.asList("  Porto   Alto ", "", "   ", null, "cidade\n\r\nvelha\t do\u00a0rei")))
                .containsExactly("Porto Alto", "cidade velha do rei");
    }

    @Test
    @DisplayName("Repetida sem olhar caixa nem acento: fica a primeira escrita")
    void repetidas() {
        assertThat(Tags.limpar(List.of("Cidade X", "vilão", "cidade x", "VILAO", " Cidade  X ")))
                .containsExactly("Cidade X", "vilão");
    }

    @Test
    @DisplayName("Nula vira lista vazia que aceita mudança")
    void nula() {
        List<String> limpa = Tags.limpar(null);
        assertThat(limpa).isInstanceOf(ArrayList.class).isEmpty();
    }

    @Test
    @DisplayName("Até 20 tags; 21 é recusado")
    void quantidade() {
        assertThat(Tags.limpar(numeradas(20))).hasSize(20);
        assertThatThrownBy(() -> Tags.limpar(numeradas(21)))
                .isInstanceOfSatisfying(CampoForaDaRegraException.class,
                        e -> assertThat(e.getErrors()).containsEntry("tags", "Use no máximo 20 tags."));
    }

    @Test
    @DisplayName("Até 40 caracteres; 41 é recusado")
    void tamanho() {
        assertThat(Tags.limpar(List.of("a".repeat(40)))).containsExactly("a".repeat(40));
        assertThatThrownBy(() -> Tags.limpar(List.of("a".repeat(41))))
                .isInstanceOfSatisfying(CampoForaDaRegraException.class, e -> assertThat(e.getErrors())
                        .containsEntry("tags", "Cada tag pode ter no máximo 40 caracteres."));
    }

    private static List<String> numeradas(int quantas) {
        return IntStream.range(0, quantas).mapToObj(i -> "tag " + i).toList();
    }
}
