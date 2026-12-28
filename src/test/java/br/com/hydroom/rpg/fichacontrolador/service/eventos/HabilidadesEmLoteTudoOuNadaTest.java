package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.dto.request.HabilidadesEmLoteRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.service.FichaHabilidadeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Sem transação em volta: só assim dá para ver que a recusa no meio do lote desfaz o que já foi. */
@DisplayName("Habilidades em lote: tudo ou nada")
class HabilidadesEmLoteTudoOuNadaTest extends LigacaoTestBase {

    @Autowired private FichaHabilidadeService service;

    @Test
    @DisplayName("nome repetido no jogo ou ficha cheia no meio do pedido não deixam nada gravado")
    void recusaDesfaz() throws Exception {
        Long npc = id(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Vilão\"}".formatted(jogo.getId())));
        pedir(mestre, post("/api/v1/fichas/{f}/habilidades/lote", npc).content(
                "{\"habilidadeConfigIds\":[],\"soEstas\":false,\"proprias\":[{\"nome\":\"Antes\",\"guardarNoJogo\":false}]}"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        String jaNoJogo = jdbc.queryForObject("select nome from habilidade_config where id = ?", String.class,
                umId("habilidade_config"));
        List<String> antes = retrato(npc);

        try {
            assertThatThrownBy(() -> service.porEmLote(npc, new HabilidadesEmLoteRequest(List.of(), List.of(
                    propria("Zz nova", true), propria(jaNoJogo, true)), true)))
                    .isInstanceOf(ConflictException.class);
            assertThat(retrato(npc)).isEqualTo(antes);

            List<HabilidadesEmLoteRequest.Propria> cheia =
                    IntStream.rangeClosed(1, 50).mapToObj(i -> propria("H" + i, false)).toList();
            assertThatThrownBy(() -> service.porEmLote(npc,
                    new HabilidadesEmLoteRequest(List.of(), cheia, false)))
                    .isInstanceOf(BusinessException.class).hasMessage("A ficha já tem 50 habilidades.");
            assertThat(retrato(npc)).isEqualTo(antes);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private static HabilidadesEmLoteRequest.Propria propria(String nome, boolean guardar) {
        return new HabilidadesEmLoteRequest.Propria(nome, null, null, null, guardar);
    }

    /** As linhas vivas da ficha e do cadastro. */
    private List<String> retrato(Long ficha) {
        List<String> linhas = jdbc.queryForList("select cast(id as varchar) from ficha_habilidades "
                + "where ficha_id = ? and deleted_at is null order by id", String.class, ficha);
        linhas.add("cadastro " + jdbc.queryForObject(
                "select count(*) from habilidade_config where jogo_id = ?", Long.class, jogo.getId()));
        return linhas;
    }
}
