package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.ia.EscoposIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationConsentAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/** A tela em que o Mestre vê quem está pedindo e escolhe o jogo e o nível. */
@Service
@RequiredArgsConstructor
public class ConsentimentoIaService {

    private static final OAuth2TokenType STATE = new OAuth2TokenType(OAuth2ParameterNames.STATE);

    private final RegisteredClientRepository clientes;
    private final AutorizacoesIa autorizacoes;
    private final ConexaoIaService conexoes;

    /** O pedido, com o endereço de retorno que será usado de verdade. */
    public record Pedido(String nome, String retorno, Set<String> escopos, List<Jogo> jogos) {
    }

    public Pedido consultar(String clienteId, String state) {
        OAuth2Authorization autorizacao = pedidoDaPessoa(state);
        RegisteredClient cliente = clientes.findById(autorizacao.getRegisteredClientId());
        if (cliente == null || !cliente.getClientId().equals(clienteId)) {
            throw naoEncontrado();
        }
        OAuth2AuthorizationRequest pedido = autorizacao.getAttribute(OAuth2AuthorizationRequest.class.getName());
        String retorno = pedido.getRedirectUri() != null ? pedido.getRedirectUri() : cliente.getRedirectUris().iterator().next();
        return new Pedido(cliente.getClientName(), retorno, pedido.getScopes(), conexoes.jogosParaConectar());
    }

    public void escolher(String state, Long jogoId, NivelConexaoIa nivel) {
        OAuth2Authorization autorizacao = pedidoDaPessoa(state);
        OAuth2AuthorizationRequest pedido = autorizacao.getAttribute(OAuth2AuthorizationRequest.class.getName());
        if (nivel == NivelConexaoIa.PROPOR && !pedido.getScopes().contains(EscoposIa.PROPOR)) {
            throw new ValidationException("Esta IA pediu só para ler.");
        }
        conexoes.conferirQuePodeConectar(jogoId);
        new EscolhaDoMestre(autorizacao.getId(), jogoId, nivel).guardar();
    }

    /** Na hora de emitir o código: há escolha nesta sessão, para este pedido, e ela ainda pode virar conexão. */
    public boolean podeConcluir(OAuth2Authorization autorizacao, OAuth2AuthorizationConsentAuthenticationToken aceite) {
        if (aceite.getScopes().stream().noneMatch(EscoposIa.DO_JOGO::contains)) {
            return false;
        }
        return EscolhaDoMestre.para(autorizacao.getId()).map(escolha -> {
            try {
                conexoes.conferirQuePodeConectar(escolha.jogoId());
                return true;
            } catch (ForbiddenException | ConflictException | ResourceNotFoundException recusa) {
                // Segundo clique na última vaga: recusar aqui faria o Spring apagar o pedido, com o código já emitido
                return conexoes.jaCriada(autorizacao.getId());
            }
        }).orElse(false);
    }

    /** Pedido alheio responde como se não existisse. */
    private OAuth2Authorization pedidoDaPessoa(String state) {
        OAuth2Authorization autorizacao = autorizacoes.findByToken(state, STATE);
        String pessoa = SecurityContextHolder.getContext().getAuthentication().getName();
        if (autorizacao == null || !autorizacao.getPrincipalName().equals(pessoa)) {
            throw naoEncontrado();
        }
        return autorizacao;
    }

    private static ResourceNotFoundException naoEncontrado() {
        return new ResourceNotFoundException("Pedido de autorização não encontrado. Comece de novo na sua IA.");
    }
}
