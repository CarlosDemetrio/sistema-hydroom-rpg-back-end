package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.TransferirItemRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.GastarItemRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.DestinosDeItemResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.GastoDeItemResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.MovimentoDeItemResponse;
import br.com.hydroom.rpg.fichacontrolador.service.PassarEGastarItemService;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemKitRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemDadivaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemEfeitoRequest;
import br.com.hydroom.rpg.fichacontrolador.service.FichaItemEfeitoService;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogo;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemAdicionarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemCustomizadoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemDuracaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaInventarioResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaItemResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.service.FichaItemDetalhes;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.CargaService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Controller para gerenciamento do inventário de itens de fichas de personagem.
 */
@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Inventário de Ficha", description = "Gerenciamento do inventário de itens de fichas de personagem")
@RequestMapping("/api/v1/fichas/{fichaId}/itens")
public class FichaItemController {

    private final FichaItemService fichaItemService;
    private final CargaService cargaService;
    private final PartesDoJogoService partesDoJogoService;
    private final FichaRepository fichaRepository;
    private final FichaItemDetalhes detalhes;
    private final FichaItemEfeitoService efeitoService;
    private final br.com.hydroom.rpg.fichacontrolador.service.FichaItemDadivaService dadivaService;
    private final UsuarioRepository usuarioRepository;
    private final PassarEGastarItemService passarEGastar;

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar inventário da ficha",
               description = "Retorna o inventário completo separado por itens equipados e em estoque.")
    public ResponseEntity<FichaInventarioResponse> listarInventario(@PathVariable Long fichaId) {
        Long usuarioAtualId = getUsuarioAtualId();
        List<FichaItem> itens = fichaItemService.listarItens(fichaId, usuarioAtualId);

        List<FichaItem> equipados = itens.stream().filter(FichaItem::isEquipado).toList();
        List<FichaItem> inventario = itens.stream().filter(i -> !i.isEquipado()).toList();

        PartesDoJogo partes = partesDaFicha(fichaId);
        List<FichaItemResponse> equipadosResp = detalhes.responder(equipados);
        List<FichaItemResponse> inventarioResp = detalhes.responder(inventario);

        BigDecimal pesoTotal = null;
        BigDecimal capacidadeCarga = null;
        boolean sobrecarregado = false;
        if (partes.ligada(ParteDoJogo.PESO_CARGA)) {
            pesoTotal = cargaService.pesoTotal(itens);
            capacidadeCarga = cargaService.limite(fichaId);
            sobrecarregado = pesoTotal.compareTo(capacidadeCarga) > 0
                    && capacidadeCarga.compareTo(BigDecimal.ZERO) > 0;
        }

        return ResponseEntity.ok(new FichaInventarioResponse(
                equipadosResp, inventarioResp, pesoTotal, capacidadeCarga, sobrecarregado,
                fichaItemService.carga(fichaId)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Adicionar item ao inventário",
               description = "Adiciona um item de catálogo ao inventário. Jogadores só podem adicionar itens cuja raridade permita.")
    public ResponseEntity<FichaItemResponse> adicionarItem(
            @PathVariable Long fichaId,
            @Valid @RequestBody FichaItemAdicionarRequest request) {
        Long usuarioAtualId = getUsuarioAtualId();
        FichaItem fichaItem = fichaItemService.adicionarItem(fichaId, request, usuarioAtualId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(detalhes.responder(fichaItem));
    }

    @PostMapping("/kit")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Abrir um kit na mochila",
               description = "Adiciona cada peça do kit separada, de uma vez só; só cobra com forma COMPREI. Devolve as linhas "
                       + "criadas ou somadas. Jogador não abre kit com peça de raridade que não pode adicionar.")
    public ResponseEntity<List<FichaItemResponse>> adicionarKit(
            @PathVariable Long fichaId,
            @Valid @RequestBody FichaItemKitRequest request) {
        List<FichaItem> linhas = fichaItemService.adicionarKit(fichaId, request.kitId(),
                request.forma(), request.compraId(), getUsuarioAtualId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(detalhes.responder(linhas));
    }

    @PostMapping("/customizado")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Adicionar item customizado (Apenas MESTRE)",
               description = "Adiciona um item sem vinculação ao catálogo. Exclusivo do Mestre.")
    public ResponseEntity<FichaItemResponse> adicionarItemCustomizado(
            @PathVariable Long fichaId,
            @Valid @RequestBody FichaItemCustomizadoRequest request) {
        Long usuarioAtualId = getUsuarioAtualId();
        FichaItem fichaItem = fichaItemService.adicionarItemCustomizado(fichaId, request, usuarioAtualId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(detalhes.responder(fichaItem));
    }

    @PatchMapping("/{itemId}/equipar")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Equipar item",
               description = "Marca o item como equipado. Item quebrado (duracaoAtual=0) não pode ser equipado.")
    public ResponseEntity<FichaItemResponse> equiparItem(
            @PathVariable Long fichaId,
            @PathVariable Long itemId) {
        Long usuarioAtualId = getUsuarioAtualId();
        FichaItem fichaItem = fichaItemService.equiparItem(fichaId, itemId, usuarioAtualId);
        return ResponseEntity.ok(detalhes.responder(fichaItem));
    }

    @PatchMapping("/{itemId}/desequipar")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Desequipar item",
               description = "Remove o item da posição equipada sem removê-lo do inventário.")
    public ResponseEntity<FichaItemResponse> desequiparItem(
            @PathVariable Long fichaId,
            @PathVariable Long itemId) {
        Long usuarioAtualId = getUsuarioAtualId();
        FichaItem fichaItem = fichaItemService.desequiparItem(fichaId, itemId, usuarioAtualId);
        return ResponseEntity.ok(detalhes.responder(fichaItem));
    }

    @PostMapping("/{itemId}/durabilidade")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Ajustar durabilidade do item (Apenas MESTRE)",
               description = "Decrementa ou restaura a durabilidade de um item. Durabilidade 0 auto-desequipa.")
    public ResponseEntity<FichaItemResponse> ajustarDurabilidade(
            @PathVariable Long fichaId,
            @PathVariable Long itemId,
            @Valid @RequestBody FichaItemDuracaoRequest request) {
        Long usuarioAtualId = getUsuarioAtualId();
        FichaItem fichaItem = fichaItemService.decrementarDurabilidade(fichaId, itemId, request, usuarioAtualId);
        return ResponseEntity.ok(detalhes.responder(fichaItem));
    }

    @DeleteMapping("/{itemId}")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Remover item do inventário",
               description = "Soft delete do item. Jogadores não podem remover itens obrigatórios de classe inicial.")
    public ResponseEntity<Void> removerItem(
            @PathVariable Long fichaId,
            @PathVariable Long itemId) {
        Long usuarioAtualId = getUsuarioAtualId();
        fichaItemService.removerItem(fichaId, itemId, usuarioAtualId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/destinos")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Para quem os itens desta ficha podem ir")
    public ResponseEntity<DestinosDeItemResponse> destinos(@PathVariable Long fichaId) {
        return ResponseEntity.ok(passarEGastar.destinos(fichaId, getUsuarioAtualId()));
    }

    @PostMapping("/{itemId}/transferir")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Passar o item, ou parte dele, para outra ficha do jogo")
    public ResponseEntity<Void> transferir(@PathVariable Long fichaId, @PathVariable Long itemId,
                                           @Valid @RequestBody TransferirItemRequest request) {
        passarEGastar.transferir(fichaId, itemId, request.fichaDestinoId(), request.quantidade(),
                getUsuarioAtualId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{itemId}/gastar")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Gastar unidades do item")
    public ResponseEntity<GastoDeItemResponse> gastar(@PathVariable Long fichaId, @PathVariable Long itemId,
                                                      @Valid @RequestBody GastarItemRequest request) {
        return ResponseEntity.ok(passarEGastar.gastar(fichaId, itemId, request.quantidade(), request.chave(),
                getUsuarioAtualId()));
    }

    @PostMapping("/gastos/{movimentoId}/desfazer")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Desfazer um gasto")
    public ResponseEntity<GastoDeItemResponse> desfazerGasto(@PathVariable Long fichaId,
                                                             @PathVariable Long movimentoId) {
        return ResponseEntity.ok(passarEGastar.desfazerGasto(fichaId, movimentoId, getUsuarioAtualId()));
    }

    @GetMapping("/movimentos")
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Registro de itens passados, recebidos e gastos")
    public ResponseEntity<List<MovimentoDeItemResponse>> movimentos(@PathVariable Long fichaId) {
        return ResponseEntity.ok(passarEGastar.movimentos(fichaId, getUsuarioAtualId()));
    }

    @PostMapping("/{itemId}/efeitos")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Criar efeito próprio do item (Apenas MESTRE)")
    public ResponseEntity<FichaItemResponse.EfeitoProprio> criarEfeito(
            @PathVariable Long fichaId,
            @PathVariable Long itemId,
            @Valid @RequestBody FichaItemEfeitoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(efeitoService.criar(fichaId, itemId, request));
    }

    @PutMapping("/{itemId}/efeitos/{efeitoId}")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Editar efeito próprio do item (Apenas MESTRE)")
    public ResponseEntity<FichaItemResponse.EfeitoProprio> atualizarEfeito(
            @PathVariable Long fichaId,
            @PathVariable Long itemId,
            @PathVariable Long efeitoId,
            @Valid @RequestBody FichaItemEfeitoRequest request) {
        return ResponseEntity.ok(efeitoService.atualizar(fichaId, itemId, efeitoId, request));
    }

    @DeleteMapping("/{itemId}/efeitos/{efeitoId}")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Retirar efeito próprio do item (Apenas MESTRE)")
    public ResponseEntity<Void> retirarEfeito(
            @PathVariable Long fichaId,
            @PathVariable Long itemId,
            @PathVariable Long efeitoId) {
        efeitoService.retirar(fichaId, itemId, efeitoId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{itemId}/dadivas")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Dar vantagem, condição ou habilidade a este item (Apenas MESTRE)")
    public ResponseEntity<FichaItemResponse.Dadiva> criarDadiva(
            @PathVariable Long fichaId,
            @PathVariable Long itemId,
            @Valid @RequestBody FichaItemDadivaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(dadivaService.criar(fichaId, itemId, request));
    }

    @PutMapping("/{itemId}/dadivas/{dadivaId}")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Editar o que este item dá (Apenas MESTRE)")
    public ResponseEntity<FichaItemResponse.Dadiva> atualizarDadiva(
            @PathVariable Long fichaId,
            @PathVariable Long itemId,
            @PathVariable Long dadivaId,
            @Valid @RequestBody FichaItemDadivaRequest request) {
        return ResponseEntity.ok(dadivaService.atualizar(fichaId, itemId, dadivaId, request));
    }

    @DeleteMapping("/{itemId}/dadivas/{dadivaId}")
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Retirar o que este item dá (Apenas MESTRE)")
    public ResponseEntity<Void> retirarDadiva(
            @PathVariable Long fichaId,
            @PathVariable Long itemId,
            @PathVariable Long dadivaId) {
        dadivaService.retirar(fichaId, itemId, dadivaId);
        return ResponseEntity.noContent().build();
    }

    // ==================== PRIVADOS ====================

    private PartesDoJogo partesDaFicha(Long fichaId) {
        return fichaRepository.findJogoIdById(fichaId)
                .map(partesDoJogoService::doJogo)
                .orElse(PartesDoJogo.TUDO);
    }

    private Long getUsuarioAtualId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new ForbiddenException("Usuário não autenticado.");
        }
        String email = authentication.getName();
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Usuário não encontrado"));
        return usuario.getId();
    }
}
