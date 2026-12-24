package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthorizationService - Testes Unitários")
class AuthorizationServiceTest {

    @Mock
    private JogoParticipanteRepository participanteRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private FichaRepository fichaRepository;

    @InjectMocks
    private AuthorizationService authorizationService;

    private static final Long JOGO_ID = 1L;
    private static final Long FICHA_ID = 10L;
    private static final Long USUARIO_ID = 100L;
    private static final Long OUTRO_USUARIO_ID = 200L;
    private static final String EMAIL_USUARIO = "usuario@test.com";

    @AfterEach
    void limparContextoSeguranca() {
        SecurityContextHolder.clearContext();
    }

    private void autenticarComo(String email, String... roles) {
        var authorities = java.util.Arrays.stream(roles)
            .map(SimpleGrantedAuthority::new)
            .toList();
        var auth = new UsernamePasswordAuthenticationToken(email, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private void configurarUsuarioNoRepo(Long userId) {
        Usuario usuario = Usuario.builder()
            .id(userId)
            .nome("Usuário Teste")
            .email(EMAIL_USUARIO)
            .provider("google")
            .providerId("google-id-" + userId)
            .build();
        when(usuarioRepository.findByEmail(EMAIL_USUARIO)).thenReturn(Optional.of(usuario));
    }

    // --- isAdmin ---

    @Test
    @DisplayName("isAdmin retorna true quando usuário tem ROLE_ADMIN")
    void isAdminRetornaTrueParaAdmin() {
        autenticarComo(EMAIL_USUARIO, "ROLE_ADMIN");

        assertThat(authorizationService.isAdmin()).isTrue();
    }

    @Test
    @DisplayName("isAdmin retorna false quando usuário não tem ROLE_ADMIN")
    void isAdminRetornaFalseParaNaoAdmin() {
        autenticarComo(EMAIL_USUARIO, "ROLE_MESTRE");

        assertThat(authorizationService.isAdmin()).isFalse();
    }

    // --- isMestreNoJogo ---

    @Test
    @DisplayName("ADMIN sempre retorna true em isMestreNoJogo — bypass total")
    void isMestreNoJogoRetornaTrueParaAdmin() {
        autenticarComo(EMAIL_USUARIO, "ROLE_ADMIN");

        assertThat(authorizationService.isMestreNoJogo(JOGO_ID)).isTrue();
    }

    @Test
    @DisplayName("Mestre aprovado no jogo correto retorna true em isMestreNoJogo")
    void isMestreNoJogoRetornaTrueParaMestreAprovado() {
        autenticarComo(EMAIL_USUARIO, "ROLE_MESTRE");
        configurarUsuarioNoRepo(USUARIO_ID);
        when(participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
            JOGO_ID, USUARIO_ID, RoleJogo.MESTRE, StatusParticipante.APROVADO))
            .thenReturn(true);

        assertThat(authorizationService.isMestreNoJogo(JOGO_ID)).isTrue();
    }

    @Test
    @DisplayName("Mestre em outro jogo retorna false em isMestreNoJogo")
    void isMestreNoJogoRetornaFalseParaMestreDeOutroJogo() {
        Long outroJogoId = 999L;
        autenticarComo(EMAIL_USUARIO, "ROLE_MESTRE");
        configurarUsuarioNoRepo(USUARIO_ID);
        when(participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
            outroJogoId, USUARIO_ID, RoleJogo.MESTRE, StatusParticipante.APROVADO))
            .thenReturn(false);

        assertThat(authorizationService.isMestreNoJogo(outroJogoId)).isFalse();
    }

    @Test
    @DisplayName("Usuário não autenticado retorna false em isMestreNoJogo")
    void isMestreNoJogoRetornaFalseParaNaoAutenticado() {
        // Sem autenticação no SecurityContextHolder

        assertThat(authorizationService.isMestreNoJogo(JOGO_ID)).isFalse();
    }

    @Test
    @DisplayName("jogoId nulo retorna false em isMestreNoJogo")
    void isMestreNoJogoRetornaFalseParaJogoIdNulo() {
        autenticarComo(EMAIL_USUARIO, "ROLE_MESTRE");
        configurarUsuarioNoRepo(USUARIO_ID);

        assertThat(authorizationService.isMestreNoJogo(null)).isFalse();
    }

    // --- isParticipanteNoJogo ---

    @Test
    @DisplayName("ADMIN sempre retorna true em isParticipanteNoJogo")
    void isParticipanteNoJogoRetornaTrueParaAdmin() {
        autenticarComo(EMAIL_USUARIO, "ROLE_ADMIN");

        assertThat(authorizationService.isParticipanteNoJogo(JOGO_ID)).isTrue();
    }

    @Test
    @DisplayName("Participante APROVADO retorna true em isParticipanteNoJogo")
    void isParticipanteNoJogoRetornaTrueParaParticipanteAprovado() {
        autenticarComo(EMAIL_USUARIO, "ROLE_JOGADOR");
        configurarUsuarioNoRepo(USUARIO_ID);
        when(participanteRepository.existsByJogoIdAndUsuarioIdAndStatus(
            JOGO_ID, USUARIO_ID, StatusParticipante.APROVADO))
            .thenReturn(true);

        assertThat(authorizationService.isParticipanteNoJogo(JOGO_ID)).isTrue();
    }

    @Test
    @DisplayName("Usuário sem participação retorna false em isParticipanteNoJogo")
    void isParticipanteNoJogoRetornaFalseParaSemParticipacao() {
        autenticarComo(EMAIL_USUARIO, "ROLE_JOGADOR");
        configurarUsuarioNoRepo(USUARIO_ID);
        when(participanteRepository.existsByJogoIdAndUsuarioIdAndStatus(
            JOGO_ID, USUARIO_ID, StatusParticipante.APROVADO))
            .thenReturn(false);

        assertThat(authorizationService.isParticipanteNoJogo(JOGO_ID)).isFalse();
    }

    // --- isDonoDaFicha ---

    @Test
    @DisplayName("ADMIN retorna true em isDonoDaFicha — bypass total")
    void isDonoDaFichaRetornaTrueParaAdmin() {
        autenticarComo(EMAIL_USUARIO, "ROLE_ADMIN");

        assertThat(authorizationService.isDonoDaFicha(FICHA_ID)).isTrue();
    }

    @Test
    @DisplayName("Dono da ficha retorna true em isDonoDaFicha")
    void isDonoDaFichaRetornaTrueParaDono() {
        autenticarComo(EMAIL_USUARIO, "ROLE_JOGADOR");
        configurarUsuarioNoRepo(USUARIO_ID);
        when(fichaRepository.existsByIdAndJogadorId(FICHA_ID, USUARIO_ID)).thenReturn(true);
        when(fichaRepository.findJogoIdById(FICHA_ID)).thenReturn(Optional.of(JOGO_ID));
        when(participanteRepository.existsByJogoIdAndUsuarioIdAndStatus(
            JOGO_ID, USUARIO_ID, StatusParticipante.APROVADO)).thenReturn(true);

        assertThat(authorizationService.isDonoDaFicha(FICHA_ID)).isTrue();
    }

    @Test
    @DisplayName("Dono que não participa mais do jogo retorna false em isDonoDaFicha")
    void isDonoDaFichaRetornaFalseParaQuemSaiuDoJogo() {
        autenticarComo(EMAIL_USUARIO, "ROLE_JOGADOR");
        configurarUsuarioNoRepo(USUARIO_ID);
        when(fichaRepository.existsByIdAndJogadorId(FICHA_ID, USUARIO_ID)).thenReturn(true);
        when(fichaRepository.findJogoIdById(FICHA_ID)).thenReturn(Optional.of(JOGO_ID));

        assertThat(authorizationService.isDonoDaFicha(FICHA_ID)).isFalse();
    }

    // --- exigirParticipacao ---

    @Test
    @DisplayName("Administrador e Mestre do jogo passam em exigirParticipacao sem participação de jogador")
    void exigirParticipacaoNaoMudaAdminNemMestre() {
        autenticarComo(EMAIL_USUARIO, "ROLE_ADMIN");
        assertThatCode(() -> authorizationService.exigirParticipacao(JOGO_ID, USUARIO_ID)).doesNotThrowAnyException();

        autenticarComo(EMAIL_USUARIO, "ROLE_MESTRE");
        when(participanteRepository.existsByJogoIdAndUsuarioIdAndRole(JOGO_ID, USUARIO_ID, RoleJogo.MESTRE))
            .thenReturn(true);
        assertThatCode(() -> authorizationService.exigirParticipacao(JOGO_ID, USUARIO_ID)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Quem não participa é recusado em exigirParticipacao")
    void exigirParticipacaoRecusaQuemSaiu() {
        autenticarComo(EMAIL_USUARIO, "ROLE_JOGADOR");

        assertThatThrownBy(() -> authorizationService.exigirParticipacao(JOGO_ID, USUARIO_ID))
            .isInstanceOf(ForbiddenException.class)
            .hasMessage("Você não participa mais deste jogo.");
    }

    @Test
    @DisplayName("Outro usuário retorna false em isDonoDaFicha")
    void isDonoDaFichaRetornaFalseParaOutroUsuario() {
        autenticarComo(EMAIL_USUARIO, "ROLE_JOGADOR");
        configurarUsuarioNoRepo(USUARIO_ID);
        when(fichaRepository.existsByIdAndJogadorId(FICHA_ID, USUARIO_ID)).thenReturn(false);

        assertThat(authorizationService.isDonoDaFicha(FICHA_ID)).isFalse();
    }

    @Test
    @DisplayName("fichaId nulo retorna false em isDonoDaFicha")
    void isDonoDaFichaRetornaFalseParaFichaIdNulo() {
        autenticarComo(EMAIL_USUARIO, "ROLE_JOGADOR");
        configurarUsuarioNoRepo(USUARIO_ID);

        assertThat(authorizationService.isDonoDaFicha(null)).isFalse();
    }

    // --- isMestreDaFicha ---

    @Test
    @DisplayName("ADMIN retorna true em isMestreDaFicha — bypass total")
    void isMestreDaFichaRetornaTrueParaAdmin() {
        autenticarComo(EMAIL_USUARIO, "ROLE_ADMIN");

        assertThat(authorizationService.isMestreDaFicha(FICHA_ID)).isTrue();
    }

    @Test
    @DisplayName("Mestre do jogo da ficha retorna true em isMestreDaFicha")
    void isMestreDaFichaRetornaTrueParaMestreDoJogo() {
        autenticarComo(EMAIL_USUARIO, "ROLE_MESTRE");
        configurarUsuarioNoRepo(USUARIO_ID);
        when(fichaRepository.findJogoIdById(FICHA_ID)).thenReturn(Optional.of(JOGO_ID));
        when(participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
            JOGO_ID, USUARIO_ID, RoleJogo.MESTRE, StatusParticipante.APROVADO))
            .thenReturn(true);

        assertThat(authorizationService.isMestreDaFicha(FICHA_ID)).isTrue();
    }

    @Test
    @DisplayName("Ficha inexistente retorna false em isMestreDaFicha")
    void isMestreDaFichaRetornaFalseParaFichaInexistente() {
        autenticarComo(EMAIL_USUARIO, "ROLE_MESTRE");
        configurarUsuarioNoRepo(USUARIO_ID);
        when(fichaRepository.findJogoIdById(FICHA_ID)).thenReturn(Optional.empty());

        assertThat(authorizationService.isMestreDaFicha(FICHA_ID)).isFalse();
    }

    // --- isAutenticado ---

    @Test
    @DisplayName("isAutenticado retorna true para usuário autenticado com email cadastrado")
    void isAutenticadoRetornaTrueParaAutenticado() {
        autenticarComo(EMAIL_USUARIO, "ROLE_JOGADOR");
        configurarUsuarioNoRepo(USUARIO_ID);

        assertThat(authorizationService.isAutenticado()).isTrue();
    }

    @Test
    @DisplayName("isAutenticado retorna false sem autenticação no contexto")
    void isAutenticadoRetornaFalseSemAutenticacao() {
        assertThat(authorizationService.isAutenticado()).isFalse();
    }

    @Test
    @DisplayName("isAutenticado retorna false para email não encontrado na base")
    void isAutenticadoRetornaFalseParaEmailNaoCadastrado() {
        autenticarComo("desconhecido@test.com", "ROLE_JOGADOR");
        when(usuarioRepository.findByEmail("desconhecido@test.com")).thenReturn(Optional.empty());

        assertThat(authorizationService.isAutenticado()).isFalse();
    }
}
