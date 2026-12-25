package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.Map;

/**
 * Resposta resumida de uma ficha de personagem, com valores calculados agregados.
 *
 * <p>Inclui pontos disponiveis para atributos, aptidoes e vantagens
 * (total concedido pelo nivel - pontos ja gastos).</p>
 *
 * <p>Este endpoint é a fonte autoritativa para vidaAtual, essenciaAtual e os totais calculados.
 * O frontend deve usar /resumo para obter esses valores em vez do GET /fichas/{id} básico.</p>
 */
public record FichaResumoResponse(
        Long id,
        String nome,
        int nivel,
        long xp,
        String racaNome,
        String classeNome,
        Map<String, Integer> atributosTotais,
        Map<String, Integer> bonusTotais,
        int vidaAtual,
        int vidaTotal,
        /** Soma das parcelas antes do corte em zero; igual ao total quando não há corte. */
        int vidaBruta,
        /** Nulos quando a parte está desligada no jogo. */
        Integer essenciaAtual,
        Integer essenciaTotal,
        /** Como {@code vidaBruta}. */
        Integer essenciaBruta,
        Integer ameacaTotal,
        int pontosAtributoDisponiveis,
        int pontosAptidaoDisponiveis,
        int pontosVantagemDisponiveis,
        /**
         * De onde vem cada número. Só no GET /resumo: nulo nas respostas de gravação e na ficha
         * que ainda não tem vida, essência e ameaça.
         */
        OrigensFichaResponse origens,
        /** O título que aparece junto do nome; nulo sem título exibido. */
        String titulo,
        /** Só na concessão de XP (nulos nas outras respostas): subiu de nível e saiu cheio. */
        Boolean subiuDeNivel,
        Boolean recuperou
) {
    public FichaResumoResponse comSubida(boolean subiu, boolean recuperado) {
        return new FichaResumoResponse(id, nome, nivel, xp, racaNome, classeNome, atributosTotais, bonusTotais,
                vidaAtual, vidaTotal, vidaBruta, essenciaAtual, essenciaTotal, essenciaBruta, ameacaTotal,
                pontosAtributoDisponiveis, pontosAptidaoDisponiveis, pontosVantagemDisponiveis, origens, titulo,
                subiu, recuperado);
    }
}
