package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigemValorResponse;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoOrigem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Parcelas registradas durante um cálculo, só em memória. A chave é a própria instância
 * calculada (FichaAtributo, FichaVida etc.).
 */
public class OrigensCalculo {

    private final Map<Object, List<OrigemValorResponse>> porAlvo = new IdentityHashMap<>();

    void adicionar(Object alvo, TipoOrigem origem, String nome, Integer valor) {
        adicionar(alvo, new OrigemValorResponse(origem, nome, valor != null ? valor : 0, false, null, null));
    }

    /** Parcela zero não entra; a mesma fonte no mesmo alvo vira uma parcela só. */
    void adicionar(Object alvo, OrigemValorResponse parcela) {
        if (parcela.valor() == 0) {
            return;
        }
        List<OrigemValorResponse> parcelas = porAlvo.computeIfAbsent(alvo, a -> new ArrayList<>());
        for (int i = 0; i < parcelas.size(); i++) {
            OrigemValorResponse atual = parcelas.get(i);
            if (atual.origem() == parcela.origem() && atual.insolitus() == parcela.insolitus()
                    && Objects.equals(atual.nome(), parcela.nome())
                    && Objects.equals(atual.formula(), parcela.formula())) {
                int soma = atual.valor() + parcela.valor();
                if (soma == 0) {
                    parcelas.remove(i);
                } else {
                    parcelas.set(i, new OrigemValorResponse(atual.origem(), atual.nome(), soma,
                            atual.insolitus(), atual.formula(), atual.atributos()));
                }
                return;
            }
        }
        parcelas.add(parcela);
    }

    public List<OrigemValorResponse> de(Object alvo) {
        return porAlvo.getOrDefault(alvo, List.of()).stream()
                .sorted(Comparator.comparing(OrigemValorResponse::origem))
                .toList();
    }
}
