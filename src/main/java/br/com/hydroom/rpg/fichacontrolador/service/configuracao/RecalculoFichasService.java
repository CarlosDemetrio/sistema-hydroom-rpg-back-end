package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.ProspeccaoUso;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.service.FichaService;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.hibernate.engine.spi.SessionImplementor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

    /** Jogos a recalcular no fim do bloco de {@link #umaVezSo}; verdadeiro refaz também o nível. */
    private final ThreadLocal<Map<Long, Boolean>> adiados = new ThreadLocal<>();

    @Transactional
    public void recalcular(Long jogoId) {
        if (!adiar(jogoId, false)) {
            avisarNaResposta(recalcular(jogoId, FichaService::recalcularFicha));
        }
    }

    /** Para mudança na tabela de níveis: o nível de cada ficha volta a sair do XP antes da conta. */
    @Transactional
    public void recalcularRefazendoNivel(Long jogoId) {
        if (!adiar(jogoId, true)) {
            avisarNaResposta(recalcular(jogoId, FichaService::refazerNivelPeloXp));
        }
    }

    /**
     * Para um lote de mudanças: dentro do bloco, os recálculos só são anotados; no fim, cada jogo é
     * recalculado uma vez, do jeito mais forte que foi pedido.
     *
     * @return quantas fichas foram recalculadas
     */
    @Transactional
    public int umaVezSo(Runnable bloco) {
        if (adiados.get() != null) {
            throw new IllegalStateException("umaVezSo não pode ser chamado dentro dele mesmo");
        }
        Map<Long, Boolean> pedidos = new LinkedHashMap<>();
        adiados.set(pedidos);
        try {
            bloco.run();
        } finally {
            adiados.remove();
        }
        int fichas = 0;
        for (var pedido : pedidos.entrySet()) {
            fichas += recalcular(pedido.getKey(),
                    pedido.getValue() ? FichaService::refazerNivelPeloXp : FichaService::recalcularFicha);
        }
        return fichas;
    }

    private boolean adiar(Long jogoId, boolean refazendoNivel) {
        Map<Long, Boolean> pedidos = adiados.get();
        if (pedidos == null) {
            return false;
        }
        pedidos.merge(jogoId, refazendoNivel, Boolean::logicalOr);
        return true;
    }

    /** Fichas mortas e abandonadas ficam como estão. */
    private int recalcular(Long jogoId, BiConsumer<FichaService, Long> porFicha) {
        List<Long> fichas = entityManager.createQuery(
                        "select f.id from Ficha f where f.jogo.id = :jogo and f.deletedAt is null "
                                + "and f.status not in (:paradas) order by f.id", Long.class)
                .setParameter("jogo", jogoId)
                .setParameter("paradas", List.of(FichaStatus.MORTA, FichaStatus.ABANDONADA))
                .getResultList();
        if (!fichas.isEmpty()) {
            FichaService service = fichaService.getObject();
            Set<Object> doChamador = Collections.newSetFromMap(new IdentityHashMap<>());
            doChamador.addAll(entidadesNoContexto());
            for (Long id : fichas) {
                porFicha.accept(service, id);
                soltarFichaPronta(doChamador);
            }
        }
        return fichas.size();
    }

    private static void avisarNaResposta(int fichas) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes requisicao) {
            HttpServletResponse resposta = requisicao.getResponse();
            if (resposta != null) {
                resposta.setHeader(CABECALHO, String.valueOf(fichas));
            }
        }
    }

    /**
     * Grava e tira do contexto o que a ficha carregou. Sem isso, cada consulta das fichas
     * seguintes revisa todas as anteriores e o tempo cresce com o quadrado. Ficam o que o
     * chamador já tinha e a configuração do jogo, que todas as fichas usam.
     */
    private void soltarFichaPronta(Set<Object> doChamador) {
        entityManager.flush();
        for (Object entidade : entidadesNoContexto()) {
            if (!doChamador.contains(entidade) && daFicha(entidade)) {
                entityManager.detach(entidade);
            }
        }
    }

    private List<Object> entidadesNoContexto() {
        return Arrays.stream(entityManager.unwrap(SessionImplementor.class)
                        .getPersistenceContextInternal().reentrantSafeEntityEntries())
                .<Object>map(Map.Entry::getKey)
                .toList();
    }

    /**
     * Só o que cresce com o número de fichas. Nenhuma delas tem cascata. A coleção que existe,
     * a dos efeitos próprios do {@code FichaItem}, é de entidades que também começam com "Ficha"
     * e saem do contexto junto.
     */
    private static boolean daFicha(Object entidade) {
        return entidade instanceof ProspeccaoUso || entidade.getClass().getSimpleName().startsWith("Ficha");
    }
}
