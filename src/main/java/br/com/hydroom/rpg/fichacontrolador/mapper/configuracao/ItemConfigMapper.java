package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemConfigUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ItemConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ItemConfigResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ImagemCadastroResponse;
import org.mapstruct.*;

/**
 * Mapper principal para ItemConfig, incluindo sub-entidades via uses.
 */
@Mapper(
    componentModel = MappingConstants.ComponentModel.SPRING,
    imports = ImagemCadastroResponse.class,
    uses = {TextoOpcional.class, ItemEfeitoMapper.class, ItemRequisitoMapper.class}
)
public interface ItemConfigMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "raridadeId", source = "raridade.id")
    @Mapping(target = "raridadeNome", source = "raridade.nome")
    @Mapping(target = "raridadeCor", source = "raridade.cor")
    @Mapping(target = "tipoId", source = "tipo.id")
    @Mapping(target = "tipoNome", source = "tipo.nome")
    @Mapping(target = "categoria", source = "tipo.categoria")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    @Mapping(target = "imagem", expression = "java(ImagemCadastroResponse.de(\"itens\", entity.getId(), entity.getImagem()))")
    @Mapping(target = "soOMestreEntrega", expression = "java(entity.soOMestreEntrega())")
    ItemConfigResponse toResponse(ItemConfig entity);

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "raridadeId", source = "raridade.id")
    @Mapping(target = "raridadeNome", source = "raridade.nome")
    @Mapping(target = "raridadeCor", source = "raridade.cor")
    @Mapping(target = "tipoId", source = "tipo.id")
    @Mapping(target = "tipoNome", source = "tipo.nome")
    @Mapping(target = "categoria", source = "tipo.categoria")
    @Mapping(target = "imagem", expression = "java(ImagemCadastroResponse.de(\"itens\", entity.getId(), entity.getImagem()))")
    @Mapping(target = "soOMestreEntrega", expression = "java(entity.soOMestreEntrega())")
    ItemConfigResumoResponse toResumoResponse(ItemConfig entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "raridade", ignore = true)
    @Mapping(target = "tipo", ignore = true)
    @Mapping(target = "efeitos", ignore = true)
    @Mapping(target = "requisitos", ignore = true)
    @Mapping(target = "imagem", ignore = true)
    ItemConfig toEntity(ItemConfigRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "raridade", ignore = true)
    @Mapping(target = "tipo", ignore = true)
    @Mapping(target = "efeitos", ignore = true)
    @Mapping(target = "requisitos", ignore = true)
    @Mapping(target = "imagem", ignore = true)
    @Mapping(target = "descricao", qualifiedByName = "vazioApaga")
    @Mapping(target = "propriedades", qualifiedByName = "vazioApaga")
    @Mapping(target = "icone", qualifiedByName = "vazioApaga")
    @Mapping(target = "valor", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "duracaoPadrao", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    void updateEntity(ItemConfigUpdateRequest request, @MappingTarget ItemConfig entity);
}
