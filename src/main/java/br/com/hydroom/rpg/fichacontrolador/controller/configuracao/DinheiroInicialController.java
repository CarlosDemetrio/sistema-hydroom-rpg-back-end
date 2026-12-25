package br.com.hydroom.rpg.fichacontrolador.controller.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.DinheiroInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.DinheiroInicialResponse;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.DinheiroInicialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/configuracoes")
@RequiredArgsConstructor
@Tag(name = "Dinheiro inicial", description = "Dinheiro com que o personagem começa, por classe e por raça")
public class DinheiroInicialController {

    private final DinheiroInicialService service;

    @GetMapping("/classes/{classeId}/dinheiro-inicial")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('CLASSE', #classeId)")
    @Operation(summary = "Dinheiro inicial de uma classe")
    public ResponseEntity<List<DinheiroInicialResponse>> daClasse(@PathVariable Long classeId) {
        return ResponseEntity.ok(service.daClasse(classeId));
    }

    @PutMapping("/classes/{classeId}/dinheiro-inicial")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('CLASSE', #classeId)")
    @Operation(summary = "Trocar a lista do dinheiro inicial de uma classe (Apenas MESTRE)")
    public ResponseEntity<List<DinheiroInicialResponse>> trocarDaClasse(
            @PathVariable Long classeId, @Valid @RequestBody DinheiroInicialRequest request) {
        return ResponseEntity.ok(service.trocarDaClasse(classeId, request));
    }

    @GetMapping("/racas/{racaId}/dinheiro-inicial")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('RACA', #racaId)")
    @Operation(summary = "Dinheiro inicial de uma raça")
    public ResponseEntity<List<DinheiroInicialResponse>> daRaca(@PathVariable Long racaId) {
        return ResponseEntity.ok(service.daRaca(racaId));
    }

    @PutMapping("/racas/{racaId}/dinheiro-inicial")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #racaId)")
    @Operation(summary = "Trocar a lista do dinheiro inicial de uma raça (Apenas MESTRE)")
    public ResponseEntity<List<DinheiroInicialResponse>> trocarDaRaca(
            @PathVariable Long racaId, @Valid @RequestBody DinheiroInicialRequest request) {
        return ResponseEntity.ok(service.trocarDaRaca(racaId, request));
    }
}
