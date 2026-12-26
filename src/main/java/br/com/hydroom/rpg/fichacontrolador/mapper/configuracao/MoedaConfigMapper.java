package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.MoedaConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.MoedaConfigUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.MoedaConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.model.MoedaConfig;
import org.mapstruct.*;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface MoedaConfigMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    MoedaConfigResponse toResponse(MoedaConfig entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "valorBase", ignore = true)
    MoedaConfig toEntity(MoedaConfigRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "valorBase", ignore = true)
    // Ausente e nulo dizem coisas diferentes: quem aplica é a controller
    @Mapping(target = "relacao", ignore = true)
    void updateEntity(MoedaConfigUpdateRequest request, @MappingTarget MoedaConfig entity);
}
