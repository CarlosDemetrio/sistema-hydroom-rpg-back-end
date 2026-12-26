package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.service.ia.AutorizacoesIa;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;

import java.util.HashMap;
import java.util.Map;

/**
 * Identifica pelo client_id o cliente público que renova ou se desconecta. O Spring só o reconhece na troca do
 * código, pelo PKCE; aqui quem prova alguma coisa é o próprio token apresentado. Exceção autorizada no BE-72:
 * todo o resto do fluxo é do Spring.
 */
@RequiredArgsConstructor
class ClientePublicoQueRenova implements AuthenticationProvider {

    private static final String AQUI = ClientePublicoQueRenova.class.getName();

    private final RegisteredClientRepository clientes;
    private final AutorizacoesIa autorizacoes;

    Authentication converter(HttpServletRequest pedido) {
        String renovacao = AuthorizationGrantType.REFRESH_TOKEN.getValue()
                .equals(pedido.getParameter(OAuth2ParameterNames.GRANT_TYPE))
                && pedido.getServletPath().equals(ServidorDeAutorizacao.TOKEN)
                ? pedido.getParameter(OAuth2ParameterNames.REFRESH_TOKEN) : null;
        String[] cliente = pedido.getParameterValues(OAuth2ParameterNames.CLIENT_ID);
        if (cliente == null || cliente.length != 1
                || renovacao == null && !pedido.getServletPath().equals(ServidorDeAutorizacao.REVOGAR)) {
            return null;
        }
        Map<String, Object> extras = new HashMap<>();
        extras.put(AQUI, renovacao == null ? "" : renovacao);
        return new OAuth2ClientAuthenticationToken(cliente[0], ClientAuthenticationMethod.NONE, null, extras);
    }

    @Override
    public Authentication authenticate(Authentication pedido) {
        var apresentado = (OAuth2ClientAuthenticationToken) pedido;
        if (!(apresentado.getAdditionalParameters().get(AQUI) instanceof String renovacao)) {
            return null;
        }
        RegisteredClient cliente = clientes.findByClientId(apresentado.getPrincipal().toString());
        if (cliente == null || !cliente.getClientAuthenticationMethods().contains(ClientAuthenticationMethod.NONE)) {
            throw new OAuth2AuthenticationException(OAuth2ErrorCodes.INVALID_CLIENT);
        }
        if (!renovacao.isEmpty()) {
            autorizacoes.conferirReuso(renovacao, cliente.getId());
        }
        return new OAuth2ClientAuthenticationToken(cliente, ClientAuthenticationMethod.NONE, null);
    }

    @Override
    public boolean supports(Class<?> tipo) {
        return OAuth2ClientAuthenticationToken.class.isAssignableFrom(tipo);
    }
}
