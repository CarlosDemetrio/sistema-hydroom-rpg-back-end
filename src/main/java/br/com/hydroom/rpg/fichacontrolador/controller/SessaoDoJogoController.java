package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.EncerrarSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.SessaoDoJogoResponse;
import br.com.hydroom.rpg.fichacontrolador.service.SessaoDoJogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** O fim da sessão de jogo: o que sobrou das prospecções se perde. */
@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Sessão do Jogo", description = "Encerrar a sessão e desfazer")
@RequestMapping("/api/v1/jogos/{jogoId}/sessao")
public class SessaoDoJogoController {

    private final SessaoDoJogoService sessaoService;

    @GetMapping
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Sessão atual e o que sobrou (Mestre)")
    public ResponseEntity<SessaoDoJogoResponse> buscar(@PathVariable Long jogoId) {
        return ResponseEntity.ok(sessaoService.buscar(jogoId));
    }

    @PostMapping("/encerrar")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Encerrar a sessão (Mestre)")
    public ResponseEntity<SessaoDoJogoResponse> encerrar(
            @PathVariable Long jogoId, @Valid @RequestBody EncerrarSessaoRequest request) {
        return ResponseEntity.ok(sessaoService.encerrar(jogoId, request.atual()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Desfazer o último encerramento (Mestre)")
    public ResponseEntity<SessaoDoJogoResponse> desfazer(@PathVariable Long jogoId, @PathVariable Long id) {
        return ResponseEntity.ok(sessaoService.desfazer(jogoId, id));
    }
}
