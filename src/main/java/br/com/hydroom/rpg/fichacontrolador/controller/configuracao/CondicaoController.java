package br.com.hydroom.rpg.fichacontrolador.controller.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateCondicaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ReordenarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateCondicaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.CondicaoResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.CondicaoConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.CondicaoConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.ReordenacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Configurações - Condições", description = "Condições temporárias do jogo")
public class CondicaoController {

    private final CondicaoConfiguracaoService condicaoService;
    private final JogoService jogoService;
    private final CondicaoConfigMapper mapper;
    private final ReordenacaoService reordenacaoService;

    @PutMapping("/configuracoes/condicoes/reordenar")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Reordenar condições (apenas o Mestre)")
    public ResponseEntity<Void> reordenar(@RequestParam Long jogoId, @Valid @RequestBody ReordenarRequest request) {
        reordenacaoService.reordenarCondicoes(jogoId, request.itens());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/configuracoes/condicoes")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('JOGO', #jogoId)")
    @Operation(summary = "Listar as condições de um jogo")
    public ResponseEntity<List<CondicaoResponse>> listar(@RequestParam Long jogoId) {
        return ResponseEntity.ok(condicaoService.listar(jogoId).stream().map(mapper::toResponse).toList());
    }

    @GetMapping("/configuracoes/condicoes/{id}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('CONDICAO', #id)")
    @Operation(summary = "Buscar uma condição")
    public ResponseEntity<CondicaoResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(mapper.toResponse(condicaoService.buscarPorId(id)));
    }

    @PostMapping("/configuracoes/condicoes")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #request.jogoId())")
    @Operation(summary = "Criar uma condição (apenas o Mestre)")
    public ResponseEntity<CondicaoResponse> criar(@Valid @RequestBody CreateCondicaoRequest request) {
        CondicaoConfig condicao = mapper.toEntity(request);
        condicao.setJogo(jogoService.buscarJogo(request.jogoId()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapper.toResponse(condicaoService.criar(condicao)));
    }

    @PutMapping("/configuracoes/condicoes/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('CONDICAO', #id)")
    @Operation(summary = "Atualizar uma condição (apenas o Mestre)",
            description = "Campos não enviados ficam como estão; a lista de efeitos é trocada inteira")
    public ResponseEntity<CondicaoResponse> atualizar(@PathVariable Long id,
                                                      @Valid @RequestBody UpdateCondicaoRequest request) {
        CondicaoConfig condicao = condicaoService.buscarPorId(id);
        mapper.updateEntity(request, condicao);
        return ResponseEntity.ok(mapper.toResponse(condicaoService.atualizar(id, condicao)));
    }

    @DeleteMapping("/configuracoes/condicoes/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('CONDICAO', #id)")
    @Operation(summary = "Excluir uma condição (apenas o Mestre)")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        condicaoService.deletar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/jogos/{jogoId}/configuracoes/condicoes/padrao")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Criar as condições padrão que faltam (apenas o Mestre)")
    public ResponseEntity<List<CondicaoResponse>> criarPadrao(@PathVariable Long jogoId) {
        return ResponseEntity.ok(condicaoService.criarPadrao(jogoService.buscarJogo(jogoId)).stream()
                .map(mapper::toResponse).toList());
    }
}
