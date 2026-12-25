package br.com.hydroom.rpg.fichacontrolador.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.catalina.connector.Connector;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ValveBase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Porta só para o Prometheus ler de dentro da rede. Quem decide é o conector em que a conexão
 * chegou, que nenhum cabeçalho muda: nele só existem as métricas, e fora dele elas não existem.
 * Não usa {@code management.server.port}, que levaria junto a saúde consultada pela porta de sempre.
 */
@Component
public class PortaDeMetricas implements WebServerFactoryCustomizer<TomcatServletWebServerFactory> {

    private static final String CAMINHO = "/actuator/prometheus";
    /** Posto pelo servidor, nunca pelo cliente: é o que a segurança aceita como porta interna. */
    private static final String MARCA = PortaDeMetricas.class.getName();

    private final Connector conector;

    public PortaDeMetricas(@Value("${app.metricas.porta:}") String porta) {
        if (porta.isBlank()) {
            conector = null;
            return;
        }
        conector = new Connector(TomcatServletWebServerFactory.DEFAULT_PROTOCOL);
        conector.setPort(Integer.parseInt(porta.trim()));
        // Um leitor só, de tempos em tempos: não precisa dos 200 fios da porta do site
        conector.setProperty("maxThreads", "4");
        conector.setProperty("minSpareThreads", "1");
    }

    public static boolean chegouPelaPortaInterna(HttpServletRequest pedido) {
        return pedido.getAttribute(MARCA) != null;
    }

    public boolean ligada() {
        return conector != null;
    }

    /** A porta aberta de fato, ou -1 se desligada. */
    public int porta() {
        return conector == null ? -1 : conector.getLocalPort();
    }

    @Override
    public void customize(TomcatServletWebServerFactory fabrica) {
        if (conector != null) {
            fabrica.addAdditionalConnectors(conector);
        }
        // Vale mesmo desligada: na porta do site as métricas nunca respondem
        fabrica.addEngineValves(new Porteira());
    }

    private final class Porteira extends ValveBase {

        private Porteira() {
            // Sem isto o canal de eventos (assíncrono) deixaria de abrir
            super(true);
        }

        @Override
        public void invoke(Request pedido, Response resposta) throws IOException, ServletException {
            // Já decodificado e normalizado pelo Tomcat: %70rometheus e //actuator não passam
            String caminho = String.valueOf(pedido.getDecodedRequestURI());
            String metricas = pedido.getContextPath() + CAMINHO;
            boolean interna = conector != null && pedido.getConnector() == conector;
            boolean atende = interna
                    ? caminho.equals(metricas) && ("GET".equals(pedido.getMethod()) || "HEAD".equals(pedido.getMethod()))
                    : !caminho.startsWith(metricas);
            if (!atende) {
                resposta.setStatus(Response.SC_NOT_FOUND);
                return;
            }
            if (interna) {
                pedido.setAttribute(MARCA, Boolean.TRUE);
            }
            getNext().invoke(pedido, resposta);
        }
    }
}
