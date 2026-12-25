package br.com.hydroom.rpg.fichacontrolador.dto.request.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;

import java.util.Map;

/**
 * Uma mudança de cadastro, no vocabulário da exportação: referência sempre por nome ou sigla.
 *
 * @param nome   nome ou sigla do registro; em CRIAR, o nome do novo
 * @param campos em ALTERAR, o ausente fica como está e o nulo explícito limpa; lista enviada substitui
 *               a lista inteira. Para renomear, mandar {@code nome} aqui dentro
 */
public record OperacaoIa(AcaoIa acao, TipoCadastroIa tipo, String nome, Map<String, Object> campos) {
}
