package br.com.hydroom.rpg.fichacontrolador.controller.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.VisibilidadeDeVantagens;
import br.com.hydroom.rpg.fichacontrolador.service.VisibilidadeDeVantagens.Visao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ValorBonusRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateRacaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaPontosConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaVantagemPreDefinidaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateRacaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.RacaPontosConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.RacaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.RacaVantagemPreDefinidaResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.RacaMapper;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.RacaPontosConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.RacaVantagemPreDefinidaMapper;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.RacaPontosConfig;
import br.com.hydroom.rpg.fichacontrolador.model.RacaVantagemPreDefinida;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RacaConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RacaPontosConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RacaVantagemPreDefinidaService;
import br.com.hydroom.rpg.fichacontrolador.service.ReordenacaoService;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ReordenarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaBonusAtributoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.RacaBonusAtributoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaClassePermitidaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.RacaClassePermitidaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaAparenciaRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/configuracoes/racas")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Configurações - Raças", description = "Gerenciamento de raças do jogo")
public class RacaController {

    private final RacaConfiguracaoService configuracaoService;
    private final JogoService jogoService;
    private final ReordenacaoService reordenacaoService;
    private final VisibilidadeDeVantagens visibilidade;
    private final RacaMapper mapper;
    private final RacaPontosConfigService racaPontosConfigService;
    private final RacaVantagemPreDefinidaService racaVantagemPreDefinidaService;
    private final RacaPontosConfigMapper racaPontosConfigMapper;
    private final RacaVantagemPreDefinidaMapper racaVantagemPreDefinidaMapper;

    @PutMapping("/reordenar")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Reordenar raças (Apenas MESTRE)", description = "Atualiza a ordem de exibição de múltiplos itens em batch")
    public ResponseEntity<Void> reordenar(
            @RequestParam Long jogoId,
            @Valid @RequestBody ReordenarRequest request) {
        reordenacaoService.reordenarRacas(jogoId, request.itens());
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('JOGO', #jogoId)")
    @Operation(summary = "Listar raças de um jogo")
    public ResponseEntity<List<RacaResponse>> listar(@RequestParam Long jogoId) {
        return ResponseEntity.ok(configuracaoService.listar(jogoId).stream().map(mapper::toResponse).toList());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('RACA', #id)")
    @Operation(summary = "Buscar raça por ID")
    public ResponseEntity<RacaResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(mapper.toResponse(configuracaoService.buscarPorId(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #request.jogoId())")
    @Operation(summary = "Criar raça (Apenas MESTRE)")
    public ResponseEntity<RacaResponse> criar(@Valid @RequestBody CreateRacaRequest request) {
        Raca raca = mapper.toEntity(request);
        raca.setJogo(jogoService.buscarJogo(request.jogoId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(configuracaoService.criar(raca)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Atualizar raça (Apenas MESTRE)")
    public ResponseEntity<RacaResponse> atualizar(@PathVariable Long id, @Valid @RequestBody UpdateRacaRequest request) {
        Raca raca = configuracaoService.buscarPorId(id);
        mapper.updateEntity(request, raca);
        return ResponseEntity.ok(mapper.toResponse(configuracaoService.atualizar(id, raca)));
    }

    @PutMapping("/{id}/aparencia")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Substituir faixas e cores da raça (Apenas MESTRE)")
    public ResponseEntity<RacaResponse> atualizarAparencia(@PathVariable Long id,
                                                           @Valid @RequestBody RacaAparenciaRequest request) {
        return ResponseEntity.ok(mapper.toResponse(configuracaoService.atualizarAparencia(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Deletar raça (Apenas MESTRE)")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        configuracaoService.deletar(id);
        return ResponseEntity.noContent().build();
    }

    // ===== SUB-RECURSO: PONTOS POR NÍVEL =====

    @GetMapping("/{id}/pontos-config")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('RACA', #id)")
    @Operation(summary = "Listar configurações de pontos por nível de uma raça")
    public ResponseEntity<List<RacaPontosConfigResponse>> listarPontosConfig(@PathVariable Long id) {
        List<RacaPontosConfig> pontos = racaPontosConfigService.listarPorRaca(id);
        return ResponseEntity.ok(racaPontosConfigMapper.toResponseList(pontos));
    }

    @PostMapping("/{id}/pontos-config")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Criar configuração de pontos para um nível da raça (Apenas MESTRE)")
    public ResponseEntity<RacaPontosConfigResponse> criarPontosConfig(
            @PathVariable Long id,
            @Valid @RequestBody RacaPontosConfigRequest request) {
        RacaPontosConfig entity = racaPontosConfigMapper.toEntity(request);
        RacaPontosConfig salvo = racaPontosConfigService.criar(id, entity);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(racaPontosConfigMapper.toResponse(salvo));
    }

    @PutMapping("/{id}/pontos-config/{pontosConfigId}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Atualizar configuração de pontos de uma raça (Apenas MESTRE)")
    public ResponseEntity<RacaPontosConfigResponse> atualizarPontosConfig(
            @PathVariable Long id,
            @PathVariable Long pontosConfigId,
            @Valid @RequestBody RacaPontosConfigRequest request) {
        RacaPontosConfig entity = racaPontosConfigMapper.toEntity(request);
        RacaPontosConfig atualizado = racaPontosConfigService.atualizar(id, pontosConfigId, entity);
        return ResponseEntity.ok(racaPontosConfigMapper.toResponse(atualizado));
    }

    @DeleteMapping("/{id}/pontos-config/{pontosConfigId}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Deletar configuração de pontos de uma raça (Apenas MESTRE)")
    public ResponseEntity<Void> deletarPontosConfig(
            @PathVariable Long id,
            @PathVariable Long pontosConfigId) {
        racaPontosConfigService.deletar(id, pontosConfigId);
        return ResponseEntity.noContent().build();
    }

    // ===== SUB-RECURSO: VANTAGENS PRÉ-DEFINIDAS =====

    @GetMapping("/{id}/vantagens-predefinidas")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('RACA', #id)")
    @Operation(summary = "Listar vantagens pré-definidas de uma raça")
    public ResponseEntity<List<RacaVantagemPreDefinidaResponse>> listarVantagensPreDefinidas(
            @PathVariable Long id) {
        List<RacaVantagemPreDefinida> vantagens = racaVantagemPreDefinidaService.listarPorRaca(id);
        Visao visao = visibilidade.noJogo(configuracaoService.buscarPorId(id).getJogo().getId());
        return ResponseEntity.ok(racaVantagemPreDefinidaMapper.toResponseList(vantagens).stream()
                .filter(v -> visao.ve(v.vantagemConfigId())).toList());
    }

    @PostMapping("/{id}/vantagens-predefinidas")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Adicionar vantagem pré-definida a uma raça (Apenas MESTRE)")
    public ResponseEntity<RacaVantagemPreDefinidaResponse> criarVantagemPreDefinida(
            @PathVariable Long id,
            @Valid @RequestBody RacaVantagemPreDefinidaRequest request) {
        RacaVantagemPreDefinida salvo = racaVantagemPreDefinidaService.criar(id, request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(racaVantagemPreDefinidaMapper.toResponse(salvo));
    }

    @DeleteMapping("/{id}/vantagens-predefinidas/{predefinidaId}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Remover vantagem pré-definida de uma raça (Apenas MESTRE)")
    public ResponseEntity<Void> deletarVantagemPreDefinida(
            @PathVariable Long id,
            @PathVariable Long predefinidaId) {
        racaVantagemPreDefinidaService.deletar(id, predefinidaId);
        return ResponseEntity.noContent().build();
    }

    // ===== ENDPOINTS DE BÔNUS DE ATRIBUTO =====

    @GetMapping("/{id}/bonus-atributos")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('RACA', #id)")
    @Operation(summary = "Listar bônus de atributo de uma raça")
    public ResponseEntity<List<RacaBonusAtributoResponse>> listarBonusAtributo(@PathVariable Long id) {
        return ResponseEntity.ok(
            configuracaoService.listarBonusAtributo(id).stream().map(mapper::toBonusAtributoResponse).toList()
        );
    }

    @PostMapping("/{id}/bonus-atributos")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Adicionar bônus de atributo a uma raça (Apenas MESTRE)")
    public ResponseEntity<RacaBonusAtributoResponse> adicionarBonusAtributo(
            @PathVariable Long id,
            @Valid @RequestBody RacaBonusAtributoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            mapper.toBonusAtributoResponse(
                configuracaoService.adicionarBonusAtributo(id, request.atributoId(), request.bonus())
            )
        );
    }

    @PutMapping("/{id}/bonus-atributos/{bonusAtributoId}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Mudar o bônus de atributo de uma raça (Apenas MESTRE)")
    public ResponseEntity<RacaBonusAtributoResponse> mudarBonusAtributo(
            @PathVariable Long id, @PathVariable Long bonusAtributoId,
            @Valid @RequestBody ValorBonusRequest request) {
        return ResponseEntity.ok(mapper.toBonusAtributoResponse(
            configuracaoService.mudarBonusAtributo(id, bonusAtributoId, request.bonus())));
    }

    @DeleteMapping("/{id}/bonus-atributos/{bonusAtributoId}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Remover bônus de atributo de uma raça (Apenas MESTRE)")
    public ResponseEntity<Void> removerBonusAtributo(@PathVariable Long id, @PathVariable Long bonusAtributoId) {
        configuracaoService.removerBonusAtributo(id, bonusAtributoId);
        return ResponseEntity.noContent().build();
    }

    // ===== ENDPOINTS DE CLASSES PERMITIDAS =====

    @GetMapping("/{id}/classes-permitidas")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('RACA', #id)")
    @Operation(summary = "Listar classes permitidas para uma raça")
    public ResponseEntity<List<RacaClassePermitidaResponse>> listarClassesPermitidas(@PathVariable Long id) {
        return ResponseEntity.ok(
            configuracaoService.listarClassesPermitidas(id).stream().map(mapper::toClassePermitidaResponse).toList()
        );
    }

    @PostMapping("/{id}/classes-permitidas")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Permitir classe para uma raça (Apenas MESTRE)")
    public ResponseEntity<RacaClassePermitidaResponse> permitirClasse(
            @PathVariable Long id,
            @Valid @RequestBody RacaClassePermitidaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            mapper.toClassePermitidaResponse(
                configuracaoService.permitirClasse(id, request.classeId())
            )
        );
    }

    @DeleteMapping("/{id}/classes-permitidas/{classePermitidaId}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('RACA', #id)")
    @Operation(summary = "Remover classe permitida de uma raça (Apenas MESTRE)")
    public ResponseEntity<Void> removerClassePermitida(@PathVariable Long id, @PathVariable Long classePermitidaId) {
        configuracaoService.removerClassePermitida(id, classePermitidaId);
        return ResponseEntity.noContent().build();
    }
}
