package br.com.hydroom.rpg.fichacontrolador.controller.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateCompanheiroModeloConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateCompanheiroModeloConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.CompanheiroModeloConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.CompanheiroModeloConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloAtributo;
import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloConfig;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.CompanheiroModeloConfiguracaoService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/** Modelos de companheiro: leitura e escrita só do Mestre. */
@Slf4j
@RestController
@RequestMapping("/api/v1/configuracoes/companheiro-modelos")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Configurações - Modelos de companheiro")
public class CompanheiroModeloConfigController {

    private final CompanheiroModeloConfiguracaoService configuracaoService;
    private final JogoService jogoService;
    private final CompanheiroModeloConfigMapper mapper;

    @GetMapping
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #jogoId)")
    public ResponseEntity<List<CompanheiroModeloConfigResponse>> listar(@RequestParam Long jogoId) {
        return ResponseEntity.ok(configuracaoService.listar(jogoId).stream().map(mapper::toResponse).toList());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('COMPANHEIRO_MODELO', #id)")
    public ResponseEntity<CompanheiroModeloConfigResponse> buscar(
            @PathVariable Long id) {

        log.info("Buscando modelo de companheiro ID: {}", id);
        CompanheiroModeloConfig config = configuracaoService.buscarPorId(id);
        return ResponseEntity.ok(mapper.toResponse(config));
    }

    @PostMapping
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('JOGO', #request.jogoId())")
    public ResponseEntity<CompanheiroModeloConfigResponse> criar(
            @Valid @RequestBody CreateCompanheiroModeloConfigRequest request) {

        log.info("Criando modelo de companheiro para jogo ID: {} - Nome: {}", request.jogoId(), request.nome());

        CompanheiroModeloConfig config = mapper.toEntity(request);

        Jogo jogo = jogoService.buscarJogo(request.jogoId());
        config.setJogo(jogo);

        if (request.valoresAtributo() != null && !request.valoresAtributo().isEmpty()) {
            List<CompanheiroModeloAtributo> valores = new ArrayList<>();
            for (var atributoReq : request.valoresAtributo()) {
                AtributoConfig atributo = configuracaoService.buscarAtributo(atributoReq.atributoId(), jogo.getId());
                valores.add(CompanheiroModeloAtributo.builder()
                        .companheiroModeloConfig(config)
                        .atributoConfig(atributo)
                        .valorBase(atributoReq.valorBase())
                        .porNivel(atributoReq.porNivel())
                        .build());
            }
            config.setValoresAtributo(valores);
        }

        CompanheiroModeloConfig criado = configuracaoService.criar(config);

        log.info("Nível de dificuldade NPC criado com sucesso. ID: {}, Nome: {}", criado.getId(), criado.getNome());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(mapper.toResponse(criado));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('COMPANHEIRO_MODELO', #id)")
    public ResponseEntity<CompanheiroModeloConfigResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCompanheiroModeloConfigRequest request) {

        log.info("Atualizando modelo de companheiro ID: {}", id);

        CompanheiroModeloConfig existente = configuracaoService.buscarPorId(id);
        mapper.updateEntity(request, existente);

        if (request.valoresAtributo() != null) {
            List<CompanheiroModeloAtributo> novosValores = new ArrayList<>();
            for (var atributoReq : request.valoresAtributo()) {
                AtributoConfig atributo = configuracaoService.buscarAtributo(atributoReq.atributoId(),
                        existente.getJogo().getId());
                novosValores.add(CompanheiroModeloAtributo.builder()
                        .companheiroModeloConfig(existente)
                        .atributoConfig(atributo)
                        .valorBase(atributoReq.valorBase())
                        .porNivel(atributoReq.porNivel())
                        .build());
            }
            configuracaoService.substituirValoresAtributo(existente, novosValores);
        }

        CompanheiroModeloConfig atualizado = configuracaoService.atualizar(id, existente);

        log.info("Nível de dificuldade NPC ID: {} atualizado com sucesso", id);
        return ResponseEntity.ok(mapper.toResponse(atualizado));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MESTRE') and @authz.mestreDe('COMPANHEIRO_MODELO', #id)")
    public ResponseEntity<Void> deletar(
            @PathVariable Long id) {

        log.info("Deletando (soft delete) modelo de companheiro ID: {}", id);
        configuracaoService.deletar(id);
        log.info("Nível de dificuldade NPC ID: {} deletado com sucesso", id);

        return ResponseEntity.noContent().build();
    }
}
