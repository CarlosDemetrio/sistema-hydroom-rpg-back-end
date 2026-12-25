package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import lombok.RequiredArgsConstructor;

import java.util.Map;

/** Faixas folgadas, só para a conta da ficha não estourar. */
@RequiredArgsConstructor
enum LimiteDaFicha {

    XP("xp", 999_999_999_999L, "O XP vai de 0 a 999.999.999.999"),
    RENASCIMENTOS("renascimentos", 999_999, "Os renascimentos vão de 0 a 999.999"),
    NIVEL_DE_ATRIBUTO("nivel", 999_999, "O nível do atributo vai de 0 a 999.999"),
    DANO_NO_MEMBRO("danoRecebido", 999_999, "O dano no membro vai de 0 a 999.999");

    private final String campo;
    private final long maximo;
    private final String mensagem;

    /** Só o que muda: a tela manda a ficha inteira, e um valor antigo fora da faixa não impede salvar o resto. */
    void conferir(Number novo, Number gravado) {
        if (novo == null || gravado != null && novo.longValue() == gravado.longValue()) {
            return;
        }
        if (novo.longValue() < 0 || novo.longValue() > maximo) {
            throw recusa();
        }
    }

    /** Sem somar antes de conferir: a própria soma estouraria. */
    void conferirSoma(long gravado, long acrescimo) {
        if (acrescimo > maximo - gravado) {
            throw recusa();
        }
    }

    private ValidationException recusa() {
        return new ValidationException(mensagem, Map.of(campo, mensagem));
    }
}
