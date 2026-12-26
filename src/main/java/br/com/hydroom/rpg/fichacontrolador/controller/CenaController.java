package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.GrupoEmCenaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.GrupoNpcRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.MoverDeCenaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.NomeDeCenaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.NpcsEmCenaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CenaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CenasResponse;
import br.com.hydroom.rpg.fichacontrolador.service.CenaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Toda rota devolve a cena inteira, para a tela não reler. */
@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Cena", description = "NPCs em cena e grupos de NPC")
@RequestMapping("/api/v1/jogos/{jogoId}")
public class CenaController {

    private final CenaService cenaService;

    @GetMapping("/cena")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Quem está em cena e os grupos (Mestre)")
    public ResponseEntity<CenaResponse> cena(@PathVariable Long jogoId) {
        return ResponseEntity.ok(cenaService.cena(jogoId));
    }

    @PutMapping("/cena/npcs")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Pôr ou tirar NPCs de cena (Mestre)")
    public ResponseEntity<CenaResponse> npcs(@PathVariable Long jogoId,
                                             @Valid @RequestBody NpcsEmCenaRequest request) {
        return ResponseEntity.ok(cenaService.npcs(jogoId, request));
    }

    @GetMapping("/cenas")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Cenas do jogo e quem está em cada uma (Mestre)")
    public ResponseEntity<CenasResponse> cenas(@PathVariable Long jogoId) {
        return ResponseEntity.ok(cenaService.cenas(jogoId));
    }

    @PostMapping("/cenas")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Criar cena; a cena única de antes vira a primeira (Mestre)")
    public ResponseEntity<CenasResponse> criarCena(@PathVariable Long jogoId,
                                                   @Valid @RequestBody NomeDeCenaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cenaService.criarCena(jogoId, request.nome()));
    }

    @PutMapping("/cenas/mover")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Mover personagens e NPCs de cena, ou tirar (Mestre)")
    public ResponseEntity<CenasResponse> mover(@PathVariable Long jogoId,
                                               @Valid @RequestBody MoverDeCenaRequest request) {
        return ResponseEntity.ok(cenaService.mover(jogoId, request));
    }

    @PutMapping("/cenas/{cenaId}")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Renomear cena (Mestre)")
    public ResponseEntity<CenasResponse> renomearCena(@PathVariable Long jogoId, @PathVariable Long cenaId,
                                                      @Valid @RequestBody NomeDeCenaRequest request) {
        return ResponseEntity.ok(cenaService.renomearCena(jogoId, cenaId, request.nome()));
    }

    @DeleteMapping("/cenas/{cenaId}")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Apagar cena; quem estava nela fica sem cena (Mestre)")
    public ResponseEntity<CenasResponse> apagarCena(@PathVariable Long jogoId, @PathVariable Long cenaId) {
        return ResponseEntity.ok(cenaService.apagarCena(jogoId, cenaId));
    }

    @PostMapping("/npc-grupos")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Criar grupo de NPC (Mestre)")
    public ResponseEntity<CenaResponse> criarGrupo(@PathVariable Long jogoId,
                                                   @Valid @RequestBody GrupoNpcRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cenaService.criarGrupo(jogoId, request));
    }

    @PutMapping("/npc-grupos/{grupoId}")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Editar grupo de NPC (Mestre)")
    public ResponseEntity<CenaResponse> editarGrupo(@PathVariable Long jogoId, @PathVariable Long grupoId,
                                                    @Valid @RequestBody GrupoNpcRequest request) {
        return ResponseEntity.ok(cenaService.editarGrupo(jogoId, grupoId, request));
    }

    @DeleteMapping("/npc-grupos/{grupoId}")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Apagar grupo de NPC (Mestre)")
    public ResponseEntity<CenaResponse> apagarGrupo(@PathVariable Long jogoId, @PathVariable Long grupoId) {
        return ResponseEntity.ok(cenaService.apagarGrupo(jogoId, grupoId));
    }

    @PutMapping("/npc-grupos/{grupoId}/cena")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Pôr ou tirar um grupo de cena (Mestre)")
    public ResponseEntity<CenaResponse> grupoEmCena(@PathVariable Long jogoId, @PathVariable Long grupoId,
                                                    @Valid @RequestBody GrupoEmCenaRequest request) {
        return ResponseEntity.ok(cenaService.grupoEmCena(jogoId, grupoId, request.emCena()));
    }
}
