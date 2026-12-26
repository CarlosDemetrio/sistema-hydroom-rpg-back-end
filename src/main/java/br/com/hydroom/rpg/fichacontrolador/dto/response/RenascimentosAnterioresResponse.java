package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

/** Como a ficha fica com os ciclos passados. Em NPC, os pontos vêm zerados. */
public record RenascimentosAnterioresResponse(
        int renascimentos,
        int ascensoes,
        /** Os que somam aos da tabela: o digitado ou, sem ele, o calculado. */
        int pontosAptidaoGuardados,
        int pontosVantagemGuardados,
        /** O que o Mestre digitou no último informe gravado; nulo se valeu o calculado. Simular não os muda. */
        Integer pontosAptidaoDigitados,
        Integer pontosVantagemDigitados,
        int pontosAptidaoCalculados,
        int pontosVantagemCalculados,
        /** O que falta distribuir; negativo se gastou a mais. */
        int pontosAtributoLivres,
        int pontosAptidaoLivres,
        int pontosVantagemLivres,
        int vidaTotal,
        /** Nulas com a parte desligada. */
        Integer essenciaTotal,
        Integer ameacaTotal,
        List<String> avisos) {
}
