package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaEquipamentoInicialUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.RacaEquipamentoInicialResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ImagemCadastroResponse;
import br.com.hydroom.rpg.fichacontrolador.model.RacaEquipamentoInicial;
import org.mapstruct.*;

/**
 * Mapper para RacaEquipamentoInicial.
 */
@Mapper(imports = {ItemConfig.class, ReferenciaExcluida.class, ImagemCadastroResponse.class},
        componentModel = MappingConstants.ComponentModel.SPRING)
public interface RacaEquipamentoInicialMapper {

    @Mapping(target = "racaId", source = "raca.id")
    @Mapping(target = "racaNome", source = "raca.nome")
    // Sem carregar: o mesmo item excluído pode estar em duas linhas, e o proxy que já falhou não dá nem o id
    @Mapping(target = "itemConfigId", expression = "java(ReferenciaExcluida.id(entity.getItemConfig(), ItemConfig::getId))")
    @Mapping(target = "itemConfigNome", expression = "java(ReferenciaExcluida.ler(entity.getItemConfig(), ItemConfig::getNome))")
    @Mapping(target = "itemRaridade", expression = "java(doItem(entity, i -> i.getRaridade().getNome()))")
    @Mapping(target = "itemRaridadeCor", expression = "java(doItem(entity, i -> i.getRaridade().getCor()))")
    @Mapping(target = "itemCategoria", expression = "java(doItem(entity, i -> i.getTipo().getCategoria().name()))")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "imagem", expression = "java(imagemDoItem(entity))")
    RacaEquipamentoInicialResponse toResponse(RacaEquipamentoInicial entity);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void atualizarEntidade(RacaEquipamentoInicialUpdateRequest request, @MappingTarget RacaEquipamentoInicial entity);

    default ImagemCadastroResponse imagemDoItem(RacaEquipamentoInicial entity) {
        ItemConfig item = entity.getItemConfig();
        // Item excluído não tem como ser lido: fica sem foto, como fica sem raridade
        return item == null || doItem(entity, ItemConfig::getNome) == null ? null
                : ImagemCadastroResponse.de("itens", item.getId(), item.getImagem());
    }

    default String doItem(RacaEquipamentoInicial entity, java.util.function.Function<ItemConfig, String> campo) {
        String valor = ReferenciaExcluida.ler(entity.getItemConfig(), campo);
        return ReferenciaExcluida.TEXTO.equals(valor) ? null : valor;
    }
}
