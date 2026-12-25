package br.com.hydroom.rpg.fichacontrolador.controller.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateAptidaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateAptidaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.AptidaoResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.AptidaoConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.AptidaoRequisitoMapper;
import br.com.hydroom.rpg.fichacontrolador.service.VisibilidadeDeVantagens;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.AptidaoRequisitoService;
import br.com.hydroom.rpg.fichacontrolador.model.AptidaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.TipoAptidao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ReordenarRequest;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.AptidaoConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.ReordenacaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.TipoAptidaoConfiguracaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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
import java.util.function.Predicate;

/**
 * Controller REST para gerenciamento de Aptidões.
 *
 * @author Carlos Demétrio
 * @since 1.0
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/configuracoes/aptidoes")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(
    name = "Configurações - Aptidões",
    description = "API para gerenciamento de aptidões do jogo (Acrobacia, Guarda, Rastreamento, etc). " +
                  "Apenas MESTRE pode criar/editar/deletar. JOGADOR pode apenas visualizar."
)
public class AptidaoController {

    private final AptidaoConfiguracaoService configuracaoService;
    private final TipoAptidaoConfiguracaoService tipoAptidaoService;
    private final JogoService jogoService;
    private final AptidaoConfigMapper mapper;
    private final ReordenacaoService reordenacaoService;
    private final AptidaoRequisitoService requisitoService;
    private final AptidaoRequisitoMapper requisitoMapper;
    private final VisibilidadeDeVantagens visibilidade;

    private AptidaoResponse resposta(AptidaoConfig aptidao) {
        return mapper.toResponse(aptidao, requisitoMapper.toResponse(
                requisitoService.daAptidao(aptidao.getId()), segredo(aptidao.getJogo().getId())));
    }

    /** A visão da pessoa só é lida se alguma condição for de vantagem. */
    private Predicate<Long> segredo(Long jogoId) {
        var visao = visibilidade.adiada(jogoId);
        return id -> !visao.get().ve(id);
    }

    @PutMapping("/reordenar")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Reordenar aptidões (Apenas MESTRE)", description = "Atualiza a ordem de exibição de múltiplos itens em batch")
    public ResponseEntity<Void> reordenar(
            @RequestParam Long jogoId,
            @Valid @RequestBody ReordenarRequest request) {
        reordenacaoService.reordenarAptidoes(jogoId, request.itens());
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('JOGO', #jogoId)")
    @Operation(
        summary = "Listar aptidões de um jogo",
        description = "Retorna todas as aptidões ativas do jogo. Use tipoAptidaoId para filtrar por tipo."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista de aptidões retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado"),
        @ApiResponse(responseCode = "404", description = "Jogo ou TipoAptidao não encontrado")
    })
    public ResponseEntity<List<AptidaoResponse>> listar(
            @Parameter(description = "ID do jogo", required = true, example = "1")
            @RequestParam Long jogoId,
            @Parameter(description = "Filtrar por tipo de aptidão (opcional)", example = "1")
            @RequestParam(required = false) Long tipoAptidaoId,
            @RequestParam(required = false) String nome) {

        log.info("Listando aptidões do jogo: {}, tipoAptidaoId: {}", jogoId, tipoAptidaoId);
        List<AptidaoConfig> aptidoes;
        if (tipoAptidaoId != null) {
            TipoAptidao tipoAptidao = tipoAptidaoService.buscarPorId(tipoAptidaoId);
            aptidoes = configuracaoService.listarPorTipo(jogoId, tipoAptidao);
        } else {
            aptidoes = configuracaoService.listar(jogoId, nome);
        }
        var requisitos = requisitoService.doJogo(jogoId);
        var segredo = segredo(jogoId);
        List<AptidaoResponse> response = aptidoes.stream()
            .map(a -> mapper.toResponse(a,
                    requisitoMapper.toResponse(requisitos.getOrDefault(a.getId(), List.of()), segredo)))
            .toList();

        log.info("Total de aptidões encontradas: {}", response.size());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR') and @authz.participaDe('APTIDAO', #id)")
    @Operation(summary = "Buscar aptidão por ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Aptidão encontrada"),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado"),
        @ApiResponse(responseCode = "404", description = "Aptidão não encontrada")
    })
    public ResponseEntity<AptidaoResponse> buscar(
            @Parameter(description = "ID da aptidão", required = true, example = "1")
            @PathVariable Long id) {

        log.info("Buscando aptidão ID: {}", id);
        AptidaoConfig aptidao = configuracaoService.buscarPorId(id);
        return ResponseEntity.ok(resposta(aptidao));
    }

    @PostMapping
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #request.jogoId())")
    @Operation(
        summary = "Criar nova aptidão (Apenas MESTRE)",
        description = "Cria uma nova aptidão para o jogo. O nome deve ser único dentro do jogo."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Aptidão criada com sucesso"),
        @ApiResponse(responseCode = "400", description = "Dados de entrada inválidos"),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado"),
        @ApiResponse(responseCode = "403", description = "Usuário não tem permissão"),
        @ApiResponse(responseCode = "404", description = "Jogo ou TipoAptidao não encontrado"),
        @ApiResponse(responseCode = "409", description = "Já existe aptidão com este nome neste jogo")
    })
    public ResponseEntity<AptidaoResponse> criar(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "Dados da aptidão a ser criada",
                required = true
            )
            @Valid @RequestBody CreateAptidaoRequest request) {

        log.info("Criando aptidão para jogo ID: {} - Nome: {}", request.jogoId(), request.nome());

        AptidaoConfig aptidao = mapper.toEntity(request);
        Jogo jogo = jogoService.buscarJogo(request.jogoId());
        TipoAptidao tipoAptidao = tipoAptidaoService.buscarDoJogo(request.tipoAptidaoId(), jogo.getId());

        aptidao.setJogo(jogo);
        aptidao.setTipoAptidao(tipoAptidao);

        AptidaoConfig criada = configuracaoService.criar(aptidao, request.requisitos());
        log.info("Aptidão criada com sucesso. ID: {}, Nome: {}", criada.getId(), criada.getNome());

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(resposta(criada));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('APTIDAO', #id)")
    @Operation(
        summary = "Atualizar aptidão (Apenas MESTRE)",
        description = "Atualiza uma aptidão existente. Campos null não serão alterados."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Aptidão atualizada com sucesso"),
        @ApiResponse(responseCode = "400", description = "Dados de entrada inválidos"),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado"),
        @ApiResponse(responseCode = "403", description = "Usuário não tem permissão"),
        @ApiResponse(responseCode = "404", description = "Aptidão não encontrada"),
        @ApiResponse(responseCode = "409", description = "Conflito com nome existente")
    })
    public ResponseEntity<AptidaoResponse> atualizar(
            @Parameter(description = "ID da aptidão", required = true, example = "1")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "Dados da aptidão a serem atualizados",
                required = true
            )
            @Valid @RequestBody UpdateAptidaoRequest request) {

        log.info("Atualizando aptidão ID: {}", id);

        AptidaoConfig aptidao = configuracaoService.buscarPorId(id);

        // Se o tipo de aptidão foi alterado, buscar e setar
        if (request.tipoAptidaoId() != null) {
            TipoAptidao tipoAptidao = tipoAptidaoService.buscarDoJogo(
                request.tipoAptidaoId(), aptidao.getJogo().getId());
            aptidao.setTipoAptidao(tipoAptidao);
        }

        mapper.updateEntity(request, aptidao);

        AptidaoConfig atualizada = configuracaoService.atualizar(id, aptidao, request.requisitos());
        log.info("Aptidão ID: {} atualizada com sucesso", id);

        return ResponseEntity.ok(resposta(atualizada));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('APTIDAO', #id)")
    @Operation(
        summary = "Deletar aptidão (Apenas MESTRE)",
        description = "Soft delete - marca a aptidão como inativa, mantendo dados históricos"
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Aptidão deletada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Usuário não autenticado"),
        @ApiResponse(responseCode = "403", description = "Usuário não tem permissão"),
        @ApiResponse(responseCode = "404", description = "Aptidão não encontrada")
    })
    public ResponseEntity<Void> deletar(
            @Parameter(description = "ID da aptidão", required = true, example = "1")
            @PathVariable Long id) {

        log.info("Deletando (soft delete) aptidão ID: {}", id);
        configuracaoService.deletar(id);
        log.info("Aptidão ID: {} deletada com sucesso", id);

        return ResponseEntity.noContent().build();
    }
}
