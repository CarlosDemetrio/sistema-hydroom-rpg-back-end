package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.filter.RefreshAuthoritiesFilter;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Arrays;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("BE-95: conta liberada entra direto no jogo")
class EntradaDiretaIntegrationTest extends ContratoMvcTestBase {

    @Autowired private JdbcTemplate jdbc;
    @Autowired private WebApplicationContext contexto;
    @Autowired private RefreshAuthoritiesFilter filtroDaConta;

    private ResultActions entrar(Usuario quem) throws Exception {
        return como(quem, post("/api/v1/jogos/{j}/participantes/solicitar", jogo.getId()));
    }

    private void exigirAprovacao(boolean exigir) throws Exception {
        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId())
                .content("{\"entradaComAprovacao\":%s}".formatted(exigir)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.entradaComAprovacao").value(exigir));
    }

    private void le(Usuario quem, int codigo) throws Exception {
        como(quem, get("/api/v1/jogos/{j}", jogo.getId())).andExpect(status().is(codigo));
    }

    private long linhas(Usuario quem) {
        sincronizar();
        return jdbc.queryForObject("SELECT COUNT(*) FROM jogo_participantes WHERE jogo_id = ? AND usuario_id = ?",
                Long.class, jogo.getId(), quem.getId());
    }

    @Test
    @DisplayName("Sem a chave, entra como Jogador aprovado e já lê o jogo; repetir dá 409")
    void entraDireto() throws Exception {
        le(jogador, 403);

        entrar(jogador).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APROVADO")).andExpect(jsonPath("$.role").value("JOGADOR"));

        le(jogador, 200);
        entrar(jogador).andExpect(status().isConflict());
        assertThat(linhas(jogador)).isEqualTo(1);
    }

    @Test
    @DisplayName("Com a chave ligada fica pendente e não lê; desligar não mexe no pedido, e Entrar o aprova")
    void comChaveFicaPendente() throws Exception {
        exigirAprovacao(true);

        entrar(jogador).andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDENTE"));
        le(jogador, 403);
        entrar(jogador).andExpect(status().isConflict());

        exigirAprovacao(false);
        le(jogador, 403);
        entrar(jogador).andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("APROVADO"));
        le(jogador, 200);
        assertThat(linhas(jogador)).isEqualTo(1);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"REJEITADO", "REMOVIDO"})
    @DisplayName("Recusado e removido entram de novo, na mesma linha")
    void recusadoERemovidoEntram(String antes) throws Exception {
        JogoParticipante linha = participar(jogo, jogador, RoleJogo.JOGADOR,
                antes.equals("REMOVIDO") ? StatusParticipante.APROVADO : StatusParticipante.REJEITADO);
        if (antes.equals("REMOVIDO")) {
            como(mestre, delete("/api/v1/jogos/{j}/participantes/{p}", jogo.getId(), linha.getId()))
                    .andExpect(status().isNoContent());
        }

        entrar(jogador).andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("APROVADO"));

        le(jogador, 200);
        assertThat(linhas(jogador)).isEqualTo(1);
    }

    @ParameterizedTest(name = "chave {0}")
    @ValueSource(booleans = {false, true})
    @DisplayName("Banido do jogo continua fora")
    void banidoNaoEntra(boolean chave) throws Exception {
        exigirAprovacao(chave);
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.BANIDO);

        entrar(jogador).andExpect(status().isConflict());

        le(jogador, 403);
    }

    @Test
    @DisplayName("Banido como Jogador não desfaz o banimento pelo papel de jogador, nem sendo Mestre")
    void papelDeJogadorNaoLimpaBanimento() throws Exception {
        JogoParticipante linha = participar(jogo, mestre, RoleJogo.JOGADOR, StatusParticipante.BANIDO);
        String base = "/api/v1/jogos/{j}/participantes/";

        for (var pedido : java.util.List.of(delete(base + "sair-como-jogador", jogo.getId()),
                post(base + "entrar-como-jogador", jogo.getId()))) {
            como(mestre, pedido).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("Você foi banido deste jogo pelo Mestre."));
        }

        sincronizar();
        assertThat(jdbc.queryForObject("SELECT status FROM jogo_participantes WHERE id = ? AND deleted_at IS NULL",
                String.class, linha.getId())).isEqualTo("BANIDO");
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = UsuarioStatus.class, names = {"PENDENTE", "BANIDO"})
    @DisplayName("Conta pendente ou banida do sistema não entra")
    void contaNaoLiberadaNaoEntra(UsuarioStatus situacao) throws Exception {
        jogador.setStatus(situacao);
        usuarioRepository.save(jogador);
        sincronizar();
        var comFiltro = MockMvcBuilders.webAppContextSetup(contexto)
                .apply(springSecurity()).addFilters(filtroDaConta).build();

        comFiltro.perform(post("/api/v1/jogos/{j}/participantes/solicitar", jogo.getId())
                        .with(oauth2Login().attributes(a -> a.put("email", jogador.getEmail()))))
                .andExpect(status().is(situacao == UsuarioStatus.BANIDO ? 401 : 403));

        assertThat(linhas(jogador)).isZero();
    }

    @Test
    @DisplayName("Jogo excluído não aceita entrada")
    void jogoExcluidoNaoAceita() throws Exception {
        como(mestre, delete("/api/v1/jogos/{id}", jogo.getId())).andExpect(status().isNoContent());

        entrar(jogador).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Só o Mestre troca a chave, e a cópia do jogo a leva")
    void soOMestreTrocaAChave() throws Exception {
        entrar(jogador).andExpect(status().isCreated());

        como(jogador, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"entradaComAprovacao\":true}"))
                .andExpect(status().isForbidden());
        como(mestre, get("/api/v1/jogos/{j}/regras", jogo.getId()))
                .andExpect(jsonPath("$.entradaComAprovacao").value(false));

        exigirAprovacao(true);
        Long copia = ((Number) ler(como(mestre, post("/api/v1/jogos/{j}/duplicar", jogo.getId())
                .content("{\"novoNome\":\"Cópia fechada\"}")).andExpect(status().isCreated()), "$.jogoId")).longValue();
        como(mestre, get("/api/v1/jogos/{j}/regras", copia))
                .andExpect(jsonPath("$.entradaComAprovacao").value(true));
    }

    @Test
    @DisplayName("As listas dizem qual botão mostrar, com uma consulta só para todos os jogos")
    void listasTrazemAChave() throws Exception {
        Jogo aberto = criarJogo(mestre, "Aberto " + UUID.randomUUID());
        exigirAprovacao(true);
        Usuario visitante = criarUsuario("Visitante", "JOGADOR");
        Statistics idas = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        idas.setStatisticsEnabled(true);
        sincronizar();
        idas.clear();

        como(visitante, get("/api/v1/jogos/publicos"))
                .andExpect(jsonPath("$[?(@.id == %d)].entradaComAprovacao".formatted(jogo.getId()), contains(true)))
                .andExpect(jsonPath("$[?(@.id == %d)].entradaComAprovacao".formatted(aberto.getId()), contains(false)));
        assertThat(consultasDeRegras(idas)).isEqualTo(1);

        entrar(visitante).andExpect(jsonPath("$.status").value("PENDENTE"));
        como(visitante, post("/api/v1/jogos/{j}/participantes/solicitar", aberto.getId()))
                .andExpect(jsonPath("$.status").value("APROVADO"));
        sincronizar();
        idas.clear();

        como(visitante, get("/api/v1/jogos"))
                .andExpect(jsonPath("$[?(@.id == %d)].entradaComAprovacao".formatted(jogo.getId()), contains(true)))
                .andExpect(jsonPath("$[?(@.id == %d)].entradaComAprovacao".formatted(aberto.getId()), contains(false)));
        assertThat(consultasDeRegras(idas)).isEqualTo(1);
    }

    private long consultasDeRegras(Statistics idas) {
        return Arrays.stream(idas.getQueries()).filter(q -> q.contains("RegrasJogo"))
                .mapToLong(q -> idas.getQueryStatistics(q).getExecutionCount()).sum();
    }
}
