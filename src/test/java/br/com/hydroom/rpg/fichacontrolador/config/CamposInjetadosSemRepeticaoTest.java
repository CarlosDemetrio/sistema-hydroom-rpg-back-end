package br.com.hydroom.rpg.fichacontrolador.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CamposInjetadosSemRepeticaoTest {

    @Test
    @DisplayName("Imagem nativa: campo injetado não repete o nome do campo da classe mãe")
    void semRepeticaoNaHeranca() throws ClassNotFoundException {
        List<String> repetidos = new ArrayList<>();
        var busca = new ClassPathScanningCandidateComponentProvider(true);
        for (var bean : busca.findCandidateComponents("br.com.hydroom.rpg.fichacontrolador")) {
            Map<String, Class<?>> vistos = new HashMap<>();
            for (Class<?> c = Class.forName(bean.getBeanClassName()); c != null; c = c.getSuperclass()) {
                for (Field campo : c.getDeclaredFields()) {
                    if (campo.isAnnotationPresent(Autowired.class) && vistos.put(campo.getName(), c) != null) {
                        repetidos.add(bean.getBeanClassName() + "." + campo.getName());
                    }
                }
            }
        }
        // o AOT injeta pelo nome e só acha o da filha: o da mãe ficaria nulo na imagem nativa
        assertThat(repetidos).isEmpty();
    }
}
