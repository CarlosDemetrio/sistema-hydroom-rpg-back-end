package br.com.hydroom.rpg.fichacontrolador.controller.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.VisibilidadeDeItens;
import br.com.hydroom.rpg.fichacontrolador.service.VisibilidadeDeVantagens;
import br.com.hydroom.rpg.fichacontrolador.service.VisibilidadeDeVantagens.Visao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRequisito;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemConfigUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemEfeitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemRequisitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ItemConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ItemConfigResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ItemEfeitoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ItemRequisitoResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.ItemConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.ItemEfeitoMapper;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.ItemRequisitoMapper;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ItemConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ItemEfeitoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ItemRequisitoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller REST para gerenciamento de configurações de itens.
 *
 * <p>Base path: /api/v1/configuracoes/itens</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/configuracoes/itens")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Configurações - Itens", description = "Gerenciamento do catálogo de itens do jogo")
public class ItemConfigController {

    private final ItemConfigService itemConfigService;
    private final ItemEfeitoService efeitoService;
    private final ItemRequisitoService requisitoService;
    private final JogoService jogoService;
    private final ItemConfigMapper mapper;
    private final ItemEfeitoMapper efeitoMapper;
    private final ItemRequisitoMapper requisitoMapper;
    private final VisibilidadeDeVantagens visibilidade;
    private final VisibilidadeDeItens visibilidadeDeItens;

    // ===== ItemConfig CRUD =====

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('JOGO', #jogoId)")
    @Operation(summary = "Listar itens de um jogo com filtros opcionais")
    public ResponseEntity<Page<ItemConfigResumoResponse>> listar(
            @RequestParam Long jogoId,
            @RequestParam(required = false) String nomeQuery,
            @RequestParam(required = false) Long raridadeId,
            @RequestParam(required = false) CategoriaItem categoriaItem,
            Pageable pageable) {
        log.info("Listando itens do jogo: {} com filtros", jogoId);
        Page<ItemConfig> page = itemConfigService.listarComFiltros(jogoId, nomeQuery, raridadeId, categoriaItem,
                visibilidadeDeItens.escondidos(jogoId), pageable);
        Page<ItemConfigResumoResponse> response = page.map(mapper::toResumoResponse);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('ITEM', #id)")
    @Operation(summary = "Buscar item por ID (inclui efeitos e requisitos)")
    public ResponseEntity<ItemConfigResponse> buscar(@PathVariable Long id) {
        log.info("Buscando item ID: {}", id);
        visibilidadeDeItens.exigirVisivel(id);
        ItemConfig item = itemConfigService.buscarPorId(id);
        ItemConfigResponse r = mapper.toResponse(item);
        return ResponseEntity.ok(new ItemConfigResponse(r.id(), r.jogoId(), r.nome(), r.raridadeId(),
                r.raridadeNome(), r.raridadeCor(), r.tipoId(), r.tipoNome(), r.categoria(), r.peso(), r.valor(),
                r.duracaoPadrao(), r.nivelMinimo(), r.propriedades(), r.descricao(), r.ordemExibicao(),
                efeitosVisiveis(r.jogoId(), r.efeitos()),
                requisitosVisiveis(r.jogoId(), r.requisitos()), r.dataCriacao(), r.dataUltimaAtualizacao(),
                r.imagem(), r.tags(), r.icone(), r.soOMestreEntrega()));
    }

    @PostMapping
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #request.jogoId())")
    @Operation(summary = "Criar novo item (Apenas MESTRE)")
    public ResponseEntity<ItemConfigResponse> criar(@Valid @RequestBody ItemConfigRequest request) {
        log.info("Criando item para jogo ID: {} - Nome: {}", request.jogoId(), request.nome());

        ItemConfig item = mapper.toEntity(request);
        item.setJogo(jogoService.buscarJogo(request.jogoId()));
        item.setRaridade(itemConfigService.buscarRaridade(request.raridadeId(), item.getJogo().getId()));
        item.setTipo(itemConfigService.buscarTipo(request.tipoId(), item.getJogo().getId()));

        ItemConfig criado = itemConfigService.criarCompleto(item, request.efeitos(), request.requisitos());
        log.info("Item criado com sucesso. ID: {}", criado.getId());

        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(criado));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('ITEM', #id)")
    @Operation(summary = "Atualizar item (Apenas MESTRE)")
    public ResponseEntity<ItemConfigResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody ItemConfigUpdateRequest request) {
        log.info("Atualizando item ID: {}", id);

        ItemConfig item = itemConfigService.buscarPorId(id);
        mapper.updateEntity(request, item);

        if (request.raridadeId() != null) {
            item.setRaridade(itemConfigService.buscarRaridade(request.raridadeId(), item.getJogo().getId()));
        }
        if (request.tipoId() != null) {
            item.setTipo(itemConfigService.buscarTipo(request.tipoId(), item.getJogo().getId()));
        }

        ItemConfig atualizado = itemConfigService.atualizar(id, item);
        log.info("Item ID: {} atualizado com sucesso", id);

        return ResponseEntity.ok(mapper.toResponse(atualizado));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('ITEM', #id)")
    @Operation(summary = "Deletar item (soft delete - Apenas MESTRE)")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        log.info("Deletando item ID: {}", id);
        itemConfigService.deletar(id);
        return ResponseEntity.noContent().build();
    }

    // ===== ItemEfeito sub-resource =====

    @GetMapping("/{id}/efeitos")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('ITEM', #id)")
    @Operation(summary = "Listar efeitos de um item")
    public ResponseEntity<List<ItemEfeitoResponse>> listarEfeitos(@PathVariable Long id) {
        visibilidadeDeItens.exigirVisivel(id);
        return ResponseEntity.ok(efeitosVisiveis(itemConfigService.buscarPorId(id).getJogo().getId(),
            efeitoService.listarEfeitos(id).stream().map(efeitoMapper::toResponse).toList()));
    }

    @PostMapping("/{id}/efeitos")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('ITEM', #id)")
    @Operation(summary = "Adicionar efeito a um item (Apenas MESTRE)")
    public ResponseEntity<ItemEfeitoResponse> adicionarEfeito(
            @PathVariable Long id,
            @Valid @RequestBody ItemEfeitoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            efeitoMapper.toResponse(efeitoService.adicionarEfeito(id, request))
        );
    }

    @PutMapping("/{id}/efeitos/{efeitoId}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('ITEM', #id)")
    @Operation(summary = "Atualizar efeito de um item (Apenas MESTRE)")
    public ResponseEntity<ItemEfeitoResponse> atualizarEfeito(
            @PathVariable Long id,
            @PathVariable Long efeitoId,
            @Valid @RequestBody ItemEfeitoRequest request) {
        return ResponseEntity.ok(
            efeitoMapper.toResponse(efeitoService.atualizarEfeito(id, efeitoId, request))
        );
    }

    @DeleteMapping("/{id}/efeitos/{efeitoId}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('ITEM', #id)")
    @Operation(summary = "Remover efeito de um item (Apenas MESTRE)")
    public ResponseEntity<Void> removerEfeito(@PathVariable Long id, @PathVariable Long efeitoId) {
        efeitoService.removerEfeito(id, efeitoId);
        return ResponseEntity.noContent().build();
    }

    // ===== ItemRequisito sub-resource =====

    @GetMapping("/{id}/requisitos")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('ITEM', #id)")
    @Operation(summary = "Listar requisitos de um item")
    public ResponseEntity<List<ItemRequisitoResponse>> listarRequisitos(@PathVariable Long id) {
        visibilidadeDeItens.exigirVisivel(id);
        return ResponseEntity.ok(requisitosVisiveis(itemConfigService.buscarPorId(id).getJogo().getId(),
            requisitoService.listarRequisitos(id).stream().map(requisitoMapper::toResponse).toList()));
    }

    /** O Insólitus que a pessoa não conhece vai sem nome e sem id. */
    private List<ItemEfeitoResponse> efeitosVisiveis(Long jogoId, List<ItemEfeitoResponse> todos) {
        if (todos.stream().allMatch(e -> e.vantagemAlvoId() == null)) {
            return todos;
        }
        Visao visao = visibilidade.noJogo(jogoId);
        return todos.stream()
                .map(e -> e.vantagemAlvoId() == null || visao.ve(e.vantagemAlvoId()) ? e : semAVantagem(e))
                .toList();
    }

    private static ItemEfeitoResponse semAVantagem(ItemEfeitoResponse e) {
        return new ItemEfeitoResponse(e.id(), e.tipoEfeito(), null, null, null, null, null,
                VisibilidadeDeVantagens.SO_O_MESTRE_CONCEDE, null, null, null, null, null, null, null,
                e.vantagemNivel(), null, null, null, null, null, null, null, null);
    }

    /** O requisito cita a vantagem só por texto: ao Jogador, sai o que não nomeia uma que ele vê. */
    private List<ItemRequisitoResponse> requisitosVisiveis(Long jogoId, List<ItemRequisitoResponse> todos) {
        if (todos.stream().noneMatch(q -> q.tipo() == TipoRequisito.VANTAGEM)) {
            return todos;
        }
        Visao visao = visibilidade.noJogo(jogoId);
        return todos.stream()
                .filter(q -> q.tipo() != TipoRequisito.VANTAGEM || visao.veNomeada(q.alvo()))
                .toList();
    }

    @PostMapping("/{id}/requisitos")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('ITEM', #id)")
    @Operation(summary = "Adicionar requisito a um item (Apenas MESTRE)")
    public ResponseEntity<ItemRequisitoResponse> adicionarRequisito(
            @PathVariable Long id,
            @Valid @RequestBody ItemRequisitoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            requisitoMapper.toResponse(requisitoService.adicionarRequisito(id, request))
        );
    }

    @PutMapping("/{id}/requisitos/{reqId}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('ITEM', #id)")
    @Operation(summary = "Atualizar requisito de um item (Apenas MESTRE)")
    public ResponseEntity<ItemRequisitoResponse> atualizarRequisito(
            @PathVariable Long id,
            @PathVariable Long reqId,
            @Valid @RequestBody ItemRequisitoRequest request) {
        return ResponseEntity.ok(
            requisitoMapper.toResponse(requisitoService.atualizarRequisito(id, reqId, request))
        );
    }

    @DeleteMapping("/{id}/requisitos/{reqId}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('ITEM', #id)")
    @Operation(summary = "Remover requisito de um item (Apenas MESTRE)")
    public ResponseEntity<Void> removerRequisito(@PathVariable Long id, @PathVariable Long reqId) {
        requisitoService.removerRequisito(id, reqId);
        return ResponseEntity.noContent().build();
    }
}
