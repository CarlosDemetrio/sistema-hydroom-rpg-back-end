package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaHabilidadeRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.HabilidadesEmLoteRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaHabilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Habilidades do personagem. Quem lê e escreve segue as regras do estado de combate. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaHabilidadeService {

    private static final int MAXIMO_POR_FICHA = HabilidadeProgressaoService.MAXIMO_POR_FICHA;

    private final ItensQueDao itensQueDao;
    private final FichaHabilidadeRepository repository;
    private final HabilidadeConfigRepository configRepository;
    private final FichaRepository fichaRepository;
    private final FichaVidaService fichaVidaService;
    private final PartesDoJogoService partesDoJogoService;
    private final Eventos eventos;
    private final HabilidadeProgressaoService progressao;
    private final AuthorizationService authz;
    private final HabilidadeConfigService cadastro;

    /** {@code podeAdicionar} vale para a lista do jogo. */
    public record Progressao(EntregaHabilidade entrega, boolean podeAdicionar,
                             List<HabilidadeConfig> disponiveis, List<HabilidadeConfig> proximas) {}

    public Progressao progressao(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> fichaNaoEncontrada(fichaId));
        fichaVidaService.verificarAcessoLeitura(ficha);
        PartesDoJogo partes = partesDoJogoService.doJogo(ficha.getJogo().getId());
        boolean pode = authz.isMestreNoJogo(ficha.getJogo().getId())
                || authz.isDonoDaFicha(fichaId) && partes.entregaHabilidade() != EntregaHabilidade.MESTRE_ENTREGA;
        boolean ligada = partes.ligada(ParteDoJogo.HABILIDADES);
        return new Progressao(partes.entregaHabilidade(), pode,
                ligada ? progressao.disponiveis(ficha) : List.of(),
                ligada ? progressao.proximas(ficha) : List.of());
    }

    public List<FichaHabilidade> listar(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> fichaNaoEncontrada(fichaId));
        fichaVidaService.verificarAcessoLeitura(ficha);
        if (!partesDoJogoService.ligada(ficha.getJogo().getId(), ParteDoJogo.HABILIDADES)) {
            return List.of();
        }
        return itensQueDao.habilidades(fichaId, repository.findByFichaIdComConfig(fichaId));
    }

    @Transactional
    public FichaHabilidade adicionar(Long fichaId, FichaHabilidadeRequest request) {
        Ficha ficha = paraMudar(fichaId);
        boolean daLista = request.habilidadeConfigId() != null;
        boolean temPropria = preenchido(request.nome()) != null || preenchido(request.danoEfeito()) != null
                || preenchido(request.descricao()) != null || request.custoEssencia() != null;
        if (daLista == temPropria || !daLista && preenchido(request.nome()) == null) {
            throw new BusinessException(ValidationMessages.Habilidade.ESCOLHA_OU_NOMEIE);
        }

        List<FichaHabilidade> atuais = repository.findByFichaIdComConfig(fichaId);
        FichaHabilidade gravada = daLista
                ? porDaLista(ficha, request.habilidadeConfigId(), atuais)
                : criarPropria(ficha, request, atuais);
        eventos.ficha(ficha, Parte.FICHA, "pôs a habilidade " + gravada.nomeVigente());
        // Preenche o nome dos itens que já dão a mesma
        itensQueDao.habilidades(fichaId, List.of(gravada));
        return gravada;
    }

    /** Só o Mestre. Tudo ou nada: qualquer recusa desfaz o pedido inteiro. Devolve a lista final. */
    @Transactional
    public List<FichaHabilidade> porEmLote(Long fichaId, HabilidadesEmLoteRequest request) {
        Ficha ficha = paraMudar(fichaId);
        Long jogoId = ficha.getJogo().getId();
        if (!authz.isMestreNoJogo(jogoId)) {
            throw new ForbiddenException("Só o Mestre põe várias habilidades de uma vez.");
        }
        List<HabilidadeConfig> pedidas = request.habilidadeConfigIds().stream().distinct()
                .map(id -> doJogo(id, jogoId))
                .sorted(Comparator.comparingInt(c -> HabilidadeProgressaoService.corrente(c).size()))
                .toList();
        Map<Long, String> antes = retrato(repository.findByFichaIdComConfig(fichaId));

        if (request.soEstas()) {
            tirarAsDeFora(fichaId, pedidas);
        }
        List<Long> ids = pedidas.stream().map(HabilidadeConfig::getId).toList();
        for (HabilidadeConfig config : pedidas) {
            List<FichaHabilidade> atuais = repository.findByFichaIdComConfig(fichaId);
            if (atuais.stream().noneMatch(h -> jaCoberta(h, config, ids))) {
                porDaLista(ficha, config.getId(), atuais);
            }
        }
        for (HabilidadesEmLoteRequest.Propria propria : request.proprias()) {
            porPropria(ficha, propria);
        }

        List<FichaHabilidade> depois = repository.findByFichaIdComConfig(fichaId);
        avisarDoLote(ficha, antes, retrato(depois));
        return itensQueDao.habilidades(fichaId, depois);
    }

    /** A anterior de uma pedida fica: a evolução toma a linha dela. */
    private void tirarAsDeFora(Long fichaId, List<HabilidadeConfig> pedidas) {
        Set<Long> ficam = new HashSet<>();
        pedidas.forEach(c -> HabilidadeProgressaoService.corrente(c).forEach(a -> ficam.add(a.getId())));
        repository.findByFichaIdComConfig(fichaId).stream()
                .filter(h -> !h.daPropriaFicha() && !ficam.contains(h.getHabilidadeConfig().getId()))
                .forEach(h -> {
                    h.delete();
                    repository.save(h);
                });
    }

    /** A ficha já tem esta, ou uma posterior que também foi pedida. */
    private static boolean jaCoberta(FichaHabilidade linha, HabilidadeConfig config, List<Long> pedidas) {
        if (linha.daPropriaFicha()) {
            return false;
        }
        HabilidadeConfig daLinha = linha.getHabilidadeConfig();
        return daLinha.getId().equals(config.getId()) || pedidas.contains(daLinha.getId())
                && HabilidadeProgressaoService.corrente(daLinha).stream().anyMatch(c -> c.getId().equals(config.getId()));
    }

    /** Pula o nome que a ficha já tem: repetir o pedido não duplica. */
    private void porPropria(Ficha ficha, HabilidadesEmLoteRequest.Propria propria) {
        String nome = propria.nome().trim();
        List<FichaHabilidade> atuais = repository.findByFichaIdComConfig(ficha.getId());
        if (atuais.stream().anyMatch(h -> h.nomeVigente().equalsIgnoreCase(nome))) {
            return;
        }
        if (!propria.guardarNoJogo()) {
            criarPropria(ficha, new FichaHabilidadeRequest(null, nome, propria.danoEfeito(), propria.descricao(),
                    propria.custoEssencia()), atuais);
            return;
        }
        HabilidadeConfig noJogo = cadastro.criar(HabilidadeConfig.builder()
                .jogo(ficha.getJogo())
                .nome(nome)
                .danoEfeito(preenchido(propria.danoEfeito()))
                .descricao(preenchido(propria.descricao()))
                .custoEssencia(propria.custoEssencia())
                .ordemExibicao(0)
                .build());
        porDaLista(ficha, noJogo.getId(), atuais);
    }

    private static Map<Long, String> retrato(List<FichaHabilidade> linhas) {
        Map<Long, String> retrato = new LinkedHashMap<>();
        linhas.forEach(h -> retrato.put(h.getId(), h.nomeVigente()));
        return retrato;
    }

    private void avisarDoLote(Ficha ficha, Map<Long, String> antes, Map<Long, String> depois) {
        long postas = depois.entrySet().stream().filter(e -> !e.getValue().equals(antes.get(e.getKey()))).count();
        long tiradas = antes.keySet().stream().filter(id -> !depois.containsKey(id)).count();
        if (postas > 0) {
            eventos.ficha(ficha, Parte.FICHA, "pôs " + quantas(postas));
        } else if (tiradas > 0) {
            eventos.ficha(ficha, Parte.FICHA, "tirou " + quantas(tiradas));
        }
    }

    private static String quantas(long n) {
        return n == 1 ? "1 habilidade" : n + " habilidades";
    }

    private HabilidadeConfig doJogo(Long configId, Long jogoId) {
        return configRepository.findById(configId)
                .filter(c -> c.getJogo().getId().equals(jogoId))
                .orElseThrow(() -> new BusinessException(ValidationMessages.Habilidade.DE_OUTRO_JOGO));
    }

    private FichaHabilidade criarPropria(Ficha ficha, FichaHabilidadeRequest request, List<FichaHabilidade> atuais) {
        recusarFichaCheia(atuais);
        FichaHabilidade nova = FichaHabilidade.builder().ficha(ficha).build();
        preencher(nova, request, atuais);
        return repository.save(nova);
    }

    private FichaHabilidade porDaLista(Ficha ficha, Long configId, List<FichaHabilidade> atuais) {
        HabilidadeConfig config = doJogo(configId, ficha.getJogo().getId());
        if (atuais.stream().anyMatch(h -> !h.daPropriaFicha()
                && h.getHabilidadeConfig().getId().equals(config.getId()))) {
            throw new BusinessException(ValidationMessages.Habilidade.REPETIDA);
        }
        recusarPassada(atuais, config);
        if (!authz.isMestreNoJogo(ficha.getJogo().getId())) {
            recusarAoJogador(ficha, config);
        }
        List<FichaHabilidade> trocadas = HabilidadeProgressaoService.anterioresNaFicha(atuais, config);
        // Trocar pela evolução não ocupa linha nova
        if (trocadas.isEmpty()) {
            recusarFichaCheia(atuais);
        }
        recusarNomeRepetido(atuais.stream().filter(h -> !trocadas.contains(h)).toList(), config.getNome(), null);
        return progressao.por(ficha, config, atuais);
    }

    private static void recusarPassada(List<FichaHabilidade> atuais, HabilidadeConfig config) {
        atuais.stream()
                .filter(h -> !h.daPropriaFicha() && HabilidadeProgressaoService.corrente(h.getHabilidadeConfig())
                        .stream().anyMatch(c -> c.getId().equals(config.getId())))
                .findFirst()
                .ifPresent(h -> {
                    throw new BusinessException(
                            ValidationMessages.Habilidade.JA_TEM_POSTERIOR.formatted(h.nomeVigente()));
                });
    }

    private void recusarAoJogador(Ficha ficha, HabilidadeConfig config) {
        if (!config.serveA(ficha.getClasse())) {
            throw new BusinessException(ValidationMessages.Habilidade.DE_OUTRA_CLASSE);
        }
        Integer nivel = config.getNivelMinimo();
        if (nivel == null) {
            return;
        }
        if (Objects.requireNonNullElse(ficha.getNivel(), 1) < nivel) {
            throw new BusinessException(ValidationMessages.Habilidade.CHEGA_NO_NIVEL.formatted(nivel));
        }
        if (partesDoJogoService.doJogo(ficha.getJogo().getId()).entregaHabilidade()
                == EntregaHabilidade.MESTRE_ENTREGA) {
            throw new BusinessException(ValidationMessages.Habilidade.SO_O_MESTRE_ENTREGA);
        }
    }

    private static void recusarFichaCheia(List<FichaHabilidade> atuais) {
        if (atuais.size() >= MAXIMO_POR_FICHA) {
            throw new BusinessException(ValidationMessages.Habilidade.LIMITE_DA_FICHA);
        }
    }

    @Transactional
    public FichaHabilidade atualizar(Long fichaId, Long id, FichaHabilidadeRequest request) {
        ItensQueDao.recusarSeVemDoItem(id);
        Ficha ficha = paraMudar(fichaId);
        FichaHabilidade habilidade = daFicha(fichaId, id);
        if (!habilidade.daPropriaFicha()) {
            throw new BusinessException(ValidationMessages.Habilidade.DA_LISTA_NAO_SE_EDITA);
        }
        if (request.habilidadeConfigId() != null || preenchido(request.nome()) == null) {
            throw new BusinessException(ValidationMessages.Habilidade.ESCOLHA_OU_NOMEIE);
        }
        preencher(habilidade, request, repository.findByFichaIdComConfig(fichaId));
        eventos.ficha(ficha, Parte.FICHA, "mudou a habilidade " + habilidade.getNome());
        return habilidade;
    }

    @Transactional
    public void remover(Long fichaId, Long id) {
        ItensQueDao.recusarSeVemDoItem(id);
        Ficha ficha = paraMudar(fichaId);
        FichaHabilidade habilidade = daFicha(fichaId, id);
        String nome = habilidade.nomeVigente();
        habilidade.delete();
        repository.save(habilidade);
        eventos.ficha(ficha, Parte.FICHA, "tirou a habilidade " + nome);
    }

    /** Com a trava da ficha: dois pedidos juntos não passam do limite nem repetem a mesma. */
    private Ficha paraMudar(Long fichaId) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> fichaNaoEncontrada(fichaId));
        fichaVidaService.verificarAcessoEscrita(ficha);
        partesDoJogoService.exigir(ficha.getJogo().getId(), ParteDoJogo.HABILIDADES);
        String encerrada = FichaVidaService.recusaDeEncerrada(ficha);
        if (encerrada != null) {
            throw new BusinessException(encerrada);
        }
        return ficha;
    }

    private FichaHabilidade daFicha(Long fichaId, Long id) {
        return repository.findByIdAndFichaId(id, fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Habilidade não encontrada nesta ficha: " + id));
    }

    private void preencher(FichaHabilidade habilidade, FichaHabilidadeRequest request,
                           List<FichaHabilidade> atuais) {
        String nome = request.nome().trim();
        recusarNomeRepetido(atuais, nome, habilidade.getId());
        habilidade.setNome(nome);
        habilidade.setDanoEfeito(preenchido(request.danoEfeito()));
        habilidade.setDescricao(preenchido(request.descricao()));
        habilidade.setCustoEssencia(HabilidadeConfigService.semZero(request.custoEssencia()));
    }

    private static void recusarNomeRepetido(List<FichaHabilidade> atuais, String nome, Long propriaId) {
        if (atuais.stream().anyMatch(h -> !h.getId().equals(propriaId) && h.nomeVigente().equalsIgnoreCase(nome))) {
            throw new BusinessException(ValidationMessages.Habilidade.REPETIDA);
        }
    }

    private static String preenchido(String texto) {
        return texto == null || texto.isBlank() ? null : texto;
    }

    private static ResourceNotFoundException fichaNaoEncontrada(Long fichaId) {
        return new ResourceNotFoundException("Ficha não encontrada: " + fichaId);
    }
}
