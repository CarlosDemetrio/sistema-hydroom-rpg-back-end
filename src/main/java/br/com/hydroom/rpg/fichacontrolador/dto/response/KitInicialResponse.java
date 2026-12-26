package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ImagemCadastroResponse;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemKit;

import java.math.BigDecimal;
import java.util.List;

public record KitInicialResponse(
        boolean temKit,
        boolean editavel,
        boolean pulado,
        boolean podePular,
        List<Pendencia> pendencias,
        List<Item> fixos,
        List<Grupo> grupos,
        List<Dinheiro> dinheiro
) {
    public record Dinheiro(Long moedaId, String nome, String cor, long quantidade, OrigemKit origem,
                           String origemNome) {}

    public record Pendencia(OrigemKit origem, String origemNome, Integer grupo) {}

    public record Grupo(OrigemKit origem, String origemNome, Integer grupo, Long escolhidoId, List<Item> opcoes) {}

    public record Item(
            OrigemKit origem,
            String origemNome,
            Long equipamentoId,
            Long itemConfigId,
            Long fichaItemId,
            String nome,
            int quantidade,
            String descricao,
            String propriedades,
            BigDecimal peso,
            CategoriaItem categoria,
            String raridadeNome,
            String raridadeCor,
            List<String> efeitos,
            boolean equipavel,
            boolean podeEquipar,
            List<String> motivos,
            boolean equipado,
            String icone,
            ImagemCadastroResponse imagem
    ) {}
}
