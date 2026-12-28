package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaHabilidadeRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.HabilidadesEmLoteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaHabilidadeResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.HabilidadeProgressaoResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.FichaHabilidadeMapper;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.HabilidadeConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.service.FichaHabilidadeService;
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
@SecurityRequirement(name = "cookieAuth")
@Tag(name = "Habilidades da Ficha", description = "O que o personagem sabe fazer")
@RequestMapping("/api/v1/fichas/{fichaId}/habilidades")
public class FichaHabilidadeController {

    private final FichaHabilidadeService service;
    private final FichaHabilidadeMapper mapper;
    private final HabilidadeConfigMapper configMapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar as habilidades da ficha")
    public ResponseEntity<List<FichaHabilidadeResponse>> listar(@PathVariable Long fichaId) {
        return ResponseEntity.ok(service.listar(fichaId).stream().map(mapper::toResponse).toList());
    }

    @GetMapping("/progressao")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "O que o personagem pode pôr agora e o que ainda vem")
    public ResponseEntity<HabilidadeProgressaoResponse> progressao(@PathVariable Long fichaId) {
        var progressao = service.progressao(fichaId);
        return ResponseEntity.ok(new HabilidadeProgressaoResponse(progressao.entrega(), progressao.podeAdicionar(),
                progressao.disponiveis().stream().map(configMapper::toResponse).toList(),
                progressao.proximas().stream().map(configMapper::toResponse).toList()));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Pôr uma da lista ou criar uma própria")
    public ResponseEntity<FichaHabilidadeResponse> adicionar(
            @PathVariable Long fichaId, @Valid @RequestBody FichaHabilidadeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapper.toResponse(service.adicionar(fichaId, request)));
    }

    @PostMapping("/lote")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Pôr várias de uma vez, da lista ou próprias (Apenas MESTRE)")
    public ResponseEntity<List<FichaHabilidadeResponse>> porEmLote(
            @PathVariable Long fichaId, @Valid @RequestBody HabilidadesEmLoteRequest request) {
        return ResponseEntity.ok(service.porEmLote(fichaId, request).stream().map(mapper::toResponse).toList());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Editar uma habilidade própria")
    public ResponseEntity<FichaHabilidadeResponse> atualizar(
            @PathVariable Long fichaId, @PathVariable Long id,
            @Valid @RequestBody FichaHabilidadeRequest request) {
        return ResponseEntity.ok(mapper.toResponse(service.atualizar(fichaId, id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Tirar a habilidade da ficha")
    public ResponseEntity<Void> remover(@PathVariable Long fichaId, @PathVariable Long id) {
        service.remover(fichaId, id);
        return ResponseEntity.noContent().build();
    }
}
