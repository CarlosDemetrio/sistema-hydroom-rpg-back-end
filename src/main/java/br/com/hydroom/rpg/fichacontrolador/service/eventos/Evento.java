package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Aviso de que algo mudou. Não leva nome, valor de ficha nem texto de anotação: a tela busca pela
 * API, que aplica as permissões. {@code resumo} é a frase curta para quem pode saber dela.
 *
 * @param v      versão das regras em {@code regras}; nos demais, o relógio do servidor em ms
 * @param origem {@code X-Cliente-Id} da requisição que causou a mudança
 * @param autor  {@code MESTRE} ou {@code JOGADOR}
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Evento(
        String tipo,
        Long jogoId,
        Long fichaId,
        String parte,
        Long v,
        String origem,
        String autor,
        String resumo
) {
    static Evento pulso() {
        return new Evento("pulso", null, null, null, null, null, null, null);
    }

    Evento semTexto() {
        return new Evento(tipo, jogoId, fichaId, parte, v, origem, autor, null);
    }

    /** Troca a frase; quem não tinha nenhuma continua sem. */
    Evento comResumo(String outro) {
        return new Evento(tipo, jogoId, fichaId, parte, v, origem, autor, resumo == null ? null : outro);
    }
}
