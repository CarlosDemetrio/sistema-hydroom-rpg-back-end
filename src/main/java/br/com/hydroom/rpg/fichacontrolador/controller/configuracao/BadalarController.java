package br.com.hydroom.rpg.fichacontrolador.controller.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateBadalarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateBadalarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.BadalarResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.BadalarConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.model.BadalarConfig;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.BadalarConfigService;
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
@SecurityRequirement(name = "cookieAuth")
@Tag(name = "Configurações - Badalares", description = "Fundamentos com que o Mestre monta habilidades")
public class BadalarController {

    private final BadalarConfigService service;
    private final JogoService jogoService;
    private final BadalarConfigMapper mapper;

    @GetMapping("/configuracoes/badalares")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Listar os Badalares de um jogo (apenas o Mestre)")
    public ResponseEntity<List<BadalarResponse>> listar(@RequestParam Long jogoId) {
        return ResponseEntity.ok(service.listar(jogoId).stream().map(mapper::toResponse).toList());
    }

    @GetMapping("/configuracoes/badalares/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('BADALAR', #id)")
    @Operation(summary = "Buscar um Badalar (apenas o Mestre)")
    public ResponseEntity<BadalarResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(mapper.toResponse(service.buscarPorId(id)));
    }

    @PostMapping("/configuracoes/badalares")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #request.jogoId())")
    @Operation(summary = "Criar um Badalar (apenas o Mestre)")
    public ResponseEntity<BadalarResponse> criar(@Valid @RequestBody CreateBadalarRequest request) {
        BadalarConfig badalar = mapper.toEntity(request);
        badalar.setJogo(jogoService.buscarJogo(request.jogoId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(service.criar(badalar)));
    }

    @PutMapping("/configuracoes/badalares/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('BADALAR', #id)")
    @Operation(summary = "Atualizar um Badalar (apenas o Mestre)")
    public ResponseEntity<BadalarResponse> atualizar(@PathVariable Long id,
                                                     @Valid @RequestBody UpdateBadalarRequest request) {
        BadalarConfig badalar = service.buscarPorId(id);
        mapper.updateEntity(request, badalar);
        return ResponseEntity.ok(mapper.toResponse(service.atualizar(id, badalar)));
    }

    @DeleteMapping("/configuracoes/badalares/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('BADALAR', #id)")
    @Operation(summary = "Excluir um Badalar (apenas o Mestre); habilidade pronta não muda")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/jogos/{jogoId}/configuracoes/badalares/padrao")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Trazer os Badalares de fábrica que faltam (apenas o Mestre)")
    public ResponseEntity<List<BadalarResponse>> criarPadrao(@PathVariable Long jogoId) {
        return ResponseEntity.ok(service.criarPadrao(jogoService.buscarJogo(jogoId)).stream()
                .map(mapper::toResponse).toList());
    }
}
