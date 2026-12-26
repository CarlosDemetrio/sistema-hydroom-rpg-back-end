package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRenascimento;
import br.com.hydroom.rpg.fichacontrolador.service.RenascimentoRegra;

import java.util.List;

/** O que muda, na prévia e depois do ato, ao renascer e ao desfazer. */
public record RenascimentoPreviaResponse(
        TipoRenascimento tipo,
        int numero,
        /** Quantas etapas deste tipo o jogo tem. */
        int limite,
        /** Nulo ao simular um renascimento. */
        Long atoId,
        /** No renascimento, o das prospecções; na ascensão, o que rola junto do d20. Nulo em etapa sem dado e ao desfazer. */
        RenascimentoRegra.Dado dado,
        /** Quantas prospecções a etapa deixa ganhar por sessão com o 20; 0 na ascensão, ao desfazer e se o 20 não dá. */
        int prospeccoes,
        Retrato antes,
        Retrato depois,
        List<AtributoMudou> atributos,
        /** Nomes dos que acompanham o nível do dono. */
        List<String> companheiros,
        /** Vida e essência saíram cheias. */
        boolean encheu,
        List<String> avisos,
        /** Faces do dado que a mesa rola para cada atributo; 0: não se ganha base. */
        int dadoBase,
        /** Pontos de vantagem a mais, já somados em {@code depois}. */
        int pontosVantagemGanhos,
        /** Quantos pontos há para Outros e quantos o pedido distribuiu. */
        int pontosOutros,
        int pontosOutrosUsados) {

    /** Essência e ameaça nulas com a parte desligada. Pontos: os que faltam distribuir; 0 em NPC. */
    public record Retrato(int nivel, long xp, int vidaTotal, Integer essenciaTotal, Integer ameacaTotal,
                          int pontosAtributo, int pontosAptidao, int pontosVantagem) {
    }

    public record AtributoMudou(Long atributoConfigId, String nome, int baseAntes, int nivelAntes,
                                int baseDepois, int nivelDepois, int totalAntes, int totalDepois) {
    }
}
