package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/** Conforme a regra do jogo, o companheiro tem o XP e o nível do dono. Quem chama já travou o dono. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
@RequiredArgsConstructor
public class CompanheirosService {

    private final FichaRepository fichaRepository;
    private final RecuperacaoDoNivel recuperacaoDoNivel;
    private final Eventos eventos;
    private final EntityManager entityManager;
    private final ObjectProvider<FichaService> fichaService;
    private final PartesDoJogoService partesDoJogoService;

    /** Depois que o XP do dono já foi gravado e recalculado, com o dono travado. */
    public void acompanharDono(Ficha dono) {
        if (dono.ehCompanheiro() || !segueODono(dono)) {
            return;
        }
        // Dono e depois companheiros, em ordem de id: a mesma ordem do lote de condições
        for (Ficha companheiro : fichaRepository.travarCompanheiros(dono.getId())) {
            // Se já estava carregada, a trava não a atualiza
            entityManager.refresh(companheiro);
            if (companheiro.getStatus() == FichaStatus.MORTA || companheiro.getStatus() == FichaStatus.ABANDONADA) {
                continue;
            }
            Long xpAnterior = companheiro.getXp();
            int nivelAnterior = Objects.requireNonNullElse(companheiro.getNivel(), 1);
            copiarDoDono(companheiro, dono);
            boolean mudouDeNivel = companheiro.getNivel() != nivelAnterior;
            if (!mudouDeNivel && Objects.equals(companheiro.getXp(), xpAnterior)) {
                continue;
            }
            fichaRepository.save(companheiro);
            if (mudouDeNivel) {
                fichaService.getObject().recalcularFicha(companheiro.getId());
                recuperacaoDoNivel.aposMudarDeNivel(companheiro, nivelAnterior);
            }
            eventos.ficha(companheiro, Parte.FICHA, "acompanhou o nível");
        }
    }

    /**
     * Só os campos, sem gravar nem recalcular. O nível é copiado, e não refeito pela tabela: trocar a
     * regra depois não derruba ninguém.
     */
    public void copiarDoDono(Ficha companheiro, Ficha dono) {
        if (!segueODono(dono)) {
            return;
        }
        companheiro.setXp(dono.getXp());
        companheiro.setNivel(Objects.requireNonNullElse(dono.getNivel(), 1));
    }

    /** Recusa mudar o XP direto em quem o recebe do dono. */
    public void exigirXpProprio(Ficha ficha) {
        if (ficha.ehCompanheiro() && segueODono(ficha)) {
            throw new BusinessException("Este companheiro acompanha o nível do dono.");
        }
    }

    private boolean segueODono(Ficha ficha) {
        return partesDoJogoService.doJogo(ficha.getJogo().getId()).evolucaoCompanheiro()
                == EvolucaoCompanheiro.NIVEL_DO_DONO;
    }
}
