package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ExigirRenascimentoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.VantagemComRenascimentoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemPreRequisitoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Jogo criado antes do requisito de renascimento: o Mestre escolhe o que passa a exigir o que o texto já diz. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RenascimentoVantagensService {

    private static final Pattern TEXTO =
            Pattern.compile("Requer (\\d{1,2}) Renascimentos?", Pattern.CASE_INSENSITIVE);

    private final JogoRepository jogoRepository;
    private final VantagemConfigRepository vantagemRepository;
    private final VantagemPreRequisitoRepository preRequisitoRepository;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final Eventos eventos;

    /** Devolve o que falta exigir; ao gravar, o que acabou de ser gravado. */
    @Transactional
    public List<VantagemComRenascimentoResponse> exigir(Long jogoId, ExigirRenascimentoRequest pedido) {
        // Dois pedidos juntos não criam o requisito duas vezes
        jogoRepository.findByIdParaAlterar(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo", jogoId));
        Map<Long, VantagemConfig> achadas = new LinkedHashMap<>();
        Map<Long, Integer> quantos = new HashMap<>();
        for (VantagemConfig vantagem : vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId)) {
            Matcher texto = TEXTO.matcher(Objects.requireNonNullElse(vantagem.getDescricao(), ""));
            if (!texto.find()) {
                continue;
            }
            int exige = Integer.parseInt(texto.group(1));
            if (TipoPreRequisito.RENASCIMENTO.recusaDaQuantidade(exige) == null) {
                achadas.put(vantagem.getId(), vantagem);
                quantos.put(vantagem.getId(), exige);
            }
        }
        Set<Long> jaExigem = preRequisitoRepository.findByJogoId(jogoId).stream()
                .filter(p -> p.getTipo() == TipoPreRequisito.RENASCIMENTO)
                .map(p -> p.getVantagem().getId())
                .collect(Collectors.toSet());

        boolean simular = !Boolean.FALSE.equals(pedido.simular());
        Collection<Long> escolhidas = simular ? achadas.keySet() : escolhidas(pedido);
        // Antes de gravar a primeira: um id de fora recusa o pedido inteiro
        escolhidas.stream().filter(id -> !achadas.containsKey(id)).findFirst().ifPresent(id -> {
            throw new ResourceNotFoundException("VantagemConfig", id);
        });

        Map<Long, Long> quemTem = fichaVantagemRepository
                .contarPorVantagem(jogoId, List.of(FichaStatus.MORTA, FichaStatus.ABANDONADA)).stream()
                .collect(Collectors.toMap(linha -> (Long) linha[0], linha -> (Long) linha[1]));
        // Repetir o pedido não duplica: quem já exige fica de fora
        List<VantagemComRenascimentoResponse> faltavam = escolhidas.stream()
                .filter(id -> !jaExigem.contains(id))
                .map(id -> new VantagemComRenascimentoResponse(id, achadas.get(id).getNome(), quantos.get(id),
                        quemTem.getOrDefault(id, 0L)))
                .toList();

        if (!simular && !faltavam.isEmpty()) {
            preRequisitoRepository.saveAll(faltavam.stream()
                    .map(falta -> VantagemPreRequisito.builder()
                            .vantagem(achadas.get(falta.id()))
                            .tipo(TipoPreRequisito.RENASCIMENTO)
                            .valorMinimo(falta.exige())
                            .build())
                    .toList());
            eventos.regras(jogoId);
        }
        return faltavam;
    }

    private static Set<Long> escolhidas(ExigirRenascimentoRequest pedido) {
        if (pedido.vantagemIds() == null || pedido.vantagemIds().isEmpty()
                || pedido.vantagemIds().stream().anyMatch(Objects::isNull)) {
            throw new ValidationException("Escolha ao menos uma vantagem.");
        }
        return new LinkedHashSet<>(pedido.vantagemIds());
    }
}
