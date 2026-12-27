package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.service.RenascimentoRegra;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRenascimento;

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
        Boolean recuperou,
        /** Nulo com a parte desligada e no NPC visto por jogador. */
        Renascimento renascimento,
        /** De 1 ao dado dos testes; nulo se ninguém definiu, com DADO_TESTE desligada e no NPC visto por jogador. */
        Integer numeroSorte,
        /**
         * Os próximos pontos distribuídos entram inteiros na vida e na essência atuais. Nulo no NPC
         * visto por jogador e na ficha sem vida ou essência.
         */
        Boolean pontosSomamNoAtual,
        /** Nulo nos mesmos casos de {@code renascimento}. */
        Gloria gloria,
        /**
         * Até onde base mais nível de um atributo podem ir nesta ficha, já com o que cada renascimento
         * acumula. Nulo sem limite: NPC, companheiro e jogo sem o nível atual na tabela.
         */
        Integer limitadorAtributo,
        /**
         * XP total que o nível atual pede, já com o acréscimo por renascimento. Pode passar do XP da ficha: a
         * regra ligada depois não abaixa ninguém. Nulo se o nível não está na tabela.
         */
        Long xpNivelAtual,
        /** O mesmo do próximo nível; nulo no último. */
        Long xpProximoNivel,
        /** Nulo no NPC visto por jogador. */
        PontosDaFichaResponse pontos,
        /** Só em NPC e companheiro; nulo em ficha de jogador. */
        Boolean semLimiteDePontos
) {
    /** {@code total}: tudo que já soma. {@code paraAscender}: 0 se não exige. */
    public record Gloria(int noCiclo, int maximo, int paraAscender, int total) {
    }

    public record Renascimento(
            int renascimentos,
            int ascensoes,
            int limiteRenascimentos,
            int limiteAscensoes,
            /** O das prospecções da etapa atual; nulo sem renascimento ou em etapa sem dado. */
            RenascimentoRegra.Dado dadoProspeccao,
            /** O que rola junto do d20; nulo sem ascensão. */
            RenascimentoRegra.Dado dadoAscensao,
            /** Nulo no fim da escada e em companheiro. */
            TipoRenascimento proximo,
            /** Menor nível que permite, se o atual não permite; nulo se já permite, sem próximo ou se nenhum permite. */
            Integer abreNoNivel,
            /** Há próximo, a ficha está em jogo e o nível atual permite. */
            boolean pode) {
    }

    public FichaResumoResponse comSubida(boolean subiu, boolean recuperado) {
        return new FichaResumoResponse(id, nome, nivel, xp, racaNome, classeNome, atributosTotais, bonusTotais,
                vidaAtual, vidaTotal, vidaBruta, essenciaAtual, essenciaTotal, essenciaBruta, ameacaTotal,
                pontosAtributoDisponiveis, pontosAptidaoDisponiveis, pontosVantagemDisponiveis, origens, titulo,
                subiu, recuperado, renascimento, numeroSorte, pontosSomamNoAtual, gloria, limitadorAtributo,
                xpNivelAtual, xpProximoNivel, pontos, semLimiteDePontos);
    }
}
