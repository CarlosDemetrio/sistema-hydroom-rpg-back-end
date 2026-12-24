package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Usuario - testes de modelo")
class UsuarioModelTest {

    @Test
    @DisplayName("Usuario novo deve ter status ATIVO e tipoUsuario null por padrao")
    void usuarioPadraoDeveTerStatusAtivoETipoNull() {
        Usuario u = Usuario.builder()
                .email("test@test.com").nome("Test")
                .provider("GOOGLE").providerId("123")
                .build();

        assertThat(u.getStatus()).isEqualTo(UsuarioStatus.ATIVO);
        assertThat(u.getTipoUsuario()).isNull();
    }
}
