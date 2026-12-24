package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RaridadeItemConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RaridadeItemConfigUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.RaridadeItemConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.model.RaridadeItemConfig;
import org.mapstruct.*;

/**
 * Mapper para conversão entre RaridadeItemConfig e seus DTOs.
 */
@Mapper(uses = TextoOpcional.class, componentModel = MappingConstants.ComponentModel.SPRING)
public interface RaridadeItemConfigMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    RaridadeItemConfigResponse toResponse(RaridadeItemConfig entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    RaridadeItemConfig toEntity(RaridadeItemConfigRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "descricao", qualifiedByName = "vazioApaga")
    @Mapping(target = "bonusAtributoMin", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "bonusAtributoMax", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "bonusDerivadoMin", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "bonusDerivadoMax", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    void updateEntity(RaridadeItemConfigUpdateRequest request, @MappingTarget RaridadeItemConfig entity);
}
