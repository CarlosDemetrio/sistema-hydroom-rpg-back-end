package br.com.hydroom.rpg.fichacontrolador.mapper;

import org.mapstruct.Named;

/**
 * Contrato dos textos no PUT: nulo mantém o que está gravado; vazio apaga o campo opcional.
 * Campo obrigatório usa {@link #PREENCHIDO} para recusar vazio.
 */
public final class TextoOpcional {

    /** Regex de Bean Validation: ao menos um caractere que não seja espaço. Nulo continua valendo. */
    public static final String PREENCHIDO = "(?s).*\\S.*";

    private TextoOpcional() {}

    @Named("vazioApaga")
    public static String vazioApaga(String texto) {
        return texto == null || texto.isBlank() ? null : texto;
    }
}
