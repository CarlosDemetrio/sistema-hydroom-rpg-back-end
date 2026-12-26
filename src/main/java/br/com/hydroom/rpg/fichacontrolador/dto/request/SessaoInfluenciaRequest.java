package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

/** O fechamento de uma sessão: quem entra na lista e o que fez. */
public record SessaoInfluenciaRequest(@NotNull LocalDate data,
                                      @NotEmpty List<@NotNull @Valid Personagem> personagens) {

    public record Personagem(@NotNull Long fichaId, List<String> acoes, Boolean participou) {}
}
