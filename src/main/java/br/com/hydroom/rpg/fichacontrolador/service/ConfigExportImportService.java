package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.AtributoConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.BonusConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.SiglaValidationService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.SiglaValidationService.TipoSigla;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Table;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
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

    private final ConfiguracaoAtributoRepository atributoRepository;
    private final ConfiguracaoAptidaoRepository aptidaoRepository;
    private final BonusConfigRepository bonusRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final DadoProspeccaoConfigRepository dadoProspeccaoRepository;
    private final GeneroConfigRepository generoRepository;
    private final IndoleConfigRepository indoleRepository;
    private final MembroCorpoConfigRepository membroCorpoRepository;
    private final ConfiguracaoNivelRepository nivelRepository;
    private final PresencaConfigRepository presencaRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final TipoAptidaoRepository tipoAptidaoRepository;
    private final VantagemConfigRepository vantagemRepository;
    private final CategoriaVantagemRepository categoriaRepository;
    private final VantagemEfeitoRepository efeitoRepository;
    private final VantagemPreRequisitoRepository preRequisitoRepository;
    private final PontosVantagemConfigRepository pontosVantagemRepository;
    private final ClasseBonusRepository classeBonusRepository;
    private final ClasseAptidaoBonusRepository classeAptidaoBonusRepository;
    private final ClassePontosConfigRepository classePontosRepository;
    private final ClasseVantagemPreDefinidaRepository classeVantagemRepository;
    private final ClasseEquipamentoInicialRepository equipamentoRepository;
    private final RacaBonusAtributoRepository racaBonusRepository;
    private final RacaClassePermitidaRepository racaClasseRepository;
    private final RacaPontosConfigRepository racaPontosRepository;
    private final RacaVantagemPreDefinidaRepository racaVantagemRepository;
    private final RaridadeItemConfigRepository raridadeRepository;
    private final TipoItemConfigRepository tipoItemRepository;
    private final ItemConfigRepository itemRepository;
    private final ItemEfeitoRepository itemEfeitoRepository;
    private final ItemRequisitoRepository itemRequisitoRepository;
    private final HabilidadeConfigRepository habilidadeRepository;
    private final NpcDificuldadeConfigRepository npcRepository;
    private final AtributoConfiguracaoService atributoService;
    private final BonusConfiguracaoService bonusService;
    private final SiglaValidationService siglaValidationService;
    private final FormulaEvaluatorService formulaEvaluatorService;
    private final EntityManager entityManager;

    /**
     * Exporta todas as configurações de um jogo.
     */
    public ConfigExportResponse exportar(Long jogoId) {
        Jogo jogo = jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));

        verificarAcessoMestre(jogoId);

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

        var aptidoes = listaAptidoes.stream()
                .map(a -> new ConfigExportResponse.AptidaoExport(
                        a.getNome(), a.getDescricao(),
                        nome(nomesTipos, a.getTipoAptidao(), TipoAptidao::getId),
                        a.getOrdemExibicao()))
                .toList();

        var bonus = listaBonus.stream()
                .map(b -> new ConfigExportResponse.BonusExport(
                        b.getNome(), b.getDescricao(), b.getSigla(),
                        b.getFormulaBase(), b.getOrdemExibicao()))
                .toList();

        var classes = listaClasses.stream()
                .map(c -> new ConfigExportResponse.ClasseExport(
                        c.getNome(), c.getDescricao(), c.getOrdemExibicao(),
                        ativos(classeBonusRepository.findByClasseId(c.getId())).stream()
                                .map(b -> new ConfigExportResponse.ClasseBonusExport(
                                        nome(nomesBonus, b.getBonus(), BonusConfig::getId), b.getValorPorNivel()))
                                .filter(b -> b.bonusNome() != null)
                                .toList(),
                        ativos(classeAptidaoBonusRepository.findByClasseId(c.getId())).stream()
                                .map(b -> new ConfigExportResponse.ClasseAptidaoBonusExport(
                                        nome(nomesAptidoes, b.getAptidao(), AptidaoConfig::getId), b.getBonus()))
                                .filter(b -> b.aptidaoNome() != null)
                                .toList(),
                        ativos(classePontosRepository.findByClassePersonagemIdOrderByNivel(c.getId())).stream()
                                .map(p -> new ConfigExportResponse.PontosNivelExport(
                                        p.getNivel(), p.getPontosAtributo(), p.getPontosVantagem()))
                                .toList(),
                        ativos(classeVantagemRepository.findByClassePersonagemIdOrderByNivel(c.getId())).stream()
                                .map(v -> new ConfigExportResponse.VantagemPreDefinidaExport(
                                        v.getNivel(), nome(nomesVantagens, v.getVantagemConfig(), VantagemConfig::getId)))
                                .filter(v -> v.vantagemNome() != null)
                                .toList(),
                        ativos(equipamentoRepository.findByClasseId(c.getId())).stream()
                                .map(e -> new ConfigExportResponse.EquipamentoInicialExport(
                                        nome(nomesItens, e.getItemConfig(), ItemConfig::getId),
                                        e.isObrigatorio(), e.getGrupoEscolha(), e.getQuantidade()))
                                .filter(e -> e.itemNome() != null)
                                .toList()))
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
                        m.getNome(), m.getPorcentagemVida(), m.getOrdemExibicao()))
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
                        ativos(racaBonusRepository.findByRacaId(r.getId())).stream()
                                .map(b -> new ConfigExportResponse.RacaBonusExport(
                                        nome(nomesAtributos, b.getAtributo(), AtributoConfig::getId), b.getBonus()))
                                .filter(b -> b.atributoNome() != null)
                                .toList(),
                        ativos(racaClasseRepository.findByRacaId(r.getId())).stream()
                                .map(c -> nome(nomesClasses, c.getClasse(), ClassePersonagem::getId))
                                .filter(Objects::nonNull)
                                .toList(),
                        ativos(racaPontosRepository.findByRacaIdOrderByNivel(r.getId())).stream()
                                .map(p -> new ConfigExportResponse.PontosNivelExport(
                                        p.getNivel(), p.getPontosAtributo(), p.getPontosVantagem()))
                                .toList(),
                        ativos(racaVantagemRepository.findByRacaIdOrderByNivel(r.getId())).stream()
                                .map(v -> new ConfigExportResponse.VantagemPreDefinidaExport(
                                        v.getNivel(), nome(nomesVantagens, v.getVantagemConfig(), VantagemConfig::getId)))
                                .filter(v -> v.vantagemNome() != null)
                                .toList()))
                .toList();

        var vantagens = listaVantagens.stream()
                .map(v -> new ConfigExportResponse.VantagemExport(
                        v.getNome(), v.getDescricao(), v.getSigla(),
                        v.getNivelMaximo(), v.getFormulaCusto(),
                        v.getDescricaoEfeito(), v.getOrdemExibicao(), v.getTipoVantagem(),
                        nome(nomesCategorias, v.getCategoriaVantagem(), CategoriaVantagem::getId),
                        ativos(efeitoRepository.findByVantagemConfigId(v.getId())).stream()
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
                                        e.getValorFixo(), e.getValorPorNivel(), e.getFormula(), e.getDescricaoEfeito()))
                                .toList(),
                        ativos(preRequisitoRepository.findByVantagemId(v.getId())).stream()
                                .filter(p -> !perdeuAlvo(p.getRequisito(), nome(nomesVantagens, p.getRequisito(), VantagemConfig::getId))
                                        && !perdeuAlvo(p.getRaca(), nome(nomesRacas, p.getRaca(), Raca::getId))
                                        && !perdeuAlvo(p.getClasse(), nome(nomesClasses, p.getClasse(), ClassePersonagem::getId))
                                        && !perdeuAlvo(p.getAtributo(), nome(nomesAtributos, p.getAtributo(), AtributoConfig::getId))
                                        && !perdeuAlvo(p.getAptidao(), nome(nomesAptidoes, p.getAptidao(), AptidaoConfig::getId)))
                                .map(p -> new ConfigExportResponse.PreRequisitoExport(
                                        p.getTipo(),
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
                                        && !perdeuAlvo(e.getBonusAlvo(), nome(nomesBonus, e.getBonusAlvo(), BonusConfig::getId)))
                                .map(e -> new ConfigExportResponse.ItemEfeitoExport(
                                        e.getTipoEfeito(),
                                        nome(nomesAtributos, e.getAtributoAlvo(), AtributoConfig::getId),
                                        nome(nomesAptidoes, e.getAptidaoAlvo(), AptidaoConfig::getId),
                                        nome(nomesBonus, e.getBonusAlvo(), BonusConfig::getId),
                                        e.getValorFixo(), e.getFormula(), e.getDescricaoEfeito()))
                                .toList(),
                        itemRequisitoRepository.findByItemConfigId(i.getId()).stream()
                                .map(r -> new ConfigExportResponse.ItemRequisitoExport(
                                        r.getTipo(), r.getAlvo(), r.getValorMinimo()))
                                .toList()))
                .toList();

        var habilidades = ativos(habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId)).stream()
                .map(h -> new ConfigExportResponse.HabilidadeExport(
                        h.getNome(), h.getDescricao(), h.getDanoEfeito(), h.getOrdemExibicao()))
                .toList();

        var dificuldadesNpc = ativos(npcRepository.findByJogoIdOrderByOrdemExibicao(jogoId)).stream()
                .map(n -> new ConfigExportResponse.DificuldadeNpcExport(
                        n.getNome(), n.getDescricao(), n.getFoco(), n.getOrdemExibicao(),
                        ativos(n.getValoresAtributo()).stream()
                                .map(v -> new ConfigExportResponse.ValorAtributoExport(
                                        nome(nomesAtributos, v.getAtributoConfig(), AtributoConfig::getId), v.getValorBase()))
                                .filter(v -> v.atributoNome() != null)
                                .toList()))
                .toList();

        log.info("Configurações exportadas do jogo ID={}", jogoId);
        return new ConfigExportResponse(
                jogo.getNome(),
                atributos, tiposAptidao, aptidoes, bonus, classes,
                dadosProspeccao, generos, indoles, membrosCorpo, niveis,
                presencas, racas, vantagens,
                categorias, pontosVantagem, raridades, tiposItem, itens, habilidades, dificuldadesNpc
        );
    }

    /**
     * Importa configurações para um jogo destino.
     * Ignora itens cujo nome já existe no jogo (sem sobrescrever) e restaura os excluídos; os
     * sub-recursos só são criados para os itens criados ou restaurados nesta importação. Sigla, ímpeto, bônus e fórmula de item são validados como no cadastro;
     * custo de vantagem e efeito customizado são copiados como estão na origem.
     */
    @Transactional
    public void importar(Long jogoId, ConfigImportRequest request) {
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
            gravar(AtributoConfig.class, jogoId, "nome", item.nome(), "abreviacao", item.abreviacao(), dados,
                    atributoService::criar, id -> {
                        siglaValidationService.validarSiglaDisponivel(item.abreviacao(), jogoId, id, TipoSigla.ATRIBUTO);
                        atributoService.atualizar(id, dados);
                    });
        }

        // TiposAptidao

        for (var item : request.tiposAptidao()) {
            gravar(TipoAptidao.class, jogoId, "nome", item.nome(), TipoAptidao.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), tipoAptidaoRepository::save);
        }

        var tipos = porNome(tipoAptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId), TipoAptidao::getNome);

        // Aptidoes
        for (var item : request.aptidoes()) {
            TipoAptidao tipo = buscar(tipos, item.tipoAptidaoNome());
            if (tipo == null) {
                log.warn("TipoAptidao '{}' não encontrado no jogo {}, aptidão '{}' ignorada.",
                        item.tipoAptidaoNome(), jogoId, item.nome());
                continue;
            }
            gravar(AptidaoConfig.class, jogoId, "nome", item.nome(), AptidaoConfig.builder()
                    .jogo(jogo)
                    .tipoAptidao(tipo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), aptidaoRepository::save);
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
            gravar(BonusConfig.class, jogoId, "nome", item.nome(), "sigla", item.sigla(), dados,
                    bonusService::criar, id -> {
                        siglaValidationService.validarSiglaDisponivel(item.sigla(), jogoId, id, TipoSigla.BONUS);
                        bonusService.atualizar(id, dados);
                    });
        }

        // Classes

        Map<ClassePersonagem, ConfigExportResponse.ClasseExport> classesNovas = new LinkedHashMap<>();
        for (var item : request.classes()) {
            gravar(ClassePersonagem.class, jogoId, "nome", item.nome(), ClassePersonagem.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), classeRepository::save)
                    .ifPresent(gravada -> classesNovas.put(gravada, item));
        }

        // DadosProspeccao

        for (var item : request.dadosProspeccao()) {
            gravar(DadoProspeccaoConfig.class, jogoId, "nome", item.nome(), DadoProspeccaoConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .numeroFaces(item.numeroFaces())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), dadoProspeccaoRepository::save);
        }

        // Generos

        for (var item : request.generos()) {
            gravar(GeneroConfig.class, jogoId, "nome", item.nome(), GeneroConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), generoRepository::save);
        }

        // Indoles

        for (var item : request.indoles()) {
            gravar(IndoleConfig.class, jogoId, "nome", item.nome(), IndoleConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), indoleRepository::save);
        }

        // MembrosCorpo

        for (var item : request.membrosCorpo()) {
            gravar(MembroCorpoConfig.class, jogoId, "nome", item.nome(), MembroCorpoConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .porcentagemVida(item.porcentagemVida())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), membroCorpoRepository::save);
        }

        // Niveis

        for (var item : request.niveis()) {
            gravar(NivelConfig.class, jogoId, "nivel", item.nivel(), NivelConfig.builder()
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
            gravar(PresencaConfig.class, jogoId, "nome", item.nome(), PresencaConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), presencaRepository::save);
        }

        // Racas

        Map<Raca, ConfigExportResponse.RacaExport> racasNovas = new LinkedHashMap<>();
        for (var item : request.racas()) {
            gravar(Raca.class, jogoId, "nome", item.nome(), Raca.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), racaRepository::save)
                    .ifPresent(gravada -> racasNovas.put(gravada, item));
        }

        // Categorias de vantagem
        for (var item : request.categoriasVantagem()) {
            gravar(CategoriaVantagem.class, jogoId, "nome", item.nome(), CategoriaVantagem.builder()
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
            VantagemConfig dados = VantagemConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .sigla(item.sigla())
                    .nivelMaximo(ou(item.nivelMaximo(), 10))
                    .formulaCusto(item.formulaCusto())
                    .descricaoEfeito(item.descricaoEfeito())
                    .tipoVantagem(ou(item.tipoVantagem(), TipoVantagem.VANTAGEM))
                    .categoriaVantagem(buscar(categorias, item.categoriaNome()))
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build();
            // custo vai como está na origem: o padrão usa variáveis que o cadastro não aceita
            gravar(VantagemConfig.class, jogoId, "nome", item.nome(), "sigla", item.sigla(), dados,
                    nova -> {
                        siglaValidationService.validarSiglaDisponivel(item.sigla(), jogoId, null, TipoSigla.VANTAGEM);
                        return vantagemRepository.save(nova);
                    },
                    id -> siglaValidationService.validarSiglaDisponivel(item.sigla(), jogoId, id, TipoSigla.VANTAGEM))
                    .ifPresent(gravada -> vantagensNovas.put(gravada, item));
        }

        // Pontos de vantagem por nível

        for (var item : request.pontosVantagem()) {
            gravar(PontosVantagemConfig.class, jogoId, "nivel", item.nivel(), PontosVantagemConfig.builder()
                    .jogo(jogo)
                    .nivel(item.nivel())
                    .pontosGanhos(ou(item.pontosGanhos(), 1))
                    .build(), pontosVantagemRepository::save);
        }

        // Raridades, tipos de item e itens
        for (var item : request.raridades()) {
            gravar(RaridadeItemConfig.class, jogoId, "nome", item.nome(), RaridadeItemConfig.builder()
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
            gravar(TipoItemConfig.class, jogoId, "nome", item.nome(), TipoItemConfig.builder()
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
        for (var item : request.itens()) {
            RaridadeItemConfig raridade = buscar(raridades, item.raridadeNome());
            TipoItemConfig tipo = buscar(tiposItem, item.tipoNome());
            if (raridade == null || tipo == null) {
                log.warn("Item '{}' ignorado: raridade '{}' ou tipo '{}' não encontrado.",
                        item.nome(), item.raridadeNome(), item.tipoNome());
                continue;
            }
            gravar(ItemConfig.class, jogoId, "nome", item.nome(), ItemConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .raridade(raridade)
                    .tipo(tipo)
                    .peso(item.peso())
                    .valor(item.valor())
                    .duracaoPadrao(item.duracaoPadrao())
                    .nivelMinimo(ou(item.nivelMinimo(), 1))
                    .propriedades(item.propriedades())
                    .descricao(item.descricao())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), itemRepository::save)
                    .ifPresent(gravado -> itensNovos.put(gravado, item));
        }
        var itens = porNome(itemRepository.findByJogoIdOrderByOrdemExibicao(jogoId), ItemConfig::getNome);

        // Sub-recursos: agora que tudo existe, resolver as referências por nome
        var atributos = porNome(atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId), AtributoConfig::getNome);
        var aptidoes = porNome(aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId), AptidaoConfig::getNome);
        var bonus = porNome(bonusRepository.findByJogoIdOrderByOrdemExibicao(jogoId), BonusConfig::getNome);
        var membros = porNome(membroCorpoRepository.findByJogoIdOrderByOrdemExibicao(jogoId), MembroCorpoConfig::getNome);
        var classes = porNome(classeRepository.findByJogoIdOrderByOrdemExibicao(jogoId), ClassePersonagem::getNome);
        var racas = porNome(racaRepository.findByJogoIdOrderByOrdemExibicao(jogoId), Raca::getNome);
        var vantagens = porNome(vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId), VantagemConfig::getNome);

        vantagensNovas.forEach((vantagem, item) -> importarSubRecursosDeVantagem(
                vantagem, item, atributos, aptidoes, bonus, membros, vantagens, racas, classes));
        classesNovas.forEach((classe, item) -> importarSubRecursosDeClasse(
                classe, item, bonus, aptidoes, vantagens, itens));
        racasNovas.forEach((raca, item) -> importarSubRecursosDeRaca(raca, item, atributos, classes, vantagens));
        itensNovos.forEach((novo, item) -> importarSubRecursosDeItem(novo, item, atributos, aptidoes, bonus));

        // Habilidades
        for (var item : request.habilidades()) {
            gravar(HabilidadeConfig.class, jogoId, "nome", item.nome(), HabilidadeConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .danoEfeito(item.danoEfeito())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
                    .build(), habilidadeRepository::save);
        }

        // Dificuldades de NPC
        for (var item : request.dificuldadesNpc()) {
            gravar(NpcDificuldadeConfig.class, jogoId, "nome", item.nome(), NpcDificuldadeConfig.builder()
                    .jogo(jogo)
                    .nome(item.nome())
                    .descricao(item.descricao())
                    .foco(item.foco())
                    .ordemExibicao(ou(item.ordemExibicao(), 0))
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

        log.info("Configurações importadas para o jogo ID={}", jogoId);
    }

    /** Sub-recursos de um registro restaurado: os antigos são apagados, só os do arquivo voltam. */
    private static final Map<Class<?>, List<String>> SUB_REGISTROS = Map.of(
            VantagemConfig.class, List.of("vantagem_efeito.vantagem_config_id", "vantagem_pre_requisitos.vantagem_id"),
            ClassePersonagem.class, List.of("classe_bonus.classe_id", "classe_aptidao_bonus.classe_id",
                    "classe_pontos_config.classe_personagem_id", "classe_vantagem_predefinida.classe_personagem_id",
                    "classe_equipamentos_iniciais.classe_id"),
            Raca.class, List.of("raca_bonus_atributos.raca_id", "raca_classes_permitidas.raca_id",
                    "raca_pontos_config.raca_id", "raca_vantagem_predefinida.raca_id"),
            ItemConfig.class, List.of("item_efeitos.item_config_id", "item_requisitos.item_config_id"),
            NpcDificuldadeConfig.class, List.of("npc_dificuldade_atributo.npc_dificuldade_config_id"));

    /** Campos que a restauração não sobrescreve: identidade, auditoria e coleções. */
    private static final String[] CAMPOS_PRESERVADOS = {
            "id", "createdAt", "updatedAt", "createdBy", "updatedBy", "deletedAt",
            "preRequisitos", "efeitos", "requisitos", "bonusConfig", "aptidaoBonus", "pontosConfig",
            "vantagensPreDefinidas", "bonusAtributos", "classesPermitidas", "valoresAtributo"};

    private <T extends BaseEntity> Optional<T> gravar(Class<T> tipo, Long jogoId, String coluna, Object valor,
            T dados, UnaryOperator<T> criar) {
        return gravar(tipo, jogoId, coluna, valor, null, null, dados, criar, id -> { });
    }

    /**
     * Grava um registro do arquivo: homônimo ativo é pulado; excluído (mesmo nome, ou mesma sigla) é
     * restaurado com os dados do arquivo; senão é criado. Devolve vazio quando foi pulado.
     */
    private <T extends BaseEntity> Optional<T> gravar(Class<T> tipo, Long jogoId, String coluna, Object valor,
            String colunaSigla, String sigla, T dados, UnaryOperator<T> criar, Consumer<Long> validarRestauracao) {
        String tabela = tipo.getAnnotation(Table.class).name();
        if (!ids(tabela, coluna, jogoId, valor, false).isEmpty()) {
            return Optional.empty();
        }
        List<Long> excluidos = ids(tabela, coluna, jogoId, valor, true);
        if (excluidos.isEmpty() && sigla != null && !sigla.isBlank()) {
            excluidos = ids(tabela, colunaSigla, jogoId, sigla, true);
        }
        if (excluidos.isEmpty()) {
            return Optional.of(criar.apply(dados));
        }

        Long id = excluidos.get(0);
        for (String subRegistro : SUB_REGISTROS.getOrDefault(tipo, List.of())) {
            String[] alvo = subRegistro.split("\\.");
            entityManager.createNativeQuery("delete from " + alvo[0] + " where " + alvo[1] + " = :id")
                    .setParameter("id", id)
                    .executeUpdate();
        }
        entityManager.createNativeQuery("update " + tabela + " set deleted_at = null where id = :id")
                .setParameter("id", id)
                .executeUpdate();
        T restaurado = entityManager.find(tipo, id);
        entityManager.refresh(restaurado);
        validarRestauracao.accept(id);
        BeanUtils.copyProperties(dados, restaurado, CAMPOS_PRESERVADOS);
        return Optional.of(restaurado);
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
                    .build());
        }
        for (var pre : lista(item.preRequisitos())) {
            VantagemConfig requisito = buscar(vantagens, pre.vantagemNome());
            Raca raca = buscar(racas, pre.racaNome());
            ClassePersonagem classe = buscar(classes, pre.classeNome());
            AtributoConfig atributo = buscar(atributos, pre.atributoNome());
            AptidaoConfig aptidao = buscar(aptidoes, pre.aptidaoNome());
            if (perdeuAlvo(pre.vantagemNome(), requisito) || perdeuAlvo(pre.racaNome(), raca)
                    || perdeuAlvo(pre.classeNome(), classe) || perdeuAlvo(pre.atributoNome(), atributo)
                    || perdeuAlvo(pre.aptidaoNome(), aptidao)) {
                log.warn("Pré-requisito da vantagem '{}' ignorado: referência não encontrada.", vantagem.getNome());
                continue;
            }
            preRequisitoRepository.save(VantagemPreRequisito.builder()
                    .vantagem(vantagem)
                    .tipo(ou(pre.tipo(), TipoPreRequisito.VANTAGEM))
                    .requisito(requisito)
                    .raca(raca)
                    .classe(classe)
                    .atributo(atributo)
                    .aptidao(aptidao)
                    .nivelMinimo(pre.nivelMinimo())
                    .valorMinimo(pre.valorMinimo())
                    .build());
        }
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

    private void importarSubRecursosDeRaca(Raca raca, ConfigExportResponse.RacaExport item,
            Map<String, AtributoConfig> atributos, Map<String, ClassePersonagem> classes,
            Map<String, VantagemConfig> vantagens) {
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

    private void importarSubRecursosDeItem(ItemConfig novo, ConfigExportResponse.ItemExport item,
            Map<String, AtributoConfig> atributos, Map<String, AptidaoConfig> aptidoes,
            Map<String, BonusConfig> bonus) {
        for (var efeito : lista(item.efeitos())) {
            AtributoConfig atributo = buscar(atributos, efeito.atributoNome());
            AptidaoConfig aptidao = buscar(aptidoes, efeito.aptidaoNome());
            BonusConfig derivado = buscar(bonus, efeito.bonusNome());
            if (perdeuAlvo(efeito.atributoNome(), atributo) || perdeuAlvo(efeito.aptidaoNome(), aptidao)
                    || perdeuAlvo(efeito.bonusNome(), derivado)) {
                log.warn("Efeito do item '{}' ignorado: alvo não encontrado.", novo.getNome());
                continue;
            }
            if (efeito.tipoEfeito() == TipoItemEfeito.FORMULA_CUSTOMIZADA
                    && (efeito.formula() == null || !formulaEvaluatorService.isValid(efeito.formula(), "total", "nivel", "base"))) {
                throw new ValidationException("Fórmula inválida: '" + efeito.formula() + "'");
            }
            itemEfeitoRepository.save(ItemEfeito.builder()
                    .itemConfig(novo)
                    .tipoEfeito(efeito.tipoEfeito())
                    .atributoAlvo(atributo)
                    .aptidaoAlvo(aptidao)
                    .bonusAlvo(derivado)
                    .valorFixo(efeito.valorFixo())
                    .formula(efeito.formula())
                    .descricaoEfeito(efeito.descricaoEfeito())
                    .build());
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
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRole(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE);
        if (!isMestre) {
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
                .orElseThrow(() -> new IllegalStateException("Usuário não encontrado: " + email));
    }
}
