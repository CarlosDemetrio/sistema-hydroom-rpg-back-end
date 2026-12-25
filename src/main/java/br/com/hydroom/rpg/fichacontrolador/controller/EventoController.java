package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.service.eventos.CanalEventos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Canal de tempo real (SSE). Não consulta o banco, nem por {@code @PreAuthorize}: a requisição fica
 * aberta. Este caminho também fica fora do open-in-view ({@code OpenInViewConfig}).
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "Eventos", description = "Avisos de mudança em tempo real")
public class EventoController {

    private final CanalEventos canal;

    @GetMapping(value = "/api/v1/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Abre o canal de eventos de todos os jogos da pessoa")
    public SseEmitter abrir(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
        response.setHeader("X-Accel-Buffering", "no");
        response.setHeader("Cache-Control", "no-store");
        return canal.abrir(authentication.getName(), request.getSession().getId());
    }
}
