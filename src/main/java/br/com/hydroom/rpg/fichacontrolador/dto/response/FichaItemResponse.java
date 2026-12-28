package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ImagemCadastroResponse;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Response de um item do inventário de uma ficha.
 */
public record FichaItemResponse(
        Long id,
        Long fichaId,
        Long itemConfigId,
        String nome,
        boolean equipado,
        Integer duracaoAtual,
        Integer duracaoPadrao,
        int quantidade,
        BigDecimal peso,
        BigDecimal pesoEfetivo,
        String notas,
        String adicionadoPor,
        Long raridadeId,
        String raridadeNome,
        String raridadeCor,
        LocalDateTime dataCriacao,
        /** Nulo no item sem catálogo. */
        CategoriaItem categoria,
        boolean consumivel,
        /** Textos dos efeitos do catálogo. */
        List<String> efeitos,
        List<EfeitoProprio> efeitosProprios,
        /** Só com o item equipado e inteiro. */
        List<DadoItem> dados,
        boolean podeEquipar,
        /** Por que a ficha não atende aos requisitos hoje; vazio quando atende. */
        List<String> motivos,
        /** A do item do catálogo; nula em item próprio da ficha. */
        String descricao,
        ImagemCadastroResponse imagem,
        /** O do item do catálogo; nulo em item próprio da ficha. */
        String icone,
        /** O que o Mestre deu só a este exemplar. */
        List<Dadiva> dadivas
) {
    public record DadoItem(String nome, String dado) {}

    public record EfeitoProprio(Long id, AlvoEfeito alvo, Long alvoConfigId, String alvoNome, int valor, String nome) {}

    /** O texto pronto e os campos para editar. Insólitus que a pessoa não conhece vem sem id nem nome. */
    public record Dadiva(Long id, TipoItemEfeito tipo, String texto,
                         Long vantagemAlvoId, String vantagemAlvoNome, Integer vantagemNivel,
                         Long condicaoAlvoId, String condicaoAlvoNome,
                         Long habilidadeAlvoId, String habilidadeAlvoNome,
                         String habilidadeNome, String habilidadeDano, String habilidadeDescricao,
                         Integer habilidadeCusto) {}
}
