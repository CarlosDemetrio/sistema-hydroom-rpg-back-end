package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.GrupoNpcRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.NpcsEmCenaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CenaResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.GrupoNpc;
import br.com.hydroom.rpg.fichacontrolador.model.NpcEmCena;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.GrupoNpcRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.NpcEmCenaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Quem está em cena e os grupos de NPC. Nenhuma ficha é gravada. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CenaService {

    private static final int MAX_GRUPOS = 100;

    private final NpcEmCenaRepository cenaRepository;
    private final GrupoNpcRepository grupoRepository;
    private final FichaRepository fichaRepository;
    private final JogoRepository jogoRepository;

    public CenaResponse cena(Long jogoId) {
        return montar(fichaRepository.findNpcsComVida(jogoId),
                porFicha(jogoId).keySet(), grupoRepository.findDoJogo(jogoId));
    }

    @Transactional
    public CenaResponse npcs(Long jogoId, NpcsEmCenaRequest request) {
        travar(jogoId);
        var npcs = fichaRepository.findNpcsComVida(jogoId);
        var validos = ids(npcs);
        exigirNpcs(validos, request.fichaIds());
        var cena = porFicha(jogoId);
        if (request.emCena()) {
            entrar(jogoId, cena, request.fichaIds());
        } else {
            sair(cena, request.fichaIds());
        }
        var grupos = grupoRepository.findDoJogo(jogoId);
        esvaziados(grupos, cena.keySet(), validos);
        return montar(npcs, cena.keySet(), grupos);
    }

    @Transactional
    public CenaResponse criarGrupo(Long jogoId, GrupoNpcRequest request) {
        travar(jogoId);
        var npcs = fichaRepository.findNpcsComVida(jogoId);
        exigirNpcs(ids(npcs), request.fichaIds());
        var grupos = new ArrayList<>(grupoRepository.findDoJogo(jogoId));
        if (grupos.size() >= MAX_GRUPOS) {
            throw new ValidationException("O jogo já tem " + MAX_GRUPOS + " grupos.");
        }
        String nome = nomeLivre(grupos, request.nome(), null);
        grupos.add(grupoRepository.save(GrupoNpc.builder().jogoId(jogoId).nome(nome).cor(request.cor())
                .fichaIds(new HashSet<>(request.fichaIds())).build()));
        return montar(npcs, porFicha(jogoId).keySet(), grupos);
    }

    @Transactional
    public CenaResponse editarGrupo(Long jogoId, Long grupoId, GrupoNpcRequest request) {
        travar(jogoId);
        var grupos = grupoRepository.findDoJogo(jogoId);
        GrupoNpc grupo = grupo(grupos, grupoId);
        var npcs = fichaRepository.findNpcsComVida(jogoId);
        var validos = ids(npcs);
        exigirNpcs(validos, request.fichaIds());
        grupo.setNome(nomeLivre(grupos, request.nome(), grupoId));
        grupo.setCor(request.cor());
        var novos = new HashSet<>(request.fichaIds());
        novos.removeAll(grupo.getFichaIds());
        grupo.getFichaIds().retainAll(request.fichaIds());
        grupo.getFichaIds().addAll(novos);
        var cena = porFicha(jogoId);
        if (grupo.isEmCena()) {
            entrar(jogoId, cena, novos);
        }
        esvaziados(grupos, cena.keySet(), validos);
        return montar(npcs, cena.keySet(), grupos);
    }

    @Transactional
    public CenaResponse apagarGrupo(Long jogoId, Long grupoId) {
        travar(jogoId);
        var grupos = new ArrayList<>(grupoRepository.findDoJogo(jogoId));
        GrupoNpc grupo = grupo(grupos, grupoId);
        grupo.delete();
        grupos.remove(grupo);
        return montar(fichaRepository.findNpcsComVida(jogoId), porFicha(jogoId).keySet(), grupos);
    }

    @Transactional
    public CenaResponse grupoEmCena(Long jogoId, Long grupoId, boolean emCena) {
        travar(jogoId);
        var grupos = grupoRepository.findDoJogo(jogoId);
        GrupoNpc grupo = grupo(grupos, grupoId);
        var npcs = fichaRepository.findNpcsComVida(jogoId);
        var validos = ids(npcs);
        var doGrupo = grupo.getFichaIds().stream().filter(validos::contains).collect(Collectors.toSet());
        var cena = porFicha(jogoId);
        if (emCena) {
            if (doGrupo.isEmpty()) {
                throw new ValidationException("Este grupo não tem NPCs.");
            }
            grupo.setEmCena(true);
            entrar(jogoId, cena, doGrupo);
        } else {
            grupo.setEmCena(false);
            grupos.stream().filter(GrupoNpc::isEmCena).forEach(outro -> doGrupo.removeAll(outro.getFichaIds()));
            sair(cena, doGrupo);
        }
        esvaziados(grupos, cena.keySet(), validos);
        return montar(npcs, cena.keySet(), grupos);
    }

    private void travar(Long jogoId) {
        jogoRepository.findByIdParaAlterar(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
    }

    private Map<Long, NpcEmCena> porFicha(Long jogoId) {
        return cenaRepository.findByJogoId(jogoId).stream()
                .collect(Collectors.toMap(NpcEmCena::getFichaId, Function.identity()));
    }

    private void entrar(Long jogoId, Map<Long, NpcEmCena> cena, Collection<Long> fichaIds) {
        for (Long id : fichaIds) {
            cena.computeIfAbsent(id,
                    f -> cenaRepository.save(NpcEmCena.builder().jogoId(jogoId).fichaId(f).build()));
        }
    }

    private void sair(Map<Long, NpcEmCena> cena, Collection<Long> fichaIds) {
        cenaRepository.deleteAll(fichaIds.stream().map(cena::remove).filter(Objects::nonNull).toList());
    }

    /** Grupo sem ninguém em cena deixa de estar em cena. */
    private static void esvaziados(List<GrupoNpc> grupos, Set<Long> cena, Set<Long> validos) {
        grupos.stream().filter(GrupoNpc::isEmCena).filter(g -> !alguemEmCena(g, cena, validos))
                .forEach(g -> g.setEmCena(false));
    }

    private static boolean alguemEmCena(GrupoNpc grupo, Set<Long> cena, Set<Long> validos) {
        return grupo.getFichaIds().stream().anyMatch(id -> validos.contains(id) && cena.contains(id));
    }

    private static Set<Long> ids(List<Object[]> npcs) {
        return npcs.stream().map(n -> (Long) n[0]).collect(Collectors.toSet());
    }

    private static void exigirNpcs(Set<Long> validos, List<Long> pedidos) {
        if (!validos.containsAll(pedidos)) {
            throw new ValidationException("Escolha só NPCs deste jogo.");
        }
    }

    private static GrupoNpc grupo(List<GrupoNpc> grupos, Long grupoId) {
        return grupos.stream().filter(g -> g.getId().equals(grupoId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Grupo não encontrado: " + grupoId));
    }

    private static String nomeLivre(List<GrupoNpc> grupos, String pedido, Long proprio) {
        String nome = pedido.strip();
        if (grupos.stream().anyMatch(g -> !g.getId().equals(proprio) && g.getNome().equalsIgnoreCase(nome))) {
            throw new ConflictException("Já existe um grupo com o nome “" + nome + "”.");
        }
        return nome;
    }

    /** {@code npcs} vem por nome de {@code findNpcsComVida}; excluído não está nele. */
    private static CenaResponse montar(List<Object[]> npcs, Set<Long> cena, List<GrupoNpc> grupos) {
        var validos = ids(npcs);
        var emCena = npcs.stream().filter(n -> cena.contains((Long) n[0])).map(n -> {
            int total = n[4] == null ? 0 : (Integer) n[4];
            int atual = n[3] == null ? total : Math.clamp((Integer) n[3], 0, Math.max(total, 0));
            return new CenaResponse.Npc((Long) n[0], (String) n[1], atual, total,
                    n[2] == FichaStatus.ATIVA && atual > 0);
        }).toList();
        var lista = grupos.stream()
                .sorted(Comparator.comparing(GrupoNpc::getNome, String.CASE_INSENSITIVE_ORDER))
                .map(g -> new CenaResponse.Grupo(g.getId(), g.getNome(), g.getCor(),
                        g.isEmCena() && alguemEmCena(g, cena, validos),
                        g.getFichaIds().stream().filter(validos::contains).sorted().toList()))
                .toList();
        return new CenaResponse(emCena, lista);
    }
}
