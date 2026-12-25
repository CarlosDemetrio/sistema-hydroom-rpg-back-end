package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarTituloRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ExibirTituloRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.TituloResponse;
import br.com.hydroom.rpg.fichacontrolador.service.FichaTituloService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/fichas/{fichaId}/titulos")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Títulos da ficha")
public class FichaTituloController {

    private final FichaTituloService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Listar os títulos da ficha")
    public List<TituloResponse> listar(@PathVariable Long fichaId) {
        return service.listar(fichaId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Criar um título só deste personagem, sem efeito (Apenas MESTRE)")
    public TituloResponse criar(@PathVariable Long fichaId, @Valid @RequestBody CriarTituloRequest request) {
        return service.criar(fichaId, request.nome(), request.descricao());
    }

    @DeleteMapping("/{tituloId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('MESTRE')")
    @Operation(summary = "Retirar um título criado na hora (Apenas MESTRE)")
    public void excluir(@PathVariable Long fichaId, @PathVariable Long tituloId) {
        service.excluir(fichaId, tituloId);
    }

    @PutMapping("/exibido")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('MESTRE', 'JOGADOR')")
    @Operation(summary = "Escolher o título exibido; corpo {} para nenhum")
    public void exibir(@PathVariable Long fichaId, @RequestBody ExibirTituloRequest request) {
        service.exibir(fichaId, request.tipo(), request.id());
    }
}
