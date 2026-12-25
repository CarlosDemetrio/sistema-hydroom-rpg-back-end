package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

/**
 * Erro que acontece fora dos controllers (login, sessão, filtros), onde o GlobalExceptionHandler não chega.
 * O erro completo vai só para o log, com um código curto; quem usa vê esse código e uma mensagem fixa.
 */
@Slf4j
@Hidden
@RestController
public class ErroController implements ErrorController {

    private final String telaDeLogin;

    public ErroController(@Value("${app.frontend.url}") String telas) {
        this.telaDeLogin = telas + "/login?error=true&codigo=";
    }

    @RequestMapping("/error")
    public ResponseEntity<ErrorResponse> erro(HttpServletRequest pedido) {
        // Sem estes dados alguém abriu /error direto: não houve erro nenhum
        boolean houveErro = pedido.getAttribute(RequestDispatcher.ERROR_STATUS_CODE) instanceof Integer;
        HttpStatus status = houveErro
                ? HttpStatus.resolve((Integer) pedido.getAttribute(RequestDispatcher.ERROR_STATUS_CODE))
                : HttpStatus.NOT_FOUND;
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        String caminho = pedido.getAttribute(RequestDispatcher.ERROR_REQUEST_URI) instanceof String original
                ? original : pedido.getRequestURI();
        String codigo = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);

        if (status.is5xxServerError()) {
            log.error("Erro [{}] {} em {} {}", codigo, status.value(), pedido.getMethod(), caminho,
                    (Throwable) pedido.getAttribute(RequestDispatcher.ERROR_EXCEPTION));
        } else if (houveErro) {
            log.warn("Erro [{}] {} em {} {}", codigo, status.value(), pedido.getMethod(), caminho);
        }

        if (houveErro && ehNavegador(pedido, caminho)) {
            return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(telaDeLogin + codigo)).build();
        }
        String mensagem = status.is5xxServerError()
                ? ValidationMessages.Erro.INTERNO + " (código " + codigo + ")" : mensagem(status);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(LocalDateTime.now(), status.value(), mensagem, caminho));
    }

    /** A volta do Google é sempre uma navegação: só recebe JSON quem pedir. */
    private static boolean ehNavegador(HttpServletRequest pedido, String caminho) {
        String aceita = String.valueOf(pedido.getHeader(HttpHeaders.ACCEPT));
        if (caminho.startsWith("/api/")) {
            return false;
        }
        boolean login = caminho.startsWith("/login/") || caminho.startsWith("/oauth2/");
        return aceita.contains(MediaType.TEXT_HTML_VALUE)
                || (login && !aceita.contains(MediaType.APPLICATION_JSON_VALUE));
    }

    private static String mensagem(HttpStatus status) {
        return switch (status) {
            case UNAUTHORIZED -> ValidationMessages.Seguranca.NAO_AUTENTICADO;
            case FORBIDDEN -> ValidationMessages.Seguranca.ACESSO_NEGADO;
            case NOT_FOUND -> ValidationMessages.Erro.NAO_ENCONTRADO;
            default -> ValidationMessages.Erro.OPERACAO_INVALIDA;
        };
    }
}
