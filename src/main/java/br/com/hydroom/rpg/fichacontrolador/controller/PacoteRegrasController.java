package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.response.PacoteRegrasResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.*;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.*;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.service.PacoteRegrasService;
import br.com.hydroom.rpg.fichacontrolador.service.PacoteRegrasService.Pacote;
import br.com.hydroom.rpg.fichacontrolador.service.PacotesProntos;
import br.com.hydroom.rpg.fichacontrolador.service.PacotesProntos.Chave;
import br.com.hydroom.rpg.fichacontrolador.service.PacotesProntos.Pronto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.json.JsonMapper;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

@RestController
@RequiredArgsConstructor
@Tag(name = "Pacote de regras", description = "Regras do jogo para guardar no aparelho")
public class PacoteRegrasController {

    private final PacoteRegrasService service;
    private final AtributoConfigMapper atributoConfigMapper;
    private final TipoAptidaoMapper tipoAptidaoMapper;
    private final AptidaoConfigMapper aptidaoConfigMapper;
    private final AptidaoRequisitoMapper aptidaoRequisitoMapper;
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
    private final BadalarConfigMapper badalarConfigMapper;
    private final ItemConfigMapper itemConfigMapper;
    private final RaridadeItemConfigMapper raridadeItemConfigMapper;
    private final TipoItemConfigMapper tipoItemConfigMapper;
    private final MoedaConfigMapper moedaConfigMapper;
    private final CondicaoConfigMapper condicaoConfigMapper;
    private final NpcDificuldadeConfigMapper npcDificuldadeConfigMapper;
    private final ClasseEquipamentoInicialMapper classeEquipamentoInicialMapper;
    private final RacaEquipamentoInicialMapper racaEquipamentoInicialMapper;
    private final PacotesProntos prontos;
    private final JsonMapper json;

    /** Desligada, ignora o que a borda manda e não a autoriza a guardar nem a usar. */
    @Value("${app.cache.cloudflare:true}")
    private boolean cloudflare;

    /** Desligada, o aparelho sempre recebe o corpo e é avisado para não guardar. */
    @Value("${app.cache.aparelho:true}")
    private boolean aparelho;

    @GetMapping("/api/v1/jogos/{jogoId}/pacote-regras")
    @PreAuthorize("@authz.isParticipanteNoJogo(#jogoId)")
    @Operation(summary = "Todas as regras do jogo; 204 se a cópia de quem pede ainda vale",
               description = "X-Selo diz qual é o conteúdo desta pessoa. selo ou conhecida (versão) "
                       + "valem 204; X-Copias, da borda, vale 204 com X-Copia: usar.")
    public ResponseEntity<byte[]> buscar(@PathVariable Long jogoId,
                                         @RequestParam(required = false) Long conhecida,
                                         @RequestParam(required = false) String selo,
                                         @RequestHeader(value = "X-Copias", required = false) String copias) {
        Chave chave = service.chave(jogoId);
        Pronto pronto = prontos.buscar(chave, () -> json.writeValueAsBytes(converter(service.montar(chave))));

        HttpHeaders cabecalhos = new HttpHeaders();
        cabecalhos.set("X-Selo", pronto.selo());
        if (!aparelho) {
            cabecalhos.set("X-Aparelho", "nao-guardar");
        }
        boolean daBorda = cloudflare && !chave.pessoal();
        if (aparelho && pronto.selo().equals(selo)) {
            return semCorpo(cabecalhos);
        }
        if (daBorda && Copias.tem(copias, pronto.selo())) {
            cabecalhos.set("X-Copia", "usar");
            return semCorpo(cabecalhos);
        }
        // A tela antiga só manda a versão, que não muda quando o segredo de alguém muda
        if (aparelho && !chave.pessoal() && chave.versao().equals(conhecida)) {
            return semCorpo(cabecalhos);
        }
        if (daBorda) {
            cabecalhos.set("X-Copia", "guardar");
        }
        cabecalhos.setContentType(MediaType.APPLICATION_JSON);
        return ResponseEntity.ok().headers(cabecalhos).body(pronto.corpo());
    }

    private static ResponseEntity<byte[]> semCorpo(HttpHeaders cabecalhos) {
        return ResponseEntity.noContent().headers(cabecalhos).build();
    }

    private PacoteRegrasResponse converter(Pacote p) {
        return new PacoteRegrasResponse(
                p.versao(),
                p.mestre() ? "MESTRE" : "JOGADOR",
                p.atributos().stream().map(atributoConfigMapper::toResponse).toList(),
                p.tiposAptidao().stream().map(tipoAptidaoMapper::toResponse).toList(),
                p.aptidoes().stream().map(a -> aptidaoConfigMapper.toResponse(a, aptidaoRequisitoMapper.toResponse(
                        p.requisitosDeAptidao().getOrDefault(a.getId(), List.of()),
                        id -> !p.mestre() && !p.vantagensDoJogador().contains(id)))).toList(),
                p.bonus().stream().map(bonusConfigMapper::toResponse).toList(),
                p.membrosCorpo().stream().map(membroCorpoConfigMapper::toResponse).toList(),
                p.classes().stream().map(c -> emOrdem(classePersonagemMapper.toResponse(c))).toList(),
                p.classePontos().stream().map(classePontosConfigMapper::toResponse).toList(),
                p.classeVantagens().stream().map(classeVantagemPreDefinidaMapper::toResponse)
                        .filter(v -> p.mestre() || p.vantagensDoJogador().contains(v.vantagemConfigId())).toList(),
                p.racas().stream().map(r -> emOrdem(racaMapper.toResponse(r))).toList(),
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
                p.itens().stream().map(itemConfigMapper::toResumoResponse).toList(),
                p.raridadesItem().stream().map(raridadeItemConfigMapper::toResponse).toList(),
                p.tiposItem().stream().map(tipoItemConfigMapper::toResponse).toList(),
                p.moedas().stream().map(moedaConfigMapper::toResponse).toList(),
                p.condicoes().stream().map(condicaoConfigMapper::toResponse).toList(),
                p.npcDificuldades() == null ? null
                        : p.npcDificuldades().stream().map(npcDificuldadeConfigMapper::toResponse).toList(),
                p.classeEquipamentos().stream().map(classeEquipamentoInicialMapper::toResponse).toList(),
                p.racaEquipamentos().stream().map(racaEquipamentoInicialMapper::toResponse).toList(),
                p.classeDinheiro(), p.racaDinheiro(), p.regras(), p.faixasCarga(),
                p.evolucaoCompanheiro(), p.limiteCompanheiros(),
                p.badalares().stream().map(badalarConfigMapper::toResponse).toList());
    }

    /** Para o Jogador, o pré-requisito que aponta um Insólitus alheio sai, para o nome não vazar. */
    private VantagemResponse vantagem(VantagemConfig config, Pacote pacote) {
        VantagemResponse r = vantagemConfigMapper.toResponse(config);
        List<VantagemPreRequisitoResponse> visiveis = r.preRequisitos().stream()
                .filter(pr -> pacote.mestre() || pr.requisitoId() == null
                        || pacote.vantagensDoJogador().contains(pr.requisitoId()))
                .toList();
        return new VantagemResponse(r.id(), r.jogoId(), r.nome(), r.sigla(), r.descricao(),
                r.categoriaVantagemId(), r.categoriaNome(), r.tipoVantagem(), r.nivelMaximo(), r.formulaCusto(),
                r.descricaoEfeito(), r.ordemExibicao(), porId(visiveis, VantagemPreRequisitoResponse::id),
                porId(r.efeitos(), VantagemEfeitoResponse::id), r.dataCriacao(), r.dataUltimaAtualizacao(),
                r.permiteEscolhaJogador(), r.pontosDevolvidos());
    }

    private static ClasseResponse emOrdem(ClasseResponse r) {
        return new ClasseResponse(r.id(), r.jogoId(), r.nome(), r.descricao(), r.ordemExibicao(),
                porId(r.bonusConfig(), ClasseBonusResponse::id),
                porId(r.aptidaoBonus(), ClasseAptidaoBonusResponse::id),
                r.dataCriacao(), r.dataUltimaAtualizacao(), r.racaIds(),
                r.insolita());
    }

    private static RacaResponse emOrdem(RacaResponse r) {
        return new RacaResponse(r.id(), r.jogoId(), r.nome(), r.descricao(), r.ordemExibicao(),
                porId(r.bonusAtributos(), RacaBonusAtributoResponse::id),
                porId(r.classesPermitidas(), RacaClassePermitidaResponse::id),
                r.dataCriacao(), r.dataUltimaAtualizacao(), r.alturaMin(), r.alturaMax(), r.idadeMin(),
                r.idadeMax(), r.pesoMin(), r.pesoMax(), r.coresOlhos(), r.coresCabelo(), r.coresPele(),
                r.imagem());
    }

    private static <T> List<T> porId(List<T> itens, Function<T, Long> id) {
        return itens.stream().sorted(Comparator.comparing(id)).toList();
    }
}
