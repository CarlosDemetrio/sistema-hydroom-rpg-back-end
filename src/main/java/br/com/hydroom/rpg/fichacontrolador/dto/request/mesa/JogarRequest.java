package br.com.hydroom.rpg.fichacontrolador.dto.request.mesa;

import br.com.hydroom.rpg.fichacontrolador.model.DadosLivres;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoJogada;
import br.com.hydroom.rpg.fichacontrolador.model.enums.VisibilidadeJogada;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Não há campo de bônus nem de total: o servidor é quem sabe. */
public record JogarRequest(
        @NotNull @Pattern(regexp = "[A-Za-z0-9-]{8,40}") String chave,
        Long fichaId,
        @NotNull TipoJogada tipo,
        Long configId,
        DadosLivres livre,
        @Size(max = 40) String titulo,
        @Min(-99) @Max(99) Integer ajuste,
        List<Integer> fisicos,
        VisibilidadeJogada visibilidade,
        @Size(max = 36) String pedidoId) {
}
