package br.com.hydroom.rpg.fichacontrolador.dto.response.ia;

/** A única resposta que traz a chave. */
public record ChaveIaResponse(ConexaoIaResponse conexao, String chave) {

    /** O registro de depuração do Spring escreve a resposta pelo {@code toString}. */
    @Override
    public String toString() {
        return "ChaveIaResponse[conexao=" + conexao.id() + "]";
    }
}
