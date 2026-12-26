package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ia.CriarChaveIaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ia.LigarIaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ia.ChaveIaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ia.ConexaoIaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ia.EstadoIaResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.ConexaoIaMapper;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ChaveCriada;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConexaoIaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** O Mestre conecta e desconecta IAs; o administrador liga e desliga o recurso. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Conexões de IA", description = "IAs conectadas a um jogo e o interruptor geral")
public class ConexaoIaController {

    private final ConexaoIaService conexaoIaService;
    private final ConexaoIaMapper mapper;

    @Value("${app.frontend.url}")
    private String enderecoDoSite;

    /** Aberta também ao jogador: quem deixou de ser Mestre ainda pode desconectar as suas. */
    @GetMapping("/ia/conexoes")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "As minhas IAs conectadas, de todos os jogos")
    public ResponseEntity<List<ConexaoIaResponse>> listar() {
        return ResponseEntity.ok(conexaoIaService.listar().stream().map(mapper::toResponse).toList());
    }

    @PostMapping("/jogos/{jogoId}/ia/conexoes/chave")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Criar uma chave para o jogo", description = "A chave só aparece nesta resposta")
    public ResponseEntity<ChaveIaResponse> criarChave(@PathVariable Long jogoId,
                                                      @Valid @RequestBody CriarChaveIaRequest request) {
        ChaveCriada criada = conexaoIaService.criarChave(jogoId, request.nome(), request.nivel(), request.dias());
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(new ChaveIaResponse(mapper.toResponse(criada.conexao()), criada.chave()));
    }

    @DeleteMapping("/ia/conexoes/{id}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Desconectar uma IA", description = "Vale já no pedido seguinte dela")
    public ResponseEntity<Void> revogar(@PathVariable Long id) {
        conexaoIaService.revogar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/ia/estado")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Se o recurso está ligado e o endereço para colar na IA")
    public ResponseEntity<EstadoIaResponse> estado() {
        return ResponseEntity.ok(estadoAtual());
    }

    @GetMapping("/admin/ia")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Interruptor geral das conexões de IA")
    public ResponseEntity<EstadoIaResponse> interruptor() {
        return ResponseEntity.ok(estadoAtual());
    }

    @PutMapping("/admin/ia")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ligar ou desligar as conexões de IA", description = "Desligar bloqueia todas na hora, sem apagar")
    public ResponseEntity<EstadoIaResponse> ligar(@Valid @RequestBody LigarIaRequest request) {
        conexaoIaService.definirLigada(request.ligada());
        return ResponseEntity.ok(estadoAtual());
    }

    private EstadoIaResponse estadoAtual() {
        return new EstadoIaResponse(conexaoIaService.ligada(), enderecoDoSite.replaceAll("/+$", "") + "/mcp");
    }
}
