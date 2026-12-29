package br.com.hydroom.rpg.fichacontrolador.controller.configuracao;

import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.mapper.PecasDoKit;
import br.com.hydroom.rpg.fichacontrolador.service.VisibilidadeDeItens;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.KitConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.KitConfigUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.KitConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.KitConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.model.KitConfig;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.KitConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.List;

@RestController
@RequestMapping("/api/v1/configuracoes/kits")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Configurações - Kits", description = "Kits de aventureiro do jogo")
public class KitConfigController {

    private final KitConfigService service;
    private final JogoService jogoService;
    private final KitConfigMapper mapper;
    private final VisibilidadeDeItens visibilidadeDeItens;

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('JOGO', #jogoId)")
    @Operation(summary = "Listar os kits de um jogo")
    public ResponseEntity<List<KitConfigResponse>> listar(@RequestParam Long jogoId) {
        Set<Long> escondidos = visibilidadeDeItens.escondidos(jogoId);
        return ResponseEntity.ok(service.listar(jogoId).stream()
                .filter(kit -> !temPecaEm(kit, escondidos))
                .map(mapper::toResponse).toList());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('KIT', #id)")
    @Operation(summary = "Buscar kit por ID")
    public ResponseEntity<KitConfigResponse> buscar(@PathVariable Long id) {
        KitConfig kit = service.buscarPorId(id);
        if (temPecaEm(kit, visibilidadeDeItens.escondidos(kit.getJogo().getId()))) {
            throw new ResourceNotFoundException("KitConfig", id);
        }
        return ResponseEntity.ok(mapper.toResponse(kit));
    }

    @PostMapping
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #request.jogoId())")
    @Operation(summary = "Criar kit (Apenas MESTRE)")
    public ResponseEntity<KitConfigResponse> criar(@Valid @RequestBody KitConfigRequest request) {
        KitConfig kit = KitConfig.builder()
                .jogo(jogoService.buscarJogo(request.jogoId()))
                .nome(request.nome())
                .descricao(request.descricao())
                .icone(request.icone())
                .ordemExibicao(request.ordemExibicao() == null ? 0 : request.ordemExibicao())
                .pecas(mapper.pecas(request.pecas()))
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(service.criar(kit)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('KIT', #id)")
    @Operation(summary = "Atualizar kit (Apenas MESTRE)")
    public ResponseEntity<KitConfigResponse> atualizar(@PathVariable Long id,
                                                       @Valid @RequestBody KitConfigUpdateRequest request) {
        KitConfig dados = KitConfig.builder()
                .jogo(service.buscarPorId(id).getJogo())
                .nome(request.nome())
                .descricao(request.descricao())
                .icone(request.icone())
                .ordemExibicao(request.ordemExibicao() == null ? 0 : request.ordemExibicao())
                .pecas(mapper.pecas(request.pecas()))
                .build();
        return ResponseEntity.ok(mapper.toResponse(service.atualizar(id, dados)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('KIT', #id)")
    @Operation(summary = "Excluir kit (Apenas MESTRE)")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }

    private static boolean temPecaEm(KitConfig kit, Set<Long> escondidos) {
        return !escondidos.isEmpty() && PecasDoKit.comItem(kit).stream()
                .anyMatch(peca -> escondidos.contains(peca.getItemConfig().getId()));
    }
}
