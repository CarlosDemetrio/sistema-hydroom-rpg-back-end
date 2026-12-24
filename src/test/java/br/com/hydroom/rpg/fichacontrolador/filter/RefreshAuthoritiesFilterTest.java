package br.com.hydroom.rpg.fichacontrolador.filter;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("CT-07 - RefreshAuthoritiesFilter")
class RefreshAuthoritiesFilterTest {

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    private List<String> filtrar(TipoUsuario tipo, String role, String authorityAtual) throws Exception {
        UsuarioRepository repository = mock(UsuarioRepository.class);
        when(repository.findByEmail("a@test.com")).thenReturn(Optional.of(
                Usuario.builder().email("a@test.com").role(role).tipoUsuario(tipo).build()));
        var authorities = List.of(new SimpleGrantedAuthority(authorityAtual));
        var principal = new DefaultOAuth2User(authorities, Map.of("email", "a@test.com"), "email");
        SecurityContextHolder.getContext().setAuthentication(
                new OAuth2AuthenticationToken(principal, authorities, "google"));

        new RefreshAuthoritiesFilter(repository).doFilter(
                new MockHttpServletRequest(), new MockHttpServletResponse(), new MockFilterChain());

        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).toList();
    }

    @Test
    void adminMantemRoleAdmin() throws Exception {
        assertThat(filtrar(TipoUsuario.ADMIN, "MESTRE", "ROLE_ADMIN")).containsExactly("ROLE_ADMIN");
    }

    @Test
    void promovidoAAdminRecebeRoleAdmin() throws Exception {
        assertThat(filtrar(TipoUsuario.ADMIN, "MESTRE", "ROLE_MESTRE")).containsExactly("ROLE_ADMIN");
    }

    @Test
    void usuarioComumSegueORole() throws Exception {
        assertThat(filtrar(TipoUsuario.USUARIO, "JOGADOR", "ROLE_ADMIN")).containsExactly("ROLE_JOGADOR");
    }
}
