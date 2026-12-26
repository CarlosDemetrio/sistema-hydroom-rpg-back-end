package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.GameDefaultConfigProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.NpcDificuldadeConfigDTO;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.NpcDificuldadeConfig;
import lombok.RequiredArgsConstructor;
import org.mapstruct.Named;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/** O percentual que vale para a dificuldade. Nada é gravado na leitura. */
@Component
@RequiredArgsConstructor
public class PercentualNpc {

    private final GameDefaultConfigProvider padroes;

    /** O gravado; sem ele, o de fábrica só para a dificuldade que ninguém mexeu; senão, 0. */
    @Named("percentualEfetivo")
    public Integer efetivo(NpcDificuldadeConfig dificuldade) {
        if (dificuldade.getPercentual() != null) {
            return dificuldade.getPercentual();
        }
        Map<String, Integer> valores = new HashMap<>();
        dificuldade.getValoresAtributo().forEach(v -> valores.put(
                ReferenciaExcluida.ler(v.getAtributoConfig(), AtributoConfig::getAbreviacao), v.getValorBase()));
        return padroes.getDefaultNpcDificuldades().stream()
                .filter(f -> f.nome().equals(dificuldade.getNome()) && f.foco() == dificuldade.getFoco()
                        && f.valores().equals(valores))
                .map(NpcDificuldadeConfigDTO::percentual)
                .findFirst().orElse(0);
    }
}
