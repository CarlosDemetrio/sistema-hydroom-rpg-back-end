package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;

import java.util.Map;
import java.util.Set;

/**
 * Faz uma operação de proposta num tipo de cadastro, pelo mesmo caminho do controller dele: mesmo DTO,
 * mesma validação e mesmo serviço. Roda dentro da transação de quem chama.
 */
public interface ExecutorDeCadastro {

    TipoCadastroIa tipo();

    /** Nomes de campo que as operações deste tipo aceitam. */
    Set<String> camposAceitos();

    Efeito criar(Long jogoId, String nome, Map<String, Object> campos);

    Efeito alterar(Long jogoId, String nome, Map<String, Object> campos);

    Efeito excluir(Long jogoId, String nome);

    /** Como o registro se chamava e como ficou; nulo de um lado quando nasceu ou foi excluído. */
    record Efeito(Identidade antes, Identidade depois) {
    }

    record Identidade(String nome, String sigla) {
    }
}
