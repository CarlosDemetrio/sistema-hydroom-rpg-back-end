package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomOAuth2UserService - Testes Unitários")
class CustomOAuth2UserServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Spy
    private br.com.hydroom.rpg.fichacontrolador.config.AdminSeeds adminSeeds =
            new br.com.hydroom.rpg.fichacontrolador.config.AdminSeeds(" Dono@Test.com ,outro@test.com");

    @Spy
    @InjectMocks
    private CustomOAuth2UserService service;

    @Mock
    private OAuth2UserRequest userRequest;

    private OAuth2User oauth2UserFake;

    private static final String EMAIL = "usuario@test.com";
    private static final String PROVIDER_ID = "google-sub-123";
    private static final String NOME = "Usuario Teste";

    @BeforeEach
    void setUp() {
        oauth2UserFake = new DefaultOAuth2User(
                List.of(() -> "SCOPE_email"),
                Map.of("email", EMAIL, "sub", PROVIDER_ID, "name", NOME, "email_verified", true),
                "email"
        );

        org.springframework.security.oauth2.client.registration.ClientRegistration clientRegistration =
                mock(org.springframework.security.oauth2.client.registration.ClientRegistration.class);
        when(userRequest.getClientRegistration()).thenReturn(clientRegistration);
        when(clientRegistration.getRegistrationId()).thenReturn("google");

        // Interceptar chamada ao provider HTTP real — substitui super.loadUser()
        // lenient: alguns testes trocam a resposta do Google
        lenient().doReturn(oauth2UserFake).when(service).carregarUsuarioDoProvider(userRequest);
    }

    @Test
    @DisplayName("usuario ADMIN deve receber authority ROLE_ADMIN")
    void usuarioAdminDeveReceberRoleAdmin() {
        Usuario admin = criarUsuario(TipoUsuario.ADMIN, UsuarioStatus.ATIVO, "JOGADOR");
        when(usuarioRepository.findByProviderId(PROVIDER_ID)).thenReturn(Optional.of(admin));

        OAuth2User resultado = service.loadUser(userRequest);

        Set<String> roles = extrairRoles(resultado);
        assertThat(roles).contains("ROLE_ADMIN");
    }

    @Test
    @DisplayName("usuario BANIDO deve lançar OAuth2AuthenticationException")
    void usuarioBanidoDeveLancarExcecao() {
        Usuario banido = criarUsuario(TipoUsuario.USUARIO, UsuarioStatus.BANIDO, "JOGADOR");
        when(usuarioRepository.findByProviderId(PROVIDER_ID)).thenReturn(Optional.of(banido));

        assertThatThrownBy(() -> service.loadUser(userRequest))
                .isInstanceOf(OAuth2AuthenticationException.class)
                .hasMessageContaining("Seu acesso foi suspenso");
    }

    @Test
    @DisplayName("usuario com tipoUsuario=USUARIO e role=MESTRE deve receber ROLE_MESTRE")
    void usuarioComumComRoleMestreDeveReceberRoleMestre() {
        Usuario mestre = criarUsuario(TipoUsuario.USUARIO, UsuarioStatus.ATIVO, "MESTRE");
        when(usuarioRepository.findByProviderId(PROVIDER_ID)).thenReturn(Optional.of(mestre));

        OAuth2User resultado = service.loadUser(userRequest);

        Set<String> roles = extrairRoles(resultado);
        assertThat(roles).contains("ROLE_MESTRE");
        assertThat(roles).doesNotContain("ROLE_ADMIN");
    }

    @Test
    @DisplayName("usuario legado com tipoUsuario=null e role=MESTRE deve receber ROLE_MESTRE")
    void usuarioLegadoComTipoNullDeveUsarRoleLegado() {
        Usuario legado = criarUsuario(null, UsuarioStatus.ATIVO, "MESTRE");
        when(usuarioRepository.findByProviderId(PROVIDER_ID)).thenReturn(Optional.of(legado));

        OAuth2User resultado = service.loadUser(userRequest);

        Set<String> roles = extrairRoles(resultado);
        assertThat(roles).contains("ROLE_MESTRE");
    }

    @Test
    @DisplayName("novo usuario deve ser salvo com role=JOGADOR, tipoUsuario=USUARIO e status=PENDENTE")
    void novoUsuarioDeveReceberCamposCorretos() {
        when(usuarioRepository.findByProviderId(PROVIDER_ID)).thenReturn(Optional.empty());
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        // save() retorna entidade completa para que o fluxo continue sem NPE
        Usuario usuarioSalvo = criarUsuario(TipoUsuario.USUARIO, UsuarioStatus.ATIVO, "JOGADOR");
        usuarioSalvo.setProviderId(PROVIDER_ID);
        when(usuarioRepository.save(any(Usuario.class))).thenReturn(usuarioSalvo);

        service.loadUser(userRequest);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());

        Usuario capturado = captor.getValue();
        assertThat(capturado.getRole()).isEqualTo("JOGADOR");
        assertThat(capturado.getTipoUsuario()).isEqualTo(TipoUsuario.USUARIO);
        assertThat(capturado.getStatus()).isEqualTo(UsuarioStatus.PENDENTE);
    }

    @Test
    @DisplayName("login não sobrescreve o nome editado no perfil")
    void loginNaoSobrescreveNomeEditado() {
        Usuario usuario = criarUsuario(TipoUsuario.USUARIO, UsuarioStatus.ATIVO, "JOGADOR");
        usuario.setNome("Nome Editado");
        when(usuarioRepository.findByProviderId(PROVIDER_ID)).thenReturn(Optional.of(usuario));

        service.loadUser(userRequest);

        assertThat(usuario.getNome()).isEqualTo("Nome Editado");
    }

    private Usuario criarUsuario(TipoUsuario tipoUsuario, UsuarioStatus status, String role) {
        return Usuario.builder()
                .id(1L)
                .email(EMAIL)
                .nome(NOME)
                .provider("GOOGLE")
                .providerId(PROVIDER_ID)
                .role(role)
                .tipoUsuario(tipoUsuario)
                .status(status)
                .build();
    }

    private Set<String> extrairRoles(OAuth2User user) {
        return user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }

    private Usuario primeiroLogin(String email, Object verificado) {
        Map<String, Object> atributos = new java.util.HashMap<>(Map.of("email", email, "sub", PROVIDER_ID, "name", NOME));
        atributos.put("email_verified", verificado);
        doReturn(new DefaultOAuth2User(List.of(() -> "SCOPE_email"), atributos, "email"))
                .when(service).carregarUsuarioDoProvider(userRequest);
        when(usuarioRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        service.loadUser(userRequest);
        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository, atLeastOnce()).save(salvo.capture());
        return salvo.getValue();
    }

    @Test
    @DisplayName("conta nova nasce PENDENTE")
    void contaNovaNascePendente() {
        Usuario usuario = primeiroLogin(EMAIL, true);
        assertThat(usuario.getStatus()).isEqualTo(UsuarioStatus.PENDENTE);
        assertThat(usuario.getTipoUsuario()).isEqualTo(TipoUsuario.USUARIO);
    }

    @Test
    @DisplayName("e-mail seed verificado nasce ADMIN e ATIVO, sem diferenciar maiúsculas")
    void seedNasceAdminAtivo() {
        Usuario usuario = primeiroLogin("dono@test.com", true);
        assertThat(usuario.getStatus()).isEqualTo(UsuarioStatus.ATIVO);
        assertThat(usuario.getTipoUsuario()).isEqualTo(TipoUsuario.ADMIN);
    }

    @Test
    @DisplayName("e-mail não verificado não entra, não cria conta e não assume a que existe")
    void naoVerificadoNaoEntra() {
        doReturn(new DefaultOAuth2User(List.of(() -> "SCOPE_email"),
                Map.of("email", "dono@test.com", "sub", "outro-sub", "email_verified", false), "email"))
                .when(service).carregarUsuarioDoProvider(userRequest);

        assertThatThrownBy(() -> service.loadUser(userRequest)).isInstanceOf(OAuth2AuthenticationException.class);
        verifyNoInteractions(usuarioRepository);
    }

    @Test
    @DisplayName("sem o campo email_verified também não entra")
    void semCampoDeVerificacaoNaoEntra() {
        doReturn(new DefaultOAuth2User(List.of(() -> "SCOPE_email"),
                Map.of("email", "dono@test.com", "sub", PROVIDER_ID), "email"))
                .when(service).carregarUsuarioDoProvider(userRequest);

        assertThatThrownBy(() -> service.loadUser(userRequest)).isInstanceOf(OAuth2AuthenticationException.class);
        verifyNoInteractions(usuarioRepository);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  ", "A"})
    @DisplayName("Conta do Google sem nome ou com nome curto usa só o que vem antes do @")
    void semNomeUsaOComecoDoEmail(String nome) {
        assertThat(contaCriada(nome, null).getNome()).isEqualTo("usuario");
    }

    @Test
    @DisplayName("Nome maior que o limite é cortado, e foto com endereço longo é ignorada")
    void nomeEFotoLongos() {
        Usuario criada = contaCriada("N".repeat(150), "https://foto.test/" + "x".repeat(500));

        assertThat(criada.getNome()).isEqualTo("N".repeat(100));
        assertThat(criada.getImagemUrl()).isNull();
    }

    @Test
    @DisplayName("Foto longa não apaga nem troca a foto de quem já tem conta")
    void fotoLongaMantemAAtual() {
        Usuario conta = criarUsuario(TipoUsuario.USUARIO, UsuarioStatus.ATIVO, "JOGADOR");
        conta.setImagemUrl("https://foto.test/atual");
        when(usuarioRepository.findByProviderId(PROVIDER_ID)).thenReturn(Optional.of(conta));
        respostaDoGoogle(NOME, "https://foto.test/" + "x".repeat(500));

        service.loadUser(userRequest);

        assertThat(conta.getImagemUrl()).isEqualTo("https://foto.test/atual");
    }

    /** Conta gravada no primeiro login, já conferida pelas mesmas validações do banco. */
    private Usuario contaCriada(String nome, String foto) {
        when(usuarioRepository.findByProviderId(PROVIDER_ID)).thenReturn(Optional.empty());
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        when(usuarioRepository.save(any())).thenAnswer(chamada -> chamada.getArgument(0));
        respostaDoGoogle(nome, foto);

        service.loadUser(userRequest);

        ArgumentCaptor<Usuario> gravada = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(gravada.capture());
        try (var fabrica = Validation.buildDefaultValidatorFactory()) {
            assertThat(fabrica.getValidator().validate(gravada.getValue())).isEmpty();
        }
        return gravada.getValue();
    }

    private void respostaDoGoogle(String nome, String foto) {
        Map<String, Object> dados = new HashMap<>(Map.of("email", EMAIL, "sub", PROVIDER_ID, "email_verified", true));
        if (nome != null) {
            dados.put("name", nome);
        }
        if (foto != null) {
            dados.put("picture", foto);
        }
        doReturn(new DefaultOAuth2User(List.of(() -> "SCOPE_email"), dados, "email"))
                .when(service).carregarUsuarioDoProvider(userRequest);
    }
}
