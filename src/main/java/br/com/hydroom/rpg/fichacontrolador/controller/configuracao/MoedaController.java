package br.com.hydroom.rpg.fichacontrolador.controller.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.MoedaConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.MoedaConfigUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ReordenarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.MoedaConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.MoedaConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.model.MoedaConfig;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.ReordenacaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.MoedaConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/configuracoes/moedas")
@RequiredArgsConstructor
@Tag(name = "Configurações - Moedas", description = "Moedas do jogo, da menor para a maior")
public class MoedaController {

    private final MoedaConfigService moedaService;
    private final ReordenacaoService reordenacaoService;
    private final JogoService jogoService;
    private final MoedaConfigMapper mapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('JOGO', #jogoId)")
    @Operation(summary = "Listar moedas de um jogo")
    public ResponseEntity<List<MoedaConfigResponse>> listar(@RequestParam Long jogoId) {
        return ResponseEntity.ok(moedaService.listar(jogoId).stream().map(mapper::toResponse).toList());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('MOEDA', #id)")
    @Operation(summary = "Buscar moeda por ID")
    public ResponseEntity<MoedaConfigResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(mapper.toResponse(moedaService.buscarPorId(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #request.jogoId())")
    @Operation(summary = "Criar moeda (Apenas MESTRE)")
    public ResponseEntity<MoedaConfigResponse> criar(@Valid @RequestBody MoedaConfigRequest request) {
        MoedaConfig moeda = mapper.toEntity(request);
        moeda.setJogo(jogoService.buscarJogo(request.jogoId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(moedaService.criar(moeda)));
    }

    @PostMapping("/padrao")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Criar as moedas padrão num jogo sem moedas (Apenas MESTRE)")
    public ResponseEntity<List<MoedaConfigResponse>> criarPadrao(@RequestParam Long jogoId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                moedaService.criarPadrao(jogoService.buscarJogo(jogoId)).stream().map(mapper::toResponse).toList());
    }

    @PutMapping("/reordenar")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Reordenar moedas, da menor para a maior (Apenas MESTRE)")
    public ResponseEntity<Void> reordenar(@RequestParam Long jogoId, @Valid @RequestBody ReordenarRequest request) {
        reordenacaoService.reordenarMoedas(jogoId, request.itens());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('MOEDA', #id)")
    @Operation(summary = "Atualizar moeda (Apenas MESTRE)")
    public ResponseEntity<MoedaConfigResponse> atualizar(@PathVariable Long id,
                                                         @Valid @RequestBody MoedaConfigUpdateRequest request) {
        MoedaConfig moeda = moedaService.buscarPorId(id);
        mapper.updateEntity(request, moeda);
        if (request.relacao() != null) {
            moeda.setRelacao(request.relacao().orElse(null));
        }
        return ResponseEntity.ok(mapper.toResponse(moedaService.atualizar(id, moeda)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('MOEDA', #id)")
    @Operation(summary = "Excluir moeda (Apenas MESTRE)")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        moedaService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}
