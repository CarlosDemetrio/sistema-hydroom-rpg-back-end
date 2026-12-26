package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.HabilidadeConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.HabilidadeConfigUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.HabilidadeConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import org.mapstruct.*;

/**
 * Mapper para conversão entre HabilidadeConfig e seus DTOs.
 */
@Mapper(uses = TextoOpcional.class, componentModel = MappingConstants.ComponentModel.SPRING)
public interface HabilidadeConfigMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    @Mapping(target = "evoluiDeId", source = "evoluiDe.id")
    HabilidadeConfigResponse toResponse(HabilidadeConfig entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    // Classe, nível e evolução têm regra própria: HabilidadeConfigService.ligar
    @Mapping(target = "classeIds", ignore = true)
    @Mapping(target = "nivelMinimo", ignore = true)
    @Mapping(target = "evoluiDe", ignore = true)
    HabilidadeConfig toEntity(HabilidadeConfigRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    // Classe, nível e evolução têm regra própria: HabilidadeConfigService.ligar
    @Mapping(target = "classeIds", ignore = true)
    @Mapping(target = "nivelMinimo", ignore = true)
    @Mapping(target = "evoluiDe", ignore = true)
    @Mapping(target = "descricao", qualifiedByName = "vazioApaga")
    @Mapping(target = "danoEfeito", qualifiedByName = "vazioApaga")
    @Mapping(target = "custoEssencia", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    void updateEntity(HabilidadeConfigUpdateRequest request, @MappingTarget HabilidadeConfig entity);
}
