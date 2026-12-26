package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ConflitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConflitoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.ConfigConflito;
import br.com.hydroom.rpg.fichacontrolador.service.conflito.ConflitoService;
import br.com.hydroom.rpg.fichacontrolador.service.conflito.RegrasConflitoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Conflitos", description = "Luta entre dois grupos de NPCs")
@RequestMapping("/api/v1/jogos/{jogoId}/conflitos")
public class ConflitoController {

    private final ConflitoService conflitoService;
    private final RegrasConflitoService regrasService;

    @PostMapping("/previa")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Ver quem luta, sem gravar (Mestre)")
    public ResponseEntity<ConflitoResponse.Previa> previa(@PathVariable Long jogoId,
                                                          @Valid @RequestBody ConflitoRequest request) {
        return ResponseEntity.ok(conflitoService.previa(jogoId, request));
    }

    @PostMapping
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Lutar e guardar o resultado (Mestre)")
    public ResponseEntity<ConflitoResponse.Detalhe> lutar(@PathVariable Long jogoId,
                                                          @Valid @RequestBody ConflitoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(conflitoService.lutar(jogoId, request));
    }

    @GetMapping
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Histórico, do mais novo ao mais antigo (Mestre)")
    public ResponseEntity<ConflitoResponse.Lista> listar(@PathVariable Long jogoId,
                                                         @RequestParam(required = false) String busca,
                                                         @RequestParam(defaultValue = "0") int pagina) {
        return ResponseEntity.ok(conflitoService.listar(jogoId, busca, pagina));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Um conflito (Mestre)")
    public ResponseEntity<ConflitoResponse.Detalhe> buscar(@PathVariable Long jogoId, @PathVariable Long id) {
        return ResponseEntity.ok(conflitoService.buscar(jogoId, id));
    }

    @GetMapping("/{id}/relato")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "O relato golpe a golpe (Mestre)")
    public ResponseEntity<ConflitoResponse.Relato> relato(@PathVariable Long jogoId, @PathVariable Long id,
                                                          @RequestParam(defaultValue = "0") int pagina) {
        return ResponseEntity.ok(conflitoService.relato(jogoId, id, pagina));
    }

    @PostMapping("/{id}/aplicar")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Aplicar nas fichas a vida perdida (Mestre)")
    public ResponseEntity<ConflitoResponse.Detalhe> aplicar(@PathVariable Long jogoId, @PathVariable Long id) {
        return ResponseEntity.ok(conflitoService.aplicar(jogoId, id));
    }

    @PostMapping("/{id}/desfazer")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Desfazer o que foi aplicado (Mestre)")
    public ResponseEntity<ConflitoResponse.Detalhe> desfazer(@PathVariable Long jogoId, @PathVariable Long id) {
        return ResponseEntity.ok(conflitoService.desfazer(jogoId, id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Apagar do histórico (Mestre)", description = "Não mexe nas fichas.")
    public ResponseEntity<Void> apagar(@PathVariable Long jogoId, @PathVariable Long id) {
        conflitoService.apagar(jogoId, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/config")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Regras da luta (Mestre)")
    public ResponseEntity<ConflitoResponse.Config> config(@PathVariable Long jogoId) {
        return ResponseEntity.ok(regrasService.ler(jogoId));
    }

    @PutMapping("/config")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Mudar as regras da luta (Mestre)")
    public ResponseEntity<ConflitoResponse.Config> salvarConfig(@PathVariable Long jogoId,
                                                                @RequestBody ConfigConflito request) {
        return ResponseEntity.ok(regrasService.salvar(jogoId, request));
    }
}
