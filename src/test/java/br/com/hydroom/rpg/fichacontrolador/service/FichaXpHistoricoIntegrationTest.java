package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Grava de verdade (a simulação desfaz a própria transação): por isso tem um banco só dela.
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:xp-historico;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("Histórico de XP")
class FichaXpHistoricoIntegrationTest {

    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private FichaXpLancamentoRepository lancamentos;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Long fichaId;
    private MockMvc mockMvc;

    @Autowired private WebApplicationContext context;
    @Autowired private JdbcTemplate jdbc;

    @BeforeEach
    void montar() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mestre = usuario("Mestre XP", "MESTRE");
        jogador = usuario("Jogador XP", "JOGADOR");
        autenticar(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("XP " + UUID.randomUUID()).build());
        participar(jogador);
        fichaId = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Herói", jogador.getId(),
                null, null, null, null, null, false)).getId();
    }

    @AfterEach
    void sair() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("cada concessão vira um lançamento com motivo, autor, total e níveis")
    void concessaoRegistra() {
        fichaService.concederXp(fichaId, new ConcederXpRequest(500L, "Venceu o chefe"));
        int nivel = ficha().getNivel();
        fichaService.concederXp(fichaId, new ConcederXpRequest(100L, "  "));

        List<FichaXpLancamento> todos = lancamentos.findByFichaIdOrderByIdDesc(fichaId);
        assertThat(todos).extracting(FichaXpLancamento::getTipo)
                .containsOnly(TipoLancamentoXp.CONCESSAO).hasSize(2);
        assertThat(todos).extracting(FichaXpLancamento::getXp).containsExactly(100L, 500L);
        assertThat(todos).extracting(FichaXpLancamento::getTotalDepois).containsExactly(600L, 500L);
        assertThat(todos.get(1).getMotivo()).isEqualTo("Venceu o chefe");
        assertThat(todos.get(0).getMotivo()).isNull();
        assertThat(todos.get(1).getAutorNome()).isEqualTo("Mestre XP");
        assertThat(todos.get(1).getNivelAntes()).isEqualTo(1);
        assertThat(todos.get(1).getNivelDepois()).isEqualTo(nivel);
    }

    @Test
    @DisplayName("mudar o XP na edição registra a diferença; mesmo valor não; jogador não muda")
    void edicaoRegistra() {
        fichaService.atualizar(fichaId, edicao(null, 800L));
        fichaService.atualizar(fichaId, edicao("Outro", 800L));
        fichaService.atualizar(fichaId, edicao(null, 300L));

        autenticar(jogador);
        assertThatThrownBy(() -> fichaService.atualizar(fichaId, edicao(null, 9000L)))
                .isInstanceOf(ForbiddenException.class);

        List<FichaXpLancamento> todos = lancamentos.findByFichaIdOrderByIdDesc(fichaId);
        assertThat(todos).extracting(FichaXpLancamento::getTipo).containsOnly(TipoLancamentoXp.EDICAO);
        assertThat(todos).extracting(FichaXpLancamento::getXp).containsExactly(-500L, 800L);
        assertThat(ficha().getXp()).isEqualTo(300L);
    }

    @Test
    @DisplayName("o jogador lê o da própria; não o de outro nem o de NPC; XP antigo aparece sem registro")
    void leitura() throws Exception {
        fichaService.concederXp(fichaId, new ConcederXpRequest(500L, "Sessão 1"));
        jdbc.update("UPDATE fichas SET xp = 700 WHERE id = ?", fichaId);
        Long npc = criarNpc(false);
        Long outra = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Outro", null,
                null, null, null, null, null, false)).getId();

        ler(jogador, fichaId).andExpect(status().isOk())
                .andExpect(jsonPath("$.xp").value(700))
                .andExpect(jsonPath("$.nivel").value(ficha().getNivel()))
                .andExpect(jsonPath("$.xpSemRegistro").value(200))
                .andExpect(jsonPath("$.lancamentos[0].tipo").value("CONCESSAO"))
                .andExpect(jsonPath("$.lancamentos[0].motivo").value("Sessão 1"))
                .andExpect(jsonPath("$.lancamentos[0].autorNome").value("Mestre XP"))
                .andExpect(jsonPath("$.lancamentos[0].criadoEm").isNotEmpty())
                .andExpect(jsonPath("$.lancamentos[0].corrigido").value(false));
        ler(jogador, outra).andExpect(status().isForbidden());
        ler(jogador, npc).andExpect(status().isNotFound());
        ler(mestre, npc).andExpect(status().isOk());

        autenticar(mestre);
        fichaService.atualizarVisivelGlobalmente(npc, true);
        ler(jogador, npc).andExpect(status().isForbidden());
    }

    private Long criarNpc(boolean visivel) {
        autenticar(mestre);
        return fichaService.criar(new CreateFichaRequest(jogo.getId(), "Vilão", null,
                null, null, null, null, null, true)).getId();
    }

    private ResultActions ler(Usuario quem, Long id) throws Exception {
        return como(quem, get("/api/v1/fichas/{id}/xp", id));
    }

    private ResultActions como(Usuario quem, MockHttpServletRequestBuilder pedido) throws Exception {
        var token = new UsernamePasswordAuthenticationToken(quem.getEmail(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + quem.getRole())));
        return mockMvc.perform(pedido.with(authentication(token)).contentType("application/json"));
    }

    private Ficha ficha() {
        return fichaRepository.findById(fichaId).orElseThrow();
    }

    private static UpdateFichaRequest edicao(String nome, Long xp) {
        return new UpdateFichaRequest(nome, null, null, null, null, null, xp, null, null);
    }

    private Usuario usuario(String nome, String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(nome).email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    private void participar(Usuario quem) {
        participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(quem)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
    }

    private void autenticar(Usuario quem) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(quem.getEmail(), null, List.of()));
    }
}
