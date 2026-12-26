package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.model.ia.EscoposIa;
import br.com.hydroom.rpg.fichacontrolador.service.ia.AutorizacoesIa;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.server.authorization.OAuth2ClientRegistration;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationCodeRequestAuthenticationContext;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationCodeRequestAuthenticationException;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationCodeRequestAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationCodeRequestAuthenticationValidator;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientRegistrationAuthenticationContext;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientRegistrationAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.OAuth2TokenFormat;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** O que um cliente que se registra sozinho pode ser. Vale o que está aqui, e não o que ele pede. */
@Slf4j
final class RegrasDoClienteDeIa {

    private static final Set<String> NESTE_COMPUTADOR = Set.of("localhost", "127.0.0.1", "[::1]");
    private static final int NOME_MAX = 80;
    private static final int RETORNOS_MAX = 10;
    /** O Spring guarda todos numa coluna de 1000, separados por vírgula. */
    private static final int RETORNOS_TAMANHO_MAX = 1000;

    private RegrasDoClienteDeIa() {
    }

    // ===== REGISTRO =====

    static void conferirRegistro(OAuth2ClientRegistrationAuthenticationContext contexto) {
        OAuth2ClientRegistration pedido = contexto
                .<OAuth2ClientRegistrationAuthenticationToken>getAuthentication().getClientRegistration();
        String nome = pedido.getClientName();
        if (nome != null && (nome.length() > NOME_MAX || nome.codePoints().anyMatch(RegrasDoClienteDeIa::invisivel))) {
            throw recusa("invalid_client_metadata", "client_name: at most " + NOME_MAX + " visible characters");
        }
        List<String> retornos = pedido.getRedirectUris();
        if (retornos == null || retornos.isEmpty() || retornos.size() > RETORNOS_MAX
                || String.join(",", retornos).length() > RETORNOS_TAMANHO_MAX
                || !retornos.stream().allMatch(RegrasDoClienteDeIa::retornoPermitido)) {
            throw recusa(OAuth2ErrorCodes.INVALID_REDIRECT_URI, "redirect_uris: https, or http on localhost");
        }
    }

    /** Controle ou formato (espaço de largura zero, inversão de texto): serviria para imitar o nome de outro. */
    private static boolean invisivel(int caractere) {
        return Character.isISOControl(caractere) || Character.getType(caractere) == Character.FORMAT;
    }

    /** https em qualquer endereço; http só na máquina da própria pessoa. */
    static boolean retornoPermitido(String endereco) {
        if (endereco == null || endereco.contains("*") || endereco.contains(",") || endereco.contains("#")) {
            return false;
        }
        try {
            URI uri = new URI(endereco);
            return uri.getHost() != null && uri.getRawUserInfo() == null
                    && ("https".equals(uri.getScheme()) || "http".equals(uri.getScheme()) && local(uri));
        } catch (URISyntaxException e) {
            return false;
        }
    }

    static boolean local(URI uri) {
        return NESTE_COMPUTADOR.contains(uri.getHost());
    }

    static RegisteredClient registrar(OAuth2ClientRegistration pedido) {
        String nome = pedido.getClientName();
        return RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId(UUID.randomUUID().toString())
                .clientIdIssuedAt(Instant.now())
                .clientName(nome == null || nome.isBlank() ? "IA sem nome" : nome.strip())
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                .redirectUris(retornos -> retornos.addAll(pedido.getRedirectUris()))
                .scope(EscoposIa.LER).scope(EscoposIa.PROPOR).scope(EscoposIa.RENOVAR)
                .clientSettings(ClientSettings.builder().requireProofKey(true).requireAuthorizationConsent(true).build())
                .tokenSettings(TokenSettings.builder()
                        .authorizationCodeTimeToLive(Duration.ofMinutes(5))
                        .accessTokenTimeToLive(Duration.ofMinutes(15))
                        .accessTokenFormat(OAuth2TokenFormat.REFERENCE)
                        .refreshTokenTimeToLive(Duration.ofDays(AutorizacoesIa.DIAS_DA_RENOVACAO))
                        .reuseRefreshTokens(false)
                        .build())
                .build();
    }

    // ===== PEDIDO DE AUTORIZAÇÃO =====

    static void conferirPedido(OAuth2AuthorizationCodeRequestAuthenticationContext contexto, String recurso) {
        OAuth2AuthorizationCodeRequestAuthenticationToken pedido = contexto.getAuthentication();
        if (!mudouSoAPortaDeLocalhost(pedido.getRedirectUri(), contexto.getRegisteredClient().getRedirectUris())) {
            OAuth2AuthorizationCodeRequestAuthenticationValidator.DEFAULT_REDIRECT_URI_VALIDATOR.accept(contexto);
        }
        OAuth2AuthorizationCodeRequestAuthenticationValidator.DEFAULT_SCOPE_VALIDATOR.accept(contexto);
        if (!nosso(pedido.getAdditionalParameters().get("resource"), recurso)) {
            throw new OAuth2AuthorizationCodeRequestAuthenticationException(
                    new OAuth2Error("invalid_target", "OAuth 2.0 Parameter: resource", null), comRetorno(contexto));
        }
    }

    /** Quem não diz o recurso fala do único que existe aqui. */
    static boolean nosso(Object pedido, String recurso) {
        return pedido == null || recurso.equals(pedido);
    }

    /** O Spring já deixa a porta variar em 127.0.0.1 e [::1], mas não em localhost. */
    private static boolean mudouSoAPortaDeLocalhost(String pedido, Set<String> registrados) {
        if (pedido == null || !pedido.startsWith("http://localhost") || !retornoPermitido(pedido)) {
            return false;
        }
        return registrados.stream().filter(r -> r.startsWith("http://localhost"))
                .anyMatch(r -> semPorta(r).equals(semPorta(pedido)));
    }

    private static String semPorta(String endereco) {
        return endereco.replaceFirst("^http://localhost(:\\d{1,5})?(?=[/?]|$)", "http://localhost");
    }

    /** O retorno já foi conferido: o erro pode voltar para o cliente. */
    private static OAuth2AuthorizationCodeRequestAuthenticationToken comRetorno(
            OAuth2AuthorizationCodeRequestAuthenticationContext contexto) {
        OAuth2AuthorizationCodeRequestAuthenticationToken pedido = contexto.getAuthentication();
        String retorno = pedido.getRedirectUri() != null ? pedido.getRedirectUri()
                : contexto.getRegisteredClient().getRedirectUris().iterator().next();
        return new OAuth2AuthorizationCodeRequestAuthenticationToken(pedido.getAuthorizationUri(), pedido.getClientId(),
                (Authentication) pedido.getPrincipal(), retorno, pedido.getState(),
                pedido.getScopes(), pedido.getAdditionalParameters());
    }

    private static OAuth2AuthenticationException recusa(String codigo, String descricao) {
        log.warn("Registro de IA recusado: {}", codigo);
        return new OAuth2AuthenticationException(new OAuth2Error(codigo, descricao, null));
    }
}
