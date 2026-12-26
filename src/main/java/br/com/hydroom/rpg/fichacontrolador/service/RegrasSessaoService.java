package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Regras de sessão de um jogo. Bean separado para o teste poder desligá-las.
 */
@Service
@RequiredArgsConstructor
public class RegrasSessaoService {

    public record RegrasSessao(boolean usaDanoPorMembro, boolean danoMembroAfetaVidaTotal,
                               boolean danoExcedenteContinua) {
        public RegrasSessao(boolean usaDanoPorMembro, boolean danoMembroAfetaVidaTotal) {
            this(usaDanoPorMembro, danoMembroAfetaVidaTotal, false);
        }
    }

    private final PartesDoJogoService partesDoJogoService;

    public RegrasSessao doJogo(Long jogoId) {
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        return new RegrasSessao(partes.ligada(ParteDoJogo.DANO_MEMBRO), partes.danoMembroAfetaVidaTotal(),
                partes.danoExcedenteContinua());
    }
}
