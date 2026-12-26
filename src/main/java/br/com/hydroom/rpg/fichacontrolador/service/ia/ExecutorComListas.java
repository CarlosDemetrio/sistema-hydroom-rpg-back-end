package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.model.BaseEntity;
import br.com.hydroom.rpg.fichacontrolador.model.ConfiguracaoEntity;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.BaseConfiguracaoService;

import java.util.Map;
import java.util.Set;

/** Cadastro com campos que não passam pelo DTO dele: listas e objetos com rota própria. */
class ExecutorComListas<T extends BaseEntity & ConfiguracaoEntity, C, U> extends ExecutorSimples<T, C, U> {

    private final Set<String> listas;

    ExecutorComListas(ApoioDosExecutores apoio, BaseConfiguracaoService<T> servico, Molde<T, C, U> molde,
                      Set<String> listas) {
        super(apoio, servico, molde);
        this.listas = listas;
    }

    @Override
    protected Map<String, String> trocarReferencias(Long jogoId, Map<String, Object> dados) {
        dados.keySet().removeAll(listas);
        return Map.of();
    }

    /** Nulo numa lista é a lista vazia, e quem trata disso é {@code gravarListas}. */
    @Override
    protected void limpar(String campo, Map<String, Object> dados) {
        if (!listas.contains(campo)) {
            super.limpar(campo, dados);
        }
    }
}
