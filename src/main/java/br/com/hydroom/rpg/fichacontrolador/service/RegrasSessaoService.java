package br.com.hydroom.rpg.fichacontrolador.service;

import org.springframework.stereotype.Service;

/**
 * Regras de sessão de um jogo. Bean separado para o teste poder desligá-las.
 */
@Service
public class RegrasSessaoService {

    public record RegrasSessao(boolean usaDanoPorMembro, boolean danoMembroAfetaVidaTotal) {}

    /** Por enquanto as duas regras valem para todo jogo. */
    public RegrasSessao doJogo(Long jogoId) {
        return new RegrasSessao(true, true);
    }
}
