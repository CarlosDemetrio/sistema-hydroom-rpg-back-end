package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.Optional;

/** O jogo e o nível que o Mestre escolheu na tela. Fica na sessão dele e vale para um pedido só. */
record EscolhaDoMestre(String autorizacaoId, Long jogoId, NivelConexaoIa nivel) {

    private static final String ATRIBUTO = "IA_ESCOLHA";

    /** Como texto: a sessão vai para o banco. */
    void guardar() {
        sessao().setAttribute(ATRIBUTO, autorizacaoId + "|" + jogoId + "|" + nivel, RequestAttributes.SCOPE_SESSION);
    }

    static Optional<EscolhaDoMestre> para(String autorizacaoId) {
        if (!(sessao().getAttribute(ATRIBUTO, RequestAttributes.SCOPE_SESSION) instanceof String texto)) {
            return Optional.empty();
        }
        String[] partes = texto.split("\\|");
        return Optional.of(new EscolhaDoMestre(partes[0], Long.valueOf(partes[1]), NivelConexaoIa.valueOf(partes[2])))
                .filter(escolha -> escolha.autorizacaoId.equals(autorizacaoId));
    }

    static void esquecer() {
        sessao().removeAttribute(ATRIBUTO, RequestAttributes.SCOPE_SESSION);
    }

    private static RequestAttributes sessao() {
        return RequestContextHolder.currentRequestAttributes();
    }
}
