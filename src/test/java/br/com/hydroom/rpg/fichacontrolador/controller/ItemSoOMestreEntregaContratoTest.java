package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.RaridadeItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.TipoItemConfigRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@DisplayName("Item que só o Mestre entrega vem marcado")
class ItemSoOMestreEntregaContratoTest extends ContratoMvcTestBase {

    @Autowired private RaridadeItemConfigRepository raridadeRepository;
    @Autowired private TipoItemConfigRepository tipoRepository;

    @Test
    @DisplayName("Lista, detalhe, gravação e pacote trazem a marca, igual para Mestre e jogador")
    void marcado() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long secreto = item("Anel secreto", vantagem("Segredo", "INSOLITUS", false));
        Long soDeItem = item("Anel raro", vantagem("Só de item", "VANTAGEM", true));
        Long comum = item("Anel comum", vantagem("Comum", "VANTAGEM", false));

        // Com a regra em não, o jogador nem vê estes itens (ItensEscondidosIntegrationTest)
        assertThat(como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId())
                .content("{\"jogadorVeItensDoMestre\":true}")).andReturn().getResponse().getStatus()).isEqualTo(200);
        for (Usuario quem : List.of(mestre, jogador)) {
            var lista = como(quem, get("/api/v1/configuracoes/itens?jogoId={j}&size=500", jogo.getId()));
            var pacote = como(quem, get("/api/v1/jogos/{j}/pacote-regras", jogo.getId()));
            for (var caso : List.of(new Object[]{secreto, true}, new Object[]{soDeItem, true},
                    new Object[]{comum, false})) {
                assertThat(this.<List<Boolean>>ler(lista, "$.content[?(@.id==" + caso[0] + ")].soOMestreEntrega"))
                        .containsExactly((Boolean) caso[1]);
                assertThat(this.<List<Boolean>>ler(pacote, "$.itens[?(@.id==" + caso[0] + ")].soOMestreEntrega"))
                        .containsExactly((Boolean) caso[1]);
                assertThat(this.<Boolean>ler(como(quem, get("/api/v1/configuracoes/itens/{id}", (Long) caso[0])),
                        "$.soOMestreEntrega")).isEqualTo(caso[1]);
            }
        }
        assertThat(this.<Boolean>ler(como(mestre, put("/api/v1/configuracoes/itens/{id}", secreto).content("{}")),
                "$.soOMestreEntrega")).isTrue();
    }

    private Long vantagem(String nome, String tipo, boolean soDeItem) throws Exception {
        return criarEObterId("/api/v1/configuracoes/vantagens",
                ("{\"jogoId\":%d,\"nome\":\"%s\",\"nivelMaximo\":1,\"formulaCusto\":\"1\",\"tipoVantagem\":\"%s\","
                        + "\"soDeItem\":%s}").formatted(jogo.getId(), nome, tipo, soDeItem));
    }

    private Long item(String nome, Long vantagemId) throws Exception {
        return criarEObterId("/api/v1/configuracoes/itens",
                ("{\"jogoId\":%d,\"nome\":\"%s\",\"raridadeId\":%d,\"tipoId\":%d,\"peso\":1,\"nivelMinimo\":1,"
                        + "\"ordemExibicao\":1,\"efeitos\":[{\"tipoEfeito\":\"DA_VANTAGEM\",\"vantagemAlvoId\":%d,"
                        + "\"vantagemNivel\":1}]}").formatted(jogo.getId(), nome,
                        raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                        tipoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                        vantagemId));
    }
}
