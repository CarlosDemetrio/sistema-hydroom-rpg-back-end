package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.RelacaoInformada;
import tools.jackson.databind.annotation.JsonDeserialize;
import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import jakarta.validation.constraints.*;

import java.util.Optional;

/** Campo ausente fica como está. Em {@code relacao}, o nulo explícito tira o valor fixo. */
public record MoedaConfigUpdateRequest(
        @Size(max = 50) @Pattern(regexp = TextoOpcional.PREENCHIDO, message = "O nome não pode ficar vazio") String nome,
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Cor deve ser hexadecimal ex: #9d9d9d") String cor,
        @Min(1) Integer ordemExibicao,
        @JsonDeserialize(using = RelacaoInformada.class) Optional<@Min(1) @Max(1_000_000_000_000L) Long> relacao,
        Boolean precoCatalogo
) {}
