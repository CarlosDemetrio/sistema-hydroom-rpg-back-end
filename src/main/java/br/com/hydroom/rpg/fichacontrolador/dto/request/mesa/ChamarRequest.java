package br.com.hydroom.rpg.fichacontrolador.dto.request.mesa;

import br.com.hydroom.rpg.fichacontrolador.model.DadosLivres;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoJogada;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.UniqueElements;

import java.util.List;

public record ChamarRequest(
        @NotNull @Pattern(regexp = "[A-Za-z0-9-]{8,40}") String chave,
        @NotEmpty @Size(max = 30) @UniqueElements List<@NotNull Long> fichaIds,
        @NotNull TipoJogada tipo,
        Long configId,
        DadosLivres livre,
        @Size(max = 40) String titulo,
        @Min(-99) @Max(99) Integer ajuste,
        @Min(1) @Max(9999) Integer dificuldade) {
}
