package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração para o recurso dual-role do Mestre (S027-T8).
 *
 * <p>Valida que o Mestre pode se inscrever como Jogador no próprio jogo sem afetar
 * o JP(MESTRE), e que a constraint uk_jogo_usuario_role permite a coexistência
 * dos dois registros.</p>
 *
 * <p>@Transactional na classe garante rollback automatico em todos os testes de service.
 * Testes de seguranca (MockMvc + @WithMockUser) usam jogoId=999L — nenhum usuario ficticio
 * e mestre do jogo 999, entao @authz.isMestreNoJogo retorna false -> 403 antes de qualquer I/O.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@Transactional
@ActiveProfiles("test")
@DisplayName("JogoParticipante Dual-Role (S027-T8) - Testes de Integração")
class JogoParticipanteDualRoleIntegrationTest {

    @Autowired
    private JogoParticipanteService participanteService;

    @Autowired
    private JogoParticipanteRepository participanteRepository;

    @Autowired
    private JogoRepository jogoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    private static final AtomicInteger counter = new AtomicInteger(1000);

    private Usuario mestre;
    private Jogo jogo;
    private JogoParticipante jpMestre;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
            .webAppContextSetup(context)
            .apply(springSecurity())
            .build();

        int n = counter.getAndIncrement();

        mestre = usuarioRepository.save(Usuario.builder()
            .nome("Mestre DualRole " + n)
            .email("mestre.dualrole" + n + "@test.com")
            .provider("google")
            .providerId("google-mestre-dr-" + n)
            .build());

        jogo = jogoRepository.save(Jogo.builder()
            .nome("Campanha DualRole " + n)
            .dataInicio(LocalDate.now())
            .build());

        jpMestre = participanteRepository.save(JogoParticipante.builder()
            .jogo(jogo)
            .usuario(mestre)
            .role(RoleJogo.MESTRE)
            .status(StatusParticipante.APROVADO)
            .build());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void autenticarComo(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a")
        );
    }

    // ===== entrarComoJogador =====

    @Test
    @DisplayName("Mestre entra como Jogador: JP(JOGADOR) criado com status APROVADO")
    void deveCriarJpJogadorParaMestre() {
        autenticarComo(mestre);

        JogoParticipante jpJogador = participanteService.entrarComoJogador(jogo.getId());

        assertThat(jpJogador.getId()).isNotNull();
        assertThat(jpJogador.getRole()).isEqualTo(RoleJogo.JOGADOR);
        assertThat(jpJogador.getStatus()).isEqualTo(StatusParticipante.APROVADO);
        assertThat(jpJogador.getUsuario().getId()).isEqualTo(mestre.getId());
        assertThat(jpJogador.getJogo().getId()).isEqualTo(jogo.getId());
    }

    @Test
    @DisplayName("Mestre entra como Jogador: JP(MESTRE) permanece intocado")
    void deveManterJpMestreAposEntrarComoJogador() {
        autenticarComo(mestre);

        participanteService.entrarComoJogador(jogo.getId());

        JogoParticipante jpMestreAtual = participanteRepository.findById(jpMestre.getId()).orElseThrow();
        assertThat(jpMestreAtual.getRole()).isEqualTo(RoleJogo.MESTRE);
        assertThat(jpMestreAtual.getStatus()).isEqualTo(StatusParticipante.APROVADO);
        assertThat(jpMestreAtual.isActive()).isTrue();
    }

    @Test
    @DisplayName("Mestre entra como Jogador duas vezes: ConflictException na segunda chamada")
    void deveRetornarConflictAoEntrarComoJogadorDuasVezes() {
        autenticarComo(mestre);
        participanteService.entrarComoJogador(jogo.getId());

        assertThrows(ConflictException.class,
            () -> participanteService.entrarComoJogador(jogo.getId()));
    }

    @Test
    @DisplayName("Mestre e JP(JOGADOR) coexistem: dois registros ativos para o mesmo usuario no jogo")
    void deveTerDoisRegistrosAtivosParaMestre() {
        autenticarComo(mestre);
        participanteService.entrarComoJogador(jogo.getId());

        List<JogoParticipante> participantes = participanteRepository.findByJogoId(jogo.getId());

        long registrosMestre = participantes.stream()
            .filter(p -> p.getUsuario().getId().equals(mestre.getId()))
            .count();

        assertThat(registrosMestre).isEqualTo(2);
    }

    // ===== sairComoJogador =====

    @Test
    @DisplayName("Mestre sai como Jogador: JP(JOGADOR) soft-deleted, JP(MESTRE) intocado")
    void deveSoftDeletarJpJogadorAoSair() {
        autenticarComo(mestre);
        participanteService.entrarComoJogador(jogo.getId());

        participanteService.sairComoJogador(jogo.getId());

        // JP(JOGADOR) deve estar soft-deleted (invisivel na query padrao)
        var jpJogadorAposSair = participanteRepository
            .findByJogoIdAndUsuarioIdAndRole(jogo.getId(), mestre.getId(), RoleJogo.JOGADOR);
        assertThat(jpJogadorAposSair).isEmpty();

        // JP(MESTRE) deve continuar intocado
        JogoParticipante jpMestreAtual = participanteRepository.findById(jpMestre.getId()).orElseThrow();
        assertThat(jpMestreAtual.isActive()).isTrue();
        assertThat(jpMestreAtual.getRole()).isEqualTo(RoleJogo.MESTRE);
    }

    @Test
    @DisplayName("Mestre sai como Jogador sem JP(JOGADOR) existente: operacao silenciosa sem erro")
    void deveSerIdempotenteAoSairSemJpJogador() {
        autenticarComo(mestre);

        // Nenhuma inscricao como JOGADOR — deve ser silencioso
        participanteService.sairComoJogador(jogo.getId());

        // JP(MESTRE) permanece intacto
        JogoParticipante jpMestreAtual = participanteRepository.findById(jpMestre.getId()).orElseThrow();
        assertThat(jpMestreAtual.isActive()).isTrue();
    }

    // ===== Seguranca: JOGADOR nao acessa os endpoints =====

    @Test
    @DisplayName("JOGADOR tenta POST /entrar-como-jogador: 403 Forbidden")
    @WithMockUser(roles = "JOGADOR")
    void jogadorNaoAcessaEntrarComoJogador() throws Exception {
        // @authz.isMestreNoJogo avalia com usuario ficticio (@WithMockUser) que nao existe no banco
        // -> currentUserId() retorna null -> isMestreNoJogo retorna false -> 403
        mockMvc.perform(post("/api/v1/jogos/999/participantes/entrar-como-jogador")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("JOGADOR tenta DELETE /sair-como-jogador: 403 Forbidden")
    @WithMockUser(roles = "JOGADOR")
    void jogadorNaoAcessaSairComoJogador() throws Exception {
        // @authz.isMestreNoJogo avalia com usuario ficticio (@WithMockUser) que nao existe no banco
        // -> currentUserId() retorna null -> isMestreNoJogo retorna false -> 403
        mockMvc.perform(delete("/api/v1/jogos/999/participantes/sair-como-jogador"))
            .andExpect(status().isForbidden());
    }
}
