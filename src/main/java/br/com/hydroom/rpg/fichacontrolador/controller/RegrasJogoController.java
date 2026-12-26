package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.service.RenascimentoRegra;
import br.com.hydroom.rpg.fichacontrolador.dto.request.EscadaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.EfeitoParteResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RegrasJogoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.service.RegrasJogoService;
import br.com.hydroom.rpg.fichacontrolador.service.RenascimentoVantagensService;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ExigirRenascimentoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.VantagemComRenascimentoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FaixasCargaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FaixaCargaResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Partes do jogo que o Mestre liga e desliga. */
@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Regras do Jogo", description = "Partes do jogo que o Mestre liga e desliga")
@RequestMapping("/api/v1/jogos/{id}/regras")
public class RegrasJogoController {

    private final RegrasJogoService regrasJogoService;
    private final RenascimentoVantagensService renascimentoVantagensService;

    @GetMapping
    @PreAuthorize("@authz.isParticipanteNoJogo(#id)")
    @Operation(summary = "Regras do jogo")
    public ResponseEntity<RegrasJogoResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(regrasJogoService.buscar(id));
    }

    @PutMapping
    @PreAuthorize("@authz.isMestreNoJogo(#id)")
    @Operation(summary = "Ligar e desligar partes (Mestre)", description = "Só muda o que veio.")
    public ResponseEntity<RegrasJogoResponse> atualizar(
            @PathVariable Long id, @RequestBody AtualizarRegrasJogoRequest request) {
        return ResponseEntity.ok(regrasJogoService.atualizar(id, request));
    }

    @GetMapping("/faixas-carga")
    @PreAuthorize("@authz.isParticipanteNoJogo(#id)")
    @Operation(summary = "Penalidades por excesso de peso")
    public ResponseEntity<List<FaixaCargaResponse>> faixasDeCarga(@PathVariable Long id) {
        return ResponseEntity.ok(regrasJogoService.faixasDeCarga(id));
    }

    @PutMapping("/faixas-carga")
    @PreAuthorize("@authz.isMestreNoJogo(#id)")
    @Operation(summary = "Trocar as faixas de peso (Mestre)", description = "Manda a lista inteira.")
    public ResponseEntity<List<FaixaCargaResponse>> salvarFaixasDeCarga(
            @PathVariable Long id, @Valid @RequestBody FaixasCargaRequest request) {
        return ResponseEntity.ok(regrasJogoService.salvarFaixasDeCarga(id, request));
    }

    @GetMapping("/escada")
    @PreAuthorize("@authz.isParticipanteNoJogo(#id)")
    @Operation(summary = "Escada de renascimento e ascensão")
    public ResponseEntity<RenascimentoRegra.Escada> escada(@PathVariable Long id) {
        return ResponseEntity.ok(regrasJogoService.escada(id));
    }

    @PutMapping("/escada")
    @PreAuthorize("@authz.isMestreNoJogo(#id)")
    @Operation(summary = "Trocar a escada (Mestre)", description = "Só muda o que veio; nenhuma ficha é recalculada.")
    public ResponseEntity<RenascimentoRegra.Escada> salvarEscada(
            @PathVariable Long id, @Valid @RequestBody EscadaRequest request) {
        return ResponseEntity.ok(regrasJogoService.salvarEscada(id, request));
    }

    @PostMapping("/renascimento/vantagens")
    @PreAuthorize("@authz.isMestreNoJogo(#id)")
    @Operation(summary = "Exigir o renascimento que a descrição já pede (Mestre)",
            description = "Sem \"simular\": false, só mostra.")
    public ResponseEntity<List<VantagemComRenascimentoResponse>> exigirRenascimento(
            @PathVariable Long id, @RequestBody ExigirRenascimentoRequest request) {
        return ResponseEntity.ok(renascimentoVantagensService.exigir(id, request));
    }

    @GetMapping("/efeito")
    @PreAuthorize("@authz.isMestreNoJogo(#id)")
    @Operation(summary = "O que muda ao desligar uma parte (Mestre)")
    public ResponseEntity<EfeitoParteResponse> efeito(@PathVariable Long id, @RequestParam ParteDoJogo parte) {
        return ResponseEntity.ok(regrasJogoService.efeito(id, parte));
    }
}
