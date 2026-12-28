package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;

import java.util.List;

/** Condição valendo numa ficha. Os efeitos e o dano já vêm multiplicados pelos acúmulos. */
public record FichaCondicaoResponse(
        Long id,
        Long condicaoId,
        String nome,
        String cor,
        String descricao,
        DuracaoCondicao duracaoTipo,
        Integer rodadasRestantes,
        int acumulos,
        List<Efeito> efeitos,
        Integer danoPorRodada,
        boolean podeRemover,
        /* Itens equipados que dão a condição; vazia no resto */
        List<String> pelosItens
) {
    public record Efeito(String alvoNome, int valor) {}
}
