package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.KitInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.KitInicialResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.KitInicialFichaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "Kit inicial", description = "Itens que a classe e a raça dão ao personagem em rascunho")
@RequestMapping("/api/v1/fichas/{fichaId}/kit-inicial")
public class KitInicialController {

    private final KitInicialFichaService kitInicialService;
    private final UsuarioRepository usuarioRepository;

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Kit inicial da ficha, com o que já foi escolhido e equipado")
    public ResponseEntity<KitInicialResponse> obter(@PathVariable Long fichaId, Authentication authentication) {
        return ResponseEntity.ok(kitInicialService.obter(fichaId, usuarioId(authentication)));
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Gravar escolhas e itens equipados do kit (estado inteiro; só no rascunho)")
    public ResponseEntity<KitInicialResponse> salvar(@PathVariable Long fichaId,
                                                     @Valid @RequestBody KitInicialRequest request,
                                                     Authentication authentication) {
        return ResponseEntity.ok(kitInicialService.salvar(fichaId, request, usuarioId(authentication)));
    }

    private Long usuarioId(Authentication authentication) {
        return usuarioRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ForbiddenException("Usuário não autenticado."))
                .getId();
    }
}
