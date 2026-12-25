package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.MovimentoCarteiraRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.TrocaCarteiraRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CarteiraResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ExtratoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.CarteiraService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "Carteira", description = "Dinheiro do personagem: saldos, movimentos, trocas e extrato")
@RequestMapping("/api/v1/fichas/{fichaId}/carteira")
public class CarteiraController {

    private final CarteiraService carteiraService;
    private final UsuarioRepository usuarioRepository;

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Todas as moedas do jogo e quanto a ficha tem de cada uma")
    public ResponseEntity<CarteiraResponse> obter(@PathVariable Long fichaId, Authentication authentication) {
        return ResponseEntity.ok(carteiraService.obter(fichaId, usuarioId(authentication)));
    }

    @PostMapping("/movimentos")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Ganhar ou gastar; o mesmo id vale uma vez só")
    public ResponseEntity<CarteiraResponse> movimentar(@PathVariable Long fichaId,
            @Valid @RequestBody MovimentoCarteiraRequest request, Authentication authentication) {
        return ResponseEntity.ok(carteiraService.movimentar(fichaId, request, usuarioId(authentication)));
    }

    @PostMapping("/trocas")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Trocar uma moeda por outra; o mesmo id vale uma vez só")
    public ResponseEntity<CarteiraResponse> trocar(@PathVariable Long fichaId,
            @Valid @RequestBody TrocaCarteiraRequest request, Authentication authentication) {
        return ResponseEntity.ok(carteiraService.trocar(fichaId, request, usuarioId(authentication)));
    }

    @GetMapping("/extrato")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Extrato, do mais novo para o mais antigo")
    public ResponseEntity<Page<ExtratoResponse>> extrato(@PathVariable Long fichaId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {
        return ResponseEntity.ok(carteiraService.extrato(fichaId, page, size, usuarioId(authentication)));
    }

    private Long usuarioId(Authentication authentication) {
        return usuarioRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ForbiddenException("Usuário não autenticado."))
                .getId();
    }
}
