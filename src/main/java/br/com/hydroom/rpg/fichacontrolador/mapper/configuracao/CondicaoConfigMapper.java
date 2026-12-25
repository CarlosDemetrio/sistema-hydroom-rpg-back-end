package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateCondicaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateCondicaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.CondicaoResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import org.mapstruct.*;

@Mapper(uses = TextoOpcional.class, componentModel = MappingConstants.ComponentModel.SPRING)
public interface CondicaoConfigMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    CondicaoResponse toResponse(CondicaoConfig entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    CondicaoConfig toEntity(CreateCondicaoRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "descricao", qualifiedByName = "vazioApaga")
    void updateEntity(UpdateCondicaoRequest request, @MappingTarget CondicaoConfig entity);
}
