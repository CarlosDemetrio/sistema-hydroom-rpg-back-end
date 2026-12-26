package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRenascimento;

import java.time.LocalDateTime;

/** Um renascimento ou ascensão feito no aplicativo. O anotado à mão não aparece; o informado, sim. */
public record RenascimentoAtoResponse(
        Long id,
        TipoRenascimento tipo,
        int numero,
        int nivelAntes,
        long xpAntes,
        String motivo,
        String autorNome,
        LocalDateTime criadoEm,
        /** A linha dele no histórico de XP. Linhas até ela não se corrigem enquanto ele não for desfeito. */
        Long lancamentoXpId,
        /** Nulos enquanto não foi desfeito. */
        LocalDateTime desfeitoEm,
        String desfeitoPorNome,
        Long lancamentoXpDesfeitoId,
        /** É o último não desfeito. Só o Mestre desfaz. */
        boolean podeDesfazer,
        /** Ciclos feitos fora do aplicativo: {@code numero} é o total daquele tipo. */
        boolean informado,
        /** Os dois totais informados; nulos no que foi feito no aplicativo. */
        Integer renascimentos,
        Integer ascensoes) {
}
