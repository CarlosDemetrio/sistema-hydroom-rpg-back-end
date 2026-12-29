package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoBadalar;
import br.com.hydroom.rpg.fichacontrolador.mapper.PecasDoKit;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.AptidaoRequisitoRequest;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.AptidaoRequisitoService;
import br.com.hydroom.rpg.fichacontrolador.repository.CompanheiroModeloConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloConfig;
import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloAtributo;
import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.CondicaoConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import java.math.BigInteger;
import java.util.Comparator;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FaixasCargaRequest;
import java.util.ArrayList;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaAparenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.AtributoConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.BonusConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.MoedaConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RacaConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.SiglaValidationService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.SiglaValidationService.TipoSigla;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Table;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.RecordComponent;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * Service para exportação e importação de configurações de jogos.
 * A exportação serializa todas as configurações, com referências por nome.
 * A importação cria novas configurações no jogo destino (sem substituir as existentes).
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ConfigExportImportService {

    private final JogoRepository jogoRepository;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final EfeitosSemAlvo efeitosSemAlvo;

    private final ConfiguracaoAtributoRepository atributoRepository;
    private final ConfiguracaoAptidaoRepository aptidaoRepository;
    private final BonusConfigRepository bonusRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final DadoProspeccaoConfigRepository dadoProspeccaoRepository;
    private final GeneroConfigRepository generoRepository;
    private final IndoleConfigRepository indoleRepository;
    private final MembroCorpoConfigRepository membroCorpoRepository;
    private final MoedaConfigRepository moedaRepository;
    private final MoedaConfigService moedaService;
    private final DinheiroInicialRepository dinheiroRepository;
    private final ConfiguracaoNivelRepository nivelRepository;
    private final PresencaConfigRepository presencaRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final TipoAptidaoRepository tipoAptidaoRepository;
    private final VantagemConfigRepository vantagemRepository;
    private final CategoriaVantagemRepository categoriaRepository;
    private final VantagemEfeitoRepository efeitoRepository;
    private final VantagemPreRequisitoRepository preRequisitoRepository;
    private final AptidaoRequisitoRepository aptidaoRequisitoRepository;
    private final AptidaoRequisitoService aptidaoRequisitoService;
    private final PontosVantagemConfigRepository pontosVantagemRepository;
    private final ClasseBonusRepository classeBonusRepository;
    private final ClasseAptidaoBonusRepository classeAptidaoBonusRepository;
    private final ClassePontosConfigRepository classePontosRepository;
    private final ClasseVantagemPreDefinidaRepository classeVantagemRepository;
    private final ClasseEquipamentoInicialRepository equipamentoRepository;
    private final RacaEquipamentoInicialRepository racaEquipamentoRepository;
    private final RacaBonusAtributoRepository racaBonusRepository;
    private final RacaClassePermitidaRepository racaClasseRepository;
    private final RacaPontosConfigRepository racaPontosRepository;
    private final RacaVantagemPreDefinidaRepository racaVantagemRepository;
    private final RaridadeItemConfigRepository raridadeRepository;
    private final TipoItemConfigRepository tipoItemRepository;
    private final ItemConfigRepository itemRepository;
    private final KitConfigRepository kitRepository;
    private final ItemEfeitoRepository itemEfeitoRepository;
    private final RegraEfeitoItem regraEfeitoItem;
    private final ItemRequisitoRepository itemRequisitoRepository;
    private final HabilidadeConfigRepository habilidadeRepository;
    private final BadalarConfigRepository badalarRepository;
    private final NpcDificuldadeConfigRepository npcRepository;
    private final CompanheiroModeloConfigRepository companheiroModeloRepository;
    private final AtributoConfiguracaoService atributoService;
    private final BonusConfiguracaoService bonusService;
    private final SiglaValidationService siglaValidationService;
    private final FormulaEvaluatorService formulaEvaluatorService;
    private final EntityManager entityManager;
    private final Eventos eventos;
    private final PartesDoJogoService partesDoJogoService;
    private final CondicaoConfigRepository condicaoRepository;
    private final CondicaoConfiguracaoService condicaoService;
    private final NomesDosAlvos nomesDosAlvos;
    private final RegrasJogoService regrasJogoService;
    private final InfluenciaService influenciaService;
    private final br.com.hydroom.rpg.fichacontrolador.service.conflito.RegrasConflitoService regrasConflitoService;
    private final CargaService cargaService;
    private final TabelaNpcService tabelaNpcService;
    private final PercentualNpc percentualNpc;
    private final AuthorizationService autorizacao;

    /**
     * Exporta todas as configurações de um jogo.
     */
    public ConfigExportResponse exportar(Long jogoId) {
        Jogo jogo = buscarJogo(jogoId);
        verificarAcessoMestre(jogoId);
        return exportar(jogo);
    }

    /** O mesmo conteúdo, sem conferir quem pede: só para quem já conferiu o acesso ao jogo. */
    public ConfigExportResponse exportarSemConferirAcesso(Long jogoId) {
        return exportar(buscarJogo(jogoId));
    }

    private Jogo buscarJogo(Long jogoId) {
        return jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
    }

    private ConfigExportResponse exportar(Jogo jogo) {
        Long jogoId = jogo.getId();
        var listaAtributos = ativos(atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId));
        var listaTipos = ativos(tipoAptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId));
        var listaAptidoes = ativos(aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId));
        var listaBonus = ativos(bonusRepository.findByJogoIdOrderByOrdemExibicao(jogoId));
        var listaClasses = ativos(classeRepository.findByJogoIdOrderByOrdemExibicao(jogoId));
        var listaMembros = ativos(membroCorpoRepository.findByJogoIdOrderByOrdemExibicao(jogoId));
        var listaRacas = ativos(racaRepository.findByJogoIdOrderByOrdemExibicao(jogoId));
        var listaCategorias = ativos(categoriaRepository.findByJogoIdOrderByOrdemExibicao(jogoId));
        var listaVantagens = ativos(vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId));
        var listaRaridades = ativos(raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId));
        var listaTiposItem = ativos(tipoItemRepository.findByJogoIdOrderByOrdemExibicao(jogoId));
        var listaItens = ativos(itemRepository.findByJogoIdOrderByOrdemExibicao(jogoId));

        // id -> nome dos registros não excluídos, para exportar as referências
        var nomesAtributos = nomes(listaAtributos, AtributoConfig::getId, AtributoConfig::getNome);
        var nomesTipos = nomes(listaTipos, TipoAptidao::getId, TipoAptidao::getNome);
        var nomesAptidoes = nomes(listaAptidoes, AptidaoConfig::getId, AptidaoConfig::getNome);
        var nomesBonus = nomes(listaBonus, BonusConfig::getId, BonusConfig::getNome);
        var nomesClasses = nomes(listaClasses, ClassePersonagem::getId, ClassePersonagem::getNome);
        var nomesMembros = nomes(listaMembros, MembroCorpoConfig::getId, MembroCorpoConfig::getNome);
        var nomesRacas = nomes(listaRacas, Raca::getId, Raca::getNome);
        var nomesCategorias = nomes(listaCategorias, CategoriaVantagem::getId, CategoriaVantagem::getNome);
        var nomesVantagens = nomes(listaVantagens, VantagemConfig::getId, VantagemConfig::getNome);
        var nomesRaridades = nomes(listaRaridades, RaridadeItemConfig::getId, RaridadeItemConfig::getNome);
        var nomesTiposItem = nomes(listaTiposItem, TipoItemConfig::getId, TipoItemConfig::getNome);
        var nomesItens = nomes(listaItens, ItemConfig::getId, ItemConfig::getNome);

        var listaMoedas = moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoId);
        var nomesMoedas = nomes(listaMoedas, MoedaConfig::getId, MoedaConfig::getNome);
        var moedas = listaMoedas.stream()
                .map(m -> new ConfigExportResponse.MoedaExport(
                        m.getNome(), m.getCor(), m.getOrdemExibicao(), m.getRelacao(), m.isPrecoCatalogo()))
                .toList();

        var atributos = listaAtributos.stream()
                .map(a -> new ConfigExportResponse.AtributoExport(
                        a.getNome(), a.getAbreviacao(), a.getDescricao(),
                        a.getFormulaImpeto(), a.getDescricaoImpeto(),
                        a.getValorMinimo(), a.getValorMaximo(), a.getOrdemExibicao()))
                .toList();

        var tiposAptidao = listaTipos.stream()
                .map(t -> new ConfigExportResponse.TipoAptidaoExport(
                        t.getNome(), t.getDescricao(), t.getOrdemExibicao()))
                .toList();


        var bonus = listaBonus.stream()
                .map(b -> new ConfigExportResponse.BonusExport(
                        b.getNome(), b.getDescricao(), b.getSigla(),
                        b.getFormulaBase(), b.getOrdemExibicao()))
                .toList();

        var classes = listaClasses.stream()
                // Restrita só a raças excluídas não vai no arquivo: chegaria aberta a todos
                .filter(c -> {
                    boolean fica = c.getRacaIds().isEmpty() || c.getRacaIds().stream().anyMatch(nomesRacas::containsKey);
                    if (!fica) {
                        log.warn("Exportação do jogo {}: classe '{}' fica de fora, nenhuma raça dela existe mais",
                                jogoId, c.getNome());
                    }
                    return fica;
                })
                .map(c -> new ConfigExportResponse.ClasseExport(
                        c.getNome(), c.getDescricao(), c.getOrdemExibicao(),
                        porId(classeBonusRepository.findByClasseId(c.getId()), ClasseBonus::getId).stream()
                                .map(b -> new ConfigExportResponse.ClasseBonusExport(
                                        nome(nomesBonus, b.getBonus(), BonusConfig::getId), b.getValorPorNivel()))
                                .filter(b -> b.bonusNome() != null)
                                .toList(),
                        porId(classeAptidaoBonusRepository.findByClasseId(c.getId()), ClasseAptidaoBonus::getId).stream()
                                .map(b -> new ConfigExportResponse.ClasseAptidaoBonusExport(
                                        nome(nomesAptidoes, b.getAptidao(), AptidaoConfig::getId), b.getBonus()))
                                .filter(b -> b.aptidaoNome() != null)
                                .toList(),
                        ativos(classePontosRepository.findByClassePersonagemIdOrderByNivel(c.getId())).stream()
                                .map(p -> new ConfigExportResponse.PontosNivelExport(
                                        p.getNivel(), p.getPontosAtributo(), p.getPontosVantagem()))
                                .toList(),
                        ativos(classeVantagemRepository.findByClassePersonagemIdOrderByNivelAscIdAsc(c.getId())).stream()
                                .map(v -> new ConfigExportResponse.VantagemPreDefinidaExport(
                                        v.getNivel(), nome(nomesVantagens, v.getVantagemConfig(), VantagemConfig::getId)))
                                .filter(v -> v.vantagemNome() != null)
                                .toList(),
                        porId(equipamentoRepository.findByClasseId(c.getId()), ClasseEquipamentoInicial::getId).stream()
                                .map(e -> new ConfigExportResponse.EquipamentoInicialExport(
                                        nome(nomesItens, e.getItemConfig(), ItemConfig::getId),
                                        e.isObrigatorio(), e.getGrupoEscolha(), e.getQuantidade()))
                                .filter(e -> e.itemNome() != null)
                                .toList(),
                        dinheiroDoArquivo(dinheiroRepository.findByClasseId(c.getId()), nomesMoedas),
                        c.getRacaIds().stream().map(nomesRacas::get).filter(Objects::nonNull).toList(),
                        c.getInsolita()))
                .toList();

        var dadosProspeccao = ativos(dadoProspeccaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId)).stream()
                .map(d -> new ConfigExportResponse.DadoProspeccaoExport(
                        d.getNome(), d.getDescricao(), d.getNumeroFaces(), d.getOrdemExibicao()))
                .toList();

        var generos = ativos(generoRepository.findByJogoIdOrderByOrdemExibicao(jogoId)).stream()
                .map(g -> new ConfigExportResponse.GeneroExport(
                        g.getNome(), g.getDescricao(), g.getOrdemExibicao()))
                .toList();

        var indoles = ativos(indoleRepository.findByJogoIdOrderByOrdemExibicao(jogoId)).stream()
                .map(i -> new ConfigExportResponse.IndoleExport(
                        i.getNome(), i.getDescricao(), i.getOrdemExibicao()))
                .toList();

        var membrosCorpo = listaMembros.stream()
                .map(m -> new ConfigExportResponse.MembroCorpoExport(
                        m.getNome(), m.getPorcentagemVida(), m.getOrdemExibicao(), m.getPosicao()))
                .toList();

        var niveis = ativos(nivelRepository.findByJogoIdOrderByNivel(jogoId)).stream()
                .map(n -> new ConfigExportResponse.NivelExport(
                        n.getNivel(), n.getXpNecessaria(), n.getPontosAtributo(),
                        n.getPontosAptidao(), n.getLimitadorAtributo(), n.getPermitirRenascimento()))
                .toList();

        var presencas = ativos(presencaRepository.findByJogoIdOrderByOrdemExibicao(jogoId)).stream()
                .map(p -> new ConfigExportResponse.PresencaExport(
                        p.getNome(), p.getDescricao(), p.getOrdemExibicao()))
                .toList();

        var racas = listaRacas.stream()
                .map(r -> new ConfigExportResponse.RacaExport(
                        r.getNome(), r.getDescricao(), r.getOrdemExibicao(),
                        porId(racaBonusRepository.findByRacaId(r.getId()), RacaBonusAtributo::getId).stream()
                                .map(b -> new ConfigExportResponse.RacaBonusExport(
                                        nome(nomesAtributos, b.getAtributo(), AtributoConfig::getId), b.getBonus()))
                                .filter(b -> b.atributoNome() != null)
                                .toList(),
                        porId(racaClasseRepository.findByRacaId(r.getId()), RacaClassePermitida::getId).stream()
                                .map(c -> nome(nomesClasses, c.getClasse(), ClassePersonagem::getId))
                                .filter(Objects::nonNull)
                                .toList(),
                        ativos(racaPontosRepository.findByRacaIdOrderByNivel(r.getId())).stream()
                                .map(p -> new ConfigExportResponse.PontosNivelExport(
                                        p.getNivel(), p.getPontosAtributo(), p.getPontosVantagem()))
                                .toList(),
                        ativos(racaVantagemRepository.findByRacaIdOrderByNivelAscIdAsc(r.getId())).stream()
                                .map(v -> new ConfigExportResponse.VantagemPreDefinidaExport(
                                        v.getNivel(), nome(nomesVantagens, v.getVantagemConfig(), VantagemConfig::getId)))
                                .filter(v -> v.vantagemNome() != null)
                                .toList(),
                        aparenciaDe(r),
                        porId(racaEquipamentoRepository.findByRacaId(r.getId()), RacaEquipamentoInicial::getId).stream()
                                .map(e -> new ConfigExportResponse.EquipamentoInicialExport(
                                        nome(nomesItens, e.getItemConfig(), ItemConfig::getId),
                                        e.isObrigatorio(), e.getGrupoEscolha(), e.getQuantidade()))
                                .filter(e -> e.itemNome() != null)
                                .toList(),
                        dinheiroDoArquivo(dinheiroRepository.findByRacaId(r.getId()), nomesMoedas)))
                .toList();

        var vantagens = listaVantagens.stream()
                .map(v -> new ConfigExportResponse.VantagemExport(
                        v.getNome(), v.getDescricao(), v.getSigla(),
                        v.getNivelMaximo(), v.getFormulaCusto(),
                        v.getDescricaoEfeito(), v.getOrdemExibicao(), v.getTipoVantagem(),
                        nome(nomesCategorias, v.getCategoriaVantagem(), CategoriaVantagem::getId),
                        porId(efeitoRepository.findByVantagemConfigId(v.getId()), VantagemEfeito::getId).stream()
                                // efeito que aponta para configuração excluída fica de fora
                                .filter(e -> !perdeuAlvo(e.getAtributoAlvo(), nome(nomesAtributos, e.getAtributoAlvo(), AtributoConfig::getId))
                                        && !perdeuAlvo(e.getAptidaoAlvo(), nome(nomesAptidoes, e.getAptidaoAlvo(), AptidaoConfig::getId))
                                        && !perdeuAlvo(e.getBonusAlvo(), nome(nomesBonus, e.getBonusAlvo(), BonusConfig::getId))
                                        && !perdeuAlvo(e.getMembroAlvo(), nome(nomesMembros, e.getMembroAlvo(), MembroCorpoConfig::getId)))
                                .map(e -> new ConfigExportResponse.VantagemEfeitoExport(
                                        e.getTipoEfeito(),
                                        nome(nomesAtributos, e.getAtributoAlvo(), AtributoConfig::getId),
                                        nome(nomesAptidoes, e.getAptidaoAlvo(), AptidaoConfig::getId),
                                        nome(nomesBonus, e.getBonusAlvo(), BonusConfig::getId),
                                        nome(nomesMembros, e.getMembroAlvo(), MembroCorpoConfig::getId),
                                        e.getValorFixo(), e.getValorPorNivel(), e.getFormula(), e.getDescricaoEfeito(),
                                        e.getDadoNome(), e.getDadoFaces(), e.getDadoReinicia()))
                                .toList(),
                        porId(preRequisitoRepository.findByVantagemId(v.getId()), VantagemPreRequisito::getId).stream()
                                .filter(p -> !perdeuAlvo(p.getRequisito(), nome(nomesVantagens, p.getRequisito(), VantagemConfig::getId))
                                        && !perdeuAlvo(p.getRaca(), nome(nomesRacas, p.getRaca(), Raca::getId))
                                        && !perdeuAlvo(p.getClasse(), nome(nomesClasses, p.getClasse(), ClassePersonagem::getId))
                                        && !perdeuAlvo(p.getAtributo(), nome(nomesAtributos, p.getAtributo(), AtributoConfig::getId))
                                        && !perdeuAlvo(p.getAptidao(), nome(nomesAptidoes, p.getAptidao(), AptidaoConfig::getId))
                                        && !perdeuAlvo(p.getBonus(), nome(nomesBonus, p.getBonus(), BonusConfig::getId)))
                                .map(p -> new ConfigExportResponse.PreRequisitoExport(
                                        p.getTipo(),
                                        nome(nomesVantagens, p.getRequisito(), VantagemConfig::getId),
                                        nome(nomesRacas, p.getRaca(), Raca::getId),
                                        nome(nomesClasses, p.getClasse(), ClassePersonagem::getId),
                                        nome(nomesAtributos, p.getAtributo(), AtributoConfig::getId),
                                        nome(nomesAptidoes, p.getAptidao(), AptidaoConfig::getId),
                                        p.getNivelMinimo(), p.getValorMinimo(),
                                        nome(nomesBonus, p.getBonus(), BonusConfig::getId)))
                                .toList(),
                        v.getPermiteEscolhaJogador(), v.getPontosDevolvidos(), Boolean.TRUE.equals(v.getSoDeItem())))
                .toList();

        var requisitosPorAptidao = aptidaoRequisitoRepository.findByJogoId(jogoId).stream()
                .collect(Collectors.groupingBy(r -> r.getAptidaoConfig().getId()));
        var aptidoes = listaAptidoes.stream()
                .map(a -> new ConfigExportResponse.AptidaoExport(
                        a.getNome(), a.getDescricao(),
                        nome(nomesTipos, a.getTipoAptidao(), TipoAptidao::getId),
                        a.getOrdemExibicao(),
                        requisitosPorAptidao.getOrDefault(a.getId(), List.of()).stream()
                                .filter(p -> !perdeuAlvo(p.getRequisito(), nome(nomesVantagens, p.getRequisito(), VantagemConfig::getId))
                                        && !perdeuAlvo(p.getRaca(), nome(nomesRacas, p.getRaca(), Raca::getId))
                                        && !perdeuAlvo(p.getClasse(), nome(nomesClasses, p.getClasse(), ClassePersonagem::getId))
                                        && !perdeuAlvo(p.getAtributo(), nome(nomesAtributos, p.getAtributo(), AtributoConfig::getId))
                                        && !perdeuAlvo(p.getAptidao(), nome(nomesAptidoes, p.getAptidao(), AptidaoConfig::getId)))
                                .map(p -> new ConfigExportResponse.RequisitoDeAptidaoExport(
                                        p.getGrupo(), p.getTipo(),
                                        nome(nomesVantagens, p.getRequisito(), VantagemConfig::getId),
                                        nome(nomesRacas, p.getRaca(), Raca::getId),
                                        nome(nomesClasses, p.getClasse(), ClassePersonagem::getId),
                                        nome(nomesAtributos, p.getAtributo(), AtributoConfig::getId),
                                        nome(nomesAptidoes, p.getAptidao(), AptidaoConfig::getId),
                                        p.getNivelMinimo(), p.getValorMinimo()))
                                .toList()))
                .toList();

        var categorias = listaCategorias.stream()
                .map(c -> new ConfigExportResponse.CategoriaVantagemExport(
                        c.getNome(), c.getDescricao(), c.getCor(), c.getOrdemExibicao()))
                .toList();

        var pontosVantagem = ativos(pontosVantagemRepository.findByJogoIdOrderByNivel(jogoId)).stream()
                .map(p -> new ConfigExportResponse.PontosVantagemExport(p.getNivel(), p.getPontosGanhos()))
                .toList();

        var raridades = listaRaridades.stream()
                .map(r -> new ConfigExportResponse.RaridadeExport(
                        r.getNome(), r.getCor(), r.getOrdemExibicao(), r.isPodeJogadorAdicionar(),
                        r.getBonusAtributoMin(), r.getBonusAtributoMax(),
                        r.getBonusDerivadoMin(), r.getBonusDerivadoMax(), r.getDescricao()))
                .toList();

        var tiposItem = listaTiposItem.stream()
                .map(t -> new ConfigExportResponse.TipoItemExport(
                        t.getNome(), t.getCategoria(), t.getSubcategoria(), t.isRequerDuasMaos(),
                        t.getOrdemExibicao(), t.getDescricao()))
                .toList();

        var nomesCondicoes = nomes(ativos(condicaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId)),
                CondicaoConfig::getId, CondicaoConfig::getNome);
        var nomesHabilidades = nomes(ativos(habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId)),
                HabilidadeConfig::getId, HabilidadeConfig::getNome);

        var itens = listaItens.stream()
                .map(i -> new ConfigExportResponse.ItemExport(
                        i.getNome(),
                        nome(nomesRaridades, i.getRaridade(), RaridadeItemConfig::getId),
                        nome(nomesTiposItem, i.getTipo(), TipoItemConfig::getId),
                        i.getPeso(), i.getValor(), i.getDuracaoPadrao(), i.getNivelMinimo(),
                        i.getPropriedades(), i.getDescricao(), i.getOrdemExibicao(),
                        itemEfeitoRepository.findByItemConfigId(i.getId()).stream()
                                .filter(e -> !perdeuAlvo(e.getAtributoAlvo(), nome(nomesAtributos, e.getAtributoAlvo(), AtributoConfig::getId))
                                        && !perdeuAlvo(e.getAptidaoAlvo(), nome(nomesAptidoes, e.getAptidaoAlvo(), AptidaoConfig::getId))
                                        && !perdeuAlvo(e.getBonusAlvo(), nome(nomesBonus, e.getBonusAlvo(), BonusConfig::getId))
                                        && !perdeuAlvo(e.dadivaOuVazia().getVantagemAlvo(), nome(nomesVantagens, e.dadivaOuVazia().getVantagemAlvo(), VantagemConfig::getId))
                                        && !perdeuAlvo(e.dadivaOuVazia().getCondicaoAlvo(), nome(nomesCondicoes, e.dadivaOuVazia().getCondicaoAlvo(), CondicaoConfig::getId))
                                        && !perdeuAlvo(e.dadivaOuVazia().getHabilidadeAlvo(), nome(nomesHabilidades, e.dadivaOuVazia().getHabilidadeAlvo(), HabilidadeConfig::getId)))
                                .map(e -> new ConfigExportResponse.ItemEfeitoExport(
                                        e.getTipoEfeito(),
                                        nome(nomesAtributos, e.getAtributoAlvo(), AtributoConfig::getId),
                                        nome(nomesAptidoes, e.getAptidaoAlvo(), AptidaoConfig::getId),
                                        nome(nomesBonus, e.getBonusAlvo(), BonusConfig::getId),
                                        e.getValorFixo(), e.getFormula(), e.getDescricaoEfeito(), e.getAlvoFormula(),
                                        e.getDadoNome(), e.getDadoFaces(), e.getDadoQuantidade(),
                                        nome(nomesVantagens, e.dadivaOuVazia().getVantagemAlvo(), VantagemConfig::getId),
                                        e.dadivaOuVazia().getVantagemNivel(),
                                        nome(nomesCondicoes, e.dadivaOuVazia().getCondicaoAlvo(), CondicaoConfig::getId),
                                        nome(nomesHabilidades, e.dadivaOuVazia().getHabilidadeAlvo(), HabilidadeConfig::getId),
                                        habilidadePropria(e.dadivaOuVazia())))
                                .toList(),
                        itemRequisitoRepository.findByItemConfigId(i.getId()).stream()
                                .map(r -> new ConfigExportResponse.ItemRequisitoExport(
                                        r.getTipo(), r.getAlvo(), r.getValorMinimo()))
                                .toList(),
                        i.getTags(), i.getIcone()))
                .toList();

        var habilidades = exportarHabilidades(jogoId);

        var badalares = ativos(badalarRepository.findByJogoIdOrderByOrdemExibicao(jogoId)).stream()
                .map(b -> new ConfigExportResponse.BadalarExport(
                        b.getNome(), b.getDescricao(), b.getTipo(), b.getCustoAtivacao(), b.getCustoTurno(),
                        b.getBonusUsados(), b.getBonusConcedido(), b.getEfeitoEscala(), b.getContramedida(),
                        b.getTreino(), b.getOrdemExibicao()))
                .toList();

        var dificuldadesNpc = ativos(npcRepository.findByJogoIdOrderByOrdemExibicao(jogoId)).stream()
                .map(n -> new ConfigExportResponse.DificuldadeNpcExport(
                        n.getNome(), n.getDescricao(), n.getFoco(), n.getOrdemExibicao(),
                        ativos(n.getValoresAtributo()).stream()
                                .map(v -> new ConfigExportResponse.ValorAtributoExport(
                                        nome(nomesAtributos, v.getAtributoConfig(), AtributoConfig::getId), v.getValorBase()))
                                .filter(v -> v.atributoNome() != null)
                                .toList(),
                        percentualNpc.efetivo(n)))
                .toList();

        var modelosCompanheiro = ativos(companheiroModeloRepository.findByJogoIdOrderByOrdemExibicao(jogoId)).stream()
                .map(m -> new ConfigExportResponse.CompanheiroModeloExport(
                        m.getNome(), m.getDescricao(), m.getOrdemExibicao(),
                        ativos(m.getValoresAtributo()).stream()
                                .map(v -> new ConfigExportResponse.ModeloAtributoExport(
                                        nome(nomesAtributos, v.getAtributoConfig(), AtributoConfig::getId),
                                        v.getValorBase(), v.getPorNivel()))
                                .filter(v -> v.atributoNome() != null)
                                .toList()))
                .toList();

        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        var regras = new ConfigExportResponse.RegrasExport(
                partes.desligadas().stream()
                        .filter(p -> p != ParteDoJogo.INFLUENCIA && p != ParteDoJogo.BADALARES
                                && p != ParteDoJogo.MESA_ONLINE)
                        .map(Enum::name).sorted().toList(),
                partes.danoMembroAfetaVidaTotal(),
                regrasJogoService.faixasDeCarga(jogoId).stream()
                        .map(f -> new ConfigExportResponse.FaixaCargaExport(f.aPartirDe(), f.penalidades().stream()
                                .map(x -> new ConfigExportResponse.PenalidadeCargaExport(
                                        x.alvo(), x.alvoConfigId() == null ? null : x.alvoNome(), x.valor()))
                                .toList()))
                        .toList(),
                partes.modoCustoVantagem(),
                abreviacao(jogoId, partes.papeis().vida()),
                abreviacao(jogoId, partes.papeis().essencia()),
                abreviacao(jogoId, partes.papeis().carga()),
                partes.subirNivelRecupera(),
                partes.dadoTeste(),
                regrasJogoService.exportarEscada(jogoId),
                partes.evolucaoCompanheiro(),
                Objects.requireNonNullElse(partes.limiteCompanheiros(), 0),
                tabelaNpcService.exportar(jogoId),
                new ConfigExportResponse.InfluenciaExport(partes.ligada(ParteDoJogo.INFLUENCIA),
                        influenciaService.configGravada(jogoId)),
                partes.ligada(ParteDoJogo.BADALARES) ? true : null,
                partes.danoExcedenteContinua(),
                partes.entregaHabilidade(),
                regrasConflitoService.configGravada(jogoId),
                partes.jogadoresPassamItens(),
                partes.renascidoCumpreNivelDoItem(),
                partes.jogadorRedistribuiPontos(),
                partes.modoPegarItem(),
                partes.jogadorSomaDinheiro(),
                partes.jogadorCuraTudo(),
                partes.jogadorVeItensDoMestre(),
                partes.numeroSorteTravado());

        log.info("Configurações exportadas do jogo ID={}", jogoId);
        return new ConfigExportResponse(
                jogo.getNome(),
                atributos, tiposAptidao, aptidoes, bonus, classes,
                dadosProspeccao, generos, indoles, membrosCorpo, niveis,
                presencas, racas, vantagens,
                categorias, pontosVantagem, raridades, tiposItem, itens, habilidades, dificuldadesNpc,
                regras, moedas, exportarCondicoes(jogoId), modelosCompanheiro, exportarKits(jogoId), badalares
        );
    }

    /**
     * Importa configurações para um jogo destino.
     * Ignora itens cujo nome já existe no jogo (sem sobrescrever) e restaura os excluídos: o usado por
     * ficha volta como estava. Os sub-recursos só são criados para os itens criados ou atualizados aqui. Sigla, ímpeto, bônus e fórmula de item são validados como no cadastro;
     * custo de vantagem e efeito customizado são copiados como estão na origem.
     */
    @Transactional
    public List<String> importar(Long jogoId, ConfigImportRequest request) {
        autorizacao.exigirPessoa();
        Jogo jogo = jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));

        verificarAcessoMestre(jogoId);

        // Atributos
        for (var item : request.atributos()) {
            AtributoConfig dados = AtributoConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .abreviacao(item.abreviacao())
                    .descricao(item.descricao())
                    .formulaImpeto(item.formulaImpeto())
                    .descricaoImpeto(item.descricaoImpeto())
                    .valorMinimo(ou(item.valorMinimo(), 0))
                    .valorMaximo(ou(item.valorMaximo(), 999))
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build();
            gravar(AtributoConfig.class, jogoId, "nome", item.nome(), item, "abreviacao", item.abreviacao(), dados,
                    atributoService::criar, id -> {
                        siglaValidationService.validarSiglaDisponivel(dados.getAbreviacao(), jogoId, id, TipoSigla.ATRIBUTO);
                        atributoService.atualizar(id, dados);
                    });
        }

        // TiposAptidao

        for (var item : request.tiposAptidao()) {
            String nome = nomeDoTipoDeAptidao(jogoId, item.nome());
            gravar(TipoAptidao.class, jogoId, "nome", nome, item, TipoAptidao.builder()
                    .jogo(jogo)
                    .nome(nome)
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), tipoAptidaoRepository::save);
        }

        var tipos = porNome(tipoAptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId), TipoAptidao::getNome);

        // Aptidoes (as condições vêm depois de vantagens, classes e raças)
        Map<AptidaoConfig, ConfigExportResponse.AptidaoExport> aptidoesNovas = new LinkedHashMap<>();
        for (var item : request.aptidoes()) {
            TipoAptidao tipo = buscar(tipos, nomeDoTipoDeAptidao(jogoId, item.tipoAptidaoNome()));
            if (tipo == null) {
                log.warn("TipoAptidao '{}' não encontrado no jogo {}, aptidão '{}' ignorada.",
                        item.tipoAptidaoNome(), jogoId, item.nome());
                continue;
            }
            gravar(AptidaoConfig.class, jogoId, "nome", item.nome(), item, AptidaoConfig.builder()
                    .jogo(jogo)
                    .tipoAptidao(tipo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), aptidaoRepository::save)
                    .ifPresent(gravada -> aptidoesNovas.put(gravada, item));
        }

        // Bonus (depois dos atributos: a fórmula usa as siglas deles)
        for (var item : request.bonus()) {
            BonusConfig dados = BonusConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .sigla(item.sigla())
                    .formulaBase(item.formulaBase())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build();
            gravar(BonusConfig.class, jogoId, "nome", item.nome(), item, "sigla", item.sigla(), dados,
                    bonusService::criar, id -> {
                        siglaValidationService.validarSiglaDisponivel(dados.getSigla(), jogoId, id, TipoSigla.BONUS);
                        bonusService.atualizar(id, dados);
                    });
        }

        // Moedas (antes de classes e raças, que as citam no dinheiro inicial)
        List<String> avisosDeMoeda = new ArrayList<>();
        Precos precos = importarMoedas(jogo, request.moedas(),
                request.itens().stream().map(ConfigExportResponse.ItemExport::valor).filter(Objects::nonNull).toList(),
                avisosDeMoeda);
        moedaService.recalcular(jogoId);

        // Classes

        Map<ClassePersonagem, ConfigExportResponse.ClasseExport> classesNovas = new LinkedHashMap<>();
        for (var item : request.classes()) {
            gravar(ClassePersonagem.class, jogoId, "nome", item.nome(), item, ClassePersonagem.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .insolita(item.insolita())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), classeRepository::save)
                    .ifPresent(gravada -> classesNovas.put(gravada, item));
        }

        // DadosProspeccao

        for (var item : request.dadosProspeccao()) {
            gravar(DadoProspeccaoConfig.class, jogoId, "nome", item.nome(), item, DadoProspeccaoConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .numeroFaces(item.numeroFaces())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), dadoProspeccaoRepository::save);
        }

        // Generos

        for (var item : request.generos()) {
            gravar(GeneroConfig.class, jogoId, "nome", item.nome(), item, GeneroConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), generoRepository::save);
        }

        // Indoles

        for (var item : request.indoles()) {
            gravar(IndoleConfig.class, jogoId, "nome", item.nome(), item, IndoleConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), indoleRepository::save);
        }

        // MembrosCorpo

        for (var item : request.membrosCorpo()) {
            gravar(MembroCorpoConfig.class, jogoId, "nome", item.nome(), item, MembroCorpoConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .porcentagemVida(item.porcentagemVida())
                    .posicao(item.posicao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), membroCorpoRepository::save);
        }

        // Niveis

        for (var item : request.niveis()) {
            gravar(NivelConfig.class, jogoId, "nivel", item.nivel(), item, NivelConfig.builder()
                    .jogo(jogo)
                    .nivel(item.nivel())
                    .xpNecessaria(item.xpNecessaria())
                    .pontosAtributo(ou(item.pontosAtributo(), 3))
                    .pontosAptidao(ou(item.pontosAptidao(), 3))
                    .limitadorAtributo(item.limitadorAtributo())
                    .permitirRenascimento(ou(item.permitirRenascimento(), false))
                    .build(), nivelRepository::save);
        }

        // Presencas

        for (var item : request.presencas()) {
            gravar(PresencaConfig.class, jogoId, "nome", item.nome(), item, PresencaConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), presencaRepository::save);
        }

        // Racas

        Map<Raca, ConfigExportResponse.RacaExport> racasNovas = new LinkedHashMap<>();
        for (var item : request.racas()) {
            gravar(Raca.class, jogoId, "nome", item.nome(), item, comAparencia(Raca.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), aparenciaConferida(item)), racaRepository::save)
                    .ifPresent(gravada -> racasNovas.put(gravada, item));
        }

        ligarRacasDasClasses(jogoId, classesNovas);

        // Categorias de vantagem
        for (var item : request.categoriasVantagem()) {
            gravar(CategoriaVantagem.class, jogoId, "nome", item.nome(), item, CategoriaVantagem.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .cor(item.cor())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), categoriaRepository::save);
        }
        var categorias = porNome(categoriaRepository.findByJogoIdOrderByOrdemExibicao(jogoId), CategoriaVantagem::getNome);

        // Vantagens
        Map<VantagemConfig, ConfigExportResponse.VantagemExport> vantagensNovas = new LinkedHashMap<>();
        for (var item : request.vantagens()) {
            Integer devolvidos = item.pontosDevolvidos();
            if (devolvidos != null && (devolvidos < 0 || devolvidos > 100)) {
                throw new ValidationException(
                        "Pontos devolvidos de '" + item.nome() + "': use um valor de 0 a 100");
            }
            VantagemConfig dados = VantagemConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .sigla(item.sigla())
                    .nivelMaximo(item.tipoVantagem() == TipoVantagem.TITULO ? 1 : ou(item.nivelMaximo(), 10))
                    // Desvantagem não tem custo, diga o arquivo o que disser
                    .formulaCusto(item.tipoVantagem() == TipoVantagem.DESVANTAGEM
                            || item.tipoVantagem() == TipoVantagem.TITULO ? "0" : item.formulaCusto())
                    .descricaoEfeito(item.descricaoEfeito())
                    .tipoVantagem(ou(item.tipoVantagem(), TipoVantagem.VANTAGEM))
                    .permiteEscolhaJogador(item.permiteEscolhaJogador())
                    .pontosDevolvidos(item.pontosDevolvidos())
                    .soDeItem(item.soDeItem())
                    .categoriaVantagem(buscar(categorias, item.categoriaNome()))
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build();
            // custo vai como está na origem: o padrão usa variáveis que o cadastro não aceita
            gravar(VantagemConfig.class, jogoId, "nome", item.nome(), item, "sigla", item.sigla(), dados,
                    nova -> {
                        siglaValidationService.validarSiglaDisponivel(item.sigla(), jogoId, null, TipoSigla.VANTAGEM);
                        return vantagemRepository.save(nova);
                    },
                    id -> siglaValidationService.validarSiglaDisponivel(dados.getSigla(), jogoId, id, TipoSigla.VANTAGEM))
                    .ifPresent(gravada -> vantagensNovas.put(gravada, item));
        }

        // Pontos de vantagem por nível

        for (var item : request.pontosVantagem()) {
            gravar(PontosVantagemConfig.class, jogoId, "nivel", item.nivel(), item, PontosVantagemConfig.builder()
                    .jogo(jogo)
                    .nivel(item.nivel())
                    .pontosGanhos(ou(item.pontosGanhos(), 1))
                    .build(), pontosVantagemRepository::save);
        }

        // Raridades, tipos de item e itens
        for (var item : request.raridades()) {
            gravar(RaridadeItemConfig.class, jogoId, "nome", item.nome(), item, RaridadeItemConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .cor(item.cor())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .podeJogadorAdicionar(ou(item.podeJogadorAdicionar(), false))
                    .bonusAtributoMin(item.bonusAtributoMin())
                    .bonusAtributoMax(item.bonusAtributoMax())
                    .bonusDerivadoMin(item.bonusDerivadoMin())
                    .bonusDerivadoMax(item.bonusDerivadoMax())
                    .descricao(item.descricao())
                    .build(), raridadeRepository::save);
        }
        var raridades = porNome(raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId), RaridadeItemConfig::getNome);
        for (var item : request.tiposItem()) {
            gravar(TipoItemConfig.class, jogoId, "nome", item.nome(), item, TipoItemConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .categoria(item.categoria())
                    .subcategoria(item.subcategoria())
                    .requerDuasMaos(ou(item.requerDuasMaos(), false))
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .descricao(item.descricao())
                    .build(), tipoItemRepository::save);
        }
        var tiposItem = porNome(tipoItemRepository.findByJogoIdOrderByOrdemExibicao(jogoId), TipoItemConfig::getNome);
        Map<ItemConfig, ConfigExportResponse.ItemExport> itensNovos = new LinkedHashMap<>();
        PrecosDosItens precosDosItens = new PrecosDosItens(precos);
        for (var item : request.itens()) {
            RaridadeItemConfig raridade = buscar(raridades, item.raridadeNome());
            TipoItemConfig tipo = buscar(tiposItem, item.tipoNome());
            if (raridade == null || tipo == null) {
                log.warn("Item '{}' ignorado: raridade '{}' ou tipo '{}' não encontrado.",
                        item.nome(), item.raridadeNome(), item.tipoNome());
                continue;
            }
            gravar(ItemConfig.class, jogoId, "nome", item.nome(), item, ItemConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .raridade(raridade)
                    .tipo(tipo)
                    .peso(item.peso())
                    .valor(precosDosItens.converter(item.valor()))
                    .duracaoPadrao(item.duracaoPadrao())
                    .nivelMinimo(ou(item.nivelMinimo(), 1))
                    .propriedades(item.propriedades())
                    .descricao(item.descricao())
                    .icone(item.icone())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .tags(Tags.limpar(item.tags()))
                    .build(), itemRepository::save)
                    .ifPresent(gravado -> {
                        itensNovos.put(gravado, item);
                        precosDosItens.anotar(gravado, item.valor());
                    });
        }
        var itens = porNome(itemRepository.findByJogoIdOrderByOrdemExibicao(jogoId), ItemConfig::getNome);
        importarKits(jogo, request.kits(), itens);

        // Sub-recursos: agora que tudo existe, resolver as referências por nome
        var atributos = porNome(atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId), AtributoConfig::getNome);
        var aptidoes = porNome(aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId), AptidaoConfig::getNome);
        var bonus = porNome(bonusRepository.findByJogoIdOrderByOrdemExibicao(jogoId), BonusConfig::getNome);
        var membros = porNome(membroCorpoRepository.findByJogoIdOrderByOrdemExibicao(jogoId), MembroCorpoConfig::getNome);
        var classes = porNome(classeRepository.findByJogoIdOrderByOrdemExibicao(jogoId), ClassePersonagem::getNome);
        var racas = porNome(racaRepository.findByJogoIdOrderByOrdemExibicao(jogoId), Raca::getNome);
        var vantagens = porNome(vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId), VantagemConfig::getNome);

        var moedas = porNome(moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoId), MoedaConfig::getNome);
        classesNovas.forEach((classe, item) ->
                importarDinheiro(item.dinheiroInicial(), moedas, jogoId, classe.getId(), null));
        racasNovas.forEach((raca, item) ->
                importarDinheiro(item.dinheiroInicial(), moedas, jogoId, null, raca.getId()));
        vantagensNovas.forEach((vantagem, item) -> importarSubRecursosDeVantagem(
                vantagem, item, atributos, aptidoes, bonus, membros, vantagens, racas, classes));
        classesNovas.forEach((classe, item) -> importarSubRecursosDeClasse(
                classe, item, bonus, aptidoes, vantagens, itens));
        racasNovas.forEach((raca, item) -> importarSubRecursosDeRaca(raca, item, atributos, classes, vantagens, itens));
        aptidoesNovas.forEach((aptidao, item) -> importarRequisitosDeAptidao(
                aptidao, item, vantagens, racas, classes, atributos, aptidoes));

        importarHabilidades(jogo, request.habilidades());

        for (var item : lista(request.badalares())) {
            gravar(BadalarConfig.class, jogoId, "nome", item.nome(), item, BadalarConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .tipo(ou(item.tipo(), TipoBadalar.FUNDAMENTAL))
                    .custoAtivacao(HabilidadeConfigService.semZero(item.custoAtivacao()))
                    .custoTurno(HabilidadeConfigService.semZero(item.custoTurno()))
                    .bonusUsados(item.bonusUsados())
                    .bonusConcedido(item.bonusConcedido())
                    .efeitoEscala(item.efeitoEscala())
                    .contramedida(item.contramedida())
                    .treino(item.treino())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), badalarRepository::save);
        }

        importarCondicoes(jogo, request.condicoes());

        // Depois das habilidades e das condições: o item pode dar qualquer uma delas
        var condicoes = porNome(condicaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId), CondicaoConfig::getNome);
        var habilidadesDoJogo = porNome(habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId),
                HabilidadeConfig::getNome);
        itensNovos.forEach((novo, item) -> importarSubRecursosDeItem(novo, item, atributos, aptidoes, bonus,
                vantagens, condicoes, habilidadesDoJogo));

        // Dificuldades de NPC
        for (var item : request.dificuldadesNpc()) {
            gravar(NpcDificuldadeConfig.class, jogoId, "nome", item.nome(), item, NpcDificuldadeConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .foco(item.foco())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .percentual(item.percentual())
                    .build(), npcRepository::save)
                    .ifPresent(dificuldade -> {
                        for (var valor : lista(item.valoresAtributo())) {
                            AtributoConfig atributo = buscar(atributos, valor.atributoNome());
                            if (atributo != null) {
                                dificuldade.getValoresAtributo().add(NpcDificuldadeAtributo.builder()
                                        .npcDificuldadeConfig(dificuldade)
                                        .atributoConfig(atributo)
                                        .valorBase(valor.valorBase())
                                        .build());
                            }
                        }
                    });
        }

        for (var item : request.modelosCompanheiro()) {
            gravar(CompanheiroModeloConfig.class, jogoId, "nome", item.nome(), item, CompanheiroModeloConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), companheiroModeloRepository::save)
                    .ifPresent(modelo -> {
                        for (var valor : lista(item.valoresAtributo())) {
                            AtributoConfig atributo = buscar(atributos, valor.atributoNome());
                            if (atributo != null) {
                                modelo.getValoresAtributo().add(CompanheiroModeloAtributo.builder()
                                        .companheiroModeloConfig(modelo)
                                        .atributoConfig(atributo)
                                        .valorBase(ou(valor.valorBase(), 0))
                                        .porNivel(ou(valor.porNivel(), 0))
                                        .build());
                            }
                        }
                    });
        }

        importarRegras(jogoId, request.regras());

        log.info("Configurações importadas para o jogo ID={}", jogoId);
        eventos.regras(jogoId);

        avisosDeMoeda.addAll(precosDosItens.avisos());
        return avisosDeMoeda;
    }

    private List<ConfigExportResponse.CondicaoExport> exportarCondicoes(Long jogoId) {
        Map<AlvoEfeito, Map<Long, String>> nomes = nomesDosAlvos.doJogo(jogoId);
        return condicaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .map(c -> new ConfigExportResponse.CondicaoExport(
                        c.getNome(), c.getDescricao(), c.getCor(), c.getDuracaoTipo(), c.getDuracaoRodadas(),
                        c.getAcumula(), c.getJogadorPodeAplicar(), c.getDanoPorRodada(), c.getOrdemExibicao(),
                        c.getEfeitos().stream()
                                .map(e -> new ConfigExportResponse.EfeitoCondicaoExport(e.getAlvo(),
                                        e.getAlvo().temConfig()
                                                ? nomes.get(e.getAlvo()).get(e.getAlvoConfigId()) : null,
                                        e.getValor()))
                                .filter(e -> !e.alvo().temConfig() || e.alvoNome() != null)
                                .toList()))
                .toList();
    }

    /** O alvo liga pelo nome; o que não existe no destino fica de fora. */
    private void importarCondicoes(Jogo jogo, List<ConfigExportResponse.CondicaoExport> arquivo) {
        if (arquivo.isEmpty()) {
            return;
        }
        Map<AlvoEfeito, Map<Long, String>> nomes = nomesDosAlvos.doJogo(jogo.getId());
        for (var item : arquivo) {
            List<EfeitoAlvo> efeitos = new ArrayList<>();
            for (var efeito : lista(item.efeitos())) {
                if (efeito.alvo() == null) {
                    throw new BusinessException(ValidationMessages.Condicao.ARQUIVO_EFEITO_SEM_ALVO);
                }
                Long alvoId = efeito.alvo().temConfig()
                        ? nomes.get(efeito.alvo()).entrySet().stream()
                                .filter(a -> a.getValue().equalsIgnoreCase(efeito.alvoNome()))
                                .map(Map.Entry::getKey).findFirst().orElse(null)
                        : null;
                if (!efeito.alvo().temConfig() || alvoId != null) {
                    efeitos.add(new EfeitoAlvo(efeito.alvo(), alvoId, ou(efeito.valor(), 0)));
                }
            }
            CondicaoConfig dados = CondicaoConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .cor(item.cor())
                    .duracaoTipo(item.duracaoTipo())
                    .duracaoRodadas(item.duracaoRodadas())
                    .acumula(ou(item.acumula(), false))
                    .jogadorPodeAplicar(ou(item.jogadorPodeAplicar(), false))
                    .danoPorRodada(item.danoPorRodada())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .efeitos(efeitos)
                    .build();
            condicaoService.conferir(dados);
            gravar(CondicaoConfig.class, jogo.getId(), "nome", item.nome(), item, dados, condicaoRepository::save)
                    // Restaurada: só troca os efeitos se o arquivo os traz
                    .filter(salva -> salva != dados && item.efeitos() != null)
                    .ifPresent(restaurada -> {
                        restaurada.getEfeitos().clear();
                        restaurada.getEfeitos().addAll(dados.getEfeitos());
                    });
        }
    }

    /** O arquivo manda em todas as partes; sem as regras nele, nada muda. */
    private void importarRegras(Long jogoId, ConfigExportResponse.RegrasExport regras) {
        if (regras == null) {
            return;
        }
        Map<ParteDoJogo, Boolean> partes = null;
        if (regras.partesDesligadas() != null) {
            partes = new EnumMap<>(ParteDoJogo.class);
            for (ParteDoJogo parte : ParteDoJogo.values()) {
                partes.put(parte, !regras.partesDesligadas().contains(parte.name()));
            }
            // Opcionais: arquivo antigo não as cita entre as desligadas e não pode ligá-las
            partes.remove(ParteDoJogo.INFLUENCIA);
            partes.remove(ParteDoJogo.BADALARES);
            // A mesa online não viaja no arquivo
            partes.remove(ParteDoJogo.MESA_ONLINE);
        }
        if (regras.influencia() != null) {
            if (partes == null) {
                partes = new EnumMap<>(ParteDoJogo.class);
            }
            partes.put(ParteDoJogo.INFLUENCIA, regras.influencia().ligada());
            if (regras.influencia().config() != null) {
                influenciaService.gravarConfig(jogoId, regras.influencia().config());
            }
        }
        if (regras.conflito() != null) {
            regrasConflitoService.importar(jogoId, regras.conflito());
        }
        if (Boolean.TRUE.equals(regras.badalaresLigados())) {
            if (partes == null) {
                partes = new EnumMap<>(ParteDoJogo.class);
            }
            partes.put(ParteDoJogo.BADALARES, true);
        }
        regrasJogoService.atualizar(jogoId,
                new AtualizarRegrasJogoRequest(partes, regras.danoMembroAfetaVidaTotal(),
                        regras.modoCustoVantagem(),
                        atributoId(jogoId, regras.atributoVida()),
                        atributoId(jogoId, regras.atributoEssencia()),
                        atributoId(jogoId, regras.atributoCarga()),
                        regras.subirNivelRecupera(),
                        regras.dadoTeste(),
                        regras.evolucaoCompanheiro(),
                        regras.limiteCompanheiros(),
                        null,
                        regras.danoExcedenteContinua(),
                        regras.entregaHabilidade(),
                        regras.jogadoresPassamItens(),
                        regras.renascidoCumpreNivelDoItem(),
                        regras.jogadorRedistribuiPontos(),
                        regras.modoPegarItem(),
                        regras.jogadorSomaDinheiro(),
                        regras.jogadorCuraTudo(),
                        regras.jogadorVeItensDoMestre(),
                        regras.numeroSorteTravado()));
        if (regras.faixasCarga() != null) {
            importarFaixas(jogoId, regras.faixasCarga());
        }
        regrasJogoService.importarEscada(jogoId, regras.renascimento());
        tabelaNpcService.importar(jogoId, regras.tabelaNpc());
    }

    private String abreviacao(Long jogoId, Long atributoId) {
        return atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(a -> a.getId().equals(atributoId))
                .map(AtributoConfig::getAbreviacao)
                .findFirst().orElse(null);
    }

    /** Abreviação que o jogo não tem fica de fora. */
    private Long atributoId(Long jogoId, String abreviacao) {
        if (abreviacao == null) {
            return null;
        }
        return atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(a -> abreviacao.equalsIgnoreCase(a.getAbreviacao()))
                .map(AtributoConfig::getId)
                .findFirst().orElse(null);
    }

    /** Alvo que o jogo não tem fica de fora, e faixa sem penalidade também. */
    private void importarFaixas(Long jogoId, List<ConfigExportResponse.FaixaCargaExport> faixas) {
        var alvos = cargaService.nomesDosAlvos(jogoId);
        List<FaixasCargaRequest.Faixa> pedido = new ArrayList<>();
        for (var faixa : faixas) {
            List<FaixasCargaRequest.Penalidade> penalidades = new ArrayList<>();
            for (var x : lista(faixa.penalidades())) {
                if (x.alvo() == null) {
                    throw new BusinessException("Há uma penalidade de carga sem alvo no arquivo.");
                }
                Long id = x.alvo().temConfig()
                        ? alvos.get(x.alvo()).entrySet().stream()
                                .filter(a -> a.getValue().equalsIgnoreCase(x.alvoNome()))
                                .map(Map.Entry::getKey).findFirst().orElse(null)
                        : null;
                if (!x.alvo().temConfig() || id != null) {
                    penalidades.add(new FaixasCargaRequest.Penalidade(x.alvo(), id, x.valor()));
                }
            }
            if (!penalidades.isEmpty()) {
                pedido.add(new FaixasCargaRequest.Faixa(faixa.aPartirDe(), penalidades));
            }
        }
        regrasJogoService.salvarFaixasDeCarga(jogoId, new FaixasCargaRequest(pedido));
    }

    /** Sub-registros de um registro restaurado, por campo do arquivo: só são trocados os que o arquivo traz. */
    private static final Map<Class<?>, Map<String, String>> SUB_REGISTROS = Map.of(
            VantagemConfig.class, Map.of(
                    "efeitos", "vantagem_efeito.vantagem_config_id",
                    "preRequisitos", "vantagem_pre_requisitos.vantagem_id"),
            ClassePersonagem.class, Map.of(
                    "bonus", "classe_bonus.classe_id",
                    "aptidaoBonus", "classe_aptidao_bonus.classe_id",
                    "pontos", "classe_pontos_config.classe_personagem_id",
                    "vantagensPreDefinidas", "classe_vantagem_predefinida.classe_personagem_id",
                    "equipamentosIniciais", "classe_equipamentos_iniciais.classe_id",
                    "dinheiroInicial", "dinheiro_inicial.classe_id"),
            Raca.class, Map.of(
                    "bonusAtributos", "raca_bonus_atributos.raca_id",
                    "classesPermitidas", "raca_classes_permitidas.raca_id",
                    "pontos", "raca_pontos_config.raca_id",
                    "vantagensPreDefinidas", "raca_vantagem_predefinida.raca_id",
                    "equipamentosIniciais", "raca_equipamentos_iniciais.raca_id",
                    "dinheiroInicial", "dinheiro_inicial.raca_id"),
            ItemConfig.class, Map.of(
                    "efeitos", "item_efeitos.item_config_id",
                    "requisitos", "item_requisitos.item_config_id"),
            KitConfig.class, Map.of("pecas", "kit_item.kit_id"),
            NpcDificuldadeConfig.class, Map.of(
                    "valoresAtributo", "npc_dificuldade_atributo.npc_dificuldade_config_id"),
            CompanheiroModeloConfig.class, Map.of(
                    "valoresAtributo", "companheiro_modelo_atributo.companheiro_modelo_config_id"),
            CondicaoConfig.class, Map.of(
                    "efeitos", "condicao_efeitos.condicao_config_id"),
            AptidaoConfig.class, Map.of(
                    "requisitos", "aptidao_requisitos.aptidao_config_id"));

    /**
     * Condição "alguma ficha do jogo usa o registro :id". Atributo, aptidão, bônus, membro e dado existem
     * em toda ficha, então só contam com valor distribuído (D-09). Tipos ausentes não ligam com ficha.
     */
    private static final Map<Class<?>, String> USO_EM_FICHA = Map.ofEntries(
            Map.entry(AtributoConfig.class, usoEm("ficha_atributos x",
                    "x.atributo_config_id = :id and (x.base <> 0 or x.nivel <> 0)")),
            Map.entry(AptidaoConfig.class, usoEm("ficha_aptidoes x",
                    "x.aptidao_config_id = :id and (x.base <> 0 or x.sorte <> 0)")),
            Map.entry(TipoAptidao.class, usoEm("ficha_aptidoes x join aptidao_config c on c.id = x.aptidao_config_id",
                    "c.tipo_aptidao_id = :id and (x.base <> 0 or x.sorte <> 0)")),
            Map.entry(BonusConfig.class, usoEm("ficha_bonus x",
                    "x.bonus_config_id = :id and (x.gloria <> 0 or x.outros <> 0)")),
            Map.entry(MembroCorpoConfig.class, usoEm("ficha_vida_membros x",
                    "x.membro_corpo_config_id = :id and x.dano_recebido <> 0")),
            // Do Mestre ou ganho na sessão que ainda vale (o ganho pode não ter linha em ficha_prospeccao)
            Map.entry(DadoProspeccaoConfig.class, fichaCom("(exists (select 1 from ficha_prospeccao x "
                    + "where x.ficha_id = f.id and x.deleted_at is null and x.dado_prospeccao_config_id = :id "
                    + "and x.quantidade <> 0) or exists (select 1 from ficha_prospeccao_ganhos g "
                    + "where g.ficha_id = f.id and g.dado_prospeccao_config_id = :id "
                    + "and coalesce(g.desfeito, false) = false and g.sessao >= (select coalesce(max(s.id), 0) "
                    + "from sessoes_encerradas s where s.jogo_id = f.jogo_id and s.desfeita = false "
                    + "and s.perdeu = true)))")),
            Map.entry(VantagemConfig.class, usoEm("ficha_vantagens x", "x.vantagem_config_id = :id")),
            Map.entry(HabilidadeConfig.class, usoEm("ficha_habilidades x", "x.habilidade_config_id = :id")),
            Map.entry(CondicaoConfig.class, usoEm("ficha_condicoes x", "x.condicao_config_id = :id")),
            Map.entry(CategoriaVantagem.class,
                    usoEm("ficha_vantagens x join vantagem_config c on c.id = x.vantagem_config_id",
                            "c.categoria_vantagem_id = :id")),
            Map.entry(ItemConfig.class, usoEm("ficha_itens x", "x.item_config_id = :id")),
            Map.entry(MoedaConfig.class, "select count(*) from ficha_moedas x join fichas f on f.id = x.ficha_id "
                    + "where f.deleted_at is null and x.moeda_id = :id and x.quantidade <> 0"),
            Map.entry(RaridadeItemConfig.class,
                    usoEm("ficha_itens x left join item_configs c on c.id = x.item_config_id",
                            "(x.raridade_id = :id or c.raridade_id = :id)")),
            Map.entry(TipoItemConfig.class, usoEm("ficha_itens x join item_configs c on c.id = x.item_config_id",
                    "c.tipo_id = :id")),
            Map.entry(ClassePersonagem.class, fichaCom("f.classe_id = :id")),
            Map.entry(Raca.class, fichaCom("f.raca_id = :id")),
            Map.entry(GeneroConfig.class, fichaCom("f.genero_id = :id")),
            Map.entry(IndoleConfig.class, fichaCom("f.indole_id = :id")),
            Map.entry(PresencaConfig.class, fichaCom("f.presenca_id = :id")),
            // nível e pontos de vantagem acumulam: valem para toda ficha naquele nível ou acima
            Map.entry(NivelConfig.class, fichaCom("exists (select 1 from niveis_config c "
                    + "where c.id = :id and c.jogo_id = f.jogo_id and f.nivel >= c.nivel)")),
            Map.entry(PontosVantagemConfig.class, fichaCom("exists (select 1 from pontos_vantagem_config c "
                    + "where c.id = :id and c.jogo_id = f.jogo_id and f.nivel >= c.nivel)")));

    private static String fichaCom(String condicao) {
        return "select count(*) from fichas f where f.deleted_at is null and " + condicao;
    }

    private static String usoEm(String origem, String condicao) {
        return "select count(*) from " + origem + " join fichas f on f.id = x.ficha_id "
                + "where f.deleted_at is null and x.deleted_at is null and " + condicao;
    }

    /** Campos que a restauração não sobrescreve: identidade, auditoria e coleções. */
    private static final String[] CAMPOS_PRESERVADOS = {
            "id", "createdAt", "updatedAt", "createdBy", "updatedBy", "deletedAt",
            "preRequisitos", "efeitos", "requisitos", "bonusConfig", "aptidaoBonus", "pontosConfig",
            "vantagensPreDefinidas", "bonusAtributos", "classesPermitidas", "valoresAtributo", "pecas"};

    /**
     * As quatro padrão intactas dão lugar à lista do arquivo. Havendo outra coisa, a de mesmo nome fica
     * como está e as novas entram no fim, sem valor fixo, para não mudar quanto as outras valem.
     */
    /** Quanto o número do arquivo vale na moeda dos preços do jogo: {@code vezes / por}. */
    private record Razao(BigInteger vezes, BigInteger por) {
        static final Razao IGUAL = de(1, 1);

        static Razao de(long vezes, long por) {
            return new Razao(BigInteger.valueOf(vezes), BigInteger.valueOf(por));
        }

        /** Para cima e nunca abaixo de 1, como em "Trazer itens do padrão". */
        BigInteger converter(int valor) {
            BigInteger[] parte = BigInteger.valueOf(valor).multiply(vezes).divideAndRemainder(por);
            BigInteger teto = parte[1].signum() == 0 ? parte[0] : parte[0].add(BigInteger.ONE);
            return valor > 0 ? teto.max(BigInteger.ONE) : teto;
        }

        /** A própria razão como número, quando é um inteiro positivo que cabe. */
        Long inteiro() {
            BigInteger[] conta = vezes.divideAndRemainder(por);
            return conta[1].signum() == 0 && conta[0].signum() > 0 && conta[0].bitLength() < Long.SIZE
                    ? conta[0].longValue() : null;
        }

        Razao dividirPor(long divisor) {
            return new Razao(vezes, por.multiply(BigInteger.valueOf(divisor)));
        }

        boolean mesma(Razao outra) {
            return vezes.multiply(outra.por).equals(outra.vezes.multiply(por));
        }

        boolean maiorQue(long valor) {
            return vezes.compareTo(por.multiply(BigInteger.valueOf(valor))) > 0;
        }

        /** Quantas destas cabem no valor. */
        Razao quantasCabem(long valor) {
            return new Razao(por.multiply(BigInteger.valueOf(valor)), vezes);
        }

        boolean exato(int valor) {
            return BigInteger.valueOf(valor).multiply(vezes).remainder(por).signum() == 0;
        }
    }

    /**
     * O que fazer com o número dos itens do arquivo, e o que dizer ao Mestre. Sem razão não há como
     * converter: o item entra sem preço. {@code moeda} é a dos preços do jogo, para os avisos.
     */
    private record Precos(Razao razao, String moeda, List<String> avisos) {
        static final Precos IGUAIS = new Precos(Razao.IGUAL, null, List.of());
        static final Precos SEM_CONVERSAO = new Precos(Razao.IGUAL, null, List.of("Não foi possível converter os "
                + "preços: os itens do jogo continuam como estavam e os que entraram mantêm o número do arquivo. "
                + "Confira os preços."));
    }

    /** Itens que entraram com preço arredondado ou sem preço, para um aviso só de cada. */
    private static final class PrecosDosItens {
        private final Precos precos;
        private final List<String> arredondados = new ArrayList<>();
        private final List<String> semPreco = new ArrayList<>();

        PrecosDosItens(Precos precos) {
            this.precos = precos;
        }

        Integer converter(Integer valor) {
            if (valor == null || precos.razao() == null) {
                return null;
            }
            BigInteger novo = precos.razao().converter(valor);
            return novo.bitLength() < Integer.SIZE ? novo.intValue() : null;
        }

        void anotar(ItemConfig item, Integer doArquivo) {
            if (doArquivo == null) {
                return;
            }
            if (item.getValor() == null) {
                semPreco.add(item.getNome());
            } else if (precos.razao() != null && !precos.razao().exato(doArquivo)) {
                arredondados.add(item.getNome());
            }
        }

        List<String> avisos() {
            List<String> avisos = new ArrayList<>(precos.avisos());
            if (!arredondados.isEmpty()) {
                avisos.add("Preços convertidos e arredondados para cima em %s: %s."
                        .formatted(precos.moeda(), nomes(arredondados)));
            }
            if (!semPreco.isEmpty()) {
                avisos.add("Itens que entraram sem preço, porque não há como converter o número do arquivo "
                        + "para a moeda deste jogo: %s. Informe o preço deles.".formatted(nomes(semPreco)));
            }
            return avisos;
        }

        private static String nomes(List<String> todos) {
            return todos.size() <= 5 ? String.join(", ", todos)
                    : String.join(", ", todos.subList(0, 5)) + " e mais " + (todos.size() - 5);
        }
    }

    /**
     * Importar nunca muda quanto um item vale: com moedas de preço diferentes nos dois lados, o jogo passa
     * a usar a menor das duas e todos os preços são convertidos para ela. Se algum preço não cabe na menor,
     * o jogo fica na dele e o que entra é arredondado.
     */
    private Precos importarMoedas(Jogo jogo, List<ConfigExportResponse.MoedaExport> arquivo,
            List<Integer> precosDoArquivo, List<String> avisosDeMoeda) {
        conferirMoedas(arquivo);
        Long jogoId = jogo.getId();
        String doJogo = moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoId).stream()
                .filter(MoedaConfig::isPrecoCatalogo).map(MoedaConfig::getNome).findFirst().orElse(null);
        String doArquivo = arquivo.stream().filter(m -> Boolean.TRUE.equals(m.precoCatalogo()))
                .sorted(Comparator.comparingInt(m -> ou(m.ordemExibicao(), 0)))
                .map(ConfigExportResponse.MoedaExport::nome).findFirst().orElse(null);
        // Antes das contas: a moeda excluída que o arquivo traz volta a valer na escada
        restaurarMoedas(jogoId, arquivo, avisosDeMoeda);
        // Quanto vale cada moeda antes de a lista mudar: o mesmo nome pode valer outra coisa no arquivo
        Map<String, Long> antes = new LinkedHashMap<>();
        moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoId).stream()
                .filter(m -> m.getValorBase() != null)
                .forEach(m -> antes.put(m.getNome(), m.getValorBase()));
        Long valorNoJogo = valorDe(antes, doJogo);
        Long marcadaNoArquivo = valorNoArquivo(arquivo, doArquivo);
        Long jogoNoArquivo = valorNoArquivo(arquivo, doJogo);
        // A do arquivo medida na moeda básica do jogo, que pode não ser a mesma (o Bronze apagado, por exemplo)
        Razao marcadaNoJogo = naUnidadeDoJogo(arquivo, antes, marcadaNoArquivo);
        Long valorDoArquivo = marcadaNoJogo == null ? null : marcadaNoJogo.inteiro();
        List<ItemConfig> comPreco = itensComPreco(jogoId);
        boolean arquivoTemPreco = !precosDoArquivo.isEmpty();
        // A menor das duas vale quando as duas são múltiplas dela e todos os preços cabem nela
        boolean pelaMenor = valorNoJogo != null && valorDoArquivo != null
                && Math.max(valorNoJogo, valorDoArquivo) % Math.min(valorNoJogo, valorDoArquivo) == 0
                && cabem(comPreco.stream().map(ItemConfig::getValor).toList(),
                        valorNoJogo / Math.min(valorNoJogo, valorDoArquivo))
                && cabem(precosDoArquivo, valorDoArquivo / Math.min(valorNoJogo, valorDoArquivo));
        if (!arquivo.isEmpty()) {
            Razao propria = naUnidadeDoJogo(arquivo, antes, jogoNoArquivo);
            boolean troca = daParaTrocar(valorNoJogo, jogoNoArquivo, marcadaNoArquivo)
                    && (pelaMenor || propria != null && Objects.equals(propria.inteiro(), valorNoJogo));
            gravarMoedas(jogo, arquivo, doJogo != null && !comPreco.isEmpty() && !troca);
        }
        if (doArquivo == null || doJogo == null) {
            if (doJogo != null) {
                // A lista trocada veio sem marca: a moeda dos preços do jogo continua sendo a dela
                List<MoedaConfig> depois = moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoId);
                marcarPreco(depois, moedaDeNome(depois, doJogo));
            }
            boolean duvida = arquivoTemPreco && (doArquivo == null || !comPreco.isEmpty());
            return duvida ? Precos.SEM_CONVERSAO : Precos.IGUAIS;
        }
        moedaService.recalcular(jogoId);
        List<MoedaConfig> moedas = moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoId);
        MoedaConfig antiga = moedaDeNome(moedas, doJogo);
        MoedaConfig nova = moedaDeNome(moedas, doArquivo);
        if (antiga == null) {
            // A lista do arquivo tomou o lugar, sem preço no jogo para converter: vale a marca dele
            marcarPreco(moedas, nova);
            return Precos.IGUAIS;
        }
        boolean haPreco = arquivoTemPreco || !comPreco.isEmpty();
        if (pelaMenor) {
            long menorValor = Math.min(valorNoJogo, valorDoArquivo);
            MoedaConfig menor = valorDoArquivo < valorNoJogo ? nova : antiga;
            if (menor != null && Objects.equals(menor.getValorBase(), menorValor)) {
                marcarPreco(moedas, menor);
                long fatorDoJogo = valorNoJogo / menorValor;
                if (fatorDoJogo != 1) {
                    entityManager.createNativeQuery("update item_configs set valor = valor * :fator "
                                    + "where jogo_id = :jogoId and valor is not null")
                            .setParameter("fator", fatorDoJogo)
                            .setParameter("jogoId", jogoId)
                            .executeUpdate();
                }
                long fatorDoArquivo = valorDoArquivo / menorValor;
                boolean mudou = fatorDoJogo != 1 || fatorDoArquivo != 1;
                return new Precos(Razao.de(fatorDoArquivo, 1), menor.getNome(), haPreco && mudou
                        ? List.of("Os preços agora estão em %s. O valor de cada item continua o mesmo."
                                .formatted(menor.getNome()))
                        : List.of());
            }
        }
        // Os itens do jogo ficam como estão, na moeda deles; quem converte é o que entra
        marcarPreco(moedas, antiga);
        Razao razao;
        boolean semADoArquivo = nova == null || nova.getValorBase() == null;
        // A moeda que os dois têm vem primeiro: o mesmo nome pode valer outra coisa de um lado
        if (valorNoJogo != null && marcadaNoJogo != null) {
            razao = marcadaNoJogo.dividirPor(valorNoJogo);
        } else if (semADoArquivo && marcadaNoArquivo != null && jogoNoArquivo != null) {
            razao = Razao.de(marcadaNoArquivo, jogoNoArquivo);
        } else {
            razao = doJogo.equalsIgnoreCase(doArquivo) ? Razao.IGUAL : null;
        }
        return new Precos(razao, antiga.getNome(), List.of());
    }

    private void restaurarMoedas(Long jogoId, List<ConfigExportResponse.MoedaExport> arquivo, List<String> avisos) {
        // As padrão intactas dão lugar à lista do arquivo, que já traz cada moeda no lugar dela
        if (moedaService.padraoSemUso(jogoId)) {
            return;
        }
        // Como toda mudança de moeda: quem está lançando dinheiro termina primeiro
        moedaRepository.travarDoJogo(jogoId);
        List<MoedaConfig> atuais = moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoId);
        Set<Long> ancoras = atuais.stream().map(MoedaConfig::getId).collect(Collectors.toSet());
        boolean marcada = atuais.stream().anyMatch(MoedaConfig::isPrecoCatalogo);
        String tabela = MoedaConfig.class.getAnnotation(Table.class).name();
        List<String> semLugar = new ArrayList<>();
        for (var item : arquivo.stream().sorted(Comparator.comparingInt(m -> ou(m.ordemExibicao(), 0))).toList()) {
            if (!ids(tabela, "nome", jogoId, item.nome(), false).isEmpty()) {
                continue;
            }
            List<Long> excluidas = ids(tabela, "nome", jogoId, item.nome(), true);
            if (excluidas.isEmpty()) {
                continue;
            }
            boolean emUso = usadoEmFicha(MoedaConfig.class, excluidas.get(0));
            MoedaConfig volta = reativar(MoedaConfig.class, tabela, excluidas.get(0));
            if (!emUso) {
                volta.setNome(item.nome());
                volta.setCor(item.cor());
            }
            volta.setPrecoCatalogo(!marcada && Boolean.TRUE.equals(item.precoCatalogo()));
            marcada |= volta.isPrecoCatalogo();
            boolean tinhaValor = item.relacao() != null || volta.getRelacao() != null;
            if (!porNaEscada(jogoId, volta, arquivo, ancoras) && tinhaValor) {
                semLugar.add(volta.getNome());
            }
            moedaService.recalcular(jogoId);
        }
        if (!semLugar.isEmpty()) {
            avisos.add(("Moedas que voltaram sem valor, porque não há como saber o lugar delas na escada deste "
                    + "jogo: %s. Informe quanto cada uma vale.").formatted(String.join(", ", semLugar)));
        }
    }

    /**
     * Põe a moeda restaurada onde o arquivo diz que ela fica, sem mudar quanto as outras valem entre si. Só
     * quando todas as moedas que já estavam e o arquivo também tem dão a mesma conta, e as relações saem
     * inteiras; senão ela fica no fim, sem valor.
     */
    private boolean porNaEscada(Long jogoId, MoedaConfig volta, List<ConfigExportResponse.MoedaExport> arquivo,
            Set<Long> ancoras) {
        List<MoedaConfig> outras = new ArrayList<>(
                moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoId));
        outras.removeIf(m -> m.getId().equals(volta.getId()));
        List<MoedaConfig> escada = outras.stream().filter(m -> m.getValorBase() != null).toList();
        Long noArquivo = valorNoArquivo(arquivo, volta.getNome());
        Razao valor = null;
        boolean concordam = noArquivo != null;
        for (MoedaConfig moeda : escada) {
            Long referencia = valorNoArquivo(arquivo, moeda.getNome());
            if (!concordam || referencia == null || !ancoras.contains(moeda.getId())) {
                continue;
            }
            Razao conta = new Razao(BigInteger.valueOf(noArquivo).multiply(BigInteger.valueOf(moeda.getValorBase())),
                    BigInteger.valueOf(referencia));
            concordam = valor == null || valor.mesma(conta);
            valor = conta;
        }
        if (concordam && valor != null) {
            int posicao = 0;
            while (posicao < escada.size() && valor.maiorQue(escada.get(posicao).getValorBase())) {
                posicao++;
            }
            MoedaConfig abaixo = posicao == 0 ? null : escada.get(posicao - 1);
            MoedaConfig acima = posicao == escada.size() ? null : escada.get(posicao);
            // A primeira vale 1 com qualquer relação: guarda a que tinha
            Long propria = abaixo == null ? Long.valueOf(ou(volta.getRelacao(), 1L))
                    : valor.dividirPor(abaixo.getValorBase()).inteiro();
            Long daDeCima = acima == null ? null : valor.quantasCabem(acima.getValorBase()).inteiro();
            boolean cabe = abaixo != null || acima == null || daDeCima != null
                    && escada.get(escada.size() - 1).getValorBase() <= MoedaConfigService.MAXIMO / daDeCima;
            if (propria != null && cabe && (acima == null || daDeCima != null)) {
                volta.setRelacao(propria);
                if (acima != null) {
                    acima.setRelacao(daDeCima);
                }
                outras.add(acima != null ? outras.indexOf(acima) : outras.indexOf(abaixo) + 1, volta);
                for (int i = 0; i < outras.size(); i++) {
                    outras.get(i).setOrdemExibicao(i + 1);
                }
                return true;
            }
        }
        volta.setRelacao(null);
        volta.setOrdemExibicao(outras.stream().mapToInt(MoedaConfig::getOrdemExibicao).max().orElse(0) + 1);
        return false;
    }

    private static Long valorDe(Map<String, Long> moedas, String nome) {
        return moedas.entrySet().stream().filter(m -> m.getKey().equalsIgnoreCase(nome))
                .map(Map.Entry::getValue).findFirst().orElse(null);
    }

    /**
     * Um valor do arquivo na moeda básica do jogo, ancorado na menor moeda que os dois lados têm. Nulo sem
     * moeda em comum.
     */
    private static Razao naUnidadeDoJogo(List<ConfigExportResponse.MoedaExport> arquivo, Map<String, Long> antes,
            Long valor) {
        if (valor == null) {
            return null;
        }
        for (var moeda : antes.entrySet()) {
            Long noArquivo = valorNoArquivo(arquivo, moeda.getKey());
            if (noArquivo != null) {
                return new Razao(BigInteger.valueOf(valor).multiply(BigInteger.valueOf(moeda.getValue())),
                        BigInteger.valueOf(noArquivo));
            }
        }
        return null;
    }

    /** Inclui os excluídos: restaurados depois, voltam na moeda certa. */
    @SuppressWarnings("unchecked")
    private List<ItemConfig> itensComPreco(Long jogoId) {
        List<ItemConfig> itens = entityManager.createNativeQuery(
                        "select * from item_configs where jogo_id = :jogoId and valor is not null", ItemConfig.class)
                .setParameter("jogoId", jogoId)
                .getResultList();
        // Fora do cache: a restauração de um excluído tem de reler a linha do banco
        itens.forEach(entityManager::detach);
        return itens;
    }

    /** Trocar a lista só se os preços do jogo couberem, em conta exata, na moeda que ele vai usar. */
    private static boolean daParaTrocar(Long noJogo, Long doJogoNoArquivo, Long doArquivo) {
        if (noJogo == null || doJogoNoArquivo == null) {
            return false;
        }
        // Sem marca no arquivo não há conversão: só serve se a moeda valer o mesmo
        return doArquivo == null ? noJogo.equals(doJogoNoArquivo)
                : noJogo % Math.min(doJogoNoArquivo, doArquivo) == 0;
    }

    /** Quanto a moeda vale em moeda básica pela lista do arquivo; nulo se não está lá ou não tem relação. */
    private static Long valorNoArquivo(List<ConfigExportResponse.MoedaExport> arquivo, String nome) {
        Long abaixo = null;
        for (var m : arquivo.stream().sorted(Comparator.comparingInt(x -> ou(x.ordemExibicao(), 0))).toList()) {
            if (m.relacao() != null) {
                // Comparado antes de multiplicar: arquivo editado à mão pode passar do Long
                if (abaixo != null && m.relacao() > MoedaConfigService.MAXIMO / abaixo) {
                    return null;
                }
                abaixo = abaixo == null ? 1L : m.relacao() * abaixo;
            }
            if (m.nome().equalsIgnoreCase(nome)) {
                return m.relacao() == null ? null : abaixo;
            }
        }
        return null;
    }

    private static MoedaConfig moedaDeNome(List<MoedaConfig> moedas, String nome) {
        return moedas.stream().filter(m -> m.getNome().equalsIgnoreCase(nome)).findFirst().orElse(null);
    }

    private static void marcarPreco(List<MoedaConfig> moedas, MoedaConfig marcada) {
        if (marcada != null) {
            moedas.forEach(m -> m.setPrecoCatalogo(m == marcada));
        }
    }

    private static boolean cabem(List<Integer> precos, long fator) {
        return precos.stream().allMatch(valor -> valor <= Integer.MAX_VALUE / fator);
    }

    /** {@code manterAsDoJogo}: a lista do arquivo não tem a moeda em que os itens do jogo estão. */
    private void gravarMoedas(Jogo jogo, List<ConfigExportResponse.MoedaExport> arquivo, boolean manterAsDoJogo) {
        Long jogoId = jogo.getId();
        boolean substituir = !manterAsDoJogo && moedaService.descartarPadraoIntactas(jogo);
        List<MoedaConfig> atuais = moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoId);
        boolean precoMarcado = atuais.stream().anyMatch(MoedaConfig::isPrecoCatalogo);
        int fim = atuais.stream().mapToInt(MoedaConfig::getOrdemExibicao).max().orElse(0);
        var emOrdem = arquivo.stream()
                .sorted(Comparator.comparingInt(m -> ou(m.ordemExibicao(), 0)))
                .toList();
        for (var item : emOrdem) {
            boolean marcar = !precoMarcado && Boolean.TRUE.equals(item.precoCatalogo());
            precoMarcado |= marcar;
            gravar(MoedaConfig.class, jogoId, "nome", item.nome(), item, MoedaConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .cor(item.cor())
                    .ordemExibicao(substituir ? ou(item.ordemExibicao(), 0) : ++fim)
                    .relacao(substituir ? item.relacao() : null)
                    .precoCatalogo(marcar)
                    .build(), moedaRepository::save);
        }
    }

    /** O arquivo pode ter sido editado à mão: tudo conferido antes de mexer em qualquer moeda. */
    private static void conferirMoedas(List<ConfigExportResponse.MoedaExport> arquivo) {
        for (int i = 0; i < arquivo.size(); i++) {
            var item = arquivo.get(i);
            String nome = item.nome();
            if (nome == null || nome.isBlank() || nome.length() > 50) {
                recusarMoeda(i, "nome", "O nome da moeda tem de 1 a 50 letras");
            }
            if (item.cor() == null || !item.cor().matches("#[0-9A-Fa-f]{6}")) {
                recusarMoeda(i, "cor", "Cor deve ser hexadecimal ex: #9d9d9d");
            }
            if (item.relacao() != null && (item.relacao() < 1 || item.relacao() > MoedaConfigService.MAXIMO)) {
                recusarMoeda(i, "relacao", "A relação é de 1 para cima");
            }
        }
    }

    private static void recusarMoeda(int indice, String campo, String mensagem) {
        throw new CampoForaDaRegraException(mensagem, Map.of("moedas[" + indice + "]." + campo, mensagem));
    }

    private List<ConfigExportResponse.HabilidadeExport> exportarHabilidades(Long jogoId) {
        var todas = ativos(habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId));
        Map<Long, String> classes = classeRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .collect(Collectors.toMap(ClassePersonagem::getId, ClassePersonagem::getNome));
        Map<Long, String> nomes = todas.stream()
                .collect(Collectors.toMap(HabilidadeConfig::getId, HabilidadeConfig::getNome));
        return todas.stream().map(h -> {
            List<String> delas = h.getClasseIds().stream().map(classes::get).filter(Objects::nonNull).toList();
            boolean perdeuTodas = delas.isEmpty() && !h.getClasseIds().isEmpty();
            return new ConfigExportResponse.HabilidadeExport(
                    h.getNome(), h.getDescricao(), h.getDanoEfeito(), h.getOrdemExibicao(),
                    h.getCustoEssencia(), h.getTags(), h.getBadalares(), delas,
                    perdeuTodas ? null : h.getNivelMinimo(),
                    h.getEvoluiDe() == null ? null : nomes.get(h.getEvoluiDe().getId()));
        }).toList();
    }

    private void importarHabilidades(Jogo jogo, List<ConfigExportResponse.HabilidadeExport> habilidades) {
        Long jogoId = jogo.getId();
        Map<String, Long> classes = classeRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .collect(Collectors.toMap(c -> c.getNome().toLowerCase(), ClassePersonagem::getId, (a, b) -> a));
        Map<HabilidadeConfig, String> evolucoes = new LinkedHashMap<>();
        for (var item : habilidades) {
            List<Long> delas = new ArrayList<>();
            for (String classe : lista(item.classes())) {
                Long id = classes.get(classe.toLowerCase());
                if (id == null) {
                    log.warn("Importação no jogo {}: habilidade '{}' sem a classe '{}', que o jogo não tem",
                            jogoId, item.nome(), classe);
                } else {
                    delas.add(id);
                }
            }
            boolean perdeuTodas = delas.isEmpty() && !lista(item.classes()).isEmpty();
            gravar(HabilidadeConfig.class, jogoId, "nome", item.nome(), item, HabilidadeConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .danoEfeito(item.danoEfeito())
                    .custoEssencia(HabilidadeConfigService.semZero(item.custoEssencia()))
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .tags(Tags.limpar(item.tags()))
                    .badalares(HabilidadeConfigService.nomes(item.badalares()))
                    .classeIds(delas)
                    .nivelMinimo(perdeuTodas ? null : HabilidadeConfigService.semZero(item.nivelMinimo()))
                    .build(), habilidadeRepository::save)
                    .filter(gravada -> item.evoluiDe() != null)
                    .ifPresent(gravada -> evolucoes.put(gravada, item.evoluiDe()));
        }
        if (evolucoes.isEmpty()) {
            return;
        }
        // Segunda passada: a anterior pode vir adiante no arquivo
        Map<String, HabilidadeConfig> porNome = habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .collect(Collectors.toMap(h -> h.getNome().toLowerCase(), h -> h, (a, b) -> a));
        evolucoes.forEach((habilidade, nome) -> {
            HabilidadeConfig anterior = porNome.get(nome.toLowerCase());
            if (anterior == null) {
                log.warn("Importação no jogo {}: habilidade '{}' sem a anterior '{}', que o jogo não tem",
                        jogoId, habilidade.getNome(), nome);
            } else {
                habilidade.setEvoluiDe(anterior);
            }
        });
    }

    /** Segunda passada, depois das raças e só nas classes gravadas agora. */
    private void ligarRacasDasClasses(Long jogoId,
            Map<ClassePersonagem, ConfigExportResponse.ClasseExport> classesNovas) {
        Map<String, Long> racas = racaRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .collect(Collectors.toMap(r -> r.getNome().toLowerCase(), Raca::getId, (a, b) -> a));
        var semRaca = new ArrayList<ClassePersonagem>();
        classesNovas.forEach((classe, item) -> {
            if (lista(item.racas()).isEmpty()) {
                return;
            }
            List<Long> delas = new ArrayList<>();
            for (String raca : item.racas()) {
                Long id = racas.get(String.valueOf(raca).toLowerCase());
                if (id == null) {
                    log.warn("Importação no jogo {}: classe '{}' sem a raça '{}', que o jogo não tem",
                            jogoId, classe.getNome(), raca);
                } else if (!delas.contains(id)) {
                    delas.add(id);
                }
            }
            if (delas.isEmpty()) {
                log.warn("Importação no jogo {}: classe '{}' fica de fora, o jogo não tem nenhuma raça dela",
                        jogoId, classe.getNome());
                semRaca.add(classe);
            } else {
                classe.setRacaIds(delas);
            }
        });
        semRaca.forEach(classe -> {
            classesNovas.remove(classe);
            // A que voltou de excluída volta a ficar excluída; a criada agora sai
            classe.delete();
        });
    }

    /**
     * O nome que o jogo já usa para aquele tipo de aptidão, sem olhar acento nem maiúsculas ("FISICA" é
     * "Física"): o ativo antes do excluído, o escrito igual antes do parecido. Sem nenhum, o do arquivo.
     */
    @SuppressWarnings("unchecked")
    private String nomeDoTipoDeAptidao(Long jogoId, String doArquivo) {
        if (doArquivo == null) {
            return null;
        }
        List<Object[]> doJogo = entityManager.createNativeQuery(
                        "select nome, deleted_at from tipo_aptidao where jogo_id = :jogoId order by id")
                .setParameter("jogoId", jogoId)
                .getResultList();
        return doJogo.stream()
                .filter(t -> TipoAptidao.mesmoNome((String) t[0], doArquivo))
                .min(Comparator.comparing((Object[] t) -> t[1] != null)
                        .thenComparing(t -> !((String) t[0]).equalsIgnoreCase(doArquivo)))
                .map(t -> (String) t[0])
                .orElse(doArquivo);
    }

    private <T extends BaseEntity> Optional<T> gravar(Class<T> tipo, Long jogoId, String coluna, Object valor,
            Record item, T dados, UnaryOperator<T> criar) {
        return gravar(tipo, jogoId, coluna, valor, item, null, null, dados, criar, id -> { });
    }

    /**
     * Grava um registro do arquivo: homônimo ativo é pulado; excluído (mesmo nome, ou mesma sigla) é
     * restaurado; senão é criado. O excluído usado por alguma ficha volta como estava; o não usado recebe
     * o que o arquivo traz. Devolve vazio quando nada do arquivo foi aplicado.
     */
    private <T extends BaseEntity> Optional<T> gravar(Class<T> tipo, Long jogoId, String coluna, Object valor,
            Record item, String colunaSigla, String sigla, T dados, UnaryOperator<T> criar,
            Consumer<Long> validarRestauracao) {
        String tabela = tipo.getAnnotation(Table.class).name();
        if (!ids(tabela, coluna, jogoId, valor, false).isEmpty()) {
            return Optional.empty();
        }
        boolean temSigla = sigla != null && !sigla.isBlank();
        List<Long> excluidos = ids(tabela, coluna, jogoId, valor, true);
        if (excluidos.isEmpty() && temSigla) {
            excluidos = ids(tabela, colunaSigla, jogoId, sigla, true);
        }
        if (excluidos.isEmpty()) {
            return Optional.of(criar.apply(dados));
        }

        Long id = excluidos.get(0);
        if (usadoEmFicha(tipo, id)) {
            T mantido = reativar(tipo, tabela, id);
            if (colunaSigla != null) {
                // volta com a sigla que tinha: ela não pode ter sido ocupada por outra configuração
                validarSiglaDe(mantido, jogoId, id);
            }
            log.warn("Importação no jogo {}: {} id={} ('{}' no arquivo) é usado por ficha e foi restaurado como estava.",
                    jogoId, tipo.getSimpleName(), id, valor);
            return Optional.empty();
        }
        if (temSigla) {
            recusarSiglaDeExcluido(tabela, colunaSigla, jogoId, sigla, id);
        }

        Map<String, String> subRegistros = SUB_REGISTROS.getOrDefault(tipo, Map.of());
        subRegistros.forEach((campo, alvo) -> {
            if (valorDoArquivo(item, campo) != null) {
                String[] partes = alvo.split("\\.");
                entityManager.createNativeQuery("delete from " + partes[0] + " where " + partes[1] + " = :id")
                        .setParameter("id", id)
                        .executeUpdate();
            }
        });
        T restaurado = reativar(tipo, tabela, id);
        completar(dados, restaurado, item);
        // A aparência vem num bloco à parte, que arquivo antigo não tem
        if (restaurado instanceof Raca antiga && item instanceof ConfigExportResponse.RacaExport raca
                && raca.aparencia() == null) {
            comAparencia((Raca) dados, aparenciaDe(antiga));
        }
        // completar() pula listas: arquivo sem tags mantém as do registro restaurado
        if (restaurado instanceof ItemConfig antigo && item instanceof ConfigExportResponse.ItemExport i
                && i.tags() == null) {
            ((ItemConfig) dados).setTags(antigo.getTags());
        }
        if (restaurado instanceof HabilidadeConfig antiga && item instanceof ConfigExportResponse.HabilidadeExport h) {
            HabilidadeConfig nova = (HabilidadeConfig) dados;
            if (h.tags() == null) {
                nova.setTags(antiga.getTags());
            }
            if (h.classes() == null) {
                nova.setClasseIds(antiga.getClasseIds());
            } else if (nova.getClasseIds().isEmpty() && !h.classes().isEmpty()) {
                // completar() devolveu o nível antigo
                nova.setNivelMinimo(null);
            }
        }
        // Arquivo sem o campo mantém as raças da classe restaurada, e o mesmo vale para a insólita
        if (restaurado instanceof ClassePersonagem antiga && item instanceof ConfigExportResponse.ClasseExport c) {
            if (c.racas() == null) {
                ((ClassePersonagem) dados).setRacaIds(antiga.getRacaIds());
            }
            if (c.insolita() == null) {
                ((ClassePersonagem) dados).setInsolita(antiga.getInsolita());
            }
        }
        validarRestauracao.accept(id);
        BeanUtils.copyProperties(dados, restaurado, CAMPOS_PRESERVADOS);
        return Optional.of(restaurado);
    }

    private <T extends BaseEntity> T reativar(Class<T> tipo, String tabela, Long id) {
        entityManager.createNativeQuery("update " + tabela + " set deleted_at = null where id = :id")
                .setParameter("id", id)
                .executeUpdate();
        // sem refresh: ele cascateia nas coleções e tropeça em referências que ainda estão excluídas
        if (tipo == ItemConfig.class) {
            List<String> sairam = efeitosSemAlvo.tirarDoItem(id);
            if (!sairam.isEmpty()) {
                log.warn("Item id={} restaurado sem o bônus em {}: o jogo não tem mais esse alvo.", id, sairam);
            }
        }
        return entityManager.find(tipo, id);
    }

    private boolean usadoEmFicha(Class<?> tipo, Long id) {
        String consulta = USO_EM_FICHA.get(tipo);
        return consulta != null && ((Number) entityManager.createNativeQuery(consulta)
                .setParameter("id", id)
                .getSingleResult()).longValue() > 0;
    }

    private void validarSiglaDe(Object registro, Long jogoId, Long id) {
        if (registro instanceof AtributoConfig atributo) {
            siglaValidationService.validarSiglaDisponivel(atributo.getAbreviacao(), jogoId, id, TipoSigla.ATRIBUTO);
        } else if (registro instanceof BonusConfig bonus) {
            siglaValidationService.validarSiglaDisponivel(bonus.getSigla(), jogoId, id, TipoSigla.BONUS);
        } else if (registro instanceof VantagemConfig vantagem) {
            siglaValidationService.validarSiglaDisponivel(vantagem.getSigla(), jogoId, id, TipoSigla.VANTAGEM);
        }
    }

    /** A sigla do arquivo está presa a outro registro excluído: a unique barraria sem explicar. */
    private void recusarSiglaDeExcluido(String tabela, String colunaSigla, Long jogoId, String sigla, Long id) {
        ids(tabela, colunaSigla, jogoId, sigla, true).stream()
                .filter(dono -> !dono.equals(id))
                .findFirst()
                .ifPresent(dono -> {
                    Object nome = entityManager.createNativeQuery("select nome from " + tabela + " where id = :id")
                            .setParameter("id", dono)
                            .getSingleResult();
                    throw new ConflictException("Sigla '%s' já está em uso em um registro excluído ('%s') deste jogo."
                            .formatted(sigla.toUpperCase(Locale.ROOT), nome));
                });
    }

    /** O que o arquivo não traz (campo nulo ou referência não encontrada) fica como estava. */
    private void completar(Object dados, Object restaurado, Record item) {
        BeanWrapper novo = PropertyAccessorFactory.forBeanPropertyAccess(dados);
        BeanWrapper atual = PropertyAccessorFactory.forBeanPropertyAccess(restaurado);
        for (RecordComponent componente : item.getClass().getRecordComponents()) {
            String campo = switch (componente.getName()) {
                case "categoriaNome" -> "categoriaVantagem";
                case "raridadeNome" -> "raridade";
                case "tipoNome" -> "tipo";
                case "tipoAptidaoNome" -> "tipoAptidao";
                default -> componente.getName();
            };
            if (List.class.isAssignableFrom(componente.getType()) || !novo.isWritableProperty(campo)) {
                continue;
            }
            if (valorDoArquivo(item, componente.getName()) == null || novo.getPropertyValue(campo) == null) {
                novo.setPropertyValue(campo, atual.getPropertyValue(campo));
            }
        }
    }

    private static Object valorDoArquivo(Record item, String campo) {
        return PropertyAccessorFactory.forDirectFieldAccess(item).getPropertyValue(campo);
    }

    /**
     * Ids do jogo com aquele nome, sigla ou nível. SQL nativo porque o {@code @SQLRestriction}
     * esconde os excluídos; tabela e coluna vêm do código, nunca do arquivo.
     */
    @SuppressWarnings("unchecked")
    private List<Long> ids(String tabela, String coluna, Long jogoId, Object valor, boolean excluido) {
        String comparacao = valor instanceof String ? "lower(" + coluna + ") = lower(:valor)" : coluna + " = :valor";
        List<Number> encontrados = entityManager.createNativeQuery("select id from " + tabela
                        + " where jogo_id = :jogoId and " + comparacao
                        + " and deleted_at is " + (excluido ? "not null" : "null") + " order by id")
                .setParameter("jogoId", jogoId)
                .setParameter("valor", valor)
                .getResultList();
        return encontrados.stream().map(Number::longValue).toList();
    }

    private void importarSubRecursosDeVantagem(VantagemConfig vantagem, ConfigExportResponse.VantagemExport item,
            Map<String, AtributoConfig> atributos, Map<String, AptidaoConfig> aptidoes,
            Map<String, BonusConfig> bonus, Map<String, MembroCorpoConfig> membros,
            Map<String, VantagemConfig> vantagens, Map<String, Raca> racas, Map<String, ClassePersonagem> classes) {
        for (var efeito : lista(item.efeitos())) {
            AtributoConfig atributo = buscar(atributos, efeito.atributoNome());
            AptidaoConfig aptidao = buscar(aptidoes, efeito.aptidaoNome());
            BonusConfig derivado = buscar(bonus, efeito.bonusNome());
            MembroCorpoConfig membro = buscar(membros, efeito.membroNome());
            if (perdeuAlvo(efeito.atributoNome(), atributo) || perdeuAlvo(efeito.aptidaoNome(), aptidao)
                    || perdeuAlvo(efeito.bonusNome(), derivado) || perdeuAlvo(efeito.membroNome(), membro)) {
                log.warn("Efeito da vantagem '{}' ignorado: alvo não encontrado.", vantagem.getNome());
                continue;
            }
            efeitoRepository.save(VantagemEfeito.builder()
                    .vantagemConfig(vantagem)
                    .tipoEfeito(efeito.tipoEfeito())
                    .atributoAlvo(atributo)
                    .aptidaoAlvo(aptidao)
                    .bonusAlvo(derivado)
                    .membroAlvo(membro)
                    .valorFixo(efeito.valorFixo())
                    .valorPorNivel(efeito.valorPorNivel())
                    .formula(efeito.formula())
                    .descricaoEfeito(efeito.descricaoEfeito())
                    .dadoNome(efeito.dadoNome())
                    .dadoFaces(efeito.dadoFaces())
                    .dadoReinicia(efeito.dadoReinicia())
                    .build());
        }
        for (var pre : lista(item.preRequisitos())) {
            VantagemConfig requisito = buscar(vantagens, pre.vantagemNome());
            Raca raca = buscar(racas, pre.racaNome());
            ClassePersonagem classe = buscar(classes, pre.classeNome());
            AtributoConfig atributo = buscar(atributos, pre.atributoNome());
            AptidaoConfig aptidao = buscar(aptidoes, pre.aptidaoNome());
            BonusConfig derivado = buscar(bonus, pre.bonusNome());
            if (perdeuAlvo(pre.vantagemNome(), requisito) || perdeuAlvo(pre.racaNome(), raca)
                    || perdeuAlvo(pre.classeNome(), classe) || perdeuAlvo(pre.atributoNome(), atributo)
                    || perdeuAlvo(pre.aptidaoNome(), aptidao) || perdeuAlvo(pre.bonusNome(), derivado)) {
                log.warn("Pré-requisito da vantagem '{}' ignorado: referência não encontrada.", vantagem.getNome());
                continue;
            }
            TipoPreRequisito tipo = ou(pre.tipo(), TipoPreRequisito.VANTAGEM);
            // Sem a quantidade, a conferência na ficha quebraria a lista de vantagens do jogo
            if (tipo == TipoPreRequisito.NIVEL && pre.valorMinimo() == null
                    || tipo == TipoPreRequisito.BONUS && (derivado == null || pre.valorMinimo() == null)
                    || (tipo == TipoPreRequisito.RENASCIMENTO || tipo == TipoPreRequisito.ASCENSAO)
                    && tipo.recusaDaQuantidade(pre.valorMinimo()) != null) {
                log.warn("Pré-requisito da vantagem '{}' ignorado: quantidade inválida.", vantagem.getNome());
                continue;
            }
            preRequisitoRepository.save(VantagemPreRequisito.builder()
                    .vantagem(vantagem)
                    .tipo(tipo)
                    .requisito(requisito)
                    .raca(raca)
                    .classe(classe)
                    .atributo(atributo)
                    .aptidao(aptidao)
                    .bonus(derivado)
                    .nivelMinimo(pre.nivelMinimo())
                    .valorMinimo(pre.valorMinimo())
                    .build());
        }
    }

    /** Condição sem alvo no jogo fica de fora; o que nunca se cumpriria entra sem condição alguma. */
    private void importarRequisitosDeAptidao(AptidaoConfig aptidao, ConfigExportResponse.AptidaoExport item,
            Map<String, VantagemConfig> vantagens, Map<String, Raca> racas,
            Map<String, ClassePersonagem> classes, Map<String, AtributoConfig> atributos,
            Map<String, AptidaoConfig> aptidoes) {
        List<AptidaoRequisitoRequest> pedido = new ArrayList<>();
        for (var r : lista(item.requisitos())) {
            VantagemConfig vantagem = buscar(vantagens, r.vantagemNome());
            Raca raca = buscar(racas, r.racaNome());
            ClassePersonagem classe = buscar(classes, r.classeNome());
            AtributoConfig atributo = buscar(atributos, r.atributoNome());
            AptidaoConfig alvo = buscar(aptidoes, r.aptidaoNome());
            TipoPreRequisito tipo = ou(r.tipo(), TipoPreRequisito.VANTAGEM);
            boolean completa = switch (tipo) {
                case VANTAGEM -> vantagem != null;
                case RACA -> raca != null;
                case CLASSE -> classe != null;
                case ATRIBUTO -> atributo != null && r.valorMinimo() != null;
                case APTIDAO -> alvo != null && r.valorMinimo() != null && !alvo.getId().equals(aptidao.getId());
                case NIVEL -> r.valorMinimo() != null;
                case RENASCIMENTO, ASCENSAO -> tipo.recusaDaQuantidade(r.valorMinimo()) == null;
                // Aptidão não exige bônus
                case BONUS -> false;
            };
            if (!completa) {
                log.warn("Requisito da aptidão '{}' ignorado: referência não encontrada.", aptidao.getNome());
                continue;
            }
            pedido.add(new AptidaoRequisitoRequest(ou(r.grupo(), 0), tipo,
                    vantagem == null ? null : vantagem.getId(), r.nivelMinimo(),
                    raca == null ? null : raca.getId(), classe == null ? null : classe.getId(),
                    atributo == null ? null : atributo.getId(), alvo == null ? null : alvo.getId(),
                    r.valorMinimo()));
        }
        if (pedido.isEmpty()) {
            return;
        }
        // Perguntar antes: uma recusa de trocar() desfaria a importação inteira
        if (!aptidaoRequisitoService.podeSerCumprido(aptidao, pedido)) {
            log.warn("Aptidão '{}' importada sem requisitos: ninguém conseguiria cumpri-los.", aptidao.getNome());
            return;
        }
        aptidaoRequisitoService.trocar(aptidao, pedido);
    }

    private void importarSubRecursosDeClasse(ClassePersonagem classe, ConfigExportResponse.ClasseExport item,
            Map<String, BonusConfig> bonus, Map<String, AptidaoConfig> aptidoes,
            Map<String, VantagemConfig> vantagens, Map<String, ItemConfig> itens) {
        for (var b : lista(item.bonus())) {
            BonusConfig alvo = buscar(bonus, b.bonusNome());
            if (alvo != null) {
                classeBonusRepository.save(ClasseBonus.builder()
                        .classe(classe).bonus(alvo).valorPorNivel(b.valorPorNivel()).build());
            }
        }
        for (var b : lista(item.aptidaoBonus())) {
            AptidaoConfig alvo = buscar(aptidoes, b.aptidaoNome());
            if (alvo != null) {
                classeAptidaoBonusRepository.save(ClasseAptidaoBonus.builder()
                        .classe(classe).aptidao(alvo).bonus(b.bonus()).build());
            }
        }
        for (var p : lista(item.pontos())) {
            classePontosRepository.save(ClassePontosConfig.builder()
                    .classePersonagem(classe)
                    .nivel(p.nivel())
                    .pontosAtributo(ou(p.pontosAtributo(), 0))
                    .pontosVantagem(ou(p.pontosVantagem(), 0))
                    .build());
        }
        for (var v : lista(item.vantagensPreDefinidas())) {
            VantagemConfig alvo = buscar(vantagens, v.vantagemNome());
            if (alvo != null) {
                classeVantagemRepository.save(ClasseVantagemPreDefinida.builder()
                        .classePersonagem(classe).nivel(v.nivel()).vantagemConfig(alvo).build());
            }
        }
        for (var e : lista(item.equipamentosIniciais())) {
            ItemConfig alvo = buscar(itens, e.itemNome());
            if (alvo != null) {
                equipamentoRepository.save(ClasseEquipamentoInicial.builder()
                        .classe(classe)
                        .itemConfig(alvo)
                        .obrigatorio(ou(e.obrigatorio(), false))
                        .grupoEscolha(e.grupoEscolha())
                        .quantidade(ou(e.quantidade(), 1))
                        .build());
            }
        }
    }

    private static List<ConfigExportResponse.DinheiroExport> dinheiroDoArquivo(List<DinheiroInicial> linhas,
                                                                               Map<Long, String> nomesMoedas) {
        return linhas.stream()
                .sorted(Comparator.comparing(DinheiroInicial::getMoedaId))
                .filter(d -> nomesMoedas.containsKey(d.getMoedaId()))
                .map(d -> new ConfigExportResponse.DinheiroExport(nomesMoedas.get(d.getMoedaId()), d.getQuantidade()))
                .toList();
    }

    private void importarDinheiro(List<ConfigExportResponse.DinheiroExport> linhas, Map<String, MoedaConfig> moedas,
                                  Long jogoId, Long classeId, Long racaId) {
        Set<Long> gravadas = new HashSet<>();
        for (var d : lista(linhas)) {
            MoedaConfig moeda = buscar(moedas, d.moedaNome());
            // O arquivo pode ter sido editado à mão: quantidade fora da regra ou moeda repetida ficam de fora
            if (moeda != null && d.quantidade() != null && d.quantidade() > 0
                    && d.quantidade() <= MoedaConfigService.MAXIMO && gravadas.add(moeda.getId())) {
                dinheiroRepository.save(DinheiroInicial.builder().jogoId(jogoId).classeId(classeId).racaId(racaId)
                        .moedaId(moeda.getId()).quantidade(d.quantidade()).build());
            }
        }
    }

    private static ConfigExportResponse.AparenciaRacaExport aparenciaDe(Raca r) {
        return new ConfigExportResponse.AparenciaRacaExport(r.getAlturaMin(), r.getAlturaMax(), r.getIdadeMin(),
                r.getIdadeMax(), r.getPesoMin(), r.getPesoMax(), r.getCoresOlhos(), r.getCoresCabelo(),
                r.getCoresPele());
    }

    /** O arquivo pode ter sido editado à mão: passa pela mesma conferência da tela da raça. */
    private static ConfigExportResponse.AparenciaRacaExport aparenciaConferida(ConfigExportResponse.RacaExport raca) {
        var a = raca.aparencia();
        if (a == null) {
            return null;
        }
        var conferida = RacaConfiguracaoService.conferirAparencia("Aparência da raça " + raca.nome() + " inválida",
                new RacaAparenciaRequest(a.alturaMin(), a.alturaMax(), a.idadeMin(), a.idadeMax(), a.pesoMin(),
                        a.pesoMax(), a.coresOlhos(), a.coresCabelo(), a.coresPele()));
        return new ConfigExportResponse.AparenciaRacaExport(conferida.alturaMin(), conferida.alturaMax(),
                conferida.idadeMin(), conferida.idadeMax(), conferida.pesoMin(), conferida.pesoMax(),
                conferida.coresOlhos(), conferida.coresCabelo(), conferida.coresPele());
    }

    private static Raca comAparencia(Raca raca, ConfigExportResponse.AparenciaRacaExport aparencia) {
        if (aparencia == null) {
            return raca;
        }
        raca.setAlturaMin(aparencia.alturaMin());
        raca.setAlturaMax(aparencia.alturaMax());
        raca.setIdadeMin(aparencia.idadeMin());
        raca.setIdadeMax(aparencia.idadeMax());
        raca.setPesoMin(aparencia.pesoMin());
        raca.setPesoMax(aparencia.pesoMax());
        raca.setCoresOlhos(aparencia.coresOlhos());
        raca.setCoresCabelo(aparencia.coresCabelo());
        raca.setCoresPele(aparencia.coresPele());
        return raca;
    }

    private void importarSubRecursosDeRaca(Raca raca, ConfigExportResponse.RacaExport item,
            Map<String, AtributoConfig> atributos, Map<String, ClassePersonagem> classes,
            Map<String, VantagemConfig> vantagens, Map<String, ItemConfig> itens) {
        for (var e : lista(item.equipamentosIniciais())) {
            ItemConfig alvo = buscar(itens, e.itemNome());
            if (alvo != null) {
                racaEquipamentoRepository.save(RacaEquipamentoInicial.builder()
                        .raca(raca)
                        .itemConfig(alvo)
                        .obrigatorio(ou(e.obrigatorio(), false))
                        .grupoEscolha(e.grupoEscolha())
                        .quantidade(ou(e.quantidade(), 1))
                        .build());
            }
        }
        for (var b : lista(item.bonusAtributos())) {
            AtributoConfig alvo = buscar(atributos, b.atributoNome());
            if (alvo != null) {
                racaBonusRepository.save(RacaBonusAtributo.builder()
                        .raca(raca).atributo(alvo).bonus(b.bonus()).build());
            }
        }
        for (String classeNome : lista(item.classesPermitidas())) {
            ClassePersonagem alvo = buscar(classes, classeNome);
            if (alvo != null) {
                racaClasseRepository.save(RacaClassePermitida.builder().raca(raca).classe(alvo).build());
            }
        }
        for (var p : lista(item.pontos())) {
            racaPontosRepository.save(RacaPontosConfig.builder()
                    .raca(raca)
                    .nivel(p.nivel())
                    .pontosAtributo(ou(p.pontosAtributo(), 0))
                    .pontosVantagem(ou(p.pontosVantagem(), 0))
                    .build());
        }
        for (var v : lista(item.vantagensPreDefinidas())) {
            VantagemConfig alvo = buscar(vantagens, v.vantagemNome());
            if (alvo != null) {
                racaVantagemRepository.save(RacaVantagemPreDefinida.builder()
                        .raca(raca).nivel(v.nivel()).vantagemConfig(alvo).build());
            }
        }
    }

    /**
     * Arquivo de antes traz fórmula sem alvo e dado sem faces: entra assim, com o problema à vista
     * e fora da conta. O que declara alvo ou faces segue a regra do cadastro.
     */
    private void conferirEfeitoImportado(ItemEfeito efeito) {
        if (efeito.getTipoEfeito() == TipoItemEfeito.FORMULA_CUSTOMIZADA) {
            boolean semAlvo = efeito.getAtributoAlvo() == null && efeito.getAptidaoAlvo() == null
                    && efeito.getBonusAlvo() == null && efeito.getAlvoFormula() == null;
            boolean valida = semAlvo
                    ? formulaEvaluatorService.isValid(efeito.getFormula(), "total", "nivel", "base")
                    : RegraEfeitoItem.temUmAlvo(efeito) && (efeito.getAlvoFormula() == null
                            || efeito.getAlvoFormula() == AlvoEfeito.VIDA
                            || efeito.getAlvoFormula() == AlvoEfeito.ESSENCIA)
                    && regraEfeitoItem.validar(efeito.getFormula(), efeito.getItemConfig().getJogo().getId()).valid();
            if (!valida) {
                throw new ValidationException("Fórmula inválida no item '" + efeito.getItemConfig().getNome()
                        + "': '" + efeito.getFormula() + "'");
            }
        }
        if (efeito.getTipoEfeito() == TipoItemEfeito.EFEITO_DADO && efeito.getDadoFaces() != null
                && (efeito.getDadoFaces() < 2 || efeito.getDadoFaces() > 100 || efeito.getDadoQuantidade() != null
                        && (efeito.getDadoQuantidade() < 1 || efeito.getDadoQuantidade() > 20))) {
            throw new ValidationException("Dado inválido em efeito de item.");
        }
        Integer custo = efeito.dadivaOuVazia().getHabilidadeCusto();
        if (custo != null && custo < 0) {
            throw new ValidationException("O custo de essência não pode ser negativo.");
        }
    }

    private static ConfigExportResponse.HabilidadePropriaExport habilidadePropria(Dadiva dadiva) {
        return dadiva.getHabilidadeNome() == null ? null : new ConfigExportResponse.HabilidadePropriaExport(
                dadiva.getHabilidadeNome(), dadiva.getHabilidadeDano(), dadiva.getHabilidadeDescricao(),
                dadiva.getHabilidadeCusto());
    }

    /** Nulo quando o que o item dá não existe no jogo. */
    private Dadiva dadivaDoArquivo(ConfigExportResponse.ItemEfeitoExport efeito,
            Map<String, VantagemConfig> vantagens, Map<String, CondicaoConfig> condicoes,
            Map<String, HabilidadeConfig> habilidades) {
        if (efeito.tipoEfeito() == TipoItemEfeito.DA_VANTAGEM) {
            VantagemConfig vantagem = buscar(vantagens, efeito.vantagemNome());
            // Título não se dá por item: fica de fora como alvo ausente
            if (vantagem == null || vantagem.getTipoVantagem() == TipoVantagem.TITULO) {
                return null;
            }
            int nivel = Math.clamp(ou(efeito.vantagemNivel(), 1), 1, Math.max(1, vantagem.getNivelMaximo()));
            return Dadiva.builder().vantagemAlvo(vantagem).vantagemNivel(nivel).build();
        }
        if (efeito.tipoEfeito() == TipoItemEfeito.DA_CONDICAO) {
            CondicaoConfig condicao = buscar(condicoes, efeito.condicaoNome());
            return condicao == null ? null : Dadiva.builder().condicaoAlvo(condicao).build();
        }
        if (efeito.habilidadeNome() != null) {
            HabilidadeConfig habilidade = buscar(habilidades, efeito.habilidadeNome());
            return habilidade == null ? null : Dadiva.builder().habilidadeAlvo(habilidade).build();
        }
        var propria = efeito.habilidadePropria();
        return propria == null || propria.nome() == null || propria.nome().isBlank() ? null
                : Dadiva.builder().habilidadeNome(propria.nome()).habilidadeDano(propria.dano())
                        .habilidadeDescricao(propria.descricao()).habilidadeCusto(propria.custo()).build();
    }

    private void importarSubRecursosDeItem(ItemConfig novo, ConfigExportResponse.ItemExport item,
            Map<String, AtributoConfig> atributos, Map<String, AptidaoConfig> aptidoes,
            Map<String, BonusConfig> bonus, Map<String, VantagemConfig> vantagens,
            Map<String, CondicaoConfig> condicoes, Map<String, HabilidadeConfig> habilidades) {
        for (var efeito : lista(item.efeitos())) {
            AtributoConfig atributo = buscar(atributos, efeito.atributoNome());
            AptidaoConfig aptidao = buscar(aptidoes, efeito.aptidaoNome());
            BonusConfig derivado = buscar(bonus, efeito.bonusNome());
            Dadiva dadiva = null;
            boolean semDadiva = false;
            if (efeito.tipoEfeito() != null && efeito.tipoEfeito().daAlgo()) {
                dadiva = dadivaDoArquivo(efeito, vantagens, condicoes, habilidades);
                semDadiva = dadiva == null;
            }
            if (semDadiva || perdeuAlvo(efeito.atributoNome(), atributo) || perdeuAlvo(efeito.aptidaoNome(), aptidao)
                    || perdeuAlvo(efeito.bonusNome(), derivado)) {
                log.warn("Efeito do item '{}' ignorado: alvo não encontrado.", novo.getNome());
                continue;
            }
            ItemEfeito copia = ItemEfeito.builder()
                    .itemConfig(novo)
                    .tipoEfeito(efeito.tipoEfeito())
                    .atributoAlvo(atributo)
                    .aptidaoAlvo(aptidao)
                    .bonusAlvo(derivado)
                    .valorFixo(efeito.valorFixo())
                    .formula(efeito.formula())
                    .descricaoEfeito(efeito.descricaoEfeito())
                    .alvoFormula(efeito.alvoFormula())
                    .dadoNome(efeito.dadoNome())
                    .dadoFaces(efeito.dadoFaces())
                    .dadoQuantidade(efeito.dadoQuantidade())
                    .dadiva(dadiva)
                    .build();
            conferirEfeitoImportado(copia);
            itemEfeitoRepository.save(copia);
        }
        for (var requisito : lista(item.requisitos())) {
            itemRequisitoRepository.save(ItemRequisito.builder()
                    .itemConfig(novo)
                    .tipo(requisito.tipo())
                    .alvo(requisito.alvo())
                    .valorMinimo(requisito.valorMinimo())
                    .build());
        }
    }

    /** Sublista sem ordem própria: por id, para a mesma configuração sair sempre igual. */
    private static <T extends BaseEntity> List<T> porId(List<T> registros, Function<T, Long> id) {
        return ativos(registros).stream().sorted(Comparator.comparing(id)).toList();
    }

    private List<ConfigExportResponse.KitExport> exportarKits(Long jogoId) {
        return kitRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .map(k -> new ConfigExportResponse.KitExport(
                        k.getNome(), k.getDescricao(), k.getIcone(), k.getOrdemExibicao(),
                        PecasDoKit.comItem(k).stream()
                                .map(p -> new ConfigExportResponse.KitItemExport(
                                        p.getItemConfig().getNome(), p.getQuantidade()))
                                .toList()))
                .toList();
    }

    /** Homônimo é pulado; peça sem item no jogo é ignorada, e kit que ficaria vazio não entra. */
    private void importarKits(Jogo jogo, List<ConfigExportResponse.KitExport> kits, Map<String, ItemConfig> itens) {
        for (var kit : kits) {
            Map<ItemConfig, Integer> pecas = new LinkedHashMap<>();
            for (var peca : Objects.requireNonNullElse(kit.pecas(), List.<ConfigExportResponse.KitItemExport>of())) {
                ItemConfig item = buscar(itens, peca.itemNome());
                if (item == null) {
                    log.warn("Kit '{}': item '{}' não existe no jogo, peça ignorada.", kit.nome(), peca.itemNome());
                    continue;
                }
                pecas.putIfAbsent(item, peca.quantidade());
            }
            if (pecas.isEmpty()) {
                log.warn("Kit '{}' ignorado: nenhuma peça existe no jogo.", kit.nome());
                continue;
            }
            gravar(KitConfig.class, jogo.getId(), "nome", kit.nome(), kit, KitConfig.builder()
                    .jogo(jogo)
                    .nome(kit.nome())
                    .descricao(kit.descricao())
                    .icone(kit.icone())
                    .ordemExibicao(ou(kit.ordemExibicao(), 0))
                    .build(), kitRepository::save)
                    .ifPresent(gravado -> pecas.forEach((item, quantidade) -> gravado.getPecas().add(KitItem.builder()
                            .kit(gravado).itemConfig(item).quantidade(quantidade)
                            .ordem(gravado.getPecas().size() + 1).build())));
        }
    }

    private static <T extends BaseEntity> List<T> ativos(List<T> registros) {
        return registros.stream().filter(BaseEntity::isActive).toList();
    }

    private static <T> Map<Long, String> nomes(List<T> registros, Function<T, Long> id, Function<T, String> nome) {
        return registros.stream().collect(Collectors.toMap(id, nome));
    }

    private static <T> String nome(Map<Long, String> nomes, T referencia, Function<T, Long> id) {
        return referencia == null ? null : nomes.get(id.apply(referencia));
    }

    private static <T extends BaseEntity> Map<String, T> porNome(List<T> registros, Function<T, String> nome) {
        return ativos(registros).stream()
                .collect(Collectors.toMap(r -> chave(nome.apply(r)), Function.identity(), (a, b) -> a, HashMap::new));
    }

    private static String chave(String nome) {
        return nome.toLowerCase(Locale.ROOT);
    }

    private static <T> T buscar(Map<String, T> registros, String nome) {
        return nome == null ? null : registros.get(chave(nome));
    }

    /** Havia uma referência, mas o alvo não existe (mais). */
    private static boolean perdeuAlvo(Object referencia, Object alvo) {
        return referencia != null && alvo == null;
    }

    private static <T> List<T> lista(List<T> valores) {
        return Objects.requireNonNullElse(valores, List.of());
    }

    private static <T> T ou(T valor, T padrao) {
        return Objects.requireNonNullElse(valor, padrao);
    }

    private void verificarAcessoMestre(Long jogoId) {
        Usuario usuarioAtual = getUsuarioAtual();
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);
        if (!isMestre || !autorizacao.alcanca(jogoId)) {
            throw new ForbiddenException("Apenas o Mestre pode exportar/importar configurações.");
        }
    }

    private Usuario getUsuarioAtual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new ForbiddenException("Usuário não autenticado.");
        }
        String email = authentication.getName();
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Usuário não encontrado"));
    }
}
