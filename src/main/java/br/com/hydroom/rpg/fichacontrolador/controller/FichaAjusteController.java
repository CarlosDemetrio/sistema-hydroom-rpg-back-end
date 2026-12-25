package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaAjusteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaAjusteResponse;
import br.com.hydroom.rpg.fichacontrolador.service.FichaAjusteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Ajustes da Ficha", description = "Valores que o Mestre soma ou tira de uma ficha")
@RequestMapping("/api/v1/fichas/{fichaId}/ajustes")
public class FichaAjusteController {

    private final FichaAjusteService ajusteService;

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar os ajustes da ficha")
    public ResponseEntity<List<FichaAjusteResponse>> listar(@PathVariable Long fichaId) {
        return ResponseEntity.ok(ajusteService.listar(fichaId));
    }

    @PostMapping
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Criar um ajuste (apenas o Mestre do jogo)")
    public ResponseEntity<FichaAjusteResponse> criar(@PathVariable Long fichaId,
                                                     @Valid @RequestBody FichaAjusteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ajusteService.criar(fichaId, request));
    }

    @PutMapping("/{ajusteId}")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Editar um ajuste (apenas o Mestre do jogo)")
    public ResponseEntity<FichaAjusteResponse> atualizar(@PathVariable Long fichaId, @PathVariable Long ajusteId,
                                                         @Valid @RequestBody FichaAjusteRequest request) {
        return ResponseEntity.ok(ajusteService.atualizar(fichaId, ajusteId, request));
    }

    @DeleteMapping("/{ajusteId}")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Retirar um ajuste (apenas o Mestre do jogo)")
    public ResponseEntity<Void> retirar(@PathVariable Long fichaId, @PathVariable Long ajusteId) {
        ajusteService.retirar(fichaId, ajusteId);
        return ResponseEntity.noContent().build();
    }
}
