package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.service.FichaService;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * Recalcula as fichas do jogo depois de uma mudança de configuração que altera os números.
 * A quantidade vai no cabeçalho da resposta, sem mudar o corpo.
 */
@Component
@RequiredArgsConstructor
public class RecalculoFichasService {

    public static final String CABECALHO = "X-Fichas-Recalculadas";

    private final EntityManager entityManager;
    private final ObjectProvider<FichaService> fichaService;

    @Transactional
    public void recalcular(Long jogoId) {
        recalcular(jogoId, FichaService::recalcularFicha);
    }

    /** Para mudança na tabela de níveis: o nível de cada ficha volta a sair do XP antes da conta. */
    @Transactional
    public void recalcularRefazendoNivel(Long jogoId) {
        recalcular(jogoId, FichaService::refazerNivelPeloXp);
    }

    /** Fichas mortas e abandonadas ficam como estão. */
    private void recalcular(Long jogoId, BiConsumer<FichaService, Long> porFicha) {
        List<Long> fichas = entityManager.createQuery(
                        "select f.id from Ficha f where f.jogo.id = :jogo and f.deletedAt is null "
                                + "and f.status not in (:paradas) order by f.id", Long.class)
                .setParameter("jogo", jogoId)
                .setParameter("paradas", List.of(FichaStatus.MORTA, FichaStatus.ABANDONADA))
                .getResultList();
        if (!fichas.isEmpty()) {
            FichaService service = fichaService.getObject();
            fichas.forEach(id -> porFicha.accept(service, id));
        }
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes requisicao) {
            HttpServletResponse resposta = requisicao.getResponse();
            if (resposta != null) {
                resposta.setHeader(CABECALHO, String.valueOf(fichas.size()));
            }
        }
    }
}
