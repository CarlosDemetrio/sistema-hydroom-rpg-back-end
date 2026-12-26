package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRenascimento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RenascerRequest(
        @NotNull TipoRenascimento tipo,
        /** Qual ele será (1 = primeiro). Pedido repetido ou tela velha não renasce duas vezes. */
        @NotNull @Min(1) Integer numero,
        @Size(max = 500) String motivo,
        /** Só os que o Mestre quer mudar; ausente fica com a base de hoje. */
        @Size(max = 200) List<@NotNull @Valid BaseMantida> bases,
        /** true: mostra o que mudaria e não grava nada. */
        Boolean simular,
        /** O que a mesa tirou no dado de cada atributo. Soma na base e não consome ponto. Só no renascimento. */
        @Size(max = 200) List<@NotNull @Valid GanhoBase> ganhosBase,
        /** Pontos livres para Outros. Só no renascimento. */
        @Size(max = 200) List<@NotNull @Valid PontoOutros> outros,
        /** Ascende mesmo sem a Glória da etapa, como ao anotar. */
        Boolean passarPorCima) {

    public record BaseMantida(@NotNull Long atributoConfigId, @NotNull @Min(0) Integer base) {
    }

    /** De 0 às faces do dado do jogo ({@code dadoBase} da prévia). */
    public record GanhoBase(@NotNull Long atributoConfigId, @NotNull @Min(0) @Max(100) Integer valor) {
    }

    /** Um dos dois alvos, e só um. */
    public record PontoOutros(Long atributoConfigId, Long bonusConfigId, @NotNull @Min(1) @Max(999) Integer valor) {
    }
}
