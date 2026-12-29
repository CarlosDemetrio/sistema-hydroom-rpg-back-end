package br.com.hydroom.rpg.fichacontrolador.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipos de pré-requisitos para vantagens.
 */
@Getter
@RequiredArgsConstructor
public enum TipoPreRequisito {
    ATRIBUTO("Atributo", "Requer valor mínimo em um atributo"),
    NIVEL("Nível", "Requer nível mínimo do personagem"),
    CLASSE("Classe", "Requer classe específica"),
    RACA("Raça", "Requer raça específica"),
    VANTAGEM("Vantagem", "Requer outra vantagem"),
    APTIDAO("Aptidão", "Requer valor mínimo em uma aptidão"),
    RENASCIMENTO("Renascimento", "Requer uma quantidade de renascimentos"),
    ASCENSAO("Ascensão", "Requer uma quantidade de ascensões"),
    BONUS("Bônus", "Requer valor mínimo em um bônus");

    private final String nome;
    private final String descricao;

    /** Quantidade aceita em RENASCIMENTO e ASCENSAO. */
    public static final int MAXIMO_DE_ETAPAS = 20;

    /** Nulo quando a quantidade vale; senão a recusa. Só para os dois tipos de etapa. */
    public String recusaDaQuantidade(Integer quantidade) {
        if (quantidade != null && quantidade >= 1 && quantidade <= MAXIMO_DE_ETAPAS) {
            return null;
        }
        return this == ASCENSAO ? "Informe quantas ascensões exigir." : "Informe quantos renascimentos exigir.";
    }
}
