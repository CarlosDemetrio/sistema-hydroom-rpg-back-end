package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.filter.PortaDaAutorizacaoFilter;
import br.com.hydroom.rpg.fichacontrolador.model.ia.EscoposIa;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.ia.AutorizacoesIa;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConexaoIaService;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConsentimentoIaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.init.DataSourceScriptDatabaseInitializer;
import org.springframework.boot.sql.init.DatabaseInitializationMode;
import org.springframework.boot.sql.init.DatabaseInitializationSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.keygen.Base64StringKeyGenerator;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.core.OAuth2Token;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsent;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationServerMetadata;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationCodeRequestAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationConsentAuthenticationProvider;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationGrantAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientRegistrationAuthenticationProvider;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.token.DelegatingOAuth2TokenGenerator;
import org.springframework.security.oauth2.server.authorization.token.OAuth2AccessTokenGenerator;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenGenerator;
import org.springframework.security.oauth2.server.authorization.web.authentication.OAuth2AuthorizationCodeRequestAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationConverter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.io.IOException;
import java.time.Instant;
import java.util.Base64;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Entrada das IAs com o login do site. O fluxo é todo do servidor de autorização do Spring Security; aqui ficam
 * as regras e os encaixes. Atende só os próprios endereços: o login do Google continua no {@link SecurityConfig}.
 */
@Configuration
public class ServidorDeAutorizacao {

    public static final String AUTORIZAR = "/oauth2/authorize";
    public static final String TOKEN = "/oauth2/token";
    public static final String REVOGAR = "/oauth2/revoke";
    public static final String REGISTRAR = "/oauth2/register";
    private static final String METADADOS = "/.well-known/oauth-authorization-server";

    private final String site;
    private final String recurso;

    public ServidorDeAutorizacao(@Value("${app.frontend.url}") String site) {
        this.site = site.replaceAll("/+$", "");
        this.recurso = this.site + "/mcp";
    }

    @Bean
    @Order(0)
    public SecurityFilterChain autorizacaoFilterChain(HttpSecurity http, RegisteredClientRepository clientes,
            AutorizacoesIa autorizacoes, ConsentimentoIaService consentimento, ConexaoIaService conexoes,
            UsuarioRepository usuarios, RateLimitConfig limites) {
        ClientePublicoQueRenova clientePublico = new ClientePublicoQueRenova(clientes, autorizacoes);
        return http
                .securityMatcher(AUTORIZAR, TOKEN, REVOGAR, REGISTRAR, METADADOS)
                // O registro do Spring exige um leitor de JWT, que aqui não existe: ninguém entra por ele
                .oauth2ResourceServer(recurso -> recurso.jwt(jwt -> jwt.decoder(token -> {
                    throw new BadJwtException("Não aceito");
                })))
                .oauth2AuthorizationServer(servidor -> servidor
                        .registeredClientRepository(clientes)
                        .authorizationService(autorizacoes)
                        .authorizationConsentService(new SemprePergunta())
                        .authorizationServerSettings(AuthorizationServerSettings.builder().issuer(site).build())
                        .tokenGenerator(geradores())
                        .clientAuthentication(cliente -> cliente
                                .authenticationConverter(clientePublico::converter)
                                .authenticationProvider(clientePublico))
                        .clientRegistrationEndpoint(registro -> registro
                                .openRegistrationAllowed(true)
                                .authenticationProviders(ServidorDeAutorizacao::ajustarRegistro))
                        .authorizationEndpoint(pedido -> pedido
                                .consentPage(site + "/ia/autorizar")
                                .authorizationRequestConverters(ServidorDeAutorizacao::completarEscopos)
                                .authorizationCodeRequestAuthenticationValidator(
                                        contexto -> RegrasDoClienteDeIa.conferirPedido(contexto, recurso))
                                .authenticationProviders(todos -> ajustarConsentimento(todos, consentimento)))
                        .authorizationServerMetadataEndpoint(metadados -> metadados
                                .authorizationServerMetadataCustomizer(ServidorDeAutorizacao::apresentar)))
                // Logo depois da sessão: a conferência do pedido, do Spring, já vem em seguida
                .addFilterAfter(new PortaDaAutorizacaoFilter(site, conexoes, usuarios, limites),
                        SecurityContextHolderFilter.class)
                .authorizeHttpRequests(pedido -> pedido
                        .requestMatchers(REGISTRAR, METADADOS).permitAll()
                        .anyRequest().authenticated())
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                .exceptionHandling(erro -> erro.authenticationEntryPoint(ServidorDeAutorizacao::entrarPeloGoogle))
                .build();
    }

    // ===== GUARDA =====

    @Bean
    public DataSourceScriptDatabaseInitializer tabelasDaAutorizacao(DataSource banco) {
        DatabaseInitializationSettings roteiro = new DatabaseInitializationSettings();
        roteiro.setSchemaLocations(List.of("classpath:schema-oauth-ia.sql"));
        roteiro.setMode(DatabaseInitializationMode.ALWAYS);
        return new DataSourceScriptDatabaseInitializer(banco, roteiro);
    }

    @Bean
    public RegisteredClientRepository clientesDeIa(JdbcTemplate jdbc) {
        return new JdbcRegisteredClientRepository(jdbc);
    }

    @Bean
    public AutorizacoesIa autorizacoesIa(JdbcTemplate jdbc, RegisteredClientRepository clientes,
                                         ConexaoIaService conexoes, PlatformTransactionManager transacoes) {
        return new AutorizacoesIa(jdbc, clientes, conexoes, new TransactionTemplate(transacoes), recurso);
    }

    /** Autorizar uma vez não autoriza a próxima: o jogo e o nível são escolhidos a cada pedido. */
    private static final class SemprePergunta implements OAuth2AuthorizationConsentService {
        @Override
        public void save(OAuth2AuthorizationConsent consentimento) {
            // Nada a guardar
        }

        @Override
        public void remove(OAuth2AuthorizationConsent consentimento) {
            // Nada guardado
        }

        @Override
        public OAuth2AuthorizationConsent findById(String cliente, String pessoa) {
            return null;
        }
    }

    // ===== TOKENS =====

    private OAuth2TokenGenerator<? extends OAuth2Token> geradores() {
        OAuth2AccessTokenGenerator acesso = new OAuth2AccessTokenGenerator();
        acesso.setAccessTokenCustomizer(contexto -> {
            if (contexto.getAuthorizationGrant() instanceof OAuth2AuthorizationGrantAuthenticationToken pedido
                    && !RegrasDoClienteDeIa.nosso(pedido.getAdditionalParameters().get("resource"), recurso)) {
                throw new OAuth2AuthenticationException(new OAuth2Error("invalid_target"));
            }
            // singletonList: o leitor do Spring recusa as listas de List.of
            contexto.getClaims().audience(Collections.singletonList(recurso));
        });
        // O gerador do Spring não dá renovação a cliente público. Exceção autorizada no BE-72: trocada a cada uso,
        // e reapresentar uma antiga encerra a conexão (AutorizacoesIa)
        Base64StringKeyGenerator sorteio = new Base64StringKeyGenerator(Base64.getUrlEncoder().withoutPadding(), 96);
        OAuth2TokenGenerator<OAuth2RefreshToken> renovacao = contexto -> {
            if (!OAuth2TokenType.REFRESH_TOKEN.equals(contexto.getTokenType())) {
                return null;
            }
            Instant agora = Instant.now();
            return new OAuth2RefreshToken(sorteio.generateKey(), agora,
                    agora.plus(contexto.getRegisteredClient().getTokenSettings().getRefreshTokenTimeToLive()));
        };
        return new DelegatingOAuth2TokenGenerator(acesso, renovacao);
    }

    // ===== ENCAIXES =====

    private static void ajustarRegistro(List<AuthenticationProvider> provedores) {
        for (AuthenticationProvider provedor : provedores) {
            if (provedor instanceof OAuth2ClientRegistrationAuthenticationProvider registro) {
                registro.setAuthenticationValidator(RegrasDoClienteDeIa::conferirRegistro);
                registro.setRegisteredClientConverter(RegrasDoClienteDeIa::registrar);
            }
        }
    }

    private static void ajustarConsentimento(List<AuthenticationProvider> provedores, ConsentimentoIaService consentimento) {
        for (AuthenticationProvider provedor : provedores) {
            if (provedor instanceof OAuth2AuthorizationConsentAuthenticationProvider aceite) {
                aceite.setAuthorizationConsentCustomizer(contexto -> {
                    if (!consentimento.podeConcluir(contexto.getAuthorization(), contexto.getAuthentication())) {
                        // Sem nada consentido, o Spring apaga o pedido e responde access_denied
                        contexto.getAuthorizationConsent().authorities(Set::clear);
                    }
                });
            }
        }
    }

    /** Sem escopo, o consentimento não teria o que aceitar. Vale o máximo, e o Mestre escolhe o nível na tela. */
    private static void completarEscopos(List<AuthenticationConverter> conversores) {
        conversores.replaceAll(conversor -> !(conversor instanceof OAuth2AuthorizationCodeRequestAuthenticationConverter)
                ? conversor : pedido -> comEscopos(conversor.convert(pedido)));
    }

    private static Authentication comEscopos(Authentication convertido) {
        if (!(convertido instanceof OAuth2AuthorizationCodeRequestAuthenticationToken pedido)
                || !Set.of(EscoposIa.RENOVAR).containsAll(pedido.getScopes())) {
            return convertido;
        }
        Set<String> escopos = new HashSet<>(pedido.getScopes());
        escopos.addAll(EscoposIa.DO_JOGO);
        return new OAuth2AuthorizationCodeRequestAuthenticationToken(pedido.getAuthorizationUri(), pedido.getClientId(),
                (Authentication) pedido.getPrincipal(), pedido.getRedirectUri(), pedido.getState(), escopos,
                pedido.getAdditionalParameters());
    }

    /** O Spring anuncia tudo o que sabe fazer; aqui fica só o que um cliente registrado sozinho pode usar. */
    private static void apresentar(OAuth2AuthorizationServerMetadata.Builder metadados) {
        metadados.claims(todos -> todos.keySet().removeAll(Set.of("jwks_uri", "introspection_endpoint",
                        "introspection_endpoint_auth_methods_supported", "tls_client_certificate_bound_access_tokens",
                        "dpop_signing_alg_values_supported")))
                .tokenEndpointAuthenticationMethods(ServidorDeAutorizacao::soSemSegredo)
                .tokenRevocationEndpointAuthenticationMethods(ServidorDeAutorizacao::soSemSegredo)
                .grantTypes(tipos -> tipos.retainAll(Set.of("authorization_code", "refresh_token")))
                .scopes(escopos -> escopos.addAll(List.of(EscoposIa.LER, EscoposIa.PROPOR, EscoposIa.RENOVAR)));
    }

    private static void soSemSegredo(List<String> metodos) {
        metodos.clear();
        metodos.add(ClientAuthenticationMethod.NONE.getValue());
    }

    /**
     * Guarda este mesmo pedido para depois do login, no atributo que o login do site já lê. O caminho é fixo e só a
     * consulta vem de fora: nunca aponta para outro site.
     */
    private static void entrarPeloGoogle(HttpServletRequest pedido, HttpServletResponse resposta,
                                         AuthenticationException motivo) throws IOException {
        if (!HttpMethod.GET.matches(pedido.getMethod()) || !AUTORIZAR.equals(pedido.getServletPath())) {
            new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED).commence(pedido, resposta, motivo);
            return;
        }
        pedido.getSession().setAttribute("REDIRECT_URL",
                pedido.getContextPath() + AUTORIZAR + "?" + pedido.getQueryString());
        resposta.sendRedirect(pedido.getContextPath() + "/oauth2/authorization/google");
    }
}
