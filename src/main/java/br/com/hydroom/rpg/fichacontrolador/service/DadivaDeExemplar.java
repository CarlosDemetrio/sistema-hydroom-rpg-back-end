package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaItemResponse;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Dadiva;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItemDadiva;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;

import java.util.function.Supplier;

/** Como a dádiva de um exemplar aparece na tela. */
final class DadivaDeExemplar {

    private DadivaDeExemplar() {
    }

    static FichaItemResponse.Dadiva responder(FichaItemDadiva linha,
                                              Supplier<VisibilidadeDeVantagens.Visao> visao) {
        Dadiva dadiva = linha.dadivaOuVazia();
        VantagemConfig vantagem = dadiva.getVantagemAlvo();
        boolean escondida = vantagem != null && !visao.get().ve(vantagem.getId());
        if (escondida) {
            vantagem = null;
        }
        CondicaoConfig condicao = dadiva.getCondicaoAlvo();
        HabilidadeConfig habilidade = dadiva.getHabilidadeAlvo();
        return new FichaItemResponse.Dadiva(linha.getId(), linha.getTipoEfeito(),
                escondida ? VisibilidadeDeVantagens.SO_O_MESTRE_CONCEDE
                        : TextoEfeitoItem.emprestimo(linha.getTipoEfeito(), dadiva),
                vantagem == null ? null : vantagem.getId(),
                vantagem == null ? null : vantagem.getNome(),
                escondida ? null : dadiva.getVantagemNivel(),
                condicao == null ? null : condicao.getId(),
                condicao == null ? null : condicao.getNome(),
                habilidade == null ? null : habilidade.getId(),
                habilidade == null ? null : habilidade.getNome(),
                dadiva.getHabilidadeNome(), dadiva.getHabilidadeDano(), dadiva.getHabilidadeDescricao(),
                dadiva.getHabilidadeCusto());
    }
}
