package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemEfeitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaItemResponse.EfeitoProprio;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaItemEfeitoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaItemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Efeito próprio de um item de um personagem: só o Mestre põe, muda e retira. */
@Service
@Transactional
@RequiredArgsConstructor
public class FichaItemEfeitoService {

    private static final int VALOR_MAXIMO = 999;
    private static final int MAXIMO_POR_ITEM = 20;

    private final FichaRepository fichaRepository;
    private final FichaItemRepository fichaItemRepository;
    private final FichaItemEfeitoRepository efeitoRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final FichaService fichaService;
    private final NomesDosAlvos nomesDosAlvos;
    private final Eventos eventos;
    private final EntityManager entityManager;

    public EfeitoProprio criar(Long fichaId, Long itemId, FichaItemEfeitoRequest request) {
        Ficha ficha = travarParaGravar(fichaId);
        FichaItem item = item(fichaId, itemId);
        recusarSeCheio(item);
        FichaItemEfeito efeito = FichaItemEfeito.builder().fichaItem(item).build();
        preencher(efeito, ficha, request);
        efeito = efeitoRepository.save(efeito);
        item.getEfeitosProprios().add(efeito);
        return gravar(ficha, item, efeito);
    }

    public EfeitoProprio atualizar(Long fichaId, Long itemId, Long efeitoId, FichaItemEfeitoRequest request) {
        Ficha ficha = travarParaGravar(fichaId);
        FichaItem item = item(fichaId, itemId);
        FichaItemEfeito efeito = efeito(item, efeitoId);
        preencher(efeito, ficha, request);
        return gravar(ficha, item, efeito);
    }

    public void retirar(Long fichaId, Long itemId, Long efeitoId) {
        Ficha ficha = travarParaGravar(fichaId);
        FichaItem item = item(fichaId, itemId);
        FichaItemEfeito efeito = efeito(item, efeitoId);
        efeito.delete();
        item.getEfeitosProprios().remove(efeito);
        efeitoRepository.saveAndFlush(efeito);
        recalcular(ficha, item);
    }

    private EfeitoProprio gravar(Ficha ficha, FichaItem item, FichaItemEfeito efeito) {
        entityManager.flush();
        recalcular(ficha, item);
        return NomesDosAlvos.responder(efeito, nomesDosAlvos.doJogo(ficha.getJogo().getId()));
    }

    private void recalcular(Ficha ficha, FichaItem item) {
        fichaService.recalcularFicha(ficha.getId());
        eventos.ficha(ficha, Parte.ITENS, "mudou um efeito de " + item.getNome());
    }

    /** Efeitos próprios e o que o item dá contam no mesmo limite. */
    static void recusarSeCheio(FichaItem item) {
        if (item.getEfeitosProprios().size() + item.getDadivas().size() >= MAXIMO_POR_ITEM) {
            throw new BusinessException("Cada item tem no máximo " + MAXIMO_POR_ITEM + " efeitos.");
        }
    }

    /** A trava vem antes de qualquer outra leitura, como nas ações da sessão. */
    Ficha travarParaGravar(Long fichaId) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        // Se a ficha já estava carregada, a trava não a atualiza: relê antes de conferir e calcular
        entityManager.refresh(ficha);
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        boolean mestre = usuarioRepository.findByEmail(email)
                .map(u -> participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                        ficha.getJogo().getId(), u.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO))
                .orElse(false);
        if (!mestre) {
            throw new ForbiddenException("Apenas o Mestre pode mudar os efeitos de um item.");
        }
        if (ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA) {
            throw new BusinessException("Esta ficha está encerrada e não recebe mudanças.");
        }
        return ficha;
    }

    FichaItem item(Long fichaId, Long itemId) {
        return fichaItemRepository.findById(itemId)
                .filter(i -> !i.isDeleted() && i.getFicha().getId().equals(fichaId))
                .orElseThrow(() -> new ResourceNotFoundException("Item não encontrado: " + itemId));
    }

    private static FichaItemEfeito efeito(FichaItem item, Long efeitoId) {
        return item.getEfeitosProprios().stream()
                .filter(e -> !e.isDeleted() && e.getId().equals(efeitoId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Efeito não encontrado: " + efeitoId));
    }

    private void preencher(FichaItemEfeito efeito, Ficha ficha, FichaItemEfeitoRequest request) {
        int valor = request.valor();
        if (valor == 0 || valor < -VALOR_MAXIMO || valor > VALOR_MAXIMO) {
            throw new BusinessException("O valor deve ser diferente de zero, entre -"
                    + VALOR_MAXIMO + " e " + VALOR_MAXIMO + ".");
        }
        if (request.nome() == null || request.nome().isBlank()) {
            throw new BusinessException("Dê um nome ao efeito.");
        }
        AlvoEfeito alvo = request.alvo();
        Long configId = alvo.temConfig() ? request.alvoConfigId() : null;
        if (alvo.temConfig() && (configId == null
                || !nomesDosAlvos.doJogo(ficha.getJogo().getId()).get(alvo).containsKey(configId))) {
            throw new BusinessException("Escolha um alvo que exista neste jogo.");
        }
        efeito.setAlvo(alvo);
        efeito.setAlvoConfigId(configId);
        efeito.setValor(valor);
        efeito.setNome(request.nome().trim());
    }
}
