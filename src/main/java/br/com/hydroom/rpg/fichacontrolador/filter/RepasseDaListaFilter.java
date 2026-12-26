package br.com.hydroom.rpg.fichacontrolador.filter;

import br.com.hydroom.rpg.fichacontrolador.config.RepassadoresConfiaveis;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletRequestWrapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.ForwardedHeaderFilter;

import java.io.IOException;

/**
 * No lugar do filtro do Spring quando há lista de repassadores: os cabeçalhos de repasse valem se a
 * conexão vem de um deles; senão são apagados. Estende o do Spring para ele não ser registrado junto.
 */
public class RepasseDaListaFilter extends ForwardedHeaderFilter {

    private final RepassadoresConfiaveis confiaveis;
    private final ForwardedHeaderFilter repassa;
    private final ForwardedHeaderFilter apaga;

    public RepasseDaListaFilter(RepassadoresConfiaveis confiaveis, ForwardedHeaderFilter repassa,
                                ForwardedHeaderFilter apaga) {
        this.confiaveis = confiaveis;
        this.repassa = repassa;
        this.apaga = apaga;
        apaga.setRemoveOnly(true);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        escolher(request).doFilter(request, response, chain);
    }

    @Override
    protected void doFilterNestedErrorDispatch(HttpServletRequest request, HttpServletResponse response,
                                               FilterChain chain) throws ServletException, IOException {
        escolher(request).doFilter(request, response, chain);
    }

    private ForwardedHeaderFilter escolher(HttpServletRequest request) {
        // O endereço de quem conectou, não o que um repasse anterior já pôs no lugar
        ServletRequest original = request;
        while (original instanceof ServletRequestWrapper embrulho) {
            original = embrulho.getRequest();
        }
        return confiaveis.confiavel(original.getRemoteAddr()) ? repassa : apaga;
    }
}
