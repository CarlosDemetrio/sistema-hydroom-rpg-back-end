package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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

import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base dos testes de contrato HTTP: um jogo com configuração padrão, um Mestre e um Jogador.
 * Tudo roda na transação do teste e é desfeito ao final.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
@Transactional
public abstract class ContratoMvcTestBase {

    @Autowired private WebApplicationContext context;
    @Autowired protected UsuarioRepository usuarioRepository;
    @Autowired protected JogoParticipanteRepository participanteRepository;
    @Autowired protected JogoService jogoService;
    @Autowired protected EntityManager entityManager;
    @Autowired protected br.com.hydroom.rpg.fichacontrolador.service.PacotesProntos pacotesProntos;

    protected MockMvc mockMvc;
    protected Usuario mestre;
    protected Usuario jogador;
    protected Jogo jogo;

    @BeforeEach
    void montarCenarioBase() {
        // O teste desfaz a gravação e a versão das regras só soma ao confirmar: o guardado não pode passar de um teste a outro
        pacotesProntos.limpar();
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mestre = criarUsuario("Mestre Contrato", "MESTRE");
        jogador = criarUsuario("Jogador Contrato", "JOGADOR");
        jogo = criarJogo(mestre, "Jogo Contrato " + UUID.randomUUID());
    }

    protected Usuario criarUsuario(String nome, String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(nome).email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    protected Jogo criarJogo(Usuario dono, String nome) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(dono.getEmail(), null, List.of()));
        Jogo criado = jogoService.criarJogo(CriarJogoRequest.builder().nome(nome).build());
        SecurityContextHolder.clearContext();
        sincronizar();
        return criado;
    }

    protected JogoParticipante participar(Jogo alvo, Usuario usuario, RoleJogo role, StatusParticipante status) {
        JogoParticipante participante = participanteRepository.save(JogoParticipante.builder()
                .jogo(alvo).usuario(usuario).role(role).status(status).build());
        sincronizar();
        return participante;
    }

    /** O mínimo de aparência para concluir um personagem; cabe no Humano. */
    protected void preencherAparencia(Long fichaId) throws Exception {
        como(mestre, put("/api/v1/fichas/{f}/aparencia", fichaId)
                .content("{\"altura\":170,\"idade\":25,\"olhos\":\"castanhos\",\"cabelo\":\"preto\"}"))
                .andExpect(status().isOk());
    }

    /** Força a próxima leitura a vir do banco, como em uma requisição real. */
    protected void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }

    protected ResultActions como(Usuario usuario, MockHttpServletRequestBuilder request) throws Exception {
        sincronizar();
        return mockMvc.perform(request.with(authentication(new UsernamePasswordAuthenticationToken(
                        usuario.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRole())))))
                .contentType("application/json"));
    }

    protected Long criarEObterId(String url, String json, Object... uriVars) throws Exception {
        String body = como(mestre, post(url, uriVars).content(json)).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    protected <T> T ler(ResultActions resultado, String caminho) throws Exception {
        return JsonPath.read(resultado.andReturn().getResponse().getContentAsString(), caminho);
    }
}
