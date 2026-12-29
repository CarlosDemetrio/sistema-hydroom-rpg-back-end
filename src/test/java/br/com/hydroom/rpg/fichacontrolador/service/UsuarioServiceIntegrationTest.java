package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarPreferenciasRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.UsuarioResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.PreferenciasDoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Testes de integração para UsuarioService.
 *
 * <p>Cobre:</p>
 * <ul>
 *   <li>GET /api/v1/usuarios/me — retorna dados do usuário autenticado</li>
 *   <li>PUT /api/v1/usuarios/me — atualiza apenas o nome</li>
 *   <li>Usuário não autenticado recebe ForbiddenException</li>
 * </ul>
 */
@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("UsuarioService - Testes de Integração")
class UsuarioServiceIntegrationTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JogoRepository jogoRepository;

    @Autowired
    private JogoParticipanteRepository participanteRepository;

    @Autowired
    private EntityManager entityManager;

    private static final AtomicInteger counter = new AtomicInteger(1);

    private Usuario mestre;
    private Usuario jogador;

    @BeforeEach
    void setUp() {
        usuarioRepository.deleteAll();

        int n = counter.getAndIncrement();

        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre Usuarios " + n)
                .email("mestre-usuarios" + n + "@test.com")
                .provider("google")
                .providerId("google-mestre-usuarios-" + n)
                .role("MESTRE")
                .build());

        jogador = usuarioRepository.save(Usuario.builder()
                .nome("Jogador Usuarios " + n)
                .email("jogador-usuarios" + n + "@test.com")
                .provider("google")
                .providerId("google-jogador-usuarios-" + n)
                .role("JOGADOR")
                .build());
    }

    // =========================================================
    // TESTES: BUSCAR USUÁRIO ATUAL
    // =========================================================

    @Test
    @DisplayName("Deve retornar dados do mestre autenticado")
    void deveRetornarDadosDoMestreAutenticado() {
        // Arrange
        autenticarComo(mestre);

        // Act
        Usuario resultado = usuarioService.buscarAtual();

        // Assert
        assertThat(resultado.getId()).isEqualTo(mestre.getId());
        assertThat(resultado.getEmail()).isEqualTo(mestre.getEmail());
        assertThat(resultado.getNome()).isEqualTo(mestre.getNome());
        assertThat(resultado.getRole()).isEqualTo("MESTRE");
    }

    @Test
    @DisplayName("Deve retornar dados do jogador autenticado")
    void deveRetornarDadosDoJogadorAutenticado() {
        // Arrange
        autenticarComo(jogador);

        // Act
        Usuario resultado = usuarioService.buscarAtual();

        // Assert
        assertThat(resultado.getId()).isEqualTo(jogador.getId());
        assertThat(resultado.getEmail()).isEqualTo(jogador.getEmail());
        assertThat(resultado.getRole()).isEqualTo("JOGADOR");
    }

    @Test
    @DisplayName("Usuário não autenticado deve receber ForbiddenException ao buscar perfil")
    void usuarioNaoAutenticadoDeveReceberForbidden() {
        // Arrange — sem autenticação
        SecurityContextHolder.clearContext();

        // Act & Assert
        assertThrows(ForbiddenException.class,
                () -> usuarioService.buscarAtual());
    }

    // =========================================================
    // TESTES: ATUALIZAR NOME
    // =========================================================

    @Test
    @DisplayName("Deve atualizar o nome do usuário autenticado com sucesso")
    void deveAtualizarNomeComSucesso() {
        // Arrange
        autenticarComo(jogador);
        String novoNome = "Novo Nome Do Jogador";

        // Act
        Usuario resultado = usuarioService.atualizarNome(novoNome);

        // Assert
        assertThat(resultado.getNome()).isEqualTo(novoNome);

        // Verificar que persistiu no banco
        Usuario doDb = usuarioRepository.findByEmail(jogador.getEmail()).orElseThrow();
        assertThat(doDb.getNome()).isEqualTo(novoNome);
    }

    @Test
    @DisplayName("Atualizar nome não deve alterar email nem provider")
    void atualizarNomeNaoDeveAlterarEmailOuProvider() {
        // Arrange
        autenticarComo(mestre);
        String emailOriginal = mestre.getEmail();
        String providerOriginal = mestre.getProvider();

        // Act
        usuarioService.atualizarNome("Novo Nome Mestre");

        // Assert — email e provider permanecem inalterados
        Usuario doDb = usuarioRepository.findByEmail(emailOriginal).orElseThrow();
        assertThat(doDb.getEmail()).isEqualTo(emailOriginal);
        assertThat(doDb.getProvider()).isEqualTo(providerOriginal);
        assertThat(doDb.getNome()).isEqualTo("Novo Nome Mestre");
    }

    @Test
    @DisplayName("Usuário não autenticado deve receber ForbiddenException ao atualizar nome")
    void usuarioNaoAutenticadoDeveReceberForbiddenAoAtualizar() {
        // Arrange — sem autenticação
        SecurityContextHolder.clearContext();

        // Act & Assert
        assertThrows(ForbiddenException.class,
                () -> usuarioService.atualizarNome("Qualquer Nome"));
    }

    // =========================================================
    // TESTES: BUSCAR ATUAL COM CONTEXTO DE JOGOS
    // =========================================================

    @Test
    @DisplayName("Mestre com 1 jogo aprovado deve retornar jogos com roles [MESTRE]")
    void mestreComUmJogoAprovadoDeveRetornarContextoComRoleMestre() {
        // Arrange
        int n = counter.getAndIncrement();
        Jogo jogo = jogoRepository.save(Jogo.builder()
                .nome("Campanha Contexto " + n)
                .dataInicio(LocalDate.now())
                .build());
        participanteRepository.save(JogoParticipante.builder()
                .jogo(jogo)
                .usuario(mestre)
                .role(RoleJogo.MESTRE)
                .status(StatusParticipante.APROVADO)
                .build());
        autenticarComo(mestre);

        // Act
        UsuarioResponse response = usuarioService.buscarAtualComContexto();

        // Assert
        assertThat(response.getId()).isEqualTo(mestre.getId());
        assertThat(response.getNome()).isEqualTo(mestre.getNome());
        assertThat(response.getEmail()).isEqualTo(mestre.getEmail());
        assertThat(response.getRole()).isEqualTo("MESTRE");
        assertThat(response.getJogos()).hasSize(1);
        assertThat(response.getJogos().get(0).jogoId()).isEqualTo(jogo.getId());
        assertThat(response.getJogos().get(0).jogoNome()).isEqualTo(jogo.getNome());
        assertThat(response.getJogos().get(0).roles()).containsExactly(RoleJogo.MESTRE);
        assertThat(response.getJogos().get(0).statusParticipacao()).isEqualTo(StatusParticipante.APROVADO);
    }

    @Test
    @DisplayName("Usuário sem jogos deve retornar jogos como lista vazia")
    void usuarioSemJogosDeveRetornarListaDeJogosVazia() {
        // Arrange — jogador sem participação em nenhum jogo
        autenticarComo(jogador);

        // Act
        UsuarioResponse response = usuarioService.buscarAtualComContexto();

        // Assert
        assertThat(response.getId()).isEqualTo(jogador.getId());
        assertThat(response.getEmail()).isEqualTo(jogador.getEmail());
        assertThat(response.getJogos()).isEmpty();
    }

    @Test
    @DisplayName("buscarAtualComContexto deve manter campos existentes sem regressão")
    void buscarAtualComContextoDeveManterCamposExistentes() {
        // Arrange
        autenticarComo(mestre);

        // Act
        UsuarioResponse response = usuarioService.buscarAtualComContexto();

        // Assert — campos originais presentes
        assertThat(response.getId()).isNotNull();
        assertThat(response.getNome()).isNotBlank();
        assertThat(response.getEmail()).isNotBlank();
        assertThat(response.getRole()).isEqualTo("MESTRE");
        assertThat(response.getAtivo()).isTrue();
        assertThat(response.getStatus()).isNotNull();
        assertThat(response.getJogos()).isNotNull();
    }

    // =========================================================
    // TESTES: PREFERÊNCIAS DE APARÊNCIA (BE-152)
    // =========================================================

    @Test
    @DisplayName("Quem nunca escolheu a aparência recebe preferências nulas")
    void usuarioNovoNaoTemPreferencias() {
        autenticarComo(jogador);

        assertThat(usuarioService.buscarAtualComContexto().getPreferencias()).isNull();
    }

    @Test
    @DisplayName("Campo não enviado mantém o gravado, e o que foi gravado volta do banco")
    void gravarTemaEDepoisDadoMantemOsDois() {
        autenticarComo(jogador);
        var dado = new AtualizarPreferenciasRequest.Dado("classico", "#00ff00", "#FFFFFF");

        usuarioService.atualizarPreferencias(new AtualizarPreferenciasRequest("runa", "claro", null));
        usuarioService.atualizarPreferencias(new AtualizarPreferenciasRequest(null, null, dado));
        entityManager.flush();
        entityManager.clear();

        assertThat(usuarioService.buscarAtualComContexto().getPreferencias()).isEqualTo(new PreferenciasDoUsuario(
                "runa", "claro", new PreferenciasDoUsuario.DadoEscolhido("classico", "#00ff00", "#FFFFFF")));
    }

    @Test
    @DisplayName("A aparência de uma conta não aparece em outra")
    void preferenciasSaoDeCadaConta() {
        autenticarComo(jogador);
        usuarioService.atualizarPreferencias(new AtualizarPreferenciasRequest("runa", null, null));

        autenticarComo(mestre);

        assertThat(usuarioService.buscarAtualComContexto().getPreferencias()).isNull();
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private void autenticarComo(Usuario usuario) {
        var auth = new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a");
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
