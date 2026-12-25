package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ia.AplicarPropostaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ia.PropostaIaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ia.PropostaIaResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.PropostaIaMapper;
import br.com.hydroom.rpg.fichacontrolador.model.ia.PropostaIa;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.ia.PropostaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * O Mestre confere, aplica, recusa e desfaz o que a IA propôs. Criar proposta não tem rota: quem cria é a
 * ferramenta da IA, que nunca aplica.
 *
 * <p>Nas rotas pelo id, o {@link PropostaService} confere o Mestre pelo jogo da própria proposta e
 * responde 404 a quem está fora.</p>
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Propostas da IA", description = "Mudanças de cadastro propostas por uma IA")
public class PropostaIaController {

    private final PropostaService propostaService;
    private final PropostaIaMapper mapper;
    private final Eventos eventos;

    @GetMapping("/jogos/{jogoId}/ia/propostas")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Histórico de propostas do jogo, da mais nova para a mais antiga")
    public ResponseEntity<Page<PropostaIaResumoResponse>> listar(
            @PathVariable Long jogoId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long ultima = propostaService.ultimaAplicada(jogoId);
        return ResponseEntity.ok(propostaService.listar(jogoId, page, size).map(p -> mapper.toResumo(p, ultima)));
    }

    @GetMapping("/ia/propostas/{id}")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Proposta com o antes, o depois e o que será excluído")
    public ResponseEntity<PropostaIaResponse> buscar(@PathVariable Long id, Authentication autenticacao) {
        return ResponseEntity.ok(resposta(propostaService.buscar(id), autenticacao));
    }

    @PostMapping("/ia/propostas/{id}/aplicar")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Aplicar a proposta", description = "Com exclusão, exige confirmaExclusoes")
    public ResponseEntity<PropostaIaResponse> aplicar(@PathVariable Long id,
                                                      @RequestBody(required = false) AplicarPropostaRequest request,
                                                      Authentication autenticacao) {
        boolean confirma = request != null && Boolean.TRUE.equals(request.confirmaExclusoes());
        return ResponseEntity.ok(resposta(propostaService.aplicar(id, confirma), autenticacao));
    }

    @PostMapping("/ia/propostas/{id}/recusar")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Recusar a proposta")
    public ResponseEntity<PropostaIaResponse> recusar(@PathVariable Long id, Authentication autenticacao) {
        return ResponseEntity.ok(resposta(propostaService.recusar(id), autenticacao));
    }

    @PostMapping("/jogos/{jogoId}/ia/propostas/desfazer")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Criar a proposta que desfaz a última aplicada", description = "Só vale depois de aplicada")
    public ResponseEntity<PropostaIaResponse> desfazer(@PathVariable Long jogoId, Authentication autenticacao) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(resposta(propostaService.proporDesfazer(jogoId), autenticacao));
    }

    private PropostaIaResponse resposta(PropostaIa proposta, Authentication autenticacao) {
        return mapper.toResponse(proposta,
                eventos.pessoasConectadas(proposta.getJogo().getId(), autenticacao.getName()));
    }
}
