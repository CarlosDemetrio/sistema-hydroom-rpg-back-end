package br.com.hydroom.rpg.fichacontrolador.dto.response.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.StatusPropostaIa;
import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Proposta inteira, para conferir. {@code antes} e {@code depois} têm o mesmo tamanho e a mesma ordem:
 * dados nulos no antes é registro novo; no depois, excluído. {@code avisos} diz, antes de aplicar, o
 * que não terá volta.
 */
public record PropostaIaResponse(
        Long id,
        Long jogoId,
        String jogoNome,
        String origemNome,
        StatusPropostaIa status,
        String resumo,
        List<Registro> antes,
        List<Registro> depois,
        List<Exclusao> exclusoes,
        List<String> avisos,
        Integer fichasAfetadas,
        int pessoasConectadas,
        Long desfazDe,
        String pedidaPor,
        String aplicadaPor,
        LocalDateTime dataCriacao,
        LocalDateTime aplicadaEm,
        LocalDateTime expiraEm
) {
    public record Registro(String tipo, String nome, JsonNode dados) {
    }

    public record Exclusao(String tipo, String nome) {
    }
}
