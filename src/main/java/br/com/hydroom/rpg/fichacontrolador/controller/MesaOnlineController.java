package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.AgoraNaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.ChamarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.DanoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.DesfazerDanoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.EntrarNaMesaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.DanoResponse;
import br.com.hydroom.rpg.fichacontrolador.service.mesa.DanoDaMesaService;
import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.QueroRolarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.ChamadaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.PedidoResponse;
import br.com.hydroom.rpg.fichacontrolador.service.mesa.PedidoDaMesaService;
import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.RolagemLivreRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.EstadoDaMesaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.MesaDoJogadorResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.MesaDoMestreResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.AnularJogadaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.JogarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.MostrarJogadaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.JogadaDoJogadorResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.JogadaDoMestreResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.JogadaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.JogadaSoTotalResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.JogadasResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.MesaAnteriorResponse;
import br.com.hydroom.rpg.fichacontrolador.service.mesa.JogadaDaMesaService;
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

import java.util.List;

/** A mesa online: para jogar à distância. */
@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Mesa online", description = "Abrir, encerrar, quem está na mesa e as jogadas")
@RequestMapping("/api/v1/jogos/{jogoId}/mesa")
// Por trás da interface, a imagem nativa não descobre os records sozinha
@RegisterReflectionForBinding({MesaDoJogadorResponse.class, MesaDoJogadorResponse.Pessoa.class,
        MesaDoMestreResponse.class, MesaDoMestreResponse.Pessoa.class, JogadaDoJogadorResponse.class,
        JogadaDoMestreResponse.class, JogadaSoTotalResponse.class, JogadasResponse.class,
        MesaAnteriorResponse.class, ChamadaResponse.class, PedidoResponse.class, PedidoResponse.Resposta.class,
        DanoResponse.class})
public class MesaOnlineController {

    private final MesaOnlineService mesaOnlineService;
    private final MesaLeitura mesaLeitura;
    private final JogadaDaMesaService jogadaService;
    private final PedidoDaMesaService pedidoService;
    private final DanoDaMesaService danoService;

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

    @GetMapping("/anteriores")
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Mesas que já acabaram")
    public ResponseEntity<List<MesaAnteriorResponse>> anteriores(@PathVariable Long jogoId) {
        return ResponseEntity.ok(mesaLeitura.anteriores(jogoId));
    }

    @GetMapping("/jogadas")
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Jogadas", description = "Sem mesa, a mais recente. Cada um recebe só o que pode ver.")
    public ResponseEntity<JogadasResponse> jogadas(@PathVariable Long jogoId,
                                                   @RequestParam(required = false) String mesa,
                                                   @RequestParam(required = false) String antesDe) {
        return ResponseEntity.ok(mesaLeitura.jogadas(jogoId, mesa, antesDe));
    }

    @PostMapping("/jogadas")
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Rolar", description = "A mesma chave devolve a mesma jogada.")
    public ResponseEntity<JogadaResponse> jogar(
            @PathVariable Long jogoId, @Valid @RequestBody JogarRequest request) {
        return ResponseEntity.ok(mesaLeitura.jogada(jogoId, jogadaService.jogar(jogoId, request)));
    }

    @PostMapping("/jogadas/{id}/mostrar")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Mostrar uma jogada (Mestre)")
    public ResponseEntity<JogadaResponse> mostrar(@PathVariable Long jogoId, @PathVariable String id,
                                                  @Valid @RequestBody MostrarJogadaRequest request) {
        return ResponseEntity.ok(
                mesaLeitura.jogada(jogoId, jogadaService.mostrar(jogoId, id, request.visibilidade())));
    }

    @PostMapping("/jogadas/{id}/anular")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Anular uma jogada (Mestre)")
    public ResponseEntity<JogadaResponse> anular(@PathVariable Long jogoId, @PathVariable String id,
                                                 @Valid @RequestBody AnularJogadaRequest request) {
        return ResponseEntity.ok(mesaLeitura.jogada(jogoId, jogadaService.anular(jogoId, id, request.motivo())));
    }

    @PostMapping("/pedidos")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Chamar jogadores (Mestre)", description = "A mesma chave não chama de novo.")
    public ResponseEntity<EstadoDaMesaResponse> chamar(
            @PathVariable Long jogoId, @Valid @RequestBody ChamarRequest request) {
        pedidoService.chamar(jogoId, request);
        return estado(jogoId);
    }

    @PostMapping("/pedidos/{id}/cancelar")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Cancelar uma chamada (Mestre)")
    public ResponseEntity<EstadoDaMesaResponse> cancelar(@PathVariable Long jogoId, @PathVariable String id) {
        pedidoService.cancelar(jogoId, id);
        return estado(jogoId);
    }

    @PostMapping("/pedidos/{id}/agora-nao")
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Responder que agora não")
    public ResponseEntity<Void> agoraNao(@PathVariable Long jogoId, @PathVariable String id,
                                         @Valid @RequestBody AgoraNaoRequest request) {
        pedidoService.agoraNao(jogoId, id, request.fichaId());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/quero-rolar")
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Avisar o Mestre que quer rolar")
    public ResponseEntity<Void> queroRolar(
            @PathVariable Long jogoId, @Valid @RequestBody QueroRolarRequest request) {
        pedidoService.queroRolar(jogoId, request.quer());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/danos")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Dar dano (Mestre)", description = "A mesma ação não tira de novo.")
    public ResponseEntity<DanoResponse> dano(@PathVariable Long jogoId, @Valid @RequestBody DanoRequest request) {
        return ResponseEntity.ok(danoService.aplicar(jogoId, request));
    }

    @PostMapping("/danos/{id}/desfazer")
    @PreAuthorize("@authz.isMestreNoJogo(#jogoId)")
    @Operation(summary = "Desfazer um dano (Mestre)")
    public ResponseEntity<DanoResponse> desfazer(@PathVariable Long jogoId, @PathVariable String id,
                                                 @Valid @RequestBody DesfazerDanoRequest request) {
        return ResponseEntity.ok(danoService.desfazer(jogoId, id, request.acaoId()));
    }
}
