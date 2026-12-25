package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaXpLancamento;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoLancamentoXp;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaXpLancamentoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/** O único que grava o histórico de XP, na transação de quem mudou o XP. */
@Component
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class XpLancamentos {

    private final FichaXpLancamentoRepository repository;
    private final CarteiraLancamentos carteiraLancamentos;

    /** Chamado com a ficha já no XP e no nível novos. */
    public FichaXpLancamento registrar(Ficha ficha, TipoLancamentoXp tipo, long xp, int nivelAntes,
                                       String motivo, Long corrigeId) {
        return repository.save(FichaXpLancamento.builder()
                .ficha(ficha)
                .tipo(tipo)
                .xp(xp)
                .totalDepois(Objects.requireNonNullElse(ficha.getXp(), 0L))
                .nivelAntes(nivelAntes)
                .nivelDepois(Objects.requireNonNullElse(ficha.getNivel(), 1))
                .motivo(motivo == null || motivo.isBlank() ? null : motivo)
                .corrigeId(corrigeId)
                .autorNome(carteiraLancamentos.autor())
                .build());
    }
}
