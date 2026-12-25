package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AvisoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FixarAvisoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.MuralLidoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.PublicarAvisoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AvisoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.MuralNovosResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.MuralResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.AvisoMapper;
import br.com.hydroom.rpg.fichacontrolador.service.MuralService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "Mural do grupo", description = "Avisos do Mestre para todos da mesa")
@RequestMapping("/api/v1/jogos/{jogoId}/mural")
public class MuralController {

    private final MuralService muralService;
    private final AvisoMapper avisoMapper;

    @GetMapping
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Avisos do jogo: fixados primeiro, depois os mais recentes")
    public ResponseEntity<MuralResponse> listar(@PathVariable Long jogoId, Authentication authentication) {
        MuralService.Leitor leitor = muralService.leitor(jogoId, authentication.getName());
        return ResponseEntity.ok(new MuralResponse(muralService.listar(jogoId).stream()
                .map(aviso -> avisoMapper.toResponse(aviso, leitor.ehNovo(aviso)))
                .toList()));
    }

    @GetMapping("/novos")
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Quantos avisos a pessoa ainda não viu (Mestre: sempre zero)")
    public ResponseEntity<MuralNovosResponse> novos(@PathVariable Long jogoId, Authentication authentication) {
        return ResponseEntity.ok(new MuralNovosResponse(
                muralService.contarNovos(jogoId, authentication.getName())));
    }

    @PostMapping("/lido")
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Marcar como lido até o aviso mais recente que a tela mostrou")
    public ResponseEntity<Void> marcarLido(@PathVariable Long jogoId,
                                           @Valid @RequestBody MuralLidoRequest request,
                                           Authentication authentication) {
        muralService.marcarLido(jogoId, authentication.getName(), request.ate());
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Publicar aviso")
    public ResponseEntity<AvisoResponse> publicar(@PathVariable Long jogoId,
                                                  @Valid @RequestBody PublicarAvisoRequest request,
                                                  Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(avisoMapper.toResponse(muralService.publicar(
                jogoId, authentication.getName(), request.titulo(), request.conteudo(),
                Boolean.TRUE.equals(request.fixado())), false));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Editar título e texto; se mudar, o aviso volta a ser novo")
    public ResponseEntity<AvisoResponse> editar(@PathVariable Long jogoId, @PathVariable Long id,
                                                @Valid @RequestBody AvisoRequest request) {
        return ResponseEntity.ok(avisoMapper.toResponse(
                muralService.editar(jogoId, id, request.titulo(), request.conteudo()), false));
    }

    @PutMapping("/{id}/fixado")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Fixar ou desafixar")
    public ResponseEntity<AvisoResponse> fixar(@PathVariable Long jogoId, @PathVariable Long id,
                                               @Valid @RequestBody FixarAvisoRequest request) {
        return ResponseEntity.ok(avisoMapper.toResponse(muralService.fixar(jogoId, id, request.fixado()), false));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Apagar aviso")
    public ResponseEntity<Void> apagar(@PathVariable Long jogoId, @PathVariable Long id) {
        muralService.apagar(jogoId, id);
        return ResponseEntity.noContent().build();
    }
}
