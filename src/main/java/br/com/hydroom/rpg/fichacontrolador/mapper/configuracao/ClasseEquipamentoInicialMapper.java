package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ClasseEquipamentoInicialUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ClasseEquipamentoInicialResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ImagemCadastroResponse;
import br.com.hydroom.rpg.fichacontrolador.model.ClasseEquipamentoInicial;
import org.mapstruct.*;

/**
 * Mapper para ClasseEquipamentoInicial.
 */
@Mapper(imports = {ItemConfig.class, ReferenciaExcluida.class, ImagemCadastroResponse.class},
        componentModel = MappingConstants.ComponentModel.SPRING)
public interface ClasseEquipamentoInicialMapper {

    @Mapping(target = "classeId", source = "classe.id")
    @Mapping(target = "classeNome", source = "classe.nome")
    // Sem carregar: o mesmo item excluído pode estar em duas linhas, e o proxy que já falhou não dá nem o id
    @Mapping(target = "itemConfigId", expression = "java(ReferenciaExcluida.id(entity.getItemConfig(), ItemConfig::getId))")
    @Mapping(target = "itemConfigNome", expression = "java(ReferenciaExcluida.ler(entity.getItemConfig(), ItemConfig::getNome))")
    @Mapping(target = "itemRaridade", expression = "java(doItem(entity, i -> i.getRaridade().getNome()))")
    @Mapping(target = "itemRaridadeCor", expression = "java(doItem(entity, i -> i.getRaridade().getCor()))")
    @Mapping(target = "itemCategoria", expression = "java(doItem(entity, i -> i.getTipo().getCategoria().name()))")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "imagem", expression = "java(imagemDoItem(entity))")
    ClasseEquipamentoInicialResponse toResponse(ClasseEquipamentoInicial entity);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void atualizarEntidade(ClasseEquipamentoInicialUpdateRequest request, @MappingTarget ClasseEquipamentoInicial entity);

    default ImagemCadastroResponse imagemDoItem(ClasseEquipamentoInicial entity) {
        ItemConfig item = entity.getItemConfig();
        // Item excluído não tem como ser lido: fica sem foto, como fica sem raridade
        return item == null || doItem(entity, ItemConfig::getNome) == null ? null
                : ImagemCadastroResponse.de("itens", item.getId(), item.getImagem());
    }

    default String doItem(ClasseEquipamentoInicial entity, java.util.function.Function<ItemConfig, String> campo) {
        String valor = ReferenciaExcluida.ler(entity.getItemConfig(), campo);
        return ReferenciaExcluida.TEXTO.equals(valor) ? null : valor;
    }
}
