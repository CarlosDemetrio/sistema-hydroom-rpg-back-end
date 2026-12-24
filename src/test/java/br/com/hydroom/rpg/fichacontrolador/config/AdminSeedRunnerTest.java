package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("AdminSeedRunner - Testes Unitarios")
class AdminSeedRunnerTest {

    @Mock
    UsuarioRepository usuarioRepository;

    AdminSeedRunner runner;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("Email existente com role JOGADOR deve ser promovido para ADMIN")
    void emailExistente_promoveParaAdmin() throws Exception {
        // Arrange
        runner = new AdminSeedRunner(usuarioRepository, new AdminSeeds("admin@test.com"));
        Usuario usuario = Usuario.builder()
            .email("admin@test.com")
            .role("JOGADOR")
            .provider("google")
            .providerId("google-123")
            .nome("Admin Teste")
            .build();
        when(usuarioRepository.findAllByEmailIgnoreCase("admin@test.com")).thenReturn(List.of(usuario));

        // Act
        runner.run(new DefaultApplicationArguments());

        // Assert
        assertThat(usuario.getTipoUsuario()).isEqualTo(TipoUsuario.ADMIN);
        assertThat(usuario.getRole()).isEqualTo("MESTRE");
        verify(usuarioRepository).save(usuario);
    }

    @Test
    @DisplayName("Email nao encontrado no banco nao deve lancar excecao")
    void emailInexistente_semErro() throws Exception {
        // Arrange
        runner = new AdminSeedRunner(usuarioRepository, new AdminSeeds("naoexiste@test.com"));
        when(usuarioRepository.findAllByEmailIgnoreCase(any())).thenReturn(List.of());

        // Act + Assert
        assertThatCode(() -> runner.run(new DefaultApplicationArguments()))
            .doesNotThrowAnyException();
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("seed-emails vazio nao deve consultar o repositorio")
    void seedEmailsVazio_semAlteracao() throws Exception {
        // Arrange
        runner = new AdminSeedRunner(usuarioRepository, new AdminSeeds(""));

        // Act
        runner.run(new DefaultApplicationArguments());

        // Assert
        verify(usuarioRepository, never()).findAllByEmailIgnoreCase(any());
    }

    @Test
    @DisplayName("Usuario ja ADMIN nao deve ser salvo novamente")
    void usuarioJaAdmin_naoAltera() throws Exception {
        // Arrange
        runner = new AdminSeedRunner(usuarioRepository, new AdminSeeds("admin@test.com"));
        Usuario usuario = Usuario.builder()
            .email("admin@test.com")
            .tipoUsuario(TipoUsuario.ADMIN)
            .role("MESTRE")
            .provider("google")
            .providerId("google-123")
            .nome("Admin Existente")
            .build();
        when(usuarioRepository.findAllByEmailIgnoreCase("admin@test.com")).thenReturn(List.of(usuario));

        // Act
        runner.run(new DefaultApplicationArguments());

        // Assert
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Seed pendente passa para ATIVO; e-mail nao verificado nao e promovido")
    void seedAtivaPendenteMasNaoNaoVerificado() throws Exception {
        runner = new AdminSeedRunner(usuarioRepository, new AdminSeeds("a@test.com, b@test.com"));
        Usuario pendente = Usuario.builder().email("a@test.com").status(UsuarioStatus.PENDENTE).build();
        Usuario naoVerificado = Usuario.builder().email("b@test.com").status(UsuarioStatus.PENDENTE)
            .emailVerificado(false).build();
        when(usuarioRepository.findAllByEmailIgnoreCase("a@test.com")).thenReturn(List.of(pendente));
        when(usuarioRepository.findAllByEmailIgnoreCase("b@test.com")).thenReturn(List.of(naoVerificado));

        runner.run(new DefaultApplicationArguments());

        assertThat(pendente.getStatus()).isEqualTo(UsuarioStatus.ATIVO);
        assertThat(pendente.getTipoUsuario()).isEqualTo(TipoUsuario.ADMIN);
        assertThat(naoVerificado.getStatus()).isEqualTo(UsuarioStatus.PENDENTE);
        verify(usuarioRepository, never()).save(naoVerificado);
    }

    @Test
    @DisplayName("Multiplos emails separados por virgula devem ser processados individualmente")
    void multiplosEmails_processadosIndividualmente() throws Exception {
        // Arrange
        runner = new AdminSeedRunner(usuarioRepository, new AdminSeeds("admin1@test.com, admin2@test.com"));
        Usuario usuario1 = Usuario.builder()
            .email("admin1@test.com")
            .role("JOGADOR")
            .provider("google")
            .providerId("google-1")
            .nome("Admin Um")
            .build();
        when(usuarioRepository.findAllByEmailIgnoreCase("admin1@test.com")).thenReturn(List.of(usuario1));
        when(usuarioRepository.findAllByEmailIgnoreCase("admin2@test.com")).thenReturn(List.of());

        // Act
        runner.run(new DefaultApplicationArguments());

        // Assert
        assertThat(usuario1.getTipoUsuario()).isEqualTo(TipoUsuario.ADMIN);
        verify(usuarioRepository).save(usuario1);
        verify(usuarioRepository, times(2)).findAllByEmailIgnoreCase(any());
    }

    @Test
    @DisplayName("Usuario com role MESTRE promovido para ADMIN nao deve alterar o role")
    void usuarioMestre_promoveParaAdminSemAlterarRole() throws Exception {
        // Arrange
        runner = new AdminSeedRunner(usuarioRepository, new AdminSeeds("mestre@test.com"));
        Usuario usuario = Usuario.builder()
            .email("mestre@test.com")
            .role("MESTRE")
            .provider("google")
            .providerId("google-123")
            .nome("Mestre Teste")
            .build();
        when(usuarioRepository.findAllByEmailIgnoreCase("mestre@test.com")).thenReturn(List.of(usuario));

        // Act
        runner.run(new DefaultApplicationArguments());

        // Assert
        assertThat(usuario.getTipoUsuario()).isEqualTo(TipoUsuario.ADMIN);
        assertThat(usuario.getRole()).isEqualTo("MESTRE");
        verify(usuarioRepository).save(usuario);
    }
}
