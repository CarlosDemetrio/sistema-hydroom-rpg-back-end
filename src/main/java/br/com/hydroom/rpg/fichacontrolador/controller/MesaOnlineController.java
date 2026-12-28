package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.EntrarNaMesaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.RolagemLivreRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.EstadoDaMesaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.MesaDoJogadorResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.MesaDoMestreResponse;
import br.com.hydroom.rpg.fichacontrolador.service.mesa.MesaLeitura;
import br.com.hydroom.rpg.fichacontrolador.service.mesa.MesaOnlineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** A mesa online: para jogar à distância. */
@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Mesa online", description = "Abrir, encerrar e quem está na mesa")
@RequestMapping("/api/v1/jogos/{jogoId}/mesa")
// Por trás da interface, a imagem nativa não descobre os records sozinha
@RegisterReflectionForBinding({MesaDoJogadorResponse.class, MesaDoJogadorResponse.Pessoa.class,
        MesaDoMestreResponse.class, MesaDoMestreResponse.Pessoa.class})
public class MesaOnlineController {

    private final MesaOnlineService mesaOnlineService;
    private final MesaLeitura mesaLeitura;

    @GetMapping
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Estado da mesa")
    public ResponseEntity<EstadoDaMesaResponse> estado(@PathVariable Long jogoId) {
        return ResponseEntity.ok(mesaLeitura.estado(jogoId));
    }

    @PostMapping("/abrir")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Abrir a mesa (Mestre)")
    public ResponseEntity<EstadoDaMesaResponse> abrir(@PathVariable Long jogoId) {
        mesaOnlineService.abrir(jogoId);
        return estado(jogoId);
    }

    @PostMapping("/encerrar")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Encerrar a mesa (Mestre)")
    public ResponseEntity<EstadoDaMesaResponse> encerrar(@PathVariable Long jogoId) {
        mesaOnlineService.encerrar(jogoId);
        return estado(jogoId);
    }

    @PutMapping("/rolagem-livre")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Jogadores rolam quando quiserem (Mestre)")
    public ResponseEntity<EstadoDaMesaResponse> rolagemLivre(
            @PathVariable Long jogoId, @Valid @RequestBody RolagemLivreRequest request) {
        mesaOnlineService.rolagemLivre(jogoId, request.livre());
        return estado(jogoId);
    }

    @PostMapping("/entrar")
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Entrar na mesa")
    public ResponseEntity<EstadoDaMesaResponse> entrar(
            @PathVariable Long jogoId, @RequestBody EntrarNaMesaRequest request) {
        mesaOnlineService.entrar(jogoId, request.fichaId());
        return estado(jogoId);
    }

    @PostMapping("/sair")
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Sair da mesa")
    public ResponseEntity<Void> sair(@PathVariable Long jogoId) {
        mesaOnlineService.sair(jogoId);
        return ResponseEntity.noContent().build();
    }
}
