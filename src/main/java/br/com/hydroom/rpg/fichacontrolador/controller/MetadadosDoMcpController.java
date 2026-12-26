package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.ia.EscoposIa;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Onde a IA descobre em que servidor entrar para usar o /mcp (RFC 9728). */
@Hidden
@RestController
public class MetadadosDoMcpController {

    private final Map<String, Object> metadados;

    public MetadadosDoMcpController(@Value("${app.frontend.url}") String site) {
        String endereco = site.replaceAll("/+$", "");
        this.metadados = Map.of(
                "resource", endereco + "/mcp",
                "authorization_servers", List.of(endereco),
                "scopes_supported", List.of(EscoposIa.LER, EscoposIa.PROPOR),
                "bearer_methods_supported", List.of("header"));
    }

    @GetMapping({"/.well-known/oauth-protected-resource", "/.well-known/oauth-protected-resource/mcp"})
    public Map<String, Object> metadados() {
        return metadados;
    }
}
