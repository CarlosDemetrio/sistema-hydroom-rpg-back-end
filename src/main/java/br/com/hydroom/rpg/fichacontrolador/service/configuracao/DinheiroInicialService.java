package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.DinheiroInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.DinheiroInicialResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.DinheiroInicial;
import br.com.hydroom.rpg.fichacontrolador.model.MoedaConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.DinheiroInicialRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MoedaConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Dinheiro inicial de classes e raças. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class DinheiroInicialService {

    private final DinheiroInicialRepository repository;
    private final MoedaConfigRepository moedaRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final Eventos eventos;

    public List<DinheiroInicialResponse> daClasse(Long classeId) {
        return responder(classe(classeId).getJogo().getId(), repository.findByClasseId(classeId));
    }

    public List<DinheiroInicialResponse> daRaca(Long racaId) {
        return responder(raca(racaId).getJogo().getId(), repository.findByRacaId(racaId));
    }

    /** O de várias classes do jogo numa consulta só: uma lista por classe, vazia se não tem. */
    public Map<Long, List<DinheiroInicialResponse>> dasClasses(Long jogoId, List<Long> ids) {
        return porDono(jogoId, ids, repository.findByClasseIdIn(ids), DinheiroInicial::getClasseId);
    }

    public Map<Long, List<DinheiroInicialResponse>> dasRacas(Long jogoId, List<Long> ids) {
        return porDono(jogoId, ids, repository.findByRacaIdIn(ids), DinheiroInicial::getRacaId);
    }

    private Map<Long, List<DinheiroInicialResponse>> porDono(Long jogoId, List<Long> ids,
            List<DinheiroInicial> linhas, Function<DinheiroInicial, Long> dono) {
        Map<Long, MoedaConfig> moedas = moedas(jogoId);
        Map<Long, List<DinheiroInicial>> doDono = linhas.stream().collect(Collectors.groupingBy(dono));
        Map<Long, List<DinheiroInicialResponse>> resposta = new LinkedHashMap<>();
        ids.forEach(id -> resposta.put(id, responder(moedas, doDono.getOrDefault(id, List.of()))));
        return resposta;
    }

    @Transactional
    public List<DinheiroInicialResponse> trocarDaClasse(Long classeId, DinheiroInicialRequest pedido) {
        // Trava a classe: gravações juntas entram uma de cada vez
        classeRepository.travar(classeId);
        Long jogoId = classe(classeId).getJogo().getId();
        return trocar(jogoId, classeId, null, repository.findByClasseId(classeId), pedido);
    }

    @Transactional
    public List<DinheiroInicialResponse> trocarDaRaca(Long racaId, DinheiroInicialRequest pedido) {
        racaRepository.travar(racaId);
        Long jogoId = raca(racaId).getJogo().getId();
        return trocar(jogoId, null, racaId, repository.findByRacaId(racaId), pedido);
    }

    private ClassePersonagem classe(Long id) {
        return classeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Classe", id));
    }

    private Raca raca(Long id) {
        return racaRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Raça", id));
    }

    private List<DinheiroInicialResponse> trocar(Long jogoId, Long classeId, Long racaId,
                                                 List<DinheiroInicial> atuais, DinheiroInicialRequest pedido) {
        Map<Long, MoedaConfig> moedas = moedas(jogoId);
        Set<Long> citadas = new HashSet<>();
        for (DinheiroInicialRequest.Item item : pedido.itens()) {
            if (!moedas.containsKey(item.moedaId())) {
                throw new ResourceNotFoundException("Moeda", item.moedaId());
            }
            if (!citadas.add(item.moedaId())) {
                throw new CampoForaDaRegraException("Cada moeda entra uma vez só.",
                        Map.of("itens", "Cada moeda entra uma vez só."));
            }
        }
        repository.deleteAll(atuais);
        // Sem isso as linhas novas bateriam na chave única das antigas
        repository.flush();
        List<DinheiroInicial> novas = repository.saveAll(pedido.itens().stream()
                .map(i -> DinheiroInicial.builder().jogoId(jogoId).classeId(classeId).racaId(racaId)
                        .moedaId(i.moedaId()).quantidade(i.quantidade()).build())
                .toList());
        eventos.regras(jogoId);
        return responder(jogoId, novas);
    }

    private Map<Long, MoedaConfig> moedas(Long jogoId) {
        return moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoId).stream()
                .collect(Collectors.toMap(MoedaConfig::getId, m -> m, (a, b) -> a, LinkedHashMap::new));
    }

    private List<DinheiroInicialResponse> responder(Long jogoId, List<DinheiroInicial> linhas) {
        return responder(moedas(jogoId), linhas);
    }

    /** Na ordem das moedas. */
    private List<DinheiroInicialResponse> responder(Map<Long, MoedaConfig> moedas, List<DinheiroInicial> linhas) {
        Map<Long, Long> quantidades = linhas.stream()
                .collect(Collectors.toMap(DinheiroInicial::getMoedaId, DinheiroInicial::getQuantidade));
        return moedas.values().stream()
                .filter(m -> quantidades.containsKey(m.getId()))
                .map(m -> new DinheiroInicialResponse(m.getId(), m.getNome(), m.getCor(), quantidades.get(m.getId())))
                .toList();
    }
}
