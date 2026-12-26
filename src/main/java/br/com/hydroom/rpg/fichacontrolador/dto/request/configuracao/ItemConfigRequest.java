package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Request para criação de ItemConfig.
 */
public record ItemConfigRequest(
    @NotNull Long jogoId,
    @NotBlank @Size(max = 100) String nome,
    @NotNull Long raridadeId,
    @NotNull Long tipoId,
    @NotNull @DecimalMin("0.00") BigDecimal peso,
    @Min(0) @Max(value = Integer.MAX_VALUE, message = "O preço passa do limite: o maior é 2.147.483.647 "
            + "na moeda dos preços (em Bronze, perto de 214 Joia).") Long valor,
    @Min(1) Integer duracaoPadrao,
    @NotNull @Min(1) Integer nivelMinimo,
    @Size(max = 1000) String propriedades,
    @Size(max = 2000) String descricao,
    @NotNull @Min(1) Integer ordemExibicao,
    List<String> tags,
    @Size(max = 80) @Pattern(regexp = "^[a-z0-9-]+/[a-z0-9-]+$", message = "Ícone inválido") String icone,
    /** Opcionais: gravados junto do item; um inválido recusa tudo. */
    List<@NotNull @Valid ItemEfeitoRequest> efeitos,
    List<@NotNull @Valid ItemRequisitoRequest> requisitos
) {}
