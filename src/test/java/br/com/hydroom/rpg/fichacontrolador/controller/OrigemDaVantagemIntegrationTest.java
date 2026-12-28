package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Vantagens da ficha: de onde cada uma veio")
class OrigemDaVantagemIntegrationTest extends ContratoMvcTestBase {

    @Test
    @DisplayName("raça, classe, Mestre, comprada e a que o perfil não dá mais, sem gravar nada")
    void dizDeOndeVeio() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Long id = criarEObterId("/api/v1/jogos/{j}/fichas",
                "{\"jogoId\":%d,\"nome\":\"Aria\",\"jogadorId\":%d}".formatted(jogo.getId(), jogador.getId()),
                jogo.getId());
        sincronizar();

        Jogo doBanco = entityManager.find(Jogo.class, jogo.getId());
        Raca raca = salvar(Raca.builder().jogo(doBanco).nome("Origem raça").build());
        ClassePersonagem classe = salvar(ClassePersonagem.builder().jogo(doBanco).nome("Origem classe").build());
        Ficha ficha = entityManager.find(Ficha.class, id);
        ficha.setRaca(raca);
        ficha.setClasse(classe);

        VantagemConfig daRaca = vantagem(doBanco, 1);
        VantagemConfig daClasse = vantagem(doBanco, 2);
        VantagemConfig dosDois = vantagem(doBanco, 3);
        VantagemConfig doMestre = vantagem(doBanco, 4);
        VantagemConfig comprada = vantagem(doBanco, 5);
        VantagemConfig semOrigem = vantagem(doBanco, 6);
        salvar(RacaVantagemPreDefinida.builder().raca(raca).vantagemConfig(daRaca).nivel(1).build());
        salvar(ClasseVantagemPreDefinida.builder().classePersonagem(classe).vantagemConfig(daClasse).nivel(1).build());
        salvar(RacaVantagemPreDefinida.builder().raca(raca).vantagemConfig(dosDois).nivel(1).build());
        salvar(ClasseVantagemPreDefinida.builder().classePersonagem(classe).vantagemConfig(dosDois).nivel(1).build());

        entityManager.createQuery("delete from FichaVantagem v where v.ficha.id = :id")
                .setParameter("id", id).executeUpdate();
        for (VantagemConfig config : List.of(daRaca, daClasse, dosDois, semOrigem)) {
            dar(ficha, config, OrigemVantagem.SISTEMA);
        }
        dar(ficha, doMestre, OrigemVantagem.MESTRE);
        dar(ficha, comprada, OrigemVantagem.JOGADOR);

        String corpo = como(jogador, get("/api/v1/fichas/{id}/vantagens", id)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(concedidaPor(corpo, daRaca)).containsExactly("RACA");
        assertThat(concedidaPor(corpo, daClasse)).containsExactly("CLASSE");
        assertThat(concedidaPor(corpo, dosDois)).containsExactly("CLASSE");
        assertThat(concedidaPor(corpo, doMestre)).containsExactly("MESTRE");
        assertThat(concedidaPor(corpo, comprada)).containsExactly("COMPRADA");
        assertThat(concedidaPor(corpo, semOrigem)).containsExactly((String) null);
    }

    private List<String> concedidaPor(String corpo, VantagemConfig config) {
        return JsonPath.read(corpo, "$[?(@.vantagemConfigId == " + config.getId() + ")].concedidaPor");
    }

    private VantagemConfig vantagem(Jogo doJogo, int n) {
        return salvar(VantagemConfig.builder().jogo(doJogo).nome("Origem " + n).sigla("OR" + n)
                .nivelMaximo(1).formulaCusto("1").ordemExibicao(900 + n).build());
    }

    private void dar(Ficha ficha, VantagemConfig config, OrigemVantagem origem) {
        salvar(FichaVantagem.builder().ficha(ficha).vantagemConfig(config).custoPago(0).origem(origem).build());
    }

    private <T> T salvar(T entidade) {
        entityManager.persist(entidade);
        return entidade;
    }
}
