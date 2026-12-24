package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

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
        List<Long> fichas = entityManager.createQuery(
                        "select f.id from Ficha f where f.jogo.id = :jogo and f.deletedAt is null", Long.class)
                .setParameter("jogo", jogoId)
                .getResultList();
        if (!fichas.isEmpty()) {
            FichaService service = fichaService.getObject();
            fichas.forEach(service::recalcularFicha);
        }
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes requisicao) {
            HttpServletResponse resposta = requisicao.getResponse();
            if (resposta != null) {
                resposta.setHeader(CABECALHO, String.valueOf(fichas.size()));
            }
        }
    }
}
