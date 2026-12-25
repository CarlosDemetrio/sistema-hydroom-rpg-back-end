package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Criação e edição de um efeito próprio de um item. */
public record FichaItemEfeitoRequest(
        @NotNull(message = "Escolha o que o efeito muda")
        AlvoEfeito alvo,

        /** Obrigatório em atributo, aptidão e bônus; ignorado nos outros. */
        Long alvoConfigId,

        @NotNull(message = "Informe o valor do efeito")
        Integer valor,

        @NotBlank(message = "Dê um nome ao efeito")
        @Size(max = 80, message = "O nome tem no máximo 80 caracteres")
        String nome
) {}
