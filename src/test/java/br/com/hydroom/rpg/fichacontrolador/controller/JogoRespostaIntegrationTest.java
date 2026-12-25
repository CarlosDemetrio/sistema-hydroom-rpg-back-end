package br.com.hydroom.rpg.fichacontrolador.controller;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("CT-05, CT-19 e CT-21 - respostas de jogo")
class JogoRespostaIntegrationTest extends ContratoMvcTestBase {

    private final String url = "/api/v1/jogos";

    @Test
    void preencheMeuRoleEmTodasAsRespostas() throws Exception {
        como(mestre, get(url)).andExpect(jsonPath("$[?(@.id == %d)].meuRole".formatted(jogo.getId()), contains("MESTRE")));
        como(mestre, get(url + "/{id}", jogo.getId())).andExpect(jsonPath("$.meuRole").value("MESTRE"));
        como(mestre, get(url + "/ativo")).andExpect(jsonPath("$.meuRole").value("MESTRE"));
        como(mestre, post(url).content("{\"nome\":\"Outro jogo CT05\"}")).andExpect(jsonPath("$.meuRole").value("MESTRE"));
        como(mestre, put(url + "/{id}", jogo.getId()).content("{\"nome\":\"Renomeado\"}"))
                .andExpect(jsonPath("$.meuRole").value("MESTRE"));
        como(mestre, post(url + "/{id}/ativar", jogo.getId())).andExpect(jsonPath("$.meuRole").value("MESTRE"));

        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        como(jogador, get(url + "/{id}", jogo.getId())).andExpect(jsonPath("$.meuRole").value("JOGADOR"));
    }

    @Test
    void comDoisPapeisMestreVence() throws Exception {
        participar(jogo, mestre, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        como(mestre, get(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].meuRole".formatted(jogo.getId()), contains("MESTRE")));
        como(mestre, get(url + "/{id}", jogo.getId())).andExpect(jsonPath("$.meuRole").value("MESTRE"));
    }

    @Test
    @DisplayName("Listar quatro jogos custa as mesmas idas que listar um, com o papel certo em cada")
    void listaNaoCustaMaisPorJogo() throws Exception {
        participar(jogo, mestre, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        // já há outro usuário a carregar na primeira medida, como nas seguintes
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        long comUm = idasDaLista();

        for (int i = 0; i < 2; i++) criarJogo(mestre, "Jogo extra " + i);
        Usuario outroMestre = criarUsuario("Outro mestre", "MESTRE");
        Jogo ondeJoga = criarJogo(outroMestre, "Jogo alheio");
        participar(ondeJoga, mestre, RoleJogo.JOGADOR, StatusParticipante.APROVADO);

        assertThat(idasDaLista()).isEqualTo(comUm);
        como(mestre, get(url))
                .andExpect(jsonPath("$[?(@.id == %d)].meuRole".formatted(ondeJoga.getId()), contains("JOGADOR")));
    }

    private long idasDaLista() throws Exception {
        Statistics idas = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        idas.setStatisticsEnabled(true);
        sincronizar();
        idas.clear();
        como(mestre, get(url)).andExpect(status().isOk());
        return idas.getPrepareStatementCount();
    }

    @Test
    void totalContaSoJogadorAprovado() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        participar(jogo, criarUsuario("Pendente", "JOGADOR"), RoleJogo.JOGADOR, StatusParticipante.PENDENTE);
        participar(jogo, criarUsuario("Banido", "JOGADOR"), RoleJogo.JOGADOR, StatusParticipante.BANIDO);

        como(mestre, get(url + "/{id}", jogo.getId())).andExpect(jsonPath("$.totalParticipantes").value(1));
        como(mestre, get(url)).andExpect(jsonPath("$[?(@.id == %d)].totalParticipantes".formatted(jogo.getId()), contains(1)));
    }

    @Test
    void putNaoApagaCamposNaoEnviados() throws Exception {
        como(mestre, put(url + "/{id}", jogo.getId()).content("""
                {"nome":"Cheio","descricao":"d","imagemUrl":"http://x/y.png","dataInicio":"2026-01-01","dataFim":"2026-02-01"}"""))
                .andExpect(status().isOk());
        como(mestre, put(url + "/{id}", jogo.getId()).content("{\"nome\":\"Novo\"}")).andExpect(status().isOk());
        sincronizar();

        Jogo salvo = entityManager.find(Jogo.class, jogo.getId());
        assertThat(salvo.getNome()).isEqualTo("Novo");
        assertThat(salvo.getDescricao()).isEqualTo("d");
        assertThat(salvo.getImagemUrl()).isEqualTo("http://x/y.png");
        assertThat(salvo.getDataInicio()).hasToString("2026-01-01");
        assertThat(salvo.getDataFim()).hasToString("2026-02-01");
    }
}
