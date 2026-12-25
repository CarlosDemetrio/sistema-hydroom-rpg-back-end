package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.ia.ConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import lombok.Getter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.List;
import java.util.Map;

/**
 * A pessoa dona da conexão, no formato que os serviços já entendem, mas sempre como Mestre: a conexão de
 * um administrador não herda o poder dele.
 *
 * <p>Tipo próprio de propósito. O {@code RefreshAuthoritiesFilter} troca o papel de todo
 * {@code OAuth2AuthenticationToken} pelo da conta, e devolveria ROLE_ADMIN.</p>
 */
@Getter
public class AutenticacaoDaConexao extends AbstractAuthenticationToken {

    private static final List<GrantedAuthority> SO_MESTRE = List.of(new SimpleGrantedAuthority("ROLE_MESTRE"));

    private final OAuth2User principal;
    private final Long conexaoId;
    private final Long jogoId;
    private final String nome;
    private final NivelConexaoIa nivel;

    /** Só para conexão que o {@link ConexaoIaService} acabou de validar. */
    public AutenticacaoDaConexao(ConexaoIa conexao) {
        super(SO_MESTRE);
        Usuario usuario = conexao.getUsuario();
        this.principal = new DefaultOAuth2User(SO_MESTRE,
                Map.of("sub", usuario.getProviderId(), "email", usuario.getEmail()), "email");
        this.conexaoId = conexao.getId();
        this.jogoId = conexao.getJogo().getId();
        this.nome = conexao.getNome();
        this.nivel = conexao.getNivel();
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return null;
    }
}
