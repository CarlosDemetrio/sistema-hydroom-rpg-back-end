package br.com.hydroom.rpg.fichacontrolador.filter;

import br.com.hydroom.rpg.fichacontrolador.service.metricas.Medidas;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.regex.Pattern;

/**
 * Conta os envios de imagem pelo resultado. Num filtro, depois da segurança, para pegar também o
 * arquivo grande demais (413), recusado antes de chegar ao controller.
 */
@Component
public class EnvioDeImagemMedidaFilter extends OncePerRequestFilter {

    private static final Pattern ENVIO = Pattern.compile("/api/v1/fichas/[^/]+/imagens");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest pedido) {
        return !"POST".equals(pedido.getMethod())
                || !ENVIO.matcher(pedido.getRequestURI().substring(pedido.getContextPath().length())).matches();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest pedido, HttpServletResponse resposta, FilterChain cadeia)
            throws ServletException, IOException {
        Medidas.Envio resultado = Medidas.Envio.FALHA;
        try {
            cadeia.doFilter(pedido, resposta);
            int status = resposta.getStatus();
            resultado = status < 400 ? Medidas.Envio.SUCESSO
                    : status < 500 ? Medidas.Envio.RECUSADO : Medidas.Envio.FALHA;
        } finally {
            Medidas.envioDeImagem(resultado);
        }
    }
}
