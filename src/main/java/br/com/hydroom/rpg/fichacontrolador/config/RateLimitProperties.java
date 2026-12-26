package br.com.hydroom.rpg.fichacontrolador.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Propriedades de configuração para Rate Limiting.
 * Permite configurar limites via application.properties/yml.
 */
@Component
@ConfigurationProperties(prefix = "app.rate-limit")
@Data
public class RateLimitProperties {

    /**
     * Configurações para endpoints gerais.
     *
     * <p>O limite é por IP, e a mesa inteira sai pelo mesmo Wi-Fi. Estimativa do pior minuto:</p>
     * <ul>
     *   <li>jogador: ~36 pedidos para abrir a ficha (15 são as regras do jogo), outros 36 se recarregar,
     *       2 da releitura a cada 30 s e ~40 de 20 ações na sessão: ~120</li>
     *   <li>10 jogadores: 1200</li>
     *   <li>Mestre: ~36 para abrir, ~46 do painel (23 a cada 30 s com 10 fichas) e ~40 de ações: ~120</li>
     * </ul>
     * <p>São ~1320 por minuto; 1500 dá a folga. Reabastece aos poucos (25 por segundo).</p>
     */
    private EndpointConfig general = new EndpointConfig(1500, Duration.ofMinutes(1));

    /**
     * Configurações para endpoints de autenticação (mais restritivo).
     *
     * <p>Cada entrada gasta 2 pedidos (ida ao Google e volta). 10 aparelhos juntos são 20;
     * com até 3 tentativas cada, 60.</p>
     */
    private EndpointConfig auth = new EndpointConfig(60, Duration.ofMinutes(1));

    /**
     * Configurações para endpoints públicos (mais permissivo).
     */
    private EndpointConfig publicEndpoint = new EndpointConfig(200, Duration.ofMinutes(1));

    /** Pedidos de cada conexão de IA ao /mcp. */
    private EndpointConfig mcp = new EndpointConfig(60, Duration.ofMinutes(1));

    /** Propostas de cada conexão de IA: cada uma executa o lote inteiro para fazer a prévia. */
    private EndpointConfig mcpPropostas = new EndpointConfig(10, Duration.ofMinutes(1));

    /** Troca, renovação e desligamento de token das IAs, por IP. */
    private EndpointConfig iaToken = new EndpointConfig(600, Duration.ofMinutes(1));

    /** Registro automático de IA, por IP. */
    private EndpointConfig iaRegistro = new EndpointConfig(10, Duration.ofHours(1));

    @Data
    public static class EndpointConfig {
        /**
         * Capacidade máxima do bucket (número de tokens).
         */
        private long capacity;

        /**
         * Período de reabastecimento dos tokens.
         */
        private Duration refillDuration;

        public EndpointConfig() {
        }

        public EndpointConfig(long capacity, Duration refillDuration) {
            this.capacity = capacity;
            this.refillDuration = refillDuration;
        }
    }
}
