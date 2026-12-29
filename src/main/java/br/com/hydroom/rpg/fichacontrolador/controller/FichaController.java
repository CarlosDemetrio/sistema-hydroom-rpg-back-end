package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AptidaoFavoritaRequest;
import br.com.hydroom.rpg.fichacontrolador.service.ItensQueDao;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAptidao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.GanharComVinteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ProspeccaoGanhoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AnotarRenascimentosRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.DesfazerRenascimentoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.RenascerRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.RenascimentosAnterioresRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RenascimentoAtoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RenascimentoPreviaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RenascimentosAnterioresResponse;
import br.com.hydroom.rpg.fichacontrolador.service.VantagemAutoConcessaoService;
import br.com.hydroom.rpg.fichacontrolador.service.RenascimentoService;
import br.com.hydroom.rpg.fichacontrolador.service.RenascimentosAnterioresService;
import java.util.HashMap;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarCompanheiroRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarTagsRequest;
import br.com.hydroom.rpg.fichacontrolador.service.Tags;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarAptidaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarAtributoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarProspeccaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarStatusFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarVidaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarVisibilidadeGlobalRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarVisibilidadeRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ComprarVantagemRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederProspeccaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CorrigirXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CorrecaoXpResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.request.DuplicarFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaPreviewRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.NpcCreateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.NumeroSorteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UsarProspeccaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AcoesSessaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaProspeccaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.DuplicarFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaAptidaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaAtributoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaEstadoCombateResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaPreviewResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.XpHistoricoResponse;
import br.com.hydroom.rpg.fichacontrolador.service.FichaXpService;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaVantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.VantagemDisponivelResponse;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVantagem;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaVisibilidadeResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ProspeccaoUsoResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.FichaAptidaoMapper;
import br.com.hydroom.rpg.fichacontrolador.mapper.FichaAtributoMapper;
import br.com.hydroom.rpg.fichacontrolador.mapper.FichaMapper;
import br.com.hydroom.rpg.fichacontrolador.mapper.FichaVantagemMapper;
import br.com.hydroom.rpg.fichacontrolador.service.DadosVantagemService;
import br.com.hydroom.rpg.fichacontrolador.dto.response.DadoVantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.service.FichaPreviewService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaResumoService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaTituloService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaVantagemService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaImagemService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaVidaService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaVisibilidadeService;
import br.com.hydroom.rpg.fichacontrolador.service.ProspeccaoService;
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
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.function.Predicate;

/**
 * Controller para gerenciamento de Fichas de personagem.
 */
@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Fichas", description = "Gerenciamento de fichas de personagem")
public class FichaController {

    private final ItensQueDao itensQueDao;
    private final FichaService fichaService;
    private final FichaXpService fichaXpService;
    private final FichaMapper fichaMapper;
    private final FichaTituloService fichaTituloService;
    private final FichaVantagemService fichaVantagemService;
    private final FichaVantagemMapper fichaVantagemMapper;
    private final DadosVantagemService dadosVantagemService;
    private final FichaPreviewService fichaPreviewService;
    private final FichaResumoService fichaResumoService;
    private final RenascimentoService renascimentoService;
    private final RenascimentosAnterioresService renascimentosAnterioresService;
    private final FichaAtributoMapper fichaAtributoMapper;
    private final FichaAptidaoMapper fichaAptidaoMapper;
    private final FichaVidaService fichaVidaService;
    private final FichaImagemService fichaImagemService;
    private final FichaVisibilidadeService fichaVisibilidadeService;
    private final ProspeccaoService prospeccaoService;
    private final AuthorizationService authorizationService;
    private final VantagemAutoConcessaoService vantagemAutoConcessaoService;
    private final JogoParticipanteRepository participanteRepository;

    @GetMapping("/api/v1/jogos/{jogoId}/fichas")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar fichas do jogo", description = "Mestre vê todas as fichas; Jogador vê as suas e NPCs com visivelGlobalmente=true. Suporta filtros opcionais.")
    public ResponseEntity<List<FichaResponse>> listar(
            @PathVariable Long jogoId,
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) Long classeId,
            @RequestParam(required = false) Long racaId,
            @RequestParam(required = false) Integer nivel) {
        var fichas = fichaService.listarComFiltros(jogoId, nome, classeId, racaId, nivel);
        var liberadas = fichaVisibilidadeService.liberadasAoUsuarioAtual(
                fichas.stream().filter(Ficha::isNpc).map(Ficha::getId).toList());
        var response = responder(fichas).stream()
                .map(r -> r.isNpc() ? paraQuemListou(r, liberadas) : r)
                .toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/api/v1/jogos/{jogoId}/fichas/minhas")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar minhas fichas", description = "Retorna apenas as fichas do usuário atual no jogo")
    public ResponseEntity<List<FichaResponse>> listarMinhas(@PathVariable Long jogoId) {
        var fichas = fichaService.listarMinhas(jogoId);
        var response = responder(fichas);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/api/v1/jogos/{jogoId}/fichas")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Criar ficha", description = "Cria uma nova ficha com inicialização automática de sub-registros")
    public ResponseEntity<FichaResponse> criar(
            @PathVariable Long jogoId,
            @Valid @RequestBody CreateFichaRequest request) {
        // Garantir que o jogoId da URL seja usado
        CreateFichaRequest requestComJogo = new CreateFichaRequest(
                jogoId,
                request.nome(),
                request.jogadorId(),
                request.racaId(),
                request.classeId(),
                request.generoId(),
                request.indoleId(),
                request.presencaId(),
                request.isNpc(),
                request.semLimiteDePontos()
        );
        var ficha = fichaService.criar(requestComJogo);
        var response = responder(ficha);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/v1/fichas/{id}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Buscar ficha por ID")
    public ResponseEntity<FichaResponse> buscarPorId(@PathVariable Long id) {
        var ficha = fichaService.buscarPorId(id);
        var response = responder(ficha);
        if (fichaService.soVeNomeEImagem(ficha)) {
            response = response.soNomeEImagem();
        }
        return ResponseEntity.ok(response);
    }

    @PutMapping("/api/v1/fichas/{id}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Atualizar ficha", description = "Mestre pode editar qualquer ficha; Jogador só edita as próprias")
    public ResponseEntity<FichaResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody UpdateFichaRequest request) {
        var ficha = fichaService.atualizar(id, request);
        var response = responder(ficha);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/api/v1/fichas/{id}")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Excluir NPC (Apenas MESTRE)", description = "Soft delete de NPC. Apenas fichas com isNpc=true podem ser excluídas. Fichas de jogadores nunca são deletadas (INCONS-02).")
    public ResponseEntity<Void> excluirNpc(@PathVariable Long id) {
        fichaService.excluirNpc(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/jogos/{jogoId}/npcs")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Listar NPCs do jogo (Apenas MESTRE)")
    public ResponseEntity<List<FichaResponse>> listarNpcs(@PathVariable Long jogoId) {
        var fichas = fichaService.listarNpcs(jogoId);
        var response = responder(fichas);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/api/v1/jogos/{jogoId}/npcs")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Criar NPC (Apenas MESTRE)", description = "Cria uma ficha de NPC com isNpc=true e sem jogadorId")
    public FichaResponse criarNpc(
            @PathVariable Long jogoId,
            @Valid @RequestBody NpcCreateRequest request) {
        CreateFichaRequest createRequest = new CreateFichaRequest(
                jogoId,
                request.nome(),
                null,
                request.racaId(),
                request.classeId(),
                request.generoId(),
                request.indoleId(),
                request.presencaId(),
                true,
                request.semLimiteDePontos()
        );
        // Antes de criar: tag inválida não pode deixar o NPC pela metade
        var tags = Tags.limpar(request.tags());
        var ficha = fichaService.criar(createRequest);
        if (!tags.isEmpty()) {
            ficha = fichaService.atualizarTags(ficha.getId(), tags);
        }
        if (request.descricao() != null) {
            ficha = fichaService.atualizarDescricao(ficha.getId(), request.descricao());
        }
        if (Boolean.TRUE.equals(request.visivelGlobalmente())) {
            ficha = fichaService.atualizarVisivelGlobalmente(ficha.getId(), true);
        }
        return responder(ficha);
    }

    @PostMapping("/api/v1/fichas/{id}/companheiros")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Criar companheiro (Apenas MESTRE)", description = "Ficha curta ligada a um personagem ou NPC")
    public ResponseEntity<FichaResponse> criarCompanheiro(
            @PathVariable Long id,
            @Valid @RequestBody CriarCompanheiroRequest request) {
        var ficha = fichaService.criarCompanheiro(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(responder(ficha));
    }

    @GetMapping("/api/v1/jogos/{jogoId}/companheiros")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar companheiros", description = "Mestre vê todos; Jogador, só os dos personagens dele")
    public ResponseEntity<List<FichaResponse>> listarCompanheiros(
            @PathVariable Long jogoId,
            @RequestParam(required = false) Long donoId) {
        return ResponseEntity.ok(responder(fichaService.listarCompanheiros(jogoId, donoId)));
    }

    @PutMapping("/api/v1/fichas/{id}/tags")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Trocar as tags de um NPC (Apenas MESTRE)", description = "Lista vazia limpa. Só o Mestre vê.")
    public ResponseEntity<FichaResponse> atualizarTags(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarTagsRequest request) {
        return ResponseEntity.ok(responder(fichaService.atualizarTags(id, request.tags())));
    }

    @PostMapping("/api/v1/fichas/{id}/duplicar")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Duplicar ficha", description = "Cria uma cópia da ficha com novo nome. Mestre pode duplicar qualquer ficha; Jogador só as próprias.")
    public DuplicarFichaResponse duplicar(
            @PathVariable Long id,
            @Valid @RequestBody DuplicarFichaRequest request) {
        var ficha = fichaService.duplicar(id, request.novoNome(), request.manterJogador());
        return new DuplicarFichaResponse(ficha.getId(), ficha.getNome(), ficha.isNpc());
    }

    // ==================== RESUMO ====================

    @GetMapping("/api/v1/fichas/{id}/resumo")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Resumo calculado da ficha", description = "Retorna valores calculados agregados da ficha: atributos, bônus, vida, essência e ameaça")
    public ResponseEntity<FichaResumoResponse> getResumo(@PathVariable Long id) {
        var resumo = fichaResumoService.getResumoComOrigens(id);
        return ResponseEntity.ok(resumo);
    }

    @PutMapping("/api/v1/fichas/{id}/numero-sorte")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Definir ou tirar o número da sorte", description = "Dono ou Mestre; em NPC, só o Mestre.")
    public ResponseEntity<FichaResumoResponse> definirNumeroSorte(
            @PathVariable Long id, @RequestBody NumeroSorteRequest request) {
        fichaService.definirNumeroSorte(id, request.numero());
        return ResponseEntity.ok(fichaResumoService.getResumo(id));
    }

    @PutMapping("/api/v1/fichas/{id}/renascimentos")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Anotar renascimentos e ascensões (Apenas MESTRE)")
    public ResponseEntity<FichaResumoResponse> anotarRenascimentos(
            @PathVariable Long id, @Valid @RequestBody AnotarRenascimentosRequest request) {
        return ResponseEntity.ok(renascimentoService.anotar(id, request));
    }

    @GetMapping("/api/v1/fichas/{id}/renascimentos")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Renascimentos e ascensões feitos no aplicativo, do mais novo ao mais velho")
    public ResponseEntity<List<RenascimentoAtoResponse>> listarRenascimentos(@PathVariable Long id) {
        return ResponseEntity.ok(renascimentoService.listar(id));
    }

    @PostMapping("/api/v1/fichas/{id}/renascimentos")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Fazer renascer ou ascender (Apenas MESTRE)", description = "Com \"simular\": true, só mostra.")
    public ResponseEntity<RenascimentoPreviaResponse> renascer(
            @PathVariable Long id, @Valid @RequestBody RenascerRequest request) {
        return ResponseEntity.ok(renascimentoService.renascer(id, request));
    }

    @PostMapping("/api/v1/fichas/{id}/renascimentos/{ato}/desfazer")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Desfazer o último renascimento ou ascensão (Apenas MESTRE)")
    public ResponseEntity<RenascimentoPreviaResponse> desfazerRenascimento(
            @PathVariable Long id, @PathVariable Long ato, @RequestBody DesfazerRenascimentoRequest request) {
        return ResponseEntity.ok(renascimentoService.desfazer(id, ato, Boolean.TRUE.equals(request.simular())));
    }

    @PutMapping("/api/v1/fichas/{id}/renascimentos/anteriores")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Informar os ciclos feitos fora do aplicativo, com os pontos (Apenas MESTRE)",
            description = "Com \"simular\": true, só mostra.")
    public ResponseEntity<RenascimentosAnterioresResponse> informarRenascimentosAnteriores(
            @PathVariable Long id, @Valid @RequestBody RenascimentosAnterioresRequest request) {
        return ResponseEntity.ok(renascimentosAnterioresService.informar(id, request));
    }

    // ==================== PREVIEW ====================

    @PostMapping("/api/v1/fichas/{id}/preview")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Preview de cálculos sem persistir",
            description = "Simula mudanças de atributos/XP e retorna valores recalculados sem salvar")
    public ResponseEntity<FichaPreviewResponse> preview(
            @PathVariable Long id,
            @Valid @RequestBody FichaPreviewRequest request) {
        var result = fichaPreviewService.simular(id, request);
        return ResponseEntity.ok(result);
    }

    // ==================== VANTAGENS ====================

    @GetMapping("/api/v1/fichas/{id}/vantagens")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar vantagens da ficha")
    public ResponseEntity<List<FichaVantagemResponse>> listarVantagens(@PathVariable Long id) {
        var vantagens = itensQueDao.valendo(id, fichaVantagemService.listar(id));
        var dados = dadosVantagemService.porVantagem(id);
        var modo = fichaVantagemService.modoDeCusto(id);
        var quemDa = vantagemAutoConcessaoService.quemDaNoPerfil(id);
        var response = vantagens.stream().map(v -> responder(v, dados, modo, quemDa)).toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/api/v1/fichas/{id}/vantagens/disponiveis")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Vantagens do jogo para a ficha",
               description = "Para cada vantagem (menos Insólitus): nível atual, custo do próximo, se pode comprar e os motivos")
    public ResponseEntity<List<VantagemDisponivelResponse>> listarVantagensDisponiveis(@PathVariable Long id) {
        return ResponseEntity.ok(fichaVantagemService.listarDisponiveis(id));
    }

    private FichaVantagemResponse responder(FichaVantagem fichaVantagem) {
        Long fichaId = fichaVantagem.getFicha().getId();
        Long id = fichaVantagem.getId();
        // Com o item equipado, o que vale pode ser maior que o gravado
        var vale = itensQueDao.valendo(fichaId, List.of(fichaVantagem)).stream()
                .filter(v -> v.getId().equals(id)).findFirst().orElseThrow();
        return responder(vale, dadosVantagemService.porVantagem(fichaId),
                fichaVantagemService.modoDeCusto(fichaId), vantagemAutoConcessaoService.quemDaNoPerfil(fichaId));
    }

    private FichaVantagemResponse responder(FichaVantagem fichaVantagem,
                                            java.util.Map<Long, List<DadoVantagemResponse>> dados,
                                            ModoCustoVantagem modo,
                                            java.util.Map<Long, String> quemDa) {
        return fichaVantagemMapper.toResponse(fichaVantagem,
                fichaVantagemService.custoProximoNivel(fichaVantagem, modo),
                dadosDe(fichaVantagem, dados),
                VantagemAutoConcessaoService.concedidaPor(fichaVantagem, quemDa));
    }

    /** O que só vem do item não sobe: sem o próximo dado. */
    private static List<DadoVantagemResponse> dadosDe(FichaVantagem fichaVantagem,
                                                      java.util.Map<Long, List<DadoVantagemResponse>> dados) {
        List<DadoVantagemResponse> da = dados.getOrDefault(fichaVantagem.getId(), List.of());
        return fichaVantagem.nivelComprado() != null ? da : da.stream()
                .map(d -> new DadoVantagemResponse(d.nome(), d.dado(), null, null, null, d.origem()))
                .toList();
    }

    @PostMapping("/api/v1/fichas/{id}/vantagens")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Comprar vantagem para a ficha", description = "Verifica pré-requisitos e compra a vantagem no nível 1")
    public ResponseEntity<FichaVantagemResponse> comprarVantagem(
            @PathVariable Long id,
            @Valid @RequestBody ComprarVantagemRequest request) {
        var fichaVantagem = fichaVantagemService.comprar(id, request.vantagemConfigId());
        var response = responder(fichaVantagem);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/api/v1/fichas/{id}/vantagens/{vid}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Aumentar nível de vantagem", description = "Incrementa o nível da vantagem (não pode exceder nivelMaximo)")
    public ResponseEntity<FichaVantagemResponse> aumentarNivelVantagem(
            @PathVariable Long id,
            @PathVariable Long vid) {
        var fichaVantagem = fichaVantagemService.aumentarNivel(id, vid);
        var response = responder(fichaVantagem);
        return ResponseEntity.ok(response);
    }

    // ==================== INSOLITUS ====================

    @PostMapping("/api/v1/fichas/{id}/vantagens/insolitus/{vantagemConfigId}")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Conceder Insolitus (Apenas MESTRE)",
               description = "Concede uma vantagem do tipo INSOLITUS sem custo de pontos. Apenas o Mestre pode conceder.")
    public ResponseEntity<FichaVantagemResponse> concederInsolitus(
            @PathVariable Long id,
            @PathVariable Long vantagemConfigId) {
        var fichaVantagem = fichaVantagemService.concederInsolitus(id, vantagemConfigId);
        var response = responder(fichaVantagem);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/api/v1/fichas/{id}/vantagens/{vid}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Revogar vantagem da ficha",
               description = "Mestre revoga qualquer vantagem. O dono só retira, em rascunho, a vantagem ou desvantagem que comprou.")
    public ResponseEntity<Void> revogarVantagem(
            @PathVariable Long id,
            @PathVariable Long vid) {
        fichaVantagemService.revogarVantagem(id, vid);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/v1/fichas/{id}/vantagens/{vid}/baixar")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Baixar um nível da vantagem",
               description = "Tira um nível e devolve o que ele custou. O dono só em rascunho; o Mestre sempre.")
    public ResponseEntity<FichaVantagemResponse> baixarNivelVantagem(
            @PathVariable Long id,
            @PathVariable Long vid) {
        var fichaVantagem = fichaVantagemService.baixarNivel(id, vid);
        return ResponseEntity.ok(responder(fichaVantagem));
    }

    // ==================== ATRIBUTOS ====================

    @GetMapping("/api/v1/fichas/{id}/atributos")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar atributos da ficha",
               description = "Retorna todos os atributos da ficha ordenados por ordemExibicao. Mestre acessa qualquer ficha; Jogador acessa apenas as próprias.")
    public ResponseEntity<List<FichaAtributoResponse>> listarAtributos(@PathVariable Long id) {
        var atributos = fichaService.listarAtributos(id);
        var response = atributos.stream().map(fichaAtributoMapper::toResponse).toList();
        return ResponseEntity.ok(response);
    }

    @PutMapping("/api/v1/fichas/{id}/atributos")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Atualizar atributos da ficha em lote",
               description = "Mestre pode editar qualquer ficha; Jogador só as próprias. Valida que base não excede o limitador do nível.")
    public ResponseEntity<List<FichaAtributoResponse>> atualizarAtributos(
            @PathVariable Long id,
            @Valid @RequestBody List<AtualizarAtributoRequest> requests) {
        var atributos = fichaService.atualizarAtributos(id, requests);
        var response = atributos.stream().map(fichaAtributoMapper::toResponse).toList();
        return ResponseEntity.ok(response);
    }

    // ==================== APTIDOES ====================

    private List<FichaAptidaoResponse> comRequisitos(Long fichaId, List<FichaAptidao> aptidoes) {
        var requisitos = fichaService.requisitosDasAptidoes(fichaId);
        return aptidoes.stream()
                .map(a -> fichaAptidaoMapper.toResponse(a,
                        requisitos.getOrDefault(a.getAptidaoConfig().getId(), List.of())))
                .toList();
    }

    @GetMapping("/api/v1/fichas/{id}/aptidoes")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar aptidões da ficha",
               description = "Retorna todas as aptidões da ficha ordenadas por ordemExibicao. Mestre acessa qualquer ficha; Jogador acessa apenas as próprias.")
    public ResponseEntity<List<FichaAptidaoResponse>> listarAptidoes(@PathVariable Long id) {
        return ResponseEntity.ok(comRequisitos(id, fichaService.listarAptidoes(id)));
    }

    @PutMapping("/api/v1/fichas/{id}/aptidoes")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Atualizar aptidões da ficha em lote",
               description = "Mestre pode editar qualquer ficha; Jogador só as próprias. Recalcula valores derivados após salvar.")
    public ResponseEntity<List<FichaAptidaoResponse>> atualizarAptidoes(
            @PathVariable Long id,
            @Valid @RequestBody List<AtualizarAptidaoRequest> requests) {
        return ResponseEntity.ok(comRequisitos(id, fichaService.atualizarAptidoes(id, requests)));
    }

    @PutMapping("/api/v1/fichas/{id}/aptidoes/{aptidaoConfigId}/favorita")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Marcar ou desmarcar uma aptidão como favorita",
               description = "Até 4 por ficha. Não muda pontos nem recalcula. Jogador só nas próprias fichas em jogo.")
    public ResponseEntity<Void> marcarAptidaoFavorita(
            @PathVariable Long id,
            @PathVariable Long aptidaoConfigId,
            @Valid @RequestBody AptidaoFavoritaRequest request) {
        fichaService.marcarAptidaoFavorita(id, aptidaoConfigId, request.favorita());
        return ResponseEntity.noContent().build();
    }

    // ==================== VIDA (ESTADO DE COMBATE) ====================

    @PutMapping("/api/v1/fichas/{id}/vida")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Atualizar estado de vida da ficha",
               description = "Vida atual presente é o valor final; ausente, desconta a diferença do dano dos membros. Essência atual ausente não muda. Mestre pode editar qualquer ficha; Jogador só as próprias. Não recalcula atributos derivados.")
    public ResponseEntity<FichaResumoResponse> atualizarVida(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarVidaRequest request) {
        fichaVidaService.atualizarVida(id, request);
        var resumo = fichaResumoService.getResumo(id);
        return ResponseEntity.ok(resumo);
    }

    @GetMapping("/api/v1/fichas/{id}/estado-combate")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Estado de combate da ficha",
               description = "Retorna vida atual, essência atual e dano nos membros do corpo. Fonte autoritativa para a aba Sessão do frontend.")
    public ResponseEntity<FichaEstadoCombateResponse> getEstadoCombate(@PathVariable Long id) {
        var estado = fichaVidaService.getEstadoCombate(id);
        return ResponseEntity.ok(estado);
    }

    @PostMapping("/api/v1/fichas/{id}/sessao/acoes")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Aplicar ações da sessão",
               description = "Cada ação tem id gerado no aparelho e vale uma única vez: repetida, devolve o efeito já gravado. "
                       + "Valor negativo tira, positivo devolve. Ação recusada vem com 'motivo' e não impede as outras. "
                       + "RESTAURAR é só do Mestre.")
    public ResponseEntity<AcoesSessaoResponse> aplicarAcoesSessao(
            @PathVariable Long id,
            @Valid @RequestBody AcoesSessaoRequest request) {
        return ResponseEntity.ok(fichaVidaService.aplicarAcoes(id, request.acoes()));
    }

    // ==================== PROSPECÇÃO ====================

    @GetMapping("/api/v1/fichas/{id}/prospeccao")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar quantidades de dados de prospecção da ficha")
    public ResponseEntity<List<FichaProspeccaoResponse>> listarProspeccoes(@PathVariable Long id) {
        return ResponseEntity.ok(prospeccaoService.listar(id));
    }

    @PostMapping("/api/v1/fichas/{id}/prospeccao/vinte")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Tirei 20: ganha uma prospecção do dado da etapa", description = "Dono ou Mestre; em NPC, só o Mestre.")
    public ResponseEntity<List<FichaProspeccaoResponse>> ganharComVinte(
            @PathVariable Long id, @Valid @RequestBody GanharComVinteRequest request) {
        return ResponseEntity.ok(prospeccaoService.ganharComVinte(id, request));
    }

    @GetMapping("/api/v1/fichas/{id}/prospeccao/ganhos")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Ganhos da sessão atual")
    public ResponseEntity<List<ProspeccaoGanhoResponse>> listarGanhos(@PathVariable Long id) {
        return ResponseEntity.ok(prospeccaoService.listarGanhos(id));
    }

    @DeleteMapping("/api/v1/fichas/{id}/prospeccao/ganhos/{ganhoId}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Desfazer um ganho da sessão")
    public ResponseEntity<List<FichaProspeccaoResponse>> desfazerGanho(
            @PathVariable Long id, @PathVariable Long ganhoId) {
        return ResponseEntity.ok(prospeccaoService.desfazerGanho(id, ganhoId));
    }

    @PutMapping("/api/v1/fichas/{id}/prospeccao")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Atualizar dado de prospecção da ficha",
               description = "Atualiza só a quantidade que o Mestre deu à mão; o ganho na sessão não muda por aqui. Apenas o Mestre do jogo.")
    public ResponseEntity<FichaResumoResponse> atualizarProspeccao(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarProspeccaoRequest request) {
        fichaVidaService.atualizarProspeccao(id, request);
        var resumo = fichaResumoService.getResumo(id);
        return ResponseEntity.ok(resumo);
    }

    // ==================== PROSPECÇÃO (SEMÂNTICA) ====================

    @PostMapping("/api/v1/fichas/{id}/prospeccao/conceder")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Conceder dados de prospecção (Apenas MESTRE)",
               description = "Incrementa a quantidade de um dado de prospecção na ficha. Cria o registro se não existir.")
    public ResponseEntity<FichaResumoResponse> concederProspeccao(
            @PathVariable Long id,
            @Valid @RequestBody ConcederProspeccaoRequest request) {
        var resumo = prospeccaoService.conceder(id, request);
        return ResponseEntity.ok(resumo);
    }

    @PostMapping("/api/v1/fichas/{id}/prospeccao/usar")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar uso de dado de prospecção",
               description = "Decrementa a quantidade e cria registro PENDENTE. Jogador só pode usar dados das próprias fichas.")
    public ProspeccaoUsoResponse usarProspeccao(
            @PathVariable Long id,
            @Valid @RequestBody UsarProspeccaoRequest request) {
        return prospeccaoService.usar(id, request);
    }

    @PatchMapping("/api/v1/fichas/{id}/prospeccao/usos/{usoId}/confirmar")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Confirmar uso de prospecção (Apenas MESTRE)",
               description = "Confirma o uso. Apenas usos PENDENTES podem ser confirmados.")
    public ResponseEntity<ProspeccaoUsoResponse> confirmarUso(
            @PathVariable Long id,
            @PathVariable Long usoId) {
        var response = prospeccaoService.confirmar(id, usoId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/api/v1/fichas/{id}/prospeccao/usos/{usoId}/reverter")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Reverter uso de prospecção (Apenas MESTRE)",
               description = "Reverte o uso e restaura a quantidade. Apenas usos PENDENTES podem ser revertidos.")
    public ResponseEntity<ProspeccaoUsoResponse> reverterUso(
            @PathVariable Long id,
            @PathVariable Long usoId) {
        var response = prospeccaoService.reverter(id, usoId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/api/v1/fichas/{id}/prospeccao/usos")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar usos de prospecção da ficha",
               description = "Mestre vê todos os usos; Jogador vê apenas os usos da própria ficha.")
    public ResponseEntity<List<ProspeccaoUsoResponse>> listarUsos(@PathVariable Long id) {
        var usos = prospeccaoService.listarUsos(id);
        return ResponseEntity.ok(usos);
    }

    @GetMapping("/api/v1/jogos/{jogoId}/prospeccao/pendentes")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Listar usos pendentes de prospecção do jogo (Apenas MESTRE)",
               description = "Retorna todos os usos com status PENDENTE do jogo para o painel do Mestre.")
    public ResponseEntity<List<ProspeccaoUsoResponse>> listarPendentesJogo(
            @PathVariable Long jogoId) {
        var pendentes = prospeccaoService.listarPendentesJogo(jogoId);
        return ResponseEntity.ok(pendentes);
    }

    // ==================== STATUS ====================

    @PutMapping("/api/v1/fichas/{id}/completar")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Completar ficha",
               description = "Valida e marca a ficha como ATIVA. Requer raça, classe, gênero, índole e presença preenchidos. Idempotente.")
    public ResponseEntity<FichaResponse> completar(@PathVariable Long id) {
        var ficha = fichaService.completar(id);
        var response = responder(ficha);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/api/v1/fichas/{id}/reabrir-criacao")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Reabrir a criação da ficha (Apenas MESTRE)",
               description = "Volta a ficha ativa para rascunho. Recusa morta, abandonada e quem já renasceu.")
    public ResponseEntity<FichaResponse> reabrirCriacao(@PathVariable Long id) {
        var ficha = fichaService.reabrirCriacao(id);
        return ResponseEntity.ok(responder(ficha));
    }

    @PutMapping("/api/v1/fichas/{id}/status")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Alterar status da ficha (Apenas MESTRE)",
               description = "Permite ao Mestre marcar uma ficha como ATIVA, MORTA ou ABANDONADA. " +
                             "Fichas em RASCUNHO não podem ter o status alterado por este endpoint. " +
                             "MORTA e ABANDONADA são estados finais (irreversíveis).")
    public ResponseEntity<FichaResponse> atualizarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarStatusFichaRequest request) {
        var ficha = fichaService.atualizarStatus(id, request.status());
        var response = responder(ficha);
        return ResponseEntity.ok(response);
    }

    // ==================== XP ====================

    @PutMapping("/api/v1/fichas/{id}/xp")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Conceder XP à ficha (Apenas MESTRE)",
               description = "Adiciona XP ao total da ficha (aditivo, nunca substitui) e recalcula o nível automaticamente. " +
                             "Retorna o resumo atualizado com os novos pontos disponíveis.")
    public ResponseEntity<FichaResumoResponse> concederXp(
            @PathVariable Long id,
            @Valid @RequestBody ConcederXpRequest request) {
        var resumo = fichaService.concederXp(id, request);
        return ResponseEntity.ok(resumo);
    }

    @GetMapping("/api/v1/fichas/{id}/xp")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Histórico de XP da ficha", description = "Do mais novo ao mais velho. Mestre ou dono; de NPC, só o Mestre.")
    public ResponseEntity<XpHistoricoResponse> historicoXp(@PathVariable Long id) {
        return ResponseEntity.ok(fichaXpService.historico(id));
    }

    @PostMapping("/api/v1/fichas/{id}/xp/correcoes")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Corrigir o XP da ficha (Apenas MESTRE)",
            description = "Lançamento com sinal; o nível passa a ser o do XP novo. simular=true não grava nada.")
    public ResponseEntity<CorrecaoXpResponse> corrigirXp(
            @PathVariable Long id,
            @Valid @RequestBody CorrigirXpRequest request) {
        return ResponseEntity.ok(fichaXpService.corrigir(id, request));
    }

    // ==================== VISIBILIDADE NPC ====================

    @GetMapping("/api/v1/fichas/{id}/visibilidade")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Listar jogadores com acesso aos stats do NPC (Apenas MESTRE)")
    public ResponseEntity<FichaVisibilidadeResponse> listarVisibilidade(@PathVariable Long id) {
        var visibilidade = fichaVisibilidadeService.listar(id);
        return ResponseEntity.ok(visibilidade);
    }

    @PostMapping("/api/v1/fichas/{id}/visibilidade")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Revelar stats do NPC para jogadores específicos (Apenas MESTRE)",
               description = "Idempotente: revelar para jogador que já tem acesso não duplica o registro.")
    public ResponseEntity<FichaVisibilidadeResponse> atualizarVisibilidade(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarVisibilidadeRequest request) {
        var visibilidade = fichaVisibilidadeService.atualizar(id, request);
        return ResponseEntity.ok(visibilidade);
    }

    @DeleteMapping("/api/v1/fichas/{id}/visibilidade/{jogadorId}")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Revogar acesso de jogador ao NPC (Apenas MESTRE)")
    public ResponseEntity<Void> revogarVisibilidade(
            @PathVariable Long id,
            @PathVariable Long jogadorId) {
        fichaVisibilidadeService.revogar(id, jogadorId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/api/v1/fichas/{id}/visibilidade/global")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Atualizar visibilidade global do NPC (Apenas MESTRE)",
               description = "Define se o NPC aparece na listagem de fichas para todos os Jogadores.")
    public ResponseEntity<FichaResponse> atualizarVisibilidadeGlobal(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarVisibilidadeGlobalRequest request) {
        var ficha = fichaService.atualizarVisivelGlobalmente(id, request.visivelGlobalmente());
        return ResponseEntity.ok(responder(ficha));
    }

    // ==================== ESTADO RESET ====================

    @PostMapping("/api/v1/fichas/{id}/resetar-estado")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(
        summary = "Resetar estado de combate da ficha (Apenas MESTRE)",
        description = "Restaura vidaAtual, essenciaAtual e danoRecebido de todos os membros ao estado base. " +
                      "Não altera atributos, nível, xp ou prospecção. Operação irreversível.")
    public ResponseEntity<FichaResumoResponse> resetarEstado(@PathVariable Long id) {
        fichaVidaService.resetarEstado(id);
        var resumo = fichaResumoService.getResumo(id);
        return ResponseEntity.ok(resumo);
    }

    /** Toda FichaResponse sai daqui: avatar e título vêm de outras tabelas, buscados em lote. */
    private FichaResponse responder(Ficha ficha) {
        return responder(List.of(ficha)).getFirst();
    }

    private List<FichaResponse> responder(List<Ficha> fichas) {
        var titulos = fichaTituloService.nomesExibidos(fichas);
        Map<Long, Boolean> mestreDoJogo = new HashMap<>();
        Predicate<Ficha> mestre = ficha -> mestreDoJogo.computeIfAbsent(
                ficha.getJogo().getId(), authorizationService::isMestreNoJogo);
        Map<Long, Ficha> porId = fichas.stream().collect(Collectors.toMap(Ficha::getId, f -> f, (a, b) -> a));
        Map<Long, Long> avatares = fichaImagemService.avatares(porId.keySet(),
                id -> !porId.get(id).isNpc() || mestre.test(porId.get(id)));
        // De NPC, só o Mestre sabe que existe um dono
        Predicate<Ficha> mostraDono = ficha -> ficha.ehCompanheiro() && (!ficha.isNpc() || mestre.test(ficha));
        Map<Long, String> donos = fichaService.nomesDasFichas(
                fichas.stream().filter(mostraDono).map(Ficha::getDonoFichaId).distinct().toList());
        Map<Long, Set<Long>> banidos = new HashMap<>();
        return fichas.stream()
                .map(ficha -> {
                    FichaResponse resposta = fichaMapper.toResponse(ficha)
                            .comAvatar(avatares.get(ficha.getId()))
                            .comTitulo(titulos.get(ficha.getId()));
                    // Tags de NPC só para o Mestre do jogo (e o ADMIN)
                    boolean veTags = ficha.isNpc() && mestre.test(ficha);
                    if (mostraDono.test(ficha)) {
                        resposta = resposta.comDono(ficha.getDonoFichaId(), donos.get(ficha.getDonoFichaId()),
                                ficha.getTipoCompanheiro());
                    }
                    if (ficha.getJogadorId() != null && mestre.test(ficha)
                            && banidos.computeIfAbsent(ficha.getJogo().getId(), participanteRepository::idsBanidos)
                                    .contains(ficha.getJogadorId())) {
                        resposta = resposta.comContaBanida();
                    }
                    return veTags ? resposta.comTags(ficha.getTags()) : resposta;
                })
                .toList();
    }

    /**
     * NPC só chega a esta rota por quem não é o Mestre do jogo: sai o nome e a imagem. O ADMIN com
     * liberação segue vendo a ficha.
     */
    private FichaResponse paraQuemListou(FichaResponse resposta, Set<Long> liberadas) {
        return authorizationService.isAdmin() && liberadas.contains(resposta.id())
                ? resposta.comAcessoAosNumeros()
                : resposta.soNomeEImagem();
    }
}
