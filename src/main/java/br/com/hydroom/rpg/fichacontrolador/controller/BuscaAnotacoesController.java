package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.response.BuscaAnotacoesResponse;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoFichaBusca;
import br.com.hydroom.rpg.fichacontrolador.service.BuscaAnotacoesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Anotações de Ficha", description = "Gerenciamento de anotações em fichas de personagem")
public class BuscaAnotacoesController {

    private final BuscaAnotacoesService service;

    @GetMapping("/api/v1/jogos/{jogoId}/anotacoes/busca")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Buscar em todas as anotações do jogo (Apenas MESTRE)")
    public BuscaAnotacoesResponse buscar(
            @PathVariable Long jogoId,
            @RequestParam(defaultValue = "") String texto,
            @RequestParam(defaultValue = "TODOS") TipoFichaBusca tipo) {
        return service.buscar(jogoId, texto, tipo);
    }
}
