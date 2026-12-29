package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FaixaCargaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RegrasJogoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.DinheiroInicialResponse;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.PacotesProntos.Chave;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Reúne as regras de um jogo numa leitura só, com as mesmas listas das telas de configuração. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PacoteRegrasService {

    private final JogoRepository jogoRepository;
    private final AuthorizationService authorizationService;
    private final AtributoConfiguracaoService atributos;
    private final TipoAptidaoConfiguracaoService tiposAptidao;
    private final AptidaoConfiguracaoService aptidoes;
    private final BonusConfiguracaoService bonus;
    private final MembroCorpoConfiguracaoService membrosCorpo;
    private final ClasseConfiguracaoService classes;
    private final ClassePontosConfigService classePontos;
    private final ClasseVantagemPreDefinidaService classeVantagens;
    private final RacaConfiguracaoService racas;
    private final RacaPontosConfigService racaPontos;
    private final RacaVantagemPreDefinidaService racaVantagens;
    private final NivelConfiguracaoService niveis;
    private final PontosVantagemService pontosVantagem;
    private final CategoriaVantagemService categorias;
    private final VantagemConfiguracaoService vantagens;
    private final GeneroConfiguracaoService generos;
    private final IndoleConfiguracaoService indoles;
    private final PresencaConfiguracaoService presencas;
    private final DadoProspeccaoConfiguracaoService dados;
    private final HabilidadeConfigService habilidades;
    private final BadalarConfigService badalares;
    private final PartesDoJogoService partesDoJogoService;
    private final VisibilidadeDeVantagens visibilidade;
    private final VisibilidadeDeItens visibilidadeDeItens;
    private final AptidaoRequisitoService requisitosDeAptidao;
    private final ItemConfigService itens;
    private final RaridadeItemConfigService raridadesItem;
    private final TipoItemConfigService tiposItem;
    private final MoedaConfigService moedas;
    private final CondicaoConfiguracaoService condicoes;
    private final NpcDificuldadeConfiguracaoService npcDificuldades;
    private final ClasseEquipamentoInicialService classeEquipamentos;
    private final RacaEquipamentoInicialService racaEquipamentos;
    private final DinheiroInicialService dinheiro;
    private final RegrasJogoService regrasJogo;

    public record Pacote(
            Long versao,
            boolean mestre,
            Set<Long> vantagensDoJogador,
            List<AtributoConfig> atributos,
            List<TipoAptidao> tiposAptidao,
            List<AptidaoConfig> aptidoes,
            List<BonusConfig> bonus,
            List<MembroCorpoConfig> membrosCorpo,
            List<ClassePersonagem> classes,
            List<ClassePontosConfig> classePontos,
            List<ClasseVantagemPreDefinida> classeVantagens,
            List<Raca> racas,
            List<RacaPontosConfig> racaPontos,
            List<RacaVantagemPreDefinida> racaVantagens,
            List<NivelConfig> niveis,
            List<PontosVantagemConfig> pontosVantagem,
            List<CategoriaVantagem> categoriasVantagem,
            List<VantagemConfig> vantagens,
            List<GeneroConfig> generos,
            List<IndoleConfig> indoles,
            List<PresencaConfig> presencas,
            List<DadoProspeccaoConfig> dadosProspeccao,
            List<HabilidadeConfig> habilidades,
            ModoCustoVantagem modoCustoVantagem,
            /* Os ids que valem em cada papel */
            PapeisDeAtributo papeis,
            boolean subirNivelRecupera,
            List<ItemConfig> itens,
            List<RaridadeItemConfig> raridadesItem,
            List<TipoItemConfig> tiposItem,
            List<MoedaConfig> moedas,
            List<CondicaoConfig> condicoes,
            /* Nulo para o Jogador, que nem os consulta */
            List<NpcDificuldadeConfig> npcDificuldades,
            List<ClasseEquipamentoInicial> classeEquipamentos,
            List<RacaEquipamentoInicial> racaEquipamentos,
            Map<Long, List<DinheiroInicialResponse>> classeDinheiro,
            Map<Long, List<DinheiroInicialResponse>> racaDinheiro,
            RegrasJogoResponse regras,
            List<FaixaCargaResponse> faixasCarga,
            EvolucaoCompanheiro evolucaoCompanheiro,
            Integer limiteCompanheiros,
            /* Por id de aptidão; o segredo é filtrado na resposta */
            Map<Long, List<AptidaoRequisito>> requisitosDeAptidao,
            List<BadalarConfig> badalares
    ) {}

    /**
     * Quem pede e o que o jogo tem agora. Os segredos e os itens conhecidos vêm antes da versão e
     * das listas, e são eles, sem nova consulta, que filtram o conteúdo: concessão no meio da montagem não entra no
     * que é guardado para quem não a tinha.
     */
    public Chave chave(Long jogoId) {
        boolean mestre = authorizationService.isMestreNoJogo(jogoId);
        List<Long> segredos = mestre ? List.of() : visibilidade.segredos(jogoId);
        List<Long> itensConhecidos = mestre ? List.of() : visibilidadeDeItens.conhecidos(jogoId);
        // Lida antes das listas: mudança no meio deixa o conteúdo na versão velha, que ninguém mais pede
        Long versao = jogoRepository.findVersaoRegras(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
        return new Chave(jogoId, versao, mestre ? "MESTRE" : "JOGADOR", segredos, itensConhecidos);
    }

    /**
     * Jogador só recebe os Insólitus de {@code chave.segredos()}. Quem pode aparecer para ele está
     * em {@code vantagensDoJogador}; o que aponta para fora desse conjunto (Insólitus alheio ou
     * excluída) é filtrado na resposta, sem carregar a referência.
     */
    public Pacote montar(Chave chave) {
        Long jogoId = chave.jogoId();
        boolean mestre = chave.mestre();
        Set<Long> segredos = Set.copyOf(chave.segredos());
        List<ClassePersonagem> doJogoClasses = classes.listar(jogoId);
        List<Raca> doJogoRacas = racas.listar(jogoId);
        List<VantagemConfig> doJogoVantagens = vantagens.listar(jogoId);
        Set<Long> visiveis = doJogoVantagens.stream()
                .filter(v -> VisibilidadeDeVantagens.abertaAoJogador(v) || segredos.contains(v.getId()))
                .map(VantagemConfig::getId)
                .collect(Collectors.toSet());

        List<Long> idsClasses = doJogoClasses.stream().map(ClassePersonagem::getId).toList();
        List<Long> idsRacas = doJogoRacas.stream().map(Raca::getId).toList();

        List<AtributoConfig> doJogoAtributos = atributos.listar(jogoId);
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);

        Set<Long> itensEscondidos = mestre || partes.jogadorVeItensDoMestre()
                ? Set.of() : visibilidadeDeItens.escondidosDoJogador(jogoId, chave.itens());

        return new Pacote(
                chave.versao(),
                mestre,
                visiveis,
                doJogoAtributos,
                tiposAptidao.listar(jogoId),
                aptidoes.listar(jogoId),
                bonus.listar(jogoId),
                membrosCorpo.listar(jogoId),
                doJogoClasses,
                naOrdemDosDonos(idsClasses, classePontos.listarPorClasses(idsClasses),
                        p -> p.getClassePersonagem().getId()),
                naOrdemDosDonos(idsClasses, classeVantagens.listarPorClasses(idsClasses),
                        v -> v.getClassePersonagem().getId()),
                doJogoRacas,
                naOrdemDosDonos(idsRacas, racaPontos.listarPorRacas(idsRacas), p -> p.getRaca().getId()),
                naOrdemDosDonos(idsRacas, racaVantagens.listarPorRacas(idsRacas), v -> v.getRaca().getId()),
                niveis.listar(jogoId),
                pontosVantagem.listar(jogoId),
                categorias.listar(jogoId),
                doJogoVantagens.stream().filter(v -> mestre || visiveis.contains(v.getId())).toList(),
                generos.listar(jogoId),
                indoles.listar(jogoId),
                presencas.listar(jogoId),
                dados.listar(jogoId),
                habilidades.listar(jogoId),
                partes.modoCustoVantagem(),
                partes.papeis().efetivos(doJogoAtributos),
                partes.subirNivelRecupera(),
                itens.listarComFiltros(jogoId, null, null, null, itensEscondidos, Pageable.unpaged()).getContent(),
                raridadesItem.listar(jogoId),
                tiposItem.listar(jogoId),
                moedas.listar(jogoId),
                condicoes.listar(jogoId),
                mestre ? npcDificuldades.listar(jogoId) : null,
                naOrdemDosDonos(idsClasses, classeEquipamentos.listarDeVarias(idsClasses),
                        e -> e.getClasse().getId()),
                naOrdemDosDonos(idsRacas, racaEquipamentos.listarDeVarias(idsRacas), e -> e.getRaca().getId()),
                dinheiro.dasClasses(jogoId, idsClasses),
                dinheiro.dasRacas(jogoId, idsRacas),
                regrasJogo.buscar(jogoId, mestre),
                regrasJogo.faixasDeCarga(jogoId),
                partes.evolucaoCompanheiro(),
                partes.limiteCompanheiros(),
                requisitosDeAptidao.doJogo(jogoId),
                // Receita é do Mestre; a habilidade pronta já leva os nomes
                mestre ? badalares.listar(jogoId) : List.of());
    }

    /** Mesma saída de buscar dono por dono: na ordem dos donos e, em cada um, na ordem recebida. */
    private static <T> List<T> naOrdemDosDonos(List<Long> donos, List<T> itens, Function<T, Long> dono) {
        Map<Long, List<T>> porDono = itens.stream().collect(Collectors.groupingBy(dono));
        return donos.stream().flatMap(id -> porDono.getOrDefault(id, List.of()).stream()).toList();
    }
}
