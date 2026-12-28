package br.com.hydroom.rpg.fichacontrolador.mapper;

import br.com.hydroom.rpg.fichacontrolador.model.RaridadeItemConfig;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaItemResponse;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ImagemCadastroResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * Mapper para conversão entre FichaItem e seus DTOs.
 *
 * <p>pesoEfetivo é ignorado aqui — calculado no service e injetado no controller.</p>
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, imports = ImagemCadastroResponse.class)
public interface FichaItemMapper {

    @Mapping(target = "fichaId", source = "ficha.id")
    @Mapping(target = "itemConfigId", source = "itemConfig.id")
    @Mapping(target = "raridadeId",
            expression = "java(raridadeDe(fichaItem) == null ? null : raridadeDe(fichaItem).getId())")
    @Mapping(target = "raridadeNome",
            expression = "java(raridadeDe(fichaItem) == null ? null : raridadeDe(fichaItem).getNome())")
    @Mapping(target = "raridadeCor",
            expression = "java(raridadeDe(fichaItem) == null ? null : raridadeDe(fichaItem).getCor())")
    @Mapping(target = "duracaoPadrao", source = "itemConfig.duracaoPadrao")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "pesoEfetivo", ignore = true)
    @Mapping(target = "categoria", source = "itemConfig.tipo.categoria")
    @Mapping(target = "consumivel", ignore = true)
    @Mapping(target = "efeitos", ignore = true)
    @Mapping(target = "efeitosProprios", ignore = true)
    @Mapping(target = "dados", ignore = true)
    @Mapping(target = "podeEquipar", ignore = true)
    @Mapping(target = "motivos", ignore = true)
    @Mapping(target = "dadivas", ignore = true)
    @Mapping(target = "descricao", source = "itemConfig.descricao")
    @Mapping(target = "icone", source = "itemConfig.icone")
    @Mapping(target = "imagem", expression = "java(fichaItem.getItemConfig() == null ? null : ImagemCadastroResponse.de("
            + "\"itens\", fichaItem.getItemConfig().getId(), fichaItem.getItemConfig().getImagem()))")
    FichaItemResponse toResponse(FichaItem fichaItem);

    /** Item do catálogo não grava a raridade: vale a do catálogo. */
    default RaridadeItemConfig raridadeDe(FichaItem fichaItem) {
        if (fichaItem.getRaridade() != null) {
            return fichaItem.getRaridade();
        }
        return fichaItem.getItemConfig() != null ? fichaItem.getItemConfig().getRaridade() : null;
    }
}
