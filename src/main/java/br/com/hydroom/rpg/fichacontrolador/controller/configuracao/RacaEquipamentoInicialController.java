package br.com.hydroom.rpg.fichacontrolador.controller.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaEquipamentoInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaEquipamentoInicialUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.RacaEquipamentoInicialResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.RacaEquipamentoInicialMapper;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RacaEquipamentoInicialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller REST para gerenciamento de equipamentos iniciais de raças.
 *
 * <p>Base path: /api/v1/configuracoes/racas/{racaId}/equipamentos-iniciais</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/configuracoes/racas/{racaId}/equipamentos-iniciais")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Equipamentos Iniciais de Raça", description = "Gerenciamento de equipamentos iniciais das raças")
public class RacaEquipamentoInicialController {

    private final RacaEquipamentoInicialService equipamentoService;
    private final RacaEquipamentoInicialMapper mapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('RACA', #racaId)")
    @Operation(summary = "Listar equipamentos iniciais de uma raça")
    public ResponseEntity<List<RacaEquipamentoInicialResponse>> listar(@PathVariable Long racaId) {
        log.info("Listando equipamentos iniciais da raça ID: {}", racaId);
        List<RacaEquipamentoInicialResponse> response = equipamentoService.listar(racaId)
                .stream()
                .map(mapper::toResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @PostMapping
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #racaId)")
    @Operation(summary = "Adicionar equipamento inicial a uma raça (Apenas MESTRE)")
    public ResponseEntity<RacaEquipamentoInicialResponse> criar(
            @PathVariable Long racaId,
            @Valid @RequestBody RacaEquipamentoInicialRequest request) {
        log.info("Criando equipamento inicial para raça ID: {}, item ID: {}", racaId, request.itemConfigId());
        RacaEquipamentoInicialResponse response = mapper.toResponse(
                equipamentoService.criar(racaId, request)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #racaId)")
    @Operation(summary = "Atualizar equipamento inicial de uma raça (Apenas MESTRE)")
    public ResponseEntity<RacaEquipamentoInicialResponse> atualizar(
            @PathVariable Long racaId,
            @PathVariable Long id,
            @Valid @RequestBody RacaEquipamentoInicialUpdateRequest request) {
        log.info("Atualizando equipamento inicial ID: {} da raça ID: {}", id, racaId);
        RacaEquipamentoInicialResponse response = mapper.toResponse(
                equipamentoService.atualizar(racaId, id, request)
        );
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #racaId)")
    @Operation(summary = "Remover equipamento inicial de uma raça (soft delete - Apenas MESTRE)")
    public ResponseEntity<Void> deletar(
            @PathVariable Long racaId,
            @PathVariable Long id) {
        log.info("Deletando equipamento inicial ID: {} da raça ID: {}", id, racaId);
        equipamentoService.deletar(racaId, id);
        return ResponseEntity.noContent().build();
    }
}
