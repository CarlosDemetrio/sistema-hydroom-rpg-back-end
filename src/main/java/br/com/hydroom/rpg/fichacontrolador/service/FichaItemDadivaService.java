package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemDadivaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaItemResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Dadiva;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItemDadiva;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaItemDadivaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/** O que o Mestre dá a um item de um personagem: vantagem, condição ou habilidade. */
@Service
@Transactional
@RequiredArgsConstructor
public class FichaItemDadivaService {

    /** A trava, o acesso e o limite são os dos efeitos próprios. */
    private final FichaItemEfeitoService exemplar;
    private final FichaItemDadivaRepository dadivaRepository;
    private final ConferenciaDeDadiva conferencia;
    private final PartesDoJogoService partes;
    private final VisibilidadeDeVantagens visibilidade;
    private final FichaService fichaService;
    private final Eventos eventos;
    private final EntityManager entityManager;

    public FichaItemResponse.Dadiva criar(Long fichaId, Long itemId, FichaItemDadivaRequest request) {
        Ficha ficha = exemplar.travarParaGravar(fichaId);
        FichaItem item = exemplar.item(fichaId, itemId);
        partes.exigir(ficha.getJogo().getId(), ParteDoJogo.ITENS_QUE_DAO);
        FichaItemEfeitoService.recusarSeCheio(item);
        FichaItemDadiva linha = FichaItemDadiva.builder().fichaItem(item).build();
        preencher(linha, item, ficha, request);
        linha = dadivaRepository.save(linha);
        item.getDadivas().add(linha);
        return gravar(ficha, item, linha);
    }

    public FichaItemResponse.Dadiva atualizar(Long fichaId, Long itemId, Long dadivaId,
                                              FichaItemDadivaRequest request) {
        Ficha ficha = exemplar.travarParaGravar(fichaId);
        FichaItem item = exemplar.item(fichaId, itemId);
        FichaItemDadiva linha = dadiva(item, dadivaId);
        preencher(linha, item, ficha, request);
        return gravar(ficha, item, linha);
    }

    public void retirar(Long fichaId, Long itemId, Long dadivaId) {
        Ficha ficha = exemplar.travarParaGravar(fichaId);
        FichaItem item = exemplar.item(fichaId, itemId);
        FichaItemDadiva linha = dadiva(item, dadivaId);
        linha.delete();
        item.getDadivas().remove(linha);
        dadivaRepository.saveAndFlush(linha);
        recalcular(ficha, item);
    }

    private void preencher(FichaItemDadiva linha, FichaItem item, Ficha ficha, FichaItemDadivaRequest request) {
        Dadiva nova = conferencia.montar(request.tipo(), request, ficha.getJogo().getId());
        Object alvo = ConferenciaDeDadiva.alvo(nova);
        boolean repetido = item.getDadivas().stream()
                .filter(outra -> outra != linha && outra.getTipoEfeito() == request.tipo())
                .anyMatch(outra -> Objects.equals(ConferenciaDeDadiva.alvo(outra.dadivaOuVazia()), alvo));
        if (repetido) {
            throw new ValidationException(ConferenciaDeDadiva.REPETIDO);
        }
        linha.setTipoEfeito(request.tipo());
        linha.setDadiva(nova);
    }

    private FichaItemResponse.Dadiva gravar(Ficha ficha, FichaItem item, FichaItemDadiva linha) {
        entityManager.flush();
        recalcular(ficha, item);
        return DadivaDeExemplar.responder(linha, visibilidade.adiada(ficha.getJogo().getId()));
    }

    private void recalcular(Ficha ficha, FichaItem item) {
        fichaService.recalcularFicha(ficha.getId());
        eventos.ficha(ficha, Parte.ITENS, "mudou o que " + item.getNome() + " dá");
    }

    private static FichaItemDadiva dadiva(FichaItem item, Long dadivaId) {
        return item.getDadivas().stream()
                .filter(d -> !d.isDeleted() && d.getId().equals(dadivaId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Efeito não encontrado: " + dadivaId));
    }
}
