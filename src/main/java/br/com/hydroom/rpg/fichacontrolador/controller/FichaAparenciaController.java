package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AparenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AparenciaResponse;
import br.com.hydroom.rpg.fichacontrolador.service.FichaAparenciaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/fichas/{id}/aparencia")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Fichas - Aparência", description = "Aparência e origem do personagem")
public class FichaAparenciaController {

    private final FichaAparenciaService aparenciaService;

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Ler aparência e origem, com o que a raça não permite")
    public ResponseEntity<AparenciaResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(aparenciaService.buscar(id));
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Gravar aparência e origem (estado inteiro)")
    public ResponseEntity<AparenciaResponse> salvar(@PathVariable Long id,
                                                    @Valid @RequestBody AparenciaRequest request) {
        return ResponseEntity.ok(aparenciaService.salvar(id, request));
    }
}
