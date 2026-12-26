package br.com.hydroom.rpg.fichacontrolador.controller.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ItensDoPadraoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AtualizacaoDeItensResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItensAtualizadosResultado;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItemDoPadraoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItensDoPadraoResultado;
import br.com.hydroom.rpg.fichacontrolador.service.ItensDoPadraoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Itens do catálogo padrão", description = "Trazer itens do padrão para um jogo existente")
@RequestMapping("/api/v1/configuracoes/itens/padrao")
public class ItensDoPadraoController {

    private final ItensDoPadraoService service;

    @GetMapping
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Prévia do catálogo padrão (Apenas MESTRE)",
               description = "Cada item do padrão com a situação no jogo (NOVO, JA_EXISTE, APAGADO) e os avisos.")
    public List<ItemDoPadraoResponse> previa(@RequestParam Long jogoId) {
        return service.previa(jogoId);
    }

    @PostMapping
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Trazer itens do padrão (Apenas MESTRE)",
               description = "Cria os itens marcados que faltam e restaura os apagados como estavam.")
    public ItensDoPadraoResultado acrescentar(@RequestParam Long jogoId,
                                              @Valid @RequestBody ItensDoPadraoRequest request) {
        return service.acrescentar(jogoId, request.nomes());
    }

    @GetMapping("/atualizacao")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Prévia da atualização dos itens prontos (Apenas MESTRE)",
               description = "Itens que o catálogo mudou: ATUALIZA (intactos) ou ALTERADO (nunca mudam).")
    public AtualizacaoDeItensResponse previaDaAtualizacao(@RequestParam Long jogoId) {
        return service.previaDaAtualizacao(jogoId);
    }

    @PostMapping("/atualizacao")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    @Operation(summary = "Atualizar itens prontos (Apenas MESTRE)",
               description = "Troca descrição e efeitos dos itens marcados que o Mestre não alterou.")
    public ItensAtualizadosResultado atualizar(@RequestParam Long jogoId,
                                               @Valid @RequestBody ItensDoPadraoRequest request) {
        return service.atualizar(jogoId, request.nomes());
    }
}
