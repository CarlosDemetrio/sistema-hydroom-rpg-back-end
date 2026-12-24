package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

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
        runner = new AdminSeedRunner(usuarioRepository);
    }

    @Test
    @DisplayName("Email existente com role JOGADOR deve ser promovido para ADMIN")
    void emailExistente_promoveParaAdmin() throws Exception {
        // Arrange
        ReflectionTestUtils.setField(runner, "seedEmails", "admin@test.com");
        Usuario usuario = Usuario.builder()
            .email("admin@test.com")
            .role("JOGADOR")
            .provider("google")
            .providerId("google-123")
            .nome("Admin Teste")
            .build();
        when(usuarioRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(usuario));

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
        ReflectionTestUtils.setField(runner, "seedEmails", "naoexiste@test.com");
        when(usuarioRepository.findByEmail(any())).thenReturn(Optional.empty());

        // Act + Assert
        assertThatCode(() -> runner.run(new DefaultApplicationArguments()))
            .doesNotThrowAnyException();
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("seed-emails vazio nao deve consultar o repositorio")
    void seedEmailsVazio_semAlteracao() throws Exception {
        // Arrange
        ReflectionTestUtils.setField(runner, "seedEmails", "");

        // Act
        runner.run(new DefaultApplicationArguments());

        // Assert
        verify(usuarioRepository, never()).findByEmail(any());
    }

    @Test
    @DisplayName("Usuario ja ADMIN nao deve ser salvo novamente")
    void usuarioJaAdmin_naoAltera() throws Exception {
        // Arrange
        ReflectionTestUtils.setField(runner, "seedEmails", "admin@test.com");
        Usuario usuario = Usuario.builder()
            .email("admin@test.com")
            .tipoUsuario(TipoUsuario.ADMIN)
            .role("MESTRE")
            .provider("google")
            .providerId("google-123")
            .nome("Admin Existente")
            .build();
        when(usuarioRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(usuario));

        // Act
        runner.run(new DefaultApplicationArguments());

        // Assert
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Multiplos emails separados por virgula devem ser processados individualmente")
    void multiplosEmails_processadosIndividualmente() throws Exception {
        // Arrange
        ReflectionTestUtils.setField(runner, "seedEmails", "admin1@test.com, admin2@test.com");
        Usuario usuario1 = Usuario.builder()
            .email("admin1@test.com")
            .role("JOGADOR")
            .provider("google")
            .providerId("google-1")
            .nome("Admin Um")
            .build();
        when(usuarioRepository.findByEmail("admin1@test.com")).thenReturn(Optional.of(usuario1));
        when(usuarioRepository.findByEmail("admin2@test.com")).thenReturn(Optional.empty());

        // Act
        runner.run(new DefaultApplicationArguments());

        // Assert
        assertThat(usuario1.getTipoUsuario()).isEqualTo(TipoUsuario.ADMIN);
        verify(usuarioRepository).save(usuario1);
        verify(usuarioRepository, times(2)).findByEmail(any());
    }

    @Test
    @DisplayName("Usuario com role MESTRE promovido para ADMIN nao deve alterar o role")
    void usuarioMestre_promoveParaAdminSemAlterarRole() throws Exception {
        // Arrange
        ReflectionTestUtils.setField(runner, "seedEmails", "mestre@test.com");
        Usuario usuario = Usuario.builder()
            .email("mestre@test.com")
            .role("MESTRE")
            .provider("google")
            .providerId("google-123")
            .nome("Mestre Teste")
            .build();
        when(usuarioRepository.findByEmail("mestre@test.com")).thenReturn(Optional.of(usuario));

        // Act
        runner.run(new DefaultApplicationArguments());

        // Assert
        assertThat(usuario.getTipoUsuario()).isEqualTo(TipoUsuario.ADMIN);
        assertThat(usuario.getRole()).isEqualTo("MESTRE");
        verify(usuarioRepository).save(usuario);
    }
}
