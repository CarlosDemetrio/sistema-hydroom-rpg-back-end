package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaAjuste;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Criação e edição de um ajuste do Mestre. */
public record FichaAjusteRequest(
        @NotNull(message = "Escolha o que o ajuste muda")
        AlvoEfeito alvo,

        /** Obrigatório em atributo, aptidão e bônus; ignorado nos outros. */
        Long alvoConfigId,

        @NotNull(message = "Informe o valor do ajuste")
        Integer valor,

        @NotBlank(message = "Dê um nome ao ajuste")
        @Size(max = 80, message = "O nome tem no máximo 80 caracteres")
        String nome,

        /** Sem categoria, vale OUTROS. */
        CategoriaAjuste categoria,

        /** Glória além do máximo do ciclo. */
        Boolean passarPorCima
) {
    public FichaAjusteRequest(AlvoEfeito alvo, Long alvoConfigId, Integer valor, String nome,
                              CategoriaAjuste categoria) {
        this(alvo, alvoConfigId, valor, nome, categoria, null);
    }
}
