package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.LancamentoInfluenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.SessaoInfluenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.MinhaInfluenciaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.PainelInfluenciaResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.ConfigInfluencia;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.InfluenciaLancamento;
import br.com.hydroom.rpg.fichacontrolador.model.RegrasJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.InfluenciaLancamentoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RegrasJogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Só lançamentos são gravados: nenhuma ficha, XP ou preço muda. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class InfluenciaService {

    private final InfluenciaLancamentoRepository lancamentoRepository;
    private final RegrasJogoRepository regrasJogoRepository;
    private final JogoRepository jogoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PartesDoJogoService partesDoJogoService;
    private final EntityManager entityManager;
    private final Eventos eventos;

    public PainelInfluenciaResponse painel(Long jogoId) {
        exigir(jogoId);
        ConfigInfluencia config = config(jogoId);
        List<InfluenciaLancamento> todos = lancamentoRepository.findByJogoIdOrderByDataAscIdAsc(jogoId);
        Map<Long, List<InfluenciaLancamento>> porFicha = porFicha(todos);
        var personagens = personagens(jogoId).stream().map(f -> {
            var saldo = saldo(porFicha, f.getId(), config);
            var faixa = InfluenciaRegra.faixa(saldo.nivel());
            return new PainelInfluenciaResponse.Personagem(f.getId(), f.getNome(), saldo.nivel(), saldo.sobra(),
                    faixa.nome(), faixa.efeito(), InfluenciaRegra.privilegios(saldo.nivel()));
        }).toList();
        // O histórico fica mesmo que o personagem tenha saído de jogo
        Map<Long, String> nomes = nomesDasFichas(todos);
        var historico = todos.reversed().stream()
                .map(l -> new PainelInfluenciaResponse.Lancamento(l.getId(), l.getFichaId(),
                        nomes.getOrDefault(l.getFichaId(), ""), l.getData(), l.getAcoes(), l.getPontos(),
                        l.isParticipou(), l.isDesfeito()))
                .toList();
        return new PainelInfluenciaResponse(config, personagens, grupo(todos, porFicha, config), historico);
    }

    public List<MinhaInfluenciaResponse> minha(Long jogoId) {
        exigir(jogoId);
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Long usuarioId = usuarioRepository.findByEmail(email).map(u -> u.getId()).orElse(null);
        ConfigInfluencia config = config(jogoId);
        if (!Boolean.TRUE.equals(config.jogadorVe())) {
            return List.of();
        }
        var porFicha = porFicha(lancamentoRepository.findByJogoIdOrderByDataAscIdAsc(jogoId));
        return personagens(jogoId).stream()
                .filter(f -> Objects.equals(f.getJogadorId(), usuarioId))
                .map(f -> {
                    int nivel = saldo(porFicha, f.getId(), config).nivel();
                    var faixa = InfluenciaRegra.faixa(nivel);
                    return new MinhaInfluenciaResponse(f.getId(), f.getNome(), nivel, faixa.nome(),
                            faixa.efeito(), InfluenciaRegra.privilegios(nivel));
                })
                .toList();
    }

    public ConfigInfluencia config(Long jogoId) {
        return Objects.requireNonNullElse(configGravada(jogoId), ConfigInfluencia.PADRAO);
    }

    /** Nula enquanto o Mestre não mexer: o jogo segue a tabela de fábrica. */
    public ConfigInfluencia configGravada(Long jogoId) {
        return regrasJogoRepository.findByJogoId(jogoId).map(RegrasJogo::getInfluencia).orElse(null);
    }

    @Transactional
    public PainelInfluenciaResponse salvarConfig(Long jogoId, ConfigInfluencia pedido) {
        exigir(jogoId);
        gravarConfig(jogoId, pedido);
        return painel(jogoId);
    }

    /** Também usado pela importação, que grava mesmo com a parte desligada. */
    @Transactional
    public void gravarConfig(Long jogoId, ConfigInfluencia pedido) {
        ConfigInfluencia atual = config(jogoId);
        ConfigInfluencia nova = InfluenciaRegra.juntar(atual, pedido);
        RegrasJogo regras = regrasJogoRepository.findByJogoId(jogoId).orElseGet(() -> RegrasJogo.builder()
                .jogo(jogoRepository.findById(jogoId)
                        .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId)))
                .build());
        regras.setInfluencia(nova);
        regrasJogoRepository.saveAndFlush(regras);
        // O que o jogador recebe nas regras muda: a cópia guardada no aparelho tem de vencer
        if (!Objects.equals(Boolean.TRUE.equals(atual.jogadorVe()), Boolean.TRUE.equals(nova.jogadorVe()))) {
            eventos.regras(jogoId);
        }
    }

    /** Mandar de novo o mesmo personagem na mesma data corrige o lançamento. */
    @Transactional
    public PainelInfluenciaResponse fecharSessao(Long jogoId, SessaoInfluenciaRequest request) {
        travar(jogoId);
        exigir(jogoId);
        if (request.data().isAfter(LocalDate.now().plusDays(1))) {
            throw new BusinessException("A sessão não pode ser no futuro.");
        }
        ConfigInfluencia config = config(jogoId);
        var emJogo = personagens(jogoId).stream().map(Ficha::getId).collect(Collectors.toSet());
        var doDia = lancamentoRepository.findByJogoIdOrderByDataAscIdAsc(jogoId).stream()
                .filter(l -> !l.isDesfeito() && l.getData().equals(request.data()))
                .collect(Collectors.toMap(InfluenciaLancamento::getFichaId, Function.identity(), (a, b) -> b));
        var vistos = new HashSet<Long>();
        for (var p : request.personagens()) {
            if (!emJogo.contains(p.fichaId())) {
                throw new BusinessException("Há um personagem que não está em jogo nesta mesa.");
            }
            if (!vistos.add(p.fichaId())) {
                throw new BusinessException("O mesmo personagem veio duas vezes.");
            }
            InfluenciaLancamento l = doDia.get(p.fichaId());
            if (l == null) {
                l = InfluenciaLancamento.builder()
                        .jogoId(jogoId)
                        .fichaId(p.fichaId())
                        .data(request.data())
                        .pontosPorNivel(config.pontosPorNivel())
                        .nivelInicial(config.nivelInicial())
                        .participou(true)
                        .build();
            }
            // Nulo mantém o que estava marcado, como na correção
            if (p.acoes() != null) {
                marcar(l, p.acoes(), config);
            }
            if (p.participou() != null) {
                l.setParticipou(p.participou());
            }
            lancamentoRepository.save(l);
        }
        lancamentoRepository.flush();
        return painel(jogoId);
    }

    @Transactional
    public PainelInfluenciaResponse corrigir(Long jogoId, Long id, LancamentoInfluenciaRequest request) {
        travar(jogoId);
        exigir(jogoId);
        InfluenciaLancamento l = lancamento(jogoId, id);
        if (l.isDesfeito()) {
            throw new BusinessException("Este lançamento foi desfeito.");
        }
        if (request.acoes() != null) {
            marcar(l, request.acoes(), config(jogoId));
        }
        if (request.participou() != null) {
            l.setParticipou(request.participou());
        }
        lancamentoRepository.saveAndFlush(l);
        return painel(jogoId);
    }

    @Transactional
    public PainelInfluenciaResponse desfazer(Long jogoId, Long id) {
        travar(jogoId);
        exigir(jogoId);
        InfluenciaLancamento l = lancamento(jogoId, id);
        l.setDesfeito(true);
        lancamentoRepository.saveAndFlush(l);
        return painel(jogoId);
    }

    /** Ação que já estava no lançamento vale como estava, mesmo que o jogo não a tenha mais. */
    private static void marcar(InfluenciaLancamento l, List<String> nomes, ConfigInfluencia config) {
        Map<String, ConfigInfluencia.Acao> conhecidas = new HashMap<>();
        config.acoes().forEach(a -> conhecidas.put(a.nome(), a));
        l.getAcoes().forEach(a -> conhecidas.put(a.nome(), a));
        var marcadas = new ArrayList<ConfigInfluencia.Acao>();
        for (String nome : nomes.stream().distinct().toList()) {
            var acao = conhecidas.get(nome);
            if (acao == null) {
                throw new BusinessException("A ação “" + nome + "” não existe neste jogo.");
            }
            marcadas.add(acao);
        }
        l.setAcoes(marcadas);
        l.setPontos(InfluenciaRegra.pontos(marcadas, config));
    }

    private InfluenciaLancamento lancamento(Long jogoId, Long id) {
        return lancamentoRepository.findById(id)
                .filter(l -> l.getJogoId().equals(jogoId))
                .orElseThrow(() -> new ResourceNotFoundException("Lançamento não encontrado: " + id));
    }

    private void exigir(Long jogoId) {
        partesDoJogoService.exigir(jogoId, ParteDoJogo.INFLUENCIA);
    }

    private void travar(Long jogoId) {
        jogoRepository.findByIdParaAlterar(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
    }

    /** Personagens de jogador em jogo: sem NPC, companheiro, rascunho, morto ou abandonado. */
    private List<Ficha> personagens(Long jogoId) {
        return entityManager.createQuery(
                        "select f from Ficha f where f.jogo.id = :jogo and f.isNpc = false "
                                + "and f.donoFichaId is null and f.jogadorId is not null "
                                + "and f.status not in (:fora) order by f.nome, f.id", Ficha.class)
                .setParameter("jogo", jogoId)
                .setParameter("fora", List.of(FichaStatus.RASCUNHO, FichaStatus.MORTA, FichaStatus.ABANDONADA))
                .getResultList();
    }

    private Map<Long, String> nomesDasFichas(List<InfluenciaLancamento> lancamentos) {
        if (lancamentos.isEmpty()) {
            return Map.of();
        }
        return entityManager.createQuery("select f from Ficha f where f.id in (:ids)", Ficha.class)
                .setParameter("ids", lancamentos.stream().map(InfluenciaLancamento::getFichaId)
                        .collect(Collectors.toSet()))
                .getResultList().stream()
                .collect(Collectors.toMap(Ficha::getId, Ficha::getNome));
    }

    private static Map<Long, List<InfluenciaLancamento>> porFicha(List<InfluenciaLancamento> todos) {
        return todos.stream().collect(Collectors.groupingBy(InfluenciaLancamento::getFichaId));
    }

    private static InfluenciaRegra.Saldo saldo(Map<Long, List<InfluenciaLancamento>> porFicha, Long fichaId,
                                               ConfigInfluencia config) {
        return InfluenciaRegra.saldo(porFicha.getOrDefault(fichaId, List.of()), config.nivelInicial());
    }

    /** Média, para baixo, dos níveis de quem participou da última sessão. */
    private static PainelInfluenciaResponse.Grupo grupo(List<InfluenciaLancamento> todos,
            Map<Long, List<InfluenciaLancamento>> porFicha, ConfigInfluencia config) {
        var participacoes = todos.stream().filter(l -> !l.isDesfeito() && l.isParticipou()).toList();
        if (participacoes.isEmpty()) {
            return null;
        }
        LocalDate ultima = participacoes.getLast().getData();
        var fichas = participacoes.stream().filter(l -> l.getData().equals(ultima))
                .map(InfluenciaLancamento::getFichaId).distinct().toList();
        int media = fichas.stream().mapToInt(id -> saldo(porFicha, id, config).nivel()).sum() / fichas.size();
        var faixa = InfluenciaRegra.faixaDoGrupo(media);
        return new PainelInfluenciaResponse.Grupo(media, ultima, fichas.size(), faixa.nome(), faixa.efeito(),
                faixa.xp());
    }
}
