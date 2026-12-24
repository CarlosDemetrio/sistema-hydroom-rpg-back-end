package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigemValorResponse;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/** Nunca entrega uma conta que não fecha com o total mostrado. */
@Slf4j
final class ConferenciaOrigens {

    private ConferenciaOrigens() {
    }

    /**
     * Devolve as parcelas só se a soma for o total. Em ficha morta ou abandonada a diferença é
     * esperada (o total ficou congelado); em ficha viva é defeito e vai para o log.
     */
    static List<OrigemValorResponse> conferir(Ficha ficha, String numero, List<OrigemValorResponse> parcelas, int total) {
        int soma = parcelas.stream().mapToInt(OrigemValorResponse::valor).sum();
        if (soma == total) {
            return parcelas;
        }
        if (ficha.getStatus() != FichaStatus.MORTA && ficha.getStatus() != FichaStatus.ABANDONADA) {
            log.error("Origens não fecham na ficha {}: {} tem total {} e as parcelas somam {}",
                    ficha.getId(), numero, total, soma);
        }
        return List.of();
    }
}
