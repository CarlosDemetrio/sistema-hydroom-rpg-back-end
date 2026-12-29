package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.Objects;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.RegrasJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.RegrasJogoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

/** O único que decide se uma parte do jogo está ligada. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PartesDoJogoService {

    private final RegrasJogoRepository regrasJogoRepository;

    public PartesDoJogo doJogo(Long jogoId) {
        return regrasJogoRepository.findByJogoId(jogoId)
                .map(PartesDoJogoService::retrato)
                .orElse(PartesDoJogo.TUDO);
    }

    public boolean ligada(Long jogoId, ParteDoJogo parte) {
        return doJogo(jogoId).ligada(parte);
    }

    /** Recusa a ação própria de uma parte desligada. */
    public void exigir(Long jogoId, ParteDoJogo parte) {
        if (!ligada(jogoId, parte)) {
            throw new BusinessException(parte.getRecusa());
        }
    }

    private static PartesDoJogo retrato(RegrasJogo regras) {
        Set<ParteDoJogo> desligadas = Arrays.stream(ParteDoJogo.values())
                .filter(parte -> parte == ParteDoJogo.INFLUENCIA
                        ? !Boolean.TRUE.equals(regras.getInfluenciaLigada())
                        : parte == ParteDoJogo.BADALARES
                        ? !Boolean.TRUE.equals(regras.getBadalaresLigados())
                        : parte == ParteDoJogo.MESA_ONLINE
                        ? !Boolean.TRUE.equals(regras.getMesaOnlineLigada())
                        : regras.getPartesDesligadas().contains(parte.name()))
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(ParteDoJogo.class)));
        return new PartesDoJogo(desligadas, !Boolean.FALSE.equals(regras.getDanoMembroAfetaVidaTotal()),
                Objects.requireNonNullElse(regras.getModoCustoVantagem(), ModoCustoVantagem.POR_NIVEL),
                new PapeisDeAtributo(id(regras.getAtributoVida()), id(regras.getAtributoEssencia()),
                        id(regras.getAtributoCarga())),
                !Boolean.FALSE.equals(regras.getSubirNivelRecupera()),
                Objects.requireNonNullElse(regras.getDadoTeste(), 20),
                Objects.requireNonNullElse(regras.getEvolucaoCompanheiro(), EvolucaoCompanheiro.NIVEL_DO_DONO),
                regras.getLimiteCompanheiros(),
                Boolean.TRUE.equals(regras.getEntradaComAprovacao()),
                Boolean.TRUE.equals(regras.getDanoExcedenteContinua()),
                Objects.requireNonNullElse(regras.getEntregaHabilidade(), EntregaHabilidade.JOGADOR_ADICIONA),
                !Boolean.FALSE.equals(regras.getJogadoresPassamItens()),
                !Boolean.FALSE.equals(regras.getRenascidoCumpreNivelDoItem()),
                !Boolean.FALSE.equals(regras.getJogadorRedistribuiPontos()),
                Objects.requireNonNullElse(regras.getModoPegarItem(), ModoPegarItem.LIVRE),
                !Boolean.FALSE.equals(regras.getJogadorSomaDinheiro()),
                !Boolean.FALSE.equals(regras.getJogadorCuraTudo()),
                !Boolean.FALSE.equals(regras.getJogadorVeItensDoMestre()),
                Boolean.TRUE.equals(regras.getNumeroSorteTravado()));
    }

    private static Long id(AtributoConfig atributo) {
        return atributo != null ? atributo.getId() : null;
    }
}
