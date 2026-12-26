package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ia.EscolherJogoDaIaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ia.PedidoDeAutorizacaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ia.PedidoDeAutorizacaoResponse.JogoParaConectar;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConsentimentoIaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Set;

/** A tela de autorização de uma IA. Quem emite o código é o servidor de autorização, em /oauth2/authorize. */
@RestController
@RequestMapping("/api/v1/ia/autorizacoes")
@RequiredArgsConstructor
@Tag(name = "Conexões de IA")
public class AutorizacaoIaController {

    private static final Set<String> NESTE_COMPUTADOR = Set.of("localhost", "127.0.0.1", "[::1]");

    private final ConsentimentoIaService consentimento;

    /** Aberta ao jogador: ele vê que não tem jogo para conectar. */
    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Quem está pedindo, para onde volta e quais jogos podem ser conectados")
    public ResponseEntity<PedidoDeAutorizacaoResponse> consultar(@RequestParam("client_id") String clienteId,
                                                                 @RequestParam String state) {
        var pedido = consentimento.consultar(clienteId, state);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new PedidoDeAutorizacaoResponse(
                pedido.nome(), pedido.retorno(), NESTE_COMPUTADOR.contains(URI.create(pedido.retorno()).getHost()),
                pedido.escopos().stream().sorted().toList(),
                pedido.jogos().stream().map(jogo -> new JogoParaConectar(jogo.getId(), jogo.getNome())).toList()));
    }

    @PostMapping
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Guardar o jogo e o nível escolhidos", description = "Vale só para este pedido e nesta sessão. "
            + "Depois, a tela envia o formulário para /oauth2/authorize")
    public ResponseEntity<Void> escolher(@Valid @RequestBody EscolherJogoDaIaRequest request) {
        consentimento.escolher(request.state(), request.jogoId(), request.nivel());
        return ResponseEntity.noContent().build();
    }
}
