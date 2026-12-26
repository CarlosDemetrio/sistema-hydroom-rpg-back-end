package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.GameDefaultConfigProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.NpcDificuldadeConfigDTO;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.NpcDificuldadeConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import lombok.RequiredArgsConstructor;
import org.mapstruct.Named;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/** O percentual que vale para a dificuldade. Nada é gravado na leitura. */
@Component
@RequiredArgsConstructor
public class PercentualNpc {

    private final GameDefaultConfigProvider padroes;
    private final ConfiguracaoAtributoRepository atributoRepository;

    /** O gravado; sem ele, o de fábrica só para a dificuldade que ninguém mexeu; senão, 0. */
    @Named("percentualEfetivo")
    public Integer efetivo(NpcDificuldadeConfig dificuldade) {
        if (dificuldade.getPercentual() != null) {
            return dificuldade.getPercentual();
        }
        Map<String, Integer> valores = new HashMap<>();
        dificuldade.getValoresAtributo().forEach(v -> {
            String sigla = ReferenciaExcluida.ler(v.getAtributoConfig(), AtributoConfig::getAbreviacao);
            if (sigla != null) {
                valores.put(sigla, v.getValorBase());
            }
        });
        NpcDificuldadeConfigDTO fabrica = padroes.getDefaultNpcDificuldades().stream()
                .filter(f -> f.nome().equals(dificuldade.getNome()) && f.foco() == dificuldade.getFoco())
                .findFirst().orElse(null);
        if (fabrica == null) {
            return 0;
        }
        if (fabrica.valores().equals(valores)) {
            return fabrica.percentual();
        }
        // Atributo que o jogo excluiu não conta: excluir um não faz da dificuldade uma personalizada
        Map<String, Integer> doJogo = new HashMap<>(fabrica.valores());
        doJogo.keySet().retainAll(atributoRepository
                .findByJogoIdOrderByOrdemExibicao(dificuldade.getJogo().getId()).stream()
                .map(AtributoConfig::getAbreviacao)
                .collect(Collectors.toSet()));
        return doJogo.equals(valores) ? fabrica.percentual() : 0;
    }
}
