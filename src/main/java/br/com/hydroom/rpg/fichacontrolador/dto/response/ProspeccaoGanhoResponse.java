package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.time.LocalDateTime;

public record ProspeccaoGanhoResponse(Long id, String dadoNome, LocalDateTime criadoEm, boolean desfeito) {
}
