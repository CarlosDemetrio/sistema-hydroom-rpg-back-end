package br.com.hydroom.rpg.fichacontrolador.dto.response.mesa;

import java.time.LocalDateTime;

public record MesaAnteriorResponse(String codigo, LocalDateTime abertaEm, LocalDateTime encerradaEm) {
}
