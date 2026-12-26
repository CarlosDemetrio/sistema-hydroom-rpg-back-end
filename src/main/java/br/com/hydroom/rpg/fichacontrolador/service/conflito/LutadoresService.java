package br.com.hydroom.rpg.fichacontrolador.service.conflito;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ConflitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConflitoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** De ficha para lutador, com um número fixo de consultas. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class LutadoresService {

    private static final Pattern DADO_NO_TEXTO =
            Pattern.compile("(?<![\\p{L}\\d])(\\d{0,2})[dD](\\d{1,3})(?![\\p{L}\\d])");

    private final EntityManager entityManager;
    private final PartesDoJogoService partesDoJogoService;
    private final RegrasConflitoService regrasConflitoService;

    /** {@code participantes} e {@code ladoA}/{@code ladoB} na mesma ordem. */
    record Preparo(ConfigConflito config, String nomeA, String nomeB,
                   List<MotorDeConflito.Lutador> ladoA, List<MotorDeConflito.Lutador> ladoB,
                   List<ParticipanteConflito> participantes, List<ConflitoResponse.DeFora> deFora) {}

    private record Npc(String nome, int nivel, FichaStatus status) {}

    private record Vida(int atual, int total) {}

    Preparo preparar(Long jogoId, ConflitoRequest request) {
        partesDoJogoService.exigir(jogoId, ParteDoJogo.CONFLITO);
        ConfigConflito config = regrasConflitoService.config(jogoId);
        var alvos = regrasConflitoService.alvos(jogoId, config);
        List<Long> idsA = request.ladoA().fichaIds().stream().distinct().toList();
        List<Long> idsB = request.ladoB().fichaIds().stream().distinct().toList();
        Set<Long> ids = Stream.concat(idsA.stream(), idsB.stream()).collect(Collectors.toSet());
        Map<Long, Npc> npcs = npcs(jogoId, ids);
        if (!npcs.keySet().containsAll(ids)) {
            throw new ValidationException("Escolha só NPCs deste jogo.");
        }
        for (Long id : idsA) {
            if (idsB.contains(id)) {
                throw new ValidationException(npcs.get(id).nome() + " está nos dois lados. Tire de um.");
            }
        }

        Map<Long, Vida> vidas = new HashMap<>();
        linhas("select v.ficha.id, v.vidaAtual, v.vidaTotal from FichaVida v where v.ficha.id in (:ids)", ids)
                .forEach(l -> {
                    int total = l[2] == null ? 0 : (Integer) l[2];
                    vidas.put((Long) l[0], new Vida(l[1] == null ? total : Math.min((Integer) l[1], total), total));
                });
        Map<Long, Map<Long, Integer>> bonus = new HashMap<>();
        linhas("select b.ficha.id, b.bonusConfig.id, b.total from FichaBonus b where b.ficha.id in (:ids)", ids)
                .forEach(l -> bonus.computeIfAbsent((Long) l[0], k -> new HashMap<>())
                        .put((Long) l[1], (Integer) l[2]));
        Map<Long, Map<Long, Integer>> impetos = new HashMap<>();
        linhas("select a.ficha.id, a.atributoConfig.id, a.impeto from FichaAtributo a where a.ficha.id in (:ids)", ids)
                .forEach(l -> impetos.computeIfAbsent((Long) l[0], k -> new HashMap<>())
                        .put((Long) l[1], l[2] == null ? 0 : ((Double) l[2]).intValue()));
        // Essência desligada: o número gravado fica escondido e não conta
        boolean temEssencia = partesDoJogoService.ligada(jogoId, ParteDoJogo.ESSENCIA);
        Map<Long, FichaEssencia> essencias = entityManager.createQuery(
                        "select e from FichaEssencia e where e.ficha.id in (:ids)", FichaEssencia.class)
                .setParameter("ids", ids).getResultList().stream()
                .collect(Collectors.toMap(e -> e.getFicha().getId(), e -> e));
        Map<Long, List<List<MotorDeConflito.Dado>>> armas = armas(jogoId, ids);

        String nomeA = nome(request.ladoA().nome(), "Lado A");
        String nomeB = nome(request.ladoB().nome(), "Lado B");
        List<ParticipanteConflito> participantes = new ArrayList<>();
        List<ConflitoResponse.DeFora> deFora = new ArrayList<>();
        List<List<MotorDeConflito.Lutador>> lados = List.of(new ArrayList<>(), new ArrayList<>());
        for (int lado = MotorDeConflito.A; lado <= MotorDeConflito.B; lado++) {
            String letra = lado == MotorDeConflito.A ? "A" : "B";
            for (Long id : lado == MotorDeConflito.A ? idsA : idsB) {
                Npc npc = npcs.get(id);
                Vida vida = vidas.getOrDefault(id, new Vida(0, 0));
                String motivo = npc.status() != FichaStatus.ATIVA ? "não está em jogo"
                        : vida.atual() <= 0 ? "já está caído" : null;
                if (motivo != null) {
                    deFora.add(new ConflitoResponse.DeFora(id, npc.nome(), letra, motivo));
                    continue;
                }
                var meus = bonus.getOrDefault(id, Map.of());
                var meusImpetos = impetos.getOrDefault(id, Map.of());
                int iniciativa = meus.getOrDefault(alvos.iniciativa(), 0);
                int fisico = meus.getOrDefault(alvos.ataqueFisico(), 0);
                int magia = alvos.ataqueMagico() == null ? 0 : meus.getOrDefault(alvos.ataqueMagico(), 0);
                boolean magico = alvos.ataqueMagico() != null && magia > fisico;
                int ataque = magico ? magia : fisico;
                int defesa = alvos.defesas().stream().mapToInt(d -> meus.getOrDefault(d, 0)).max().orElse(0);
                int reducaoFisica = reducao(alvos.reducaoFisica(), meus, meusImpetos);
                int reducaoMagica = reducao(alvos.reducaoMagica(), meus, meusImpetos);
                List<MotorDeConflito.Dado> arma = melhorArma(armas.getOrDefault(id, List.of()));
                int magias = magico && temEssencia ? magias(essencias.get(id)) : 0;
                lados.get(lado).add(new MotorDeConflito.Lutador(npc.nome(), vida.atual(), iniciativa, ataque, magico,
                        defesa, reducaoFisica, reducaoMagica, arma, npc.nivel(), magias));
                participantes.add(new ParticipanteConflito(id, npc.nome(), npc.nivel(), letra, vida.atual(),
                        vida.atual(), vida.total(), iniciativa, ataque, magico, defesa, reducaoFisica, reducaoMagica,
                        texto(arma), magias));
            }
            if (lados.get(lado).isEmpty()) {
                throw new ValidationException("O lado " + (lado == MotorDeConflito.A ? nomeA : nomeB)
                        + " não tem ninguém de pé.");
            }
        }
        return new Preparo(config, nomeA, nomeB, lados.get(0), lados.get(1), participantes, deFora);
    }

    private static String nome(String pedido, String padrao) {
        return pedido == null || pedido.isBlank() ? padrao : pedido.strip();
    }

    /** O mesmo corte da cena: NPC do jogo, sem companheiros. */
    private Map<Long, Npc> npcs(Long jogoId, Set<Long> ids) {
        return entityManager.createQuery("select f.id, f.nome, f.nivel, f.status from Ficha f "
                        + "where f.id in (:ids) and f.jogo.id = :jogo and f.isNpc = true and f.donoFichaId is null",
                        Object[].class)
                .setParameter("ids", ids).setParameter("jogo", jogoId).getResultList().stream()
                .collect(Collectors.toMap(l -> (Long) l[0], l -> new Npc((String) l[1],
                        l[2] == null ? 1 : (Integer) l[2], (FichaStatus) l[3])));
    }

    private List<Object[]> linhas(String consulta, Set<Long> ids) {
        return entityManager.createQuery(consulta, Object[].class).setParameter("ids", ids).getResultList();
    }

    private static int reducao(RegrasConflitoService.Alvo alvo, Map<Long, Integer> bonus,
                               Map<Long, Integer> impetos) {
        return alvo == null ? 0
                : Math.max(0, (alvo.atributo() ? impetos : bonus).getOrDefault(alvo.id(), 0));
    }

    /** Cada magia custa um terço da essência cheia, para cima. */
    private static int magias(FichaEssencia essencia) {
        if (essencia == null || essencia.tetoOuTotal() <= 0) {
            return 0;
        }
        int custo = Math.ceilDiv(essencia.tetoOuTotal(), 3);
        int atual = essencia.getEssenciaAtual() == null ? 0 : Math.max(0, essencia.getEssenciaAtual());
        return Math.min(3, atual / custo);
    }

    /** Os dados de cada arma equipada e inteira, por ficha; arma sem dado não entra. */
    private Map<Long, List<List<MotorDeConflito.Dado>>> armas(Long jogoId, Set<Long> ids) {
        boolean desgasta = partesDoJogoService.ligada(jogoId, ParteDoJogo.DURABILIDADE);
        List<FichaItem> itens = entityManager.createQuery("select i from FichaItem i join fetch i.itemConfig c "
                        + "join fetch c.tipo t where i.ficha.id in (:ids) and i.equipado = true "
                        + "and t.categoria = :arma order by i.id", FichaItem.class)
                .setParameter("ids", ids).setParameter("arma", CategoriaItem.ARMA).getResultList().stream()
                .filter(i -> !(desgasta && i.getDuracaoAtual() != null && i.getDuracaoAtual() == 0))
                .toList();
        if (itens.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<MotorDeConflito.Dado>> dosEfeitos = entityManager.createQuery(
                        "select e from ItemEfeito e where e.itemConfig.id in (:ids) and e.tipoEfeito = :tipo "
                                + "order by e.id", ItemEfeito.class)
                .setParameter("ids", itens.stream().map(i -> i.getItemConfig().getId()).collect(Collectors.toSet()))
                .setParameter("tipo", TipoItemEfeito.EFEITO_DADO).getResultList().stream()
                .filter(e -> e.getDadoFaces() != null && e.getDadoFaces() > 0)
                .collect(Collectors.groupingBy(e -> e.getItemConfig().getId(), Collectors.mapping(
                        e -> new MotorDeConflito.Dado(Objects.requireNonNullElse(e.getDadoQuantidade(), 1),
                                e.getDadoFaces()), Collectors.toList())));
        Map<Long, List<List<MotorDeConflito.Dado>>> porFicha = new HashMap<>();
        for (FichaItem item : itens) {
            List<MotorDeConflito.Dado> dados = dosEfeitos.getOrDefault(item.getItemConfig().getId(), List.of());
            if (dados.isEmpty()) {
                dados = doTexto(item.getItemConfig().getPropriedades());
            }
            if (!dados.isEmpty()) {
                porFicha.computeIfAbsent(item.getFicha().getId(), k -> new ArrayList<>()).add(dados);
            }
        }
        return porFicha;
    }

    private static List<MotorDeConflito.Dado> doTexto(String propriedades) {
        List<MotorDeConflito.Dado> dados = new ArrayList<>();
        Matcher achado = DADO_NO_TEXTO.matcher(Objects.requireNonNullElse(propriedades, ""));
        while (achado.find()) {
            int quantidade = achado.group(1).isEmpty() ? 1 : Integer.parseInt(achado.group(1));
            int faces = Integer.parseInt(achado.group(2));
            if (quantidade >= 1 && quantidade <= 20 && faces >= 2 && faces <= 100) {
                dados.add(new MotorDeConflito.Dado(quantidade, faces));
            }
        }
        return dados;
    }

    /** Vale a de maior média; sem nenhuma, 1D3. */
    private static List<MotorDeConflito.Dado> melhorArma(List<List<MotorDeConflito.Dado>> armas) {
        return armas.stream()
                .max(Comparator.comparingInt((List<MotorDeConflito.Dado> arma) -> arma.stream()
                        .mapToInt(d -> d.quantidade() * (d.faces() + 1)).sum()))
                .orElse(List.of(new MotorDeConflito.Dado(1, 3)));
    }

    private static String texto(List<MotorDeConflito.Dado> arma) {
        return arma.stream().map(d -> d.quantidade() + "D" + d.faces()).collect(Collectors.joining(" + "));
    }
}
