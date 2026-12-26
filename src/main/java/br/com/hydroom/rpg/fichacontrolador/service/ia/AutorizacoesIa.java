package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.ia.ConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.EscoposIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationCode;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationCodeRequestAuthenticationException;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.transaction.support.TransactionOperations;

import java.security.Principal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * O serviço do Spring que guarda códigos e tokens, ligado às conexões de IA: o código só sai junto com a
 * {@link ConexaoIa}, e nada vale depois que ela deixa de valer.
 *
 * <p>No banco fica só o SHA-256 do state, do código, do acesso e da renovação, porque as cópias do banco levam a
 * tabela junto. Sem sal: são valores sorteados longos, que ninguém adivinha a partir do resumo.
 */
public class AutorizacoesIa extends JdbcOAuth2AuthorizationService {

    public static final int DIAS_DA_RENOVACAO = 30;
    static final Duration TOLERANCIA = Duration.ofSeconds(30);

    /** Texto, e não número: o conversor do Spring grava um Long e depois se recusa a lê-lo. */
    private static final String CONEXAO = "conexao_id";
    /** O sinal ":" não sai do gerador: assim se sabe o que já é resumo. */
    private static final String RESUMIDO = "sha256:";
    private static final List<SimpleGrantedAuthority> SO_MESTRE = List.of(new SimpleGrantedAuthority("ROLE_MESTRE"));

    private final RegisteredClientRepository clientes;
    private final ConexaoIaService conexoes;
    private final TransactionOperations transacao;
    private final String recurso;

    /** @param recurso o endereço do /mcp, para o qual os tokens são emitidos */
    public AutorizacoesIa(JdbcOperations jdbc, RegisteredClientRepository clientes, ConexaoIaService conexoes,
                          TransactionOperations transacao, String recurso) {
        super(jdbc, clientes);
        this.clientes = clientes;
        this.conexoes = conexoes;
        this.transacao = transacao;
        this.recurso = recurso;
    }

    @Override
    public void save(OAuth2Authorization autorizacao) {
        transacao.executeWithoutResult(situacao -> gravar(autorizacao));
    }

    private void gravar(OAuth2Authorization nova) {
        if (nova.getAttribute(CONEXAO) == null) {
            super.save(semValores(semDadosPessoais(
                    nova.getToken(OAuth2AuthorizationCode.class) == null ? nova : conectar(nova))));
        } else if (perdeuOsTokens(nova)) {
            conexoes.encerrarDaAutorizacao(nova.getId(), "a IA se desconectou ou repetiu um código ou uma renovação");
        } else {
            registrarTroca(nova);
            super.save(semValores(nova));
        }
    }

    /** O código está saindo: a conexão nasce no mesmo pedido, com o que o Mestre escolheu na sessão dele. */
    private OAuth2Authorization conectar(OAuth2Authorization nova) {
        try {
            EscolhaDoMestre escolha = EscolhaDoMestre.para(nova.getId())
                    .orElseThrow(() -> new ForbiddenException("Escolha o jogo antes de autorizar."));
            EscolhaDoMestre.esquecer();
            RegisteredClient cliente = clientes.findById(nova.getRegisteredClientId());
            NivelConexaoIa nivel = nova.getAuthorizedScopes().contains(EscoposIa.PROPOR)
                    ? escolha.nivel() : NivelConexaoIa.LEITURA;
            ConexaoIa conexao = conexoes.criarPeloLogin(escolha.jogoId(), cliente.getClientName(), nivel,
                    cliente.getClientId(), nova.getId(), DIAS_DA_RENOVACAO);
            // Dois aceites juntos: vale o último código, a menos que a IA já tenha trocado o primeiro. Estender
            // trava a conexão, e a troca do código passa pela mesma trava: uma espera a outra
            conexoes.estender(conexao.getId(), DIAS_DA_RENOVACAO);
            OAuth2Authorization antes = findById(nova.getId());
            if (antes != null && antes.getAccessToken() != null) {
                throw new ConflictException("Este pedido de autorização já foi usado.");
            }
            return OAuth2Authorization.from(nova).attribute(CONEXAO, conexao.getId().toString()).build();
        } catch (ForbiddenException | ConflictException | ResourceNotFoundException recusa) {
            // O consentimento já conferiu; aqui só chega quem perdeu o acesso no mesmo instante
            throw new OAuth2AuthorizationCodeRequestAuthenticationException(
                    new OAuth2Error(OAuth2ErrorCodes.ACCESS_DENIED), null);
        }
    }

    /** Do Google basta o e-mail, que diz quem é; nome e foto não precisam de mais uma cópia. */
    private static OAuth2Authorization semDadosPessoais(OAuth2Authorization autorizacao) {
        String email = autorizacao.getPrincipalName();
        return OAuth2Authorization.from(autorizacao).attribute(Principal.class.getName(), new OAuth2AuthenticationToken(
                new DefaultOAuth2User(SO_MESTRE, Map.of("email", email), "email"), SO_MESTRE, "google")).build();
    }

    private static boolean perdeuOsTokens(OAuth2Authorization autorizacao) {
        var token = autorizacao.getRefreshToken() != null ? autorizacao.getRefreshToken() : autorizacao.getAccessToken();
        return token != null && token.isInvalidated();
    }

    // ===== BUSCA =====

    /** Nada de uma conexão que deixou de valer é encontrado: nem código, nem acesso, nem renovação. */
    @Override
    public OAuth2Authorization findByToken(String token, OAuth2TokenType tipo) {
        OAuth2Authorization achada = procurar(token, tipo);
        return achada == null || achada.getAttribute(CONEXAO) == null || conexoes.vale(conexaoId(achada)) ? achada : null;
    }

    /** A conexão de um token de acesso vigente e emitido para o /mcp deste site. */
    public Optional<ConexaoIa> autenticar(String token) {
        return Optional.ofNullable(procurar(token, OAuth2TokenType.ACCESS_TOKEN))
                .filter(a -> a.getAttribute(CONEXAO) != null && a.getAccessToken().isActive())
                .filter(a -> a.getAccessToken().getClaims() != null
                        && a.getAccessToken().getClaims().get("aud") instanceof Collection<?> destino
                        && destino.contains(recurso))
                .flatMap(a -> conexoes.validar(conexaoId(a)));
    }

    /** Pelo resumo, e devolve o valor apresentado no lugar dele: o Spring compara e reaproveita esse valor. */
    private OAuth2Authorization procurar(String valor, OAuth2TokenType tipo) {
        OAuth2Authorization achada = super.findByToken(guardado(valor), tipo);
        return achada == null ? null : trocarValores(achada, atual -> atual.equals(guardado(valor)) ? valor : atual);
    }

    // ===== SÓ O RESUMO NO BANCO =====

    private static OAuth2Authorization semValores(OAuth2Authorization autorizacao) {
        // Relida do banco, ela traz o resumo dos valores que ninguém apresentou: esses já estão prontos
        return trocarValores(autorizacao, atual -> atual.startsWith(RESUMIDO) ? atual : guardado(atual));
    }

    private static String guardado(String valor) {
        return RESUMIDO + ConexaoIaService.resumo(valor);
    }

    /** Só o valor muda: validade, escopos e metadados de cada token ficam como estão. */
    private static OAuth2Authorization trocarValores(OAuth2Authorization autorizacao, UnaryOperator<String> troca) {
        OAuth2Authorization.Builder nova = OAuth2Authorization.from(autorizacao).attributes(atributos ->
                atributos.computeIfPresent(OAuth2ParameterNames.STATE, (nome, state) -> troca.apply((String) state)));
        var codigo = autorizacao.getToken(OAuth2AuthorizationCode.class);
        if (codigo != null) {
            OAuth2AuthorizationCode de = codigo.getToken();
            nova.token(new OAuth2AuthorizationCode(troca.apply(de.getTokenValue()), de.getIssuedAt(), de.getExpiresAt()));
        }
        if (autorizacao.getAccessToken() != null) {
            OAuth2AccessToken de = autorizacao.getAccessToken().getToken();
            nova.token(new OAuth2AccessToken(de.getTokenType(), troca.apply(de.getTokenValue()), de.getIssuedAt(),
                    de.getExpiresAt(), de.getScopes()));
        }
        if (autorizacao.getRefreshToken() != null) {
            OAuth2RefreshToken de = autorizacao.getRefreshToken().getToken();
            nova.token(new OAuth2RefreshToken(troca.apply(de.getTokenValue()), de.getIssuedAt(), de.getExpiresAt()));
        }
        return nova.build();
    }

    private static Long conexaoId(OAuth2Authorization autorizacao) {
        return Long.valueOf(autorizacao.<String>getAttribute(CONEXAO));
    }

    // ===== RENOVAÇÃO REAPRESENTADA =====

    /** Guarda o resumo da renovação que acaba de ser trocada, nunca o valor, e estende a conexão. */
    private void registrarTroca(OAuth2Authorization nova) {
        String atual = renovacao(semValores(nova));
        if (atual == null || nova.getAccessToken().isInvalidated()) {
            return;
        }
        // Primeiro a conexão, que fica travada: quem trocar ao mesmo tempo espera e lê a renovação já trocada
        if (!conexoes.estender(conexaoId(nova), DIAS_DA_RENOVACAO)) {
            throw new OAuth2AuthenticationException(OAuth2ErrorCodes.INVALID_GRANT);
        }
        OAuth2Authorization antes = findById(nova.getId());
        String anterior = antes == null ? null : renovacao(antes);
        if (anterior != null && !anterior.equals(atual)) {
            getJdbcOperations().update("INSERT INTO oauth2_renovacao_trocada (resumo, autorizacao_id, trocada_em) VALUES (?, ?, ?)",
                    anterior, nova.getId(), OffsetDateTime.now());
        }
    }

    /**
     * Renovação já trocada que reaparece pode ter vazado: encerra a conexão inteira. A última, por alguns
     * segundos, é só o cliente repetindo um pedido cuja resposta não chegou. De outro cliente, não prova nada.
     */
    public void conferirReuso(String renovacao, String clienteRegistrado) {
        getJdbcOperations().query("""
                SELECT t.autorizacao_id, t.trocada_em > ? AND NOT EXISTS (SELECT 1 FROM oauth2_renovacao_trocada d
                           WHERE d.autorizacao_id = t.autorizacao_id AND d.trocada_em > t.trocada_em) AS tolerada
                FROM oauth2_renovacao_trocada t JOIN oauth2_authorization a ON a.id = t.autorizacao_id
                WHERE t.resumo = ? AND a.registered_client_id = ?
                """, (linha, numero) -> linha.getBoolean("tolerada") ? null : linha.getString("autorizacao_id"),
                OffsetDateTime.now().minus(TOLERANCIA), guardado(renovacao), clienteRegistrado)
                .stream().filter(Objects::nonNull)
                .forEach(id -> conexoes.encerrarDaAutorizacao(id, "renovação antiga reapresentada"));
    }

    /** Já em resumo, como vem do banco. */
    private static String renovacao(OAuth2Authorization autorizacao) {
        OAuth2Authorization.Token<OAuth2RefreshToken> token = autorizacao.getRefreshToken();
        return token == null ? null : token.getToken().getTokenValue();
    }
}
