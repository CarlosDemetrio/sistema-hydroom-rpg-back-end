package br.com.hydroom.rpg.fichacontrolador.service.metricas;

import io.micrometer.core.instrument.Metrics;

/**
 * Contadores da aplicação. Os rótulos são sempre valores fixos: nada de nome, e-mail ou id.
 * Pelo registro global, para quem conta não precisar receber nada no construtor.
 */
public final class Medidas {

    static final String FALHAS_DE_CALCULO = "ficha.calculo.falhas";
    static final String ENVIOS_DE_IMAGEM = "ficha.imagem.envios";

    public enum Calculo {
        IMPETO, BONUS, EFEITO, CARGA
    }

    public enum Envio {
        SUCESSO, RECUSADO, FALHA
    }

    private Medidas() {
    }

    public static void falhaDeCalculo(Calculo tipo) {
        Metrics.counter(FALHAS_DE_CALCULO, "tipo", tipo.name().toLowerCase()).increment();
    }

    public static void envioDeImagem(Envio resultado) {
        Metrics.counter(ENVIOS_DE_IMAGEM, "resultado", resultado.name().toLowerCase()).increment();
    }
}
