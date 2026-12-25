package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.response.PacoteRegrasResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.VantagemPreRequisitoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.VantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.*;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.service.PacoteRegrasService;
import br.com.hydroom.rpg.fichacontrolador.service.PacoteRegrasService.Pacote;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

@RestController
@RequiredArgsConstructor
@Tag(name = "Pacote de regras", description = "Regras do jogo para guardar no aparelho")
public class PacoteRegrasController {

    private final PacoteRegrasService service;
    private final AtributoConfigMapper atributoConfigMapper;
    private final TipoAptidaoMapper tipoAptidaoMapper;
    private final AptidaoConfigMapper aptidaoConfigMapper;
    private final BonusConfigMapper bonusConfigMapper;
    private final MembroCorpoConfigMapper membroCorpoConfigMapper;
    private final ClassePersonagemMapper classePersonagemMapper;
    private final ClassePontosConfigMapper classePontosConfigMapper;
    private final ClasseVantagemPreDefinidaMapper classeVantagemPreDefinidaMapper;
    private final RacaMapper racaMapper;
    private final RacaPontosConfigMapper racaPontosConfigMapper;
    private final RacaVantagemPreDefinidaMapper racaVantagemPreDefinidaMapper;
    private final NivelConfigMapper nivelConfigMapper;
    private final PontosVantagemMapper pontosVantagemMapper;
    private final CategoriaVantagemMapper categoriaVantagemMapper;
    private final VantagemConfigMapper vantagemConfigMapper;
    private final GeneroConfigMapper generoConfigMapper;
    private final IndoleConfigMapper indoleConfigMapper;
    private final PresencaConfigMapper presencaConfigMapper;
    private final DadoProspeccaoConfigMapper dadoProspeccaoConfigMapper;
    private final HabilidadeConfigMapper habilidadeConfigMapper;

    @GetMapping("/api/v1/jogos/{jogoId}/pacote-regras")
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Todas as regras do jogo; 204 se a versão conhecida ainda vale")
    public ResponseEntity<PacoteRegrasResponse> buscar(@PathVariable Long jogoId,
                                                       @RequestParam(required = false) Long conhecida) {
        return service.montar(jogoId, conhecida)
                .map(pacote -> ResponseEntity.ok(converter(pacote)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    private PacoteRegrasResponse converter(Pacote p) {
        return new PacoteRegrasResponse(
                p.versao(),
                p.mestre() ? "MESTRE" : "JOGADOR",
                p.atributos().stream().map(atributoConfigMapper::toResponse).toList(),
                p.tiposAptidao().stream().map(tipoAptidaoMapper::toResponse).toList(),
                p.aptidoes().stream().map(aptidaoConfigMapper::toResponse).toList(),
                p.bonus().stream().map(bonusConfigMapper::toResponse).toList(),
                p.membrosCorpo().stream().map(membroCorpoConfigMapper::toResponse).toList(),
                p.classes().stream().map(classePersonagemMapper::toResponse).toList(),
                p.classePontos().stream().map(classePontosConfigMapper::toResponse).toList(),
                p.classeVantagens().stream().map(classeVantagemPreDefinidaMapper::toResponse)
                        .filter(v -> p.mestre() || p.vantagensDoJogador().contains(v.vantagemConfigId())).toList(),
                p.racas().stream().map(racaMapper::toResponse).toList(),
                p.racaPontos().stream().map(racaPontosConfigMapper::toResponse).toList(),
                p.racaVantagens().stream().map(racaVantagemPreDefinidaMapper::toResponse)
                        .filter(v -> p.mestre() || p.vantagensDoJogador().contains(v.vantagemConfigId())).toList(),
                p.niveis().stream().map(nivelConfigMapper::toResponse).toList(),
                p.pontosVantagem().stream().map(pontosVantagemMapper::toResponse).toList(),
                p.categoriasVantagem().stream().map(categoriaVantagemMapper::toResponse).toList(),
                p.vantagens().stream().map(v -> vantagem(v, p)).toList(),
                p.generos().stream().map(generoConfigMapper::toResponse).toList(),
                p.indoles().stream().map(indoleConfigMapper::toResponse).toList(),
                p.presencas().stream().map(presencaConfigMapper::toResponse).toList(),
                p.dadosProspeccao().stream().map(dadoProspeccaoConfigMapper::toResponse).toList(),
                p.habilidades().stream().map(habilidadeConfigMapper::toResponse).toList(),
                p.modoCustoVantagem(),
                p.papeis().vida(), p.papeis().essencia(), p.papeis().carga(),
                p.subirNivelRecupera(),
                p.evolucaoCompanheiro(), p.limiteCompanheiros());
    }

    /** Para o Jogador, o pré-requisito que aponta um Insólitus sai, para o nome não vazar. */
    private VantagemResponse vantagem(VantagemConfig config, Pacote pacote) {
        VantagemResponse r = vantagemConfigMapper.toResponse(config);
        if (pacote.mestre()) {
            return r;
        }
        List<VantagemPreRequisitoResponse> visiveis = r.preRequisitos().stream()
                .filter(pr -> pr.requisitoId() == null || pacote.vantagensDoJogador().contains(pr.requisitoId()))
                .toList();
        return new VantagemResponse(r.id(), r.jogoId(), r.nome(), r.sigla(), r.descricao(),
                r.categoriaVantagemId(), r.categoriaNome(), r.tipoVantagem(), r.nivelMaximo(), r.formulaCusto(),
                r.descricaoEfeito(), r.ordemExibicao(), visiveis, r.efeitos(),
                r.dataCriacao(), r.dataUltimaAtualizacao(),
                r.permiteEscolhaJogador(), r.pontosDevolvidos());
    }
}
