package br.com.hydroom.rpg.fichacontrolador.dto.request;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@TipoOuModelo
public record CriarCompanheiroRequest(
    @NotBlank(message = "Nome é obrigatório")
    @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres")
    String nome,

    /** Com modelo pode vir vazio: vale o nome do modelo. */
    @Size(max = 40, message = "Tipo deve ter no máximo 40 caracteres")
    String tipo,

    @Size(max = 2000, message = "Descrição deve ter no máximo 2000 caracteres")
    String descricao,

    /** Pode vir nula: os atributos ficam zerados. */
    List<@Valid @NotNull AtributoDoCompanheiro> atributos,

    Long modeloId
) {
    public CriarCompanheiroRequest(String nome, String tipo, String descricao,
                                   List<AtributoDoCompanheiro> atributos) {
        this(nome, tipo, descricao, atributos, null);
    }

    public record AtributoDoCompanheiro(
        @NotNull(message = "Escolha o atributo")
        Long atributoConfigId,

        @NotNull(message = "Informe o valor base")
        @Min(value = 0, message = "O valor base não pode ser negativo")
        Integer base
    ) {}
}
