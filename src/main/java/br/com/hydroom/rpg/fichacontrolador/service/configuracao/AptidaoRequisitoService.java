package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.AptidaoRequisitoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.AvaliadorRequisitos;
import br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Condições para gastar pontos em aptidão. Não avisa mudança de regras nem abre transação de
 * escrita: roda na de quem grava a aptidão ou o pré-requisito, que já avisa.
 */
@Service
@RequiredArgsConstructor
public class AptidaoRequisitoService {

    private final AptidaoRequisitoRepository repository;
    private final VantagemConfigRepository vantagemRepository;
    private final VantagemPreRequisitoRepository preRequisitoRepository;
    private final ConfiguracaoAptidaoRepository aptidaoRepository;
    private final ConfiguracaoAtributoRepository atributoRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final AvaliadorRequisitos avaliador;
    private final EntityManager entityManager;

    public Map<Long, List<AptidaoRequisito>> doJogo(Long jogoId) {
        return repository.findByJogoId(jogoId).stream()
                .collect(Collectors.groupingBy(r -> r.getAptidaoConfig().getId()));
    }

    public List<AptidaoRequisito> daAptidao(Long aptidaoId) {
        return repository.findByAptidaoConfigId(aptidaoId);
    }

    /** Substitui todas as condições da aptidão. */
    public void trocar(AptidaoConfig dona, List<AptidaoRequisitoRequest> pedido) {
        // Antes de ler as antigas: dois Mestres juntos deixariam as duas listas, como alternativas
        entityManager.lock(dona, LockModeType.PESSIMISTIC_WRITE);
        Long jogoId = dona.getJogo().getId();
        List<AptidaoRequisito> novos = montar(dona, pedido);
        if (!novos.isEmpty() && !alcancavel(jogoId, dona.getId(), novos)) {
            throw impossivel(dona.getNome());
        }
        repository.deleteAll(repository.findByAptidaoConfigId(dona.getId()));
        repository.saveAll(novos);
    }

    /** Se a aptidão, com estas condições, ainda poderia ter pontos de um jogador. */
    public boolean podeSerCumprido(AptidaoConfig dona, List<AptidaoRequisitoRequest> pedido) {
        return alcancavel(dona.getJogo().getId(), dona.getId(), montar(dona, pedido));
    }

    /**
     * Recusa o pré-requisito que faria uma vantagem deixar de ser alcançável. Jogo sem condição de
     * aptidão não muda em nada.
     */
    void exigirVantagemAlcancavel(VantagemConfig vantagem, VantagemPreRequisito novo) {
        Long jogoId = vantagem.getJogo().getId();
        Map<Long, List<AptidaoRequisito>> daAptidao = doJogo(jogoId);
        if (daAptidao.isEmpty()) {
            return;
        }
        Grafo grafo = grafo(jogoId);
        if (!alcancados(grafo, daAptidao).vantagens().contains(vantagem.getId())) {
            return;
        }
        grafo.preRequisitos().computeIfAbsent(vantagem.getId(), id -> new ArrayList<>()).add(novo);
        if (!alcancados(grafo, daAptidao).vantagens().contains(vantagem.getId())) {
            throw impossivel(vantagem.getNome());
        }
    }

    private static ConflictException impossivel(String nome) {
        return new ConflictException(
                "Ninguém conseguiria cumprir: para ter " + nome + ", seria preciso já ter " + nome + ".");
    }

    /** Valida os alvos, tira as repetidas do grupo e renumera os grupos de 0 em diante. */
    private List<AptidaoRequisito> montar(AptidaoConfig dona, List<AptidaoRequisitoRequest> pedido) {
        Long jogoId = dona.getJogo().getId();
        List<Integer> grupos = pedido.stream().map(AptidaoRequisitoRequest::grupo).distinct().sorted().toList();
        Map<List<Object>, AptidaoRequisito> semRepetir = new LinkedHashMap<>();
        for (AptidaoRequisitoRequest req : pedido) {
            if (req.tipo() == TipoPreRequisito.BONUS) {
                throw new ValidationException("Aptidão não exige bônus.");
            }
            AptidaoRequisito r = AptidaoRequisito.builder()
                    .aptidaoConfig(dona).tipo(req.tipo()).grupo(grupos.indexOf(req.grupo())).build();
            r.setNivelMinimo(null);
            Long alvo = null;
            switch (req.tipo()) {
                case VANTAGEM -> {
                    alvo = exigido(req.requisitoId(), "Escolha a vantagem exigida.");
                    r.setRequisito(doMesmoJogo(vantagemRepository.findById(alvo), jogoId, "VantagemConfig", alvo));
                    r.setNivelMinimo(Objects.requireNonNullElse(req.nivelMinimo(), 1));
                }
                case RACA -> {
                    alvo = exigido(req.racaId(), "Escolha a raça exigida.");
                    r.setRaca(doMesmoJogo(racaRepository.findById(alvo), jogoId, "Raça", alvo));
                }
                case CLASSE -> {
                    alvo = exigido(req.classeId(), "Escolha a classe exigida.");
                    r.setClasse(doMesmoJogo(classeRepository.findById(alvo), jogoId, "Classe", alvo));
                }
                case ATRIBUTO -> {
                    alvo = exigido(req.atributoId(), "Escolha o atributo exigido.");
                    r.setValorMinimo(exigido(req.valorMinimo(), "Informe o valor mínimo do atributo."));
                    r.setAtributo(doMesmoJogo(atributoRepository.findById(alvo), jogoId, "AtributoConfig", alvo));
                }
                case APTIDAO -> {
                    alvo = exigido(req.aptidaoId(), "Escolha a aptidão exigida.");
                    r.setValorMinimo(exigido(req.valorMinimo(), "Informe o valor mínimo da aptidão."));
                    r.setAptidao(doMesmoJogo(aptidaoRepository.findById(alvo), jogoId, "AptidaoConfig", alvo));
                    if (alvo.equals(dona.getId())) {
                        throw new ConflictException("Uma aptidão não pode exigir ela mesma.");
                    }
                }
                case NIVEL -> r.setValorMinimo(exigido(req.valorMinimo(), "Informe o nível mínimo exigido."));
                case RENASCIMENTO, ASCENSAO -> {
                    String recusa = req.tipo().recusaDaQuantidade(req.valorMinimo());
                    if (recusa != null) {
                        throw new ValidationException(recusa);
                    }
                    r.setValorMinimo(req.valorMinimo());
                }
            }
            semRepetir.putIfAbsent(Arrays.asList(r.getGrupo(), r.getTipo(), alvo,
                    r.getNivelMinimo(), r.getValorMinimo()), r);
        }
        return new ArrayList<>(semRepetir.values());
    }

    private static <T> T exigido(T valor, String mensagem) {
        if (valor == null) {
            throw new ValidationException(mensagem);
        }
        return valor;
    }

    private static <T extends ConfiguracaoEntity> T doMesmoJogo(Optional<T> achado, Long jogoId,
                                                                String tipo, Long id) {
        return achado.filter(MesmoJogo.doJogo(jogoId)).orElseThrow(() -> new ResourceNotFoundException(tipo, id));
    }

    /** As vantagens do jogo, o que cada uma pede e as que classe ou raça entregam. */
    private record Grafo(List<VantagemConfig> vantagens, Map<Long, List<VantagemPreRequisito>> preRequisitos,
                         Set<Long> dadas) {}

    private record Alcance(Set<Long> aptidoes, Set<Long> vantagens) {}

    private Grafo grafo(Long jogoId) {
        Set<Long> dadas = new HashSet<>(ids("select v.vantagemConfig.id from ClasseVantagemPreDefinida v "
                + "where v.classePersonagem.jogo.id = :jogo", jogoId));
        dadas.addAll(ids("select v.vantagemConfig.id from RacaVantagemPreDefinida v "
                + "where v.raca.jogo.id = :jogo", jogoId));
        return new Grafo(vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId),
                preRequisitoRepository.findByJogoId(jogoId).stream()
                        .collect(Collectors.groupingBy(p -> p.getVantagem().getId())),
                dadas);
    }

    private List<Long> ids(String consulta, Long jogoId) {
        return entityManager.createQuery(consulta, Long.class).setParameter("jogo", jogoId).getResultList();
    }

    private boolean alcancavel(Long jogoId, Long aptidaoId, List<AptidaoRequisito> novos) {
        Map<Long, List<AptidaoRequisito>> daAptidao = new HashMap<>(doJogo(jogoId));
        daAptidao.put(aptidaoId, novos);
        return alcancados(grafo(jogoId), daAptidao).aptidoes().contains(aptidaoId);
    }

    /**
     * Começa sem nada alcançado e repete até parar de mudar. Aptidão: cada grupo com ao menos uma
     * condição alcançável. Vantagem comum: cada tipo de pré-requisito com ao menos um alcançável.
     */
    private Alcance alcancados(Grafo grafo, Map<Long, List<AptidaoRequisito>> daAptidao) {
        Set<Long> aptidoes = new HashSet<>();
        Set<Long> vantagens = new HashSet<>();
        Set<Long> existentes = grafo.vantagens().stream().map(VantagemConfig::getId).collect(Collectors.toSet());
        // Aptidão sem condição, vantagem excluída e o que não é condição sobre vantagem ou aptidão: sempre
        Predicate<Requisito> alcancavel = r -> {
            if (r.getTipo() != TipoPreRequisito.VANTAGEM && r.getTipo() != TipoPreRequisito.APTIDAO
                    || avaliador.excluido(r)) {
                return true;
            }
            if (r.getTipo() == TipoPreRequisito.VANTAGEM) {
                Long id = r.getRequisito().getId();
                return !existentes.contains(id) || vantagens.contains(id);
            }
            Long id = r.getAptidao().getId();
            return !daAptidao.containsKey(id) || aptidoes.contains(id);
        };

        boolean mudou = true;
        while (mudou) {
            mudou = false;
            for (var entrada : daAptidao.entrySet()) {
                if (!aptidoes.contains(entrada.getKey())
                        && umDeCada(entrada.getValue(), AptidaoRequisito::getGrupo, alcancavel)) {
                    mudou = aptidoes.add(entrada.getKey());
                }
            }
            for (VantagemConfig v : grafo.vantagens()) {
                if (!vantagens.contains(v.getId()) && (v.getTipoVantagem() != TipoVantagem.VANTAGEM
                        || grafo.dadas().contains(v.getId())
                        || umDeCada(grafo.preRequisitos().getOrDefault(v.getId(), List.of()),
                                VantagemPreRequisito::getTipo, alcancavel))) {
                    mudou = vantagens.add(v.getId());
                }
            }
        }
        return new Alcance(aptidoes, vantagens);
    }

    private static <T extends Requisito, K> boolean umDeCada(List<T> condicoes,
                                                             java.util.function.Function<T, K> chave,
                                                             Predicate<Requisito> alcancavel) {
        return condicoes.stream().collect(Collectors.groupingBy(chave)).values().stream()
                .allMatch(grupo -> grupo.stream().anyMatch(alcancavel));
    }
}
