package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
@Transactional
@DisplayName("Mural do grupo")
class MuralIntegrationTest {

    @Autowired private WebApplicationContext context;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private JogoService jogoService;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    private MockMvc mockMvc;
    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;

    @BeforeEach
    void montar() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mestre = usuario("Mestre do Mural", "MESTRE");
        jogador = usuario("Jogador do Mural", "JOGADOR");
        jogo = jogo(mestre);
        participar(jogador, StatusParticipante.APROVADO);
    }

    // ==================== AVISOS ====================

    @Test
    @DisplayName("Mestre publica, edita, fixa e apaga; o fixado vem primeiro, depois o mais recente")
    void cicloDoMestre() throws Exception {
        Long primeiro = publicar("Primeiro");
        Long segundo = publicar("Segundo");
        Long terceiro = publicar("Terceiro");
        assertThat(ids(mestre)).containsExactly(terceiro, segundo, primeiro);

        como(mestre, put(mural("/{id}/fixado"), jogo.getId(), primeiro).content("{\"fixado\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fixado").value(true));
        assertThat(ids(mestre)).containsExactly(primeiro, terceiro, segundo);

        como(mestre, put(mural("/{id}"), jogo.getId(), segundo)
                .content("{\"titulo\":\"Sábado\",\"conteudo\":\"<p>19h</p>\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Sábado"))
                .andExpect(jsonPath("$.conteudo").value("<p>19h</p>"))
                .andExpect(jsonPath("$.autorNome").value("Mestre do Mural"))
                .andExpect(jsonPath("$.criadoEm").isNotEmpty());
        assertThat(ids(mestre)).containsExactly(primeiro, segundo, terceiro);

        como(mestre, delete(mural("/{id}"), jogo.getId(), primeiro)).andExpect(status().isNoContent());
        assertThat(ids(mestre)).containsExactly(segundo, terceiro);
        sincronizar();
        assertThat(jdbc.queryForObject("select count(*) from mural_avisos where id = ? and deleted_at is not null",
                Long.class, primeiro)).isOne();
    }

    @Test
    @DisplayName("Editar o texto renova publicadoEm; salvar igual, fixar e desafixar não")
    void publicadoEm() throws Exception {
        Long aviso = publicar("Aviso");
        String antes = publicadoEm(aviso);
        Thread.sleep(5);

        como(mestre, put(mural("/{id}/fixado"), jogo.getId(), aviso).content("{\"fixado\":true}"))
                .andExpect(status().isOk());
        como(mestre, put(mural("/{id}/fixado"), jogo.getId(), aviso).content("{\"fixado\":false}"))
                .andExpect(status().isOk());
        como(mestre, put(mural("/{id}"), jogo.getId(), aviso)
                .content("{\"titulo\":\"Aviso\",\"conteudo\":\"<p>Texto</p>\"}"))
                .andExpect(status().isOk());
        assertThat(publicadoEm(aviso)).isEqualTo(antes);

        como(mestre, put(mural("/{id}"), jogo.getId(), aviso)
                .content("{\"titulo\":\"Aviso\",\"conteudo\":\"<p>Mudou</p>\"}"))
                .andExpect(status().isOk());
        assertThat(publicadoEm(aviso)).isGreaterThan(antes);
    }

    @Test
    @DisplayName("Aprovado lê; pendente, banido e de outro jogo não; jogador não escreve")
    void quemPode() throws Exception {
        Long aviso = publicar("Aviso");
        assertThat(ids(jogador)).containsExactly(aviso);

        Usuario pendente = usuario("Pendente", "JOGADOR");
        participar(pendente, StatusParticipante.PENDENTE);
        Usuario banido = usuario("Banido", "JOGADOR");
        participar(banido, StatusParticipante.BANIDO);
        Usuario deOutro = usuario("Mestre de outro", "MESTRE");
        jogo(deOutro);
        for (Usuario fora : List.of(pendente, banido, deOutro)) {
            como(fora, get(mural(""), jogo.getId())).andExpect(status().isForbidden());
        }

        String corpo = "{\"titulo\":\"Meu\",\"conteudo\":\"Texto\"}";
        for (Usuario naoEscreve : List.of(jogador, deOutro)) {
            como(naoEscreve, post(mural(""), jogo.getId()).content(corpo)).andExpect(status().isForbidden());
            como(naoEscreve, put(mural("/{id}"), jogo.getId(), aviso).content(corpo))
                    .andExpect(status().isForbidden());
            como(naoEscreve, put(mural("/{id}/fixado"), jogo.getId(), aviso).content("{\"fixado\":true}"))
                    .andExpect(status().isForbidden());
            como(naoEscreve, delete(mural("/{id}"), jogo.getId(), aviso)).andExpect(status().isForbidden());
        }
        assertThat(ids(mestre)).containsExactly(aviso);
    }

    @Test
    @DisplayName("Aviso de outro jogo dá 404, mesmo para quem é Mestre dos dois")
    void avisoDeOutroJogo() throws Exception {
        Long aviso = publicar("Aviso");
        Jogo outro = jogo(mestre);

        como(mestre, put(mural("/{id}"), outro.getId(), aviso).content("{\"titulo\":\"X\",\"conteudo\":\"Y\"}"))
                .andExpect(status().isNotFound());
        como(mestre, put(mural("/{id}/fixado"), outro.getId(), aviso).content("{\"fixado\":true}"))
                .andExpect(status().isNotFound());
        como(mestre, delete(mural("/{id}"), outro.getId(), aviso)).andExpect(status().isNotFound());
        como(mestre, get(mural(""), outro.getId())).andExpect(jsonPath("$.avisos").isEmpty());
        assertThat(ids(mestre)).containsExactly(aviso);
    }

    @Test
    @DisplayName("Sem título, sem texto ou acima do tamanho dá 400; no limite grava")
    void validacao() throws Exception {
        Long aviso = publicar("Aviso");
        for (String corpo : List.of(
                corpo(null, "Texto"), corpo(" ", "Texto"), corpo("Título", null), corpo("Título", " "),
                corpo("t".repeat(201), "Texto"), corpo("Título", "c".repeat(20_001)))) {
            como(mestre, post(mural(""), jogo.getId()).content(corpo)).andExpect(status().isBadRequest());
            como(mestre, put(mural("/{id}"), jogo.getId(), aviso).content(corpo)).andExpect(status().isBadRequest());
        }
        como(mestre, put(mural("/{id}/fixado"), jogo.getId(), aviso).content("{}"))
                .andExpect(status().isBadRequest());
        como(mestre, post(mural(""), jogo.getId()).content(corpo("t".repeat(200), "c".repeat(20_000))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.fixado").value(false));
    }

    @Test
    @DisplayName("O 201º aviso é recusado; apagando um, volta a caber")
    void limiteDeAvisos() throws Exception {
        Long aviso = publicar("Aviso");
        sincronizar();
        for (int i = 0; i < 199; i++) {
            jdbc.update("insert into mural_avisos (jogo_id, autor_id, titulo, conteudo, fixado, publicado_em, "
                    + "created_at, updated_at) values (?, ?, 'a', 'b', false, now(), now(), now())",
                    jogo.getId(), mestre.getId());
        }

        como(mestre, post(mural(""), jogo.getId()).content(corpo("Mais um", "Texto")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("O mural já tem 200 avisos. Apague um antigo para publicar."));

        como(mestre, delete(mural("/{id}"), jogo.getId(), aviso)).andExpect(status().isNoContent());
        publicar("Agora cabe");
    }

    @Test
    @DisplayName("Jogo excluído leva o mural junto: participantes recebem 403")
    void jogoExcluido() throws Exception {
        publicar("Aviso");
        como(mestre, delete("/api/v1/jogos/{j}", jogo.getId())).andExpect(status().isNoContent());

        como(mestre, get(mural(""), jogo.getId())).andExpect(status().isForbidden());
        como(jogador, get(mural(""), jogo.getId())).andExpect(status().isForbidden());

        Usuario admin = usuario("Admin", "ADMIN");
        como(admin, get(mural(""), jogo.getId())).andExpect(status().isNotFound());
    }

    // ==================== O QUE É NOVO ====================

    @Test
    @DisplayName("Sem marcar, tudo é novo; marcar até o segundo deixa o terceiro novo; ler não marca")
    void novoAteMarcar() throws Exception {
        Long primeiro = publicar("Primeiro");
        Long segundo = publicar("Segundo");
        assertThat(novos(jogador)).containsExactly(segundo, primeiro);
        assertThat(total(jogador)).isEqualTo(2);
        assertThat(total(jogador)).isEqualTo(2);

        String ate = publicadoEm(segundo);
        Long terceiro = publicar("Terceiro");
        marcar(jogador, ate);

        assertThat(novos(jogador)).containsExactly(terceiro);
        assertThat(total(jogador)).isOne();
    }

    @Test
    @DisplayName("Marca antiga não volta atrás e marca no futuro não esconde o próximo aviso")
    void marcaSoAvanca() throws Exception {
        Long primeiro = publicar("Primeiro");
        Long segundo = publicar("Segundo");
        marcar(jogador, publicadoEm(segundo));

        marcar(jogador, publicadoEm(primeiro));
        assertThat(total(jogador)).isZero();

        marcar(jogador, "2999-01-01T00:00:00");
        Long terceiro = publicar("Terceiro");
        assertThat(novos(jogador)).containsExactly(terceiro);
    }

    @Test
    @DisplayName("Editar o texto volta a ser novo; fixar não")
    void editarVoltaASerNovo() throws Exception {
        Long aviso = publicar("Aviso");
        marcar(jogador, publicadoEm(aviso));
        Thread.sleep(5);

        como(mestre, put(mural("/{id}/fixado"), jogo.getId(), aviso).content("{\"fixado\":true}"))
                .andExpect(status().isOk());
        assertThat(total(jogador)).isZero();

        como(mestre, put(mural("/{id}"), jogo.getId(), aviso)
                .content("{\"titulo\":\"Aviso\",\"conteudo\":\"<p>Mudou</p>\"}"))
                .andExpect(status().isOk());
        assertThat(novos(jogador)).containsExactly(aviso);
        assertThat(total(jogador)).isOne();
    }

    @Test
    @DisplayName("O Mestre não tem avisos novos, mesmo sendo também jogador")
    void mestreNaoTemNovos() throws Exception {
        publicar("Aviso");
        assertThat(total(mestre)).isZero();
        assertThat(novos(mestre)).isEmpty();

        participar(mestre, StatusParticipante.APROVADO);
        assertThat(total(mestre)).isZero();
        assertThat(novos(mestre)).isEmpty();
    }

    @Test
    @DisplayName("Quem não participa não conta nem marca; marcar sem data dá 400")
    void novosELidoSoParaParticipantes() throws Exception {
        Usuario pendente = usuario("Pendente", "JOGADOR");
        participar(pendente, StatusParticipante.PENDENTE);

        como(pendente, get(mural("/novos"), jogo.getId())).andExpect(status().isForbidden());
        como(pendente, post(mural("/lido"), jogo.getId()).content("{\"ate\":\"2026-01-01T00:00:00\"}"))
                .andExpect(status().isForbidden());
        como(jogador, post(mural("/lido"), jogo.getId()).content("{}")).andExpect(status().isBadRequest());
    }

    // ==================== APOIO ====================

    private int total(Usuario quem) throws Exception {
        String resposta = como(quem, get(mural("/novos"), jogo.getId())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.total");
    }

    private List<Long> novos(Usuario quem) throws Exception {
        List<Number> ids = JsonPath.read(ler(quem), "$.avisos[?(@.novo == true)].id");
        return ids.stream().map(Number::longValue).toList();
    }

    private void marcar(Usuario quem, String ate) throws Exception {
        como(quem, post(mural("/lido"), jogo.getId()).content("{\"ate\":\"%s\"}".formatted(ate)))
                .andExpect(status().isNoContent());
    }

    private static String mural(String resto) {
        return "/api/v1/jogos/{j}/mural" + resto;
    }

    private static String corpo(String titulo, String conteudo) {
        return "{\"titulo\":%s,\"conteudo\":%s}".formatted(
                titulo == null ? "null" : "\"" + titulo + "\"",
                conteudo == null ? "null" : "\"" + conteudo + "\"");
    }

    private Long publicar(String titulo) throws Exception {
        Thread.sleep(5);
        String resposta = como(mestre, post(mural(""), jogo.getId()).content(corpo(titulo, "<p>Texto</p>")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private String ler(Usuario quem) throws Exception {
        return como(quem, get(mural(""), jogo.getId())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private List<Long> ids(Usuario quem) throws Exception {
        List<Number> ids = JsonPath.read(ler(quem), "$.avisos[*].id");
        return ids.stream().map(Number::longValue).toList();
    }

    private String publicadoEm(Long aviso) throws Exception {
        List<String> datas = JsonPath.read(ler(mestre), "$.avisos[?(@.id == %d)].publicadoEm".formatted(aviso));
        return datas.getFirst();
    }

    private Usuario usuario(String nome, String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(nome).email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    private Jogo jogo(Usuario dono) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(dono.getEmail(), null, List.of()));
        Jogo criado = jogoService.criarJogo(CriarJogoRequest.builder().nome("Mural " + UUID.randomUUID()).build());
        SecurityContextHolder.clearContext();
        sincronizar();
        return criado;
    }

    private JogoParticipante participar(Usuario quem, StatusParticipante situacao) {
        JogoParticipante participante = participanteRepository.save(JogoParticipante.builder()
                .jogo(jogo).usuario(quem).role(RoleJogo.JOGADOR).status(situacao).build());
        sincronizar();
        return participante;
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }

    private ResultActions como(Usuario quem, MockHttpServletRequestBuilder pedido) throws Exception {
        sincronizar();
        return mockMvc.perform(pedido.with(authentication(new UsernamePasswordAuthenticationToken(
                        quem.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + quem.getRole())))))
                .contentType("application/json"));
    }
}
