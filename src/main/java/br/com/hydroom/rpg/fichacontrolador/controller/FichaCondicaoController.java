package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AplicarCondicaoEmLoteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AplicarCondicaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AvancarRodadaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AvancoRodadaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CondicoesDaFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaCondicaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ResultadoCondicaoEmLoteResponse;
import br.com.hydroom.rpg.fichacontrolador.service.FichaCondicaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Condições da Ficha", description = "Condições temporárias valendo nas fichas")
@RequestMapping("/api/v1")
public class FichaCondicaoController {

    private final FichaCondicaoService condicaoService;

    @GetMapping("/fichas/{fichaId}/condicoes")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar as condições da ficha")
    public ResponseEntity<List<FichaCondicaoResponse>> listar(@PathVariable Long fichaId) {
        return ResponseEntity.ok(condicaoService.listar(fichaId));
    }

    @PostMapping("/fichas/{fichaId}/condicoes")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Aplicar uma condição (Mestre, ou o dono quando a condição permite)")
    public ResponseEntity<FichaCondicaoResponse> aplicar(@PathVariable Long fichaId,
                                                         @Valid @RequestBody AplicarCondicaoRequest request) {
        return ResponseEntity.ok(condicaoService.aplicar(fichaId, request));
    }

    @DeleteMapping("/fichas/{fichaId}/condicoes/{fichaCondicaoId}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Retirar uma condição (Mestre, ou o dono quando a condição permite)")
    public ResponseEntity<Void> retirar(@PathVariable Long fichaId, @PathVariable Long fichaCondicaoId) {
        condicaoService.retirar(fichaId, fichaCondicaoId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/jogos/{jogoId}/condicoes/ativas")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Condições valendo no jogo (apenas o Mestre)")
    public ResponseEntity<List<CondicoesDaFichaResponse>> ativas(@PathVariable Long jogoId) {
        return ResponseEntity.ok(condicaoService.ativas(jogoId));
    }

    @PostMapping("/jogos/{jogoId}/condicoes/aplicar")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Aplicar uma condição a vários personagens (apenas o Mestre)")
    public ResponseEntity<List<ResultadoCondicaoEmLoteResponse>> aplicarEmLote(
            @PathVariable Long jogoId, @Valid @RequestBody AplicarCondicaoEmLoteRequest request) {
        return ResponseEntity.ok(condicaoService.aplicarEmLote(jogoId, request));
    }

    @PostMapping("/jogos/{jogoId}/condicoes/avancar-rodada")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Avançar uma rodada (apenas o Mestre)")
    public ResponseEntity<List<AvancoRodadaResponse>> avancarRodada(
            @PathVariable Long jogoId, @Valid @RequestBody AvancarRodadaRequest request) {
        return ResponseEntity.ok(condicaoService.avancarRodada(jogoId, request));
    }
}
