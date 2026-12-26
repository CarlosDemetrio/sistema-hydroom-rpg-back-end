package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.config.RateLimitProperties.EndpointConfig;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Configuração de Rate Limiting usando Bucket4j.
 * Protege contra ataques de força bruta e DoS/DDoS.
 *
 * As configurações podem ser customizadas via application.properties:
 * - app.rate-limit.general.capacity
 * - app.rate-limit.general.refill-duration
 * - app.rate-limit.auth.capacity
 * - app.rate-limit.auth.refill-duration
 * - app.rate-limit.public-endpoint.capacity
 * - app.rate-limit.public-endpoint.refill-duration
 */
@Configuration
@RequiredArgsConstructor
public class RateLimitConfig {

    private final RateLimitProperties rateLimitProperties;

    /** Teto de contadores guardados: um por endereço e tipo de rota. */
    private static final int MAXIMO = 10_000;

    private record Contador(Bucket balde, long capacidade) {
        /** Longe de barrar: esquecê-lo quase não muda nada. Quem está barrado fica. */
        boolean podeSairDaMemoria() {
            return balde.getAvailableTokens() > capacidade / 2;
        }
    }

    /**
     * Contadores por IP, do usado há mais tempo para o mais recente. Todo acesso é sincronizado.
     * Em produção com mais de um servidor, usar Redis ou outra solução distribuída.
     */
    private final Map<String, Contador> contadores = new LinkedHashMap<>(16, 0.75f, true);

    /** Usados quando o mapa está cheio só de endereços barrados: os novos dividem um por tipo. */
    private final Map<EndpointConfig, Contador> excedentes = new HashMap<>();

    /**
     * Cria bucket de rate limiting para endpoints gerais.
     * Limite em {@code app.rate-limit.general} (a mesa inteira pode usar o mesmo IP).
     */
    public Bucket resolveBucket(String key) {
        return resolver(key, rateLimitProperties.getGeneral());
    }

    /**
     * Cria bucket de rate limiting para endpoints de login/autenticação.
     * Limite mais restritivo, em {@code app.rate-limit.auth}.
     */
    public Bucket resolveAuthBucket(String key) {
        return resolver(key + ":auth", rateLimitProperties.getAuth());
    }

    /**
     * Cria bucket para API pública.
     * Limite: 200 requisições por minuto por IP.
     */
    public Bucket resolvePublicBucket(String key) {
        return resolver(key + ":public", rateLimitProperties.getPublicEndpoint());
    }

    /** Por conexão de IA, e não por IP: os usuários de uma mesma IA chegam pelos mesmos endereços. */
    public Bucket resolveMcpBucket(Long conexaoId) {
        return resolver("mcp:" + conexaoId, rateLimitProperties.getMcp());
    }

    public Bucket resolvePropostaMcpBucket(Long conexaoId) {
        return resolver("mcp:" + conexaoId + ":propostas", rateLimitProperties.getMcpPropostas());
    }

    /** Pedidos ao /mcp sem chave válida, por IP. Mesmo limite do login, contado à parte. */
    public Bucket resolveFalhaMcpBucket(String ip) {
        return resolver(ip + ":mcp-falha", rateLimitProperties.getAuth());
    }

    /** Pedidos de token das IAs, por IP: muita gente chega pelos mesmos endereços do fornecedor. */
    public Bucket resolveTokenIaBucket(String ip) {
        return resolver(ip + ":ia-token", rateLimitProperties.getIaToken());
    }

    public Bucket resolveRegistroIaBucket(String ip) {
        return resolver(ip + ":ia-registro", rateLimitProperties.getIaRegistro());
    }

    private synchronized Bucket resolver(String chave, EndpointConfig config) {
        Contador atual = contadores.get(chave);
        if (atual != null) {
            return atual.balde();
        }
        if (contadores.size() >= MAXIMO && !esquecerUm()) {
            return excedentes.computeIfAbsent(config, RateLimitConfig::novo).balde();
        }
        Contador novo = novo(config);
        contadores.put(chave, novo);
        return novo.balde();
    }

    /** Tira o parado há mais tempo que não esteja perto de ser barrado. */
    private boolean esquecerUm() {
        var todos = contadores.values().iterator();
        while (todos.hasNext()) {
            if (todos.next().podeSairDaMemoria()) {
                todos.remove();
                return true;
            }
        }
        return false;
    }

    private static Contador novo(EndpointConfig config) {
        Bandwidth limit = Bandwidth.builder()
                .capacity(config.getCapacity())
                .refillGreedy(config.getCapacity(), config.getRefillDuration())
                .build();
        return new Contador(Bucket.builder().addLimit(limit).build(), config.getCapacity());
    }

    /** Quantos contadores estão guardados. */
    public synchronized int contadores() {
        return contadores.size();
    }

    /**
     * Esquece todos os contadores.
     */
    public synchronized void clearCache() {
        contadores.clear();
        excedentes.clear();
    }

    /**
     * Remove bucket específico do cache.
     */
    public synchronized void removeBucket(String key) {
        contadores.remove(key);
        contadores.remove(key + ":auth");
        contadores.remove(key + ":public");
    }
}
