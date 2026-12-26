package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.CompanheiroModeloConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAtributoRepository;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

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
    private final CompanheiroModeloConfigRepository modeloRepository;
    private final FichaAtributoRepository fichaAtributoRepository;

    /**
     * Depois que o XP do dono já foi gravado e recalculado, com o dono travado.
     *
     * @return os nomes de quem mudou
     */
    public List<String> acompanharDono(Ficha dono) {
        List<String> mudaram = new ArrayList<>();
        if (dono.ehCompanheiro() || !segueODono(dono)) {
            return mudaram;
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
                crescer(companheiro, nivelAnterior);
                fichaService.getObject().recalcularFicha(companheiro.getId());
                recuperacaoDoNivel.aposMudarDeNivel(companheiro, nivelAnterior);
            }
            eventos.ficha(companheiro, Parte.FICHA, "acompanhou o nível");
            mudaram.add(companheiro.getNome());
        }
        return mudaram;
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

    /** Copia de novo o XP e o nível do dono. Falso para quem não segue um dono, ou se ele foi excluído. */
    public boolean refazerPeloDono(Ficha ficha) {
        if (!ficha.ehCompanheiro() || !segueODono(ficha)) {
            return false;
        }
        Optional<Ficha> dono = fichaRepository.findById(ficha.getDonoFichaId());
        dono.ifPresent(d -> copiarDoDono(ficha, d));
        return dono.isPresent();
    }

    /** O de outro jogo é o mesmo 404 do inexistente. */
    public CompanheiroModeloConfig modeloDoJogo(Long modeloId, Long jogoId) {
        return modeloRepository.findByIdWithValores(modeloId)
                .filter(MesmoJogo.doJogo(jogoId))
                .orElseThrow(() -> new ResourceNotFoundException("CompanheiroModeloConfig", modeloId));
    }

    /** Valores iniciais do modelo, já com o crescimento até o nível em que o companheiro nasce. */
    public void aplicarModelo(Ficha companheiro, CompanheiroModeloConfig modelo) {
        int niveis = Objects.requireNonNullElse(companheiro.getNivel(), 1) - 1;
        modelo.getValoresAtributo().forEach(valor -> fichaAtributoRepository
                .findByFichaIdAndAtributoConfigId(companheiro.getId(), valor.getAtributoConfig().getId())
                .ifPresent(atributo -> {
                    atributo.setBase(valor.getValorBase());
                    atributo.setNivel(Math.max(0, valor.getPorNivel() * niveis));
                }));
    }

    /**
     * Antes do recálculo de quem mudou de nível. Soma só a diferença, para manter o que o Mestre mexeu
     * à mão. Sem modelo, ou modelo excluído: nada.
     */
    public void crescer(Ficha companheiro, int nivelAnterior) {
        if (companheiro.getModeloCompanheiroId() == null) {
            return;
        }
        int niveis = Objects.requireNonNullElse(companheiro.getNivel(), 1) - nivelAnterior;
        if (niveis == 0) {
            return;
        }
        modeloRepository.findByIdWithValores(companheiro.getModeloCompanheiroId())
                .ifPresent(modelo -> modelo.getValoresAtributo().forEach(valor -> fichaAtributoRepository
                        .findByFichaIdAndAtributoConfigId(companheiro.getId(), valor.getAtributoConfig().getId())
                        .ifPresent(atributo -> atributo.setNivel(
                                Math.max(0, atributo.getNivel() + valor.getPorNivel() * niveis)))));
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
