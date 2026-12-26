package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import java.util.List;
import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Request para atualização parcial de ItemConfig.
 * Todos os campos são opcionais — apenas os não-nulos serão atualizados.
 */
public record ItemConfigUpdateRequest(
    @Size(max = 100) @Pattern(regexp = TextoOpcional.PREENCHIDO, message = "O nome não pode ficar vazio") String nome,
    Long raridadeId,
    Long tipoId,
    @DecimalMin("0.00") BigDecimal peso,
    @Min(0) @Max(value = Integer.MAX_VALUE, message = "O preço passa do limite: o maior é 2.147.483.647 "
            + "na moeda dos preços (em Bronze, perto de 214 Joia).") Long valor,
    @Min(1) Integer duracaoPadrao,
    @Min(1) Integer nivelMinimo,
    @Size(max = 1000) String propriedades,
    @Size(max = 2000) String descricao,
    @Min(1) Integer ordemExibicao,
    List<String> tags,
    @Size(max = 80) @Pattern(regexp = "(?s)\\s*|[a-z0-9-]+/[a-z0-9-]+", message = "Ícone inválido") String icone
) {}
