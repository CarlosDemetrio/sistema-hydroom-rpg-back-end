package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** Estado inteiro da aparência: nulo ou em branco limpa. {@code foraDaRacaLiberado} nulo mantém. */
public record AparenciaRequest(
    @Min(value = 1, message = "Altura deve ser de 1 a 2000 cm")
    @Max(value = 2000, message = "Altura deve ser de 1 a 2000 cm")
    Integer altura,

    @DecimalMin(value = "0.01", message = "Peso deve ser de 0,01 a 999,99 kg")
    @DecimalMax(value = "999.99", message = "Peso deve ser de 0,01 a 999,99 kg")
    @Digits(integer = 3, fraction = 2, message = "Peso aceita até 2 casas decimais")
    BigDecimal peso,

    @Min(value = 0, message = "Idade deve ser de 0 a 100000 anos")
    @Max(value = 100000, message = "Idade deve ser de 0 a 100000 anos")
    Integer idade,

    @Size(max = 100, message = "Descrição dos olhos deve ter no máximo 100 caracteres")
    String olhos,

    @Size(max = 100, message = "Descrição dos cabelos deve ter no máximo 100 caracteres")
    String cabelo,

    @Size(max = 100, message = "Descrição da pele deve ter no máximo 100 caracteres")
    String pele,

    @Size(max = 200, message = "Origem deve ter no máximo 200 caracteres")
    String origem,

    Boolean foraDaRacaLiberado
) {}
