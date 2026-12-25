package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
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
    private final PartesDoJogoService partesDoJogoService;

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
            EvolucaoCompanheiro evolucaoCompanheiro,
            Integer limiteCompanheiros
    ) {}

    /**
     * Vazio quando a versão já é a que o aparelho tem. Jogador não recebe Insólitus: são
     * revelados pelo Mestre, na ficha. Quem pode aparecer para ele está em
     * {@code vantagensDoJogador}; o que aponta para fora desse conjunto (Insólitus ou excluída)
     * é filtrado na resposta, sem carregar a referência.
     */
    public Optional<Pacote> montar(Long jogoId, Long versaoConhecida) {
        // Lida antes das listas: mudança no meio deixa a versão velha e o aparelho busca de novo.
        Long versao = jogoRepository.findVersaoRegras(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
        if (versao.equals(versaoConhecida)) {
            return Optional.empty();
        }
        boolean mestre = authorizationService.isMestreNoJogo(jogoId);
        List<ClassePersonagem> doJogoClasses = classes.listar(jogoId);
        List<Raca> doJogoRacas = racas.listar(jogoId);
        List<VantagemConfig> doJogoVantagens = vantagens.listar(jogoId);
        Set<Long> visiveis = doJogoVantagens.stream()
                .filter(VisibilidadeDeVantagens::abertaAoJogador)
                .map(VantagemConfig::getId)
                .collect(Collectors.toSet());

        List<Long> idsClasses = doJogoClasses.stream().map(ClassePersonagem::getId).toList();
        List<Long> idsRacas = doJogoRacas.stream().map(Raca::getId).toList();

        List<AtributoConfig> doJogoAtributos = atributos.listar(jogoId);
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);

        return Optional.of(new Pacote(
                versao,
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
                partes.evolucaoCompanheiro(),
                partes.limiteCompanheiros()));
    }

    /** Mesma saída de buscar dono por dono: na ordem dos donos e, em cada um, na ordem recebida. */
    private static <T> List<T> naOrdemDosDonos(List<Long> donos, List<T> itens, Function<T, Long> dono) {
        Map<Long, List<T>> porDono = itens.stream().collect(Collectors.groupingBy(dono));
        return donos.stream().flatMap(id -> porDono.getOrDefault(id, List.of()).stream()).toList();
    }
}
