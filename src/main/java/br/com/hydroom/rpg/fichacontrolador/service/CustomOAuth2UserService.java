package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.AdminSeeds;
import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Serviço customizado para processar usuários OAuth2.
 * Cria ou atualiza o usuário no banco de dados no primeiro login.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UsuarioRepository usuarioRepository;
    private final AdminSeeds adminSeeds;

    @Autowired
    public void configureRestTemplate(@Qualifier("oAuth2RestTemplate") RestTemplate restTemplate) {
        setRestOperations(restTemplate);
    }

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauth2User = carregarUsuarioDoProvider(userRequest);

        String provider = userRequest.getClientRegistration().getRegistrationId().toUpperCase();
        String providerId = oauth2User.getAttribute("sub"); // Google uses "sub" for user ID
        String email = oauth2User.getAttribute("email");
        String nome = nomeOuComecoDoEmail(oauth2User.getAttribute("name"), email);
        String imagemUrl = fotoQueCabe(oauth2User.getAttribute("picture"));

        // Ausente vale como não confirmado
        boolean emailVerificado = Boolean.parseBoolean(String.valueOf(oauth2User.<Object>getAttribute("email_verified")));

        log.info("Processando login OAuth2 - Provider: {}", provider);

        // A sessão é ligada à conta pelo e-mail: sem confirmação ele não prova quem é,
        // e uma conta criada assim passaria a valer pela do dono verdadeiro quando ele entrasse
        if (!emailVerificado) {
            throw new OAuth2AuthenticationException(new OAuth2Error("email_nao_verificado"),
                    "O Google não confirmou este e-mail.");
        }

        // Busca usuário por providerId OU por email (para casos de seed data)
        Usuario usuario = usuarioRepository.findByProviderId(providerId)
                .or(() -> usuarioRepository.findByEmail(email))
                .orElseGet(() -> {
                    log.info("Criando novo usuário - Provider: {}", provider);
                    return criarNovoUsuario(provider, providerId, email, nome, imagemUrl);
                });

        // Verificar banimento antes de qualquer outra operação
        if (UsuarioStatus.BANIDO.equals(usuario.getStatus())) {
            log.warn("Login bloqueado — usuario banido ID: {}", usuario.getId());
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("user_banned"),
                    "Seu acesso foi suspenso. Entre em contato com o administrador.");
        }

        // Se usuário existia mas não tinha providerId (seed data), atualizar
        if (usuario.getProviderId() == null || !usuario.getProviderId().equals(providerId)) {
            usuario.setProviderId(providerId);
            usuario.setProvider(provider);
            usuarioRepository.save(usuario);
            log.info("ProviderId atualizado para usuário existente - ID: {}", usuario.getId());
        }

        // Administrador da configuração entra liberado já no primeiro login
        if (adminSeeds.contem(email)
                && (usuario.getTipoUsuario() != TipoUsuario.ADMIN || usuario.getStatus() != UsuarioStatus.ATIVO)) {
            usuario.tornarAdminAtivo();
            usuarioRepository.save(usuario);
            log.info("Administrador da configuração liberado - ID: {}", usuario.getId());
        }

        // Atualiza dados do usuário se mudaram
        if (atualizarDadosUsuario(usuario, email, imagemUrl)) {
            usuarioRepository.save(usuario);
            log.info("Dados do usuário atualizados - ID: {}", usuario.getId());
        }

        // Criar authorities baseadas na role global do usuário
        Set<GrantedAuthority> authorities = new HashSet<>(oauth2User.getAuthorities());

        // Resolver role global: ADMIN sobrepõe campo legado role
        String roleGlobal = usuario.resolverRoleGlobal();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + roleGlobal));

        log.info("Authorities configuradas para usuário ID {}: {}", usuario.getId(), roleGlobal);

        // Retornar novo OAuth2User com authorities customizadas
        return new DefaultOAuth2User(
                authorities,
                oauth2User.getAttributes(),
                "email" // Nome do atributo que será usado como principal
        );
    }

    /**
     * Delega ao super.loadUser() para buscar o usuário no provider OAuth2.
     * Extraído como método protegido para permitir spy em testes unitários.
     */
    protected OAuth2User carregarUsuarioDoProvider(OAuth2UserRequest userRequest) {
        return super.loadUser(userRequest);
    }

    /** Conta do Google sem nome, ou com nome curto demais, não pode impedir a pessoa de entrar. */
    private static String nomeOuComecoDoEmail(String nome, String email) {
        // Só o que vem antes do @: o nome aparece para os outros jogadores, o e-mail não
        String escolhido = Stream.of(nome == null ? "" : nome, String.valueOf(email).split("@")[0])
                .map(String::strip)
                .filter(n -> n.length() >= ValidationMessages.Limites.USUARIO_NOME_MIN)
                .findFirst().orElse("Jogador");
        return escolhido.length() <= ValidationMessages.Limites.USUARIO_NOME_MAX
                ? escolhido : escolhido.substring(0, ValidationMessages.Limites.USUARIO_NOME_MAX);
    }

    private static String fotoQueCabe(String imagemUrl) {
        return imagemUrl == null || imagemUrl.length() > ValidationMessages.Limites.USUARIO_IMAGEM_URL_MAX
                ? null : imagemUrl;
    }

    private Usuario criarNovoUsuario(String provider, String providerId, String email, String nome, String imagemUrl) {
        Usuario usuario = Usuario.builder()
                .provider(provider)
                .providerId(providerId)
                .email(email)
                .nome(nome)
                .imagemUrl(imagemUrl)
                .role("JOGADOR")
                .tipoUsuario(TipoUsuario.USUARIO)
                .status(UsuarioStatus.PENDENTE)
                .build();

        return usuarioRepository.save(usuario);
    }

    private boolean atualizarDadosUsuario(Usuario usuario, String email, String imagemUrl) {
        boolean atualizado = false;

        if (!usuario.getEmail().equals(email)) {
            usuario.setEmail(email);
            atualizado = true;
        }

        if (imagemUrl != null && !imagemUrl.equals(usuario.getImagemUrl())) {
            usuario.setImagemUrl(imagemUrl);
            atualizado = true;
        }

        return atualizado;
    }
}
