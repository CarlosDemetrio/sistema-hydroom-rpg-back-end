package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.LancamentoInfluenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.SessaoInfluenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.MinhaInfluenciaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.PainelInfluenciaResponse;
import br.com.hydroom.rpg.fichacontrolador.model.ConfigInfluencia;
import br.com.hydroom.rpg.fichacontrolador.service.InfluenciaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** Influência: como o mundo trata cada personagem. */
@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Influência", description = "Nível de Influência por sessão")
@RequestMapping("/api/v1/jogos/{jogoId}/influencia")
public class InfluenciaController {

    private final InfluenciaService influenciaService;

    @GetMapping
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Painel da Influência (Mestre)")
    public ResponseEntity<PainelInfluenciaResponse> painel(@PathVariable Long jogoId) {
        return ResponseEntity.ok(influenciaService.painel(jogoId));
    }

    @GetMapping("/minha")
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "A Influência dos meus personagens")
    public ResponseEntity<List<MinhaInfluenciaResponse>> minha(@PathVariable Long jogoId) {
        return ResponseEntity.ok(influenciaService.minha(jogoId));
    }

    @PutMapping("/config")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Mudar as regras da Influência (Mestre)", description = "Só muda o que veio.")
    public ResponseEntity<PainelInfluenciaResponse> salvarConfig(
            @PathVariable Long jogoId, @RequestBody ConfigInfluencia request) {
        return ResponseEntity.ok(influenciaService.salvarConfig(jogoId, request));
    }

    @PostMapping("/sessoes")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Fechar a sessão (Mestre)")
    public ResponseEntity<PainelInfluenciaResponse> fecharSessao(
            @PathVariable Long jogoId, @Valid @RequestBody SessaoInfluenciaRequest request) {
        return ResponseEntity.ok(influenciaService.fecharSessao(jogoId, request));
    }

    @PutMapping("/lancamentos/{id}")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Corrigir um lançamento (Mestre)")
    public ResponseEntity<PainelInfluenciaResponse> corrigir(
            @PathVariable Long jogoId, @PathVariable Long id, @RequestBody LancamentoInfluenciaRequest request) {
        return ResponseEntity.ok(influenciaService.corrigir(jogoId, id, request));
    }

    @DeleteMapping("/lancamentos/{id}")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Desfazer um lançamento (Mestre)", description = "Fica no histórico, sem contar.")
    public ResponseEntity<PainelInfluenciaResponse> desfazer(@PathVariable Long jogoId, @PathVariable Long id) {
        return ResponseEntity.ok(influenciaService.desfazer(jogoId, id));
    }
}
