package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaVantagemPreDefinidaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.RacaVantagemPreDefinidaResponse;
import br.com.hydroom.rpg.fichacontrolador.model.RacaVantagemPreDefinida;
import org.mapstruct.*;

import java.util.List;

@Mapper(imports = {ReferenciaExcluida.class, VantagemConfig.class},
        componentModel = MappingConstants.ComponentModel.SPRING,
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface RacaVantagemPreDefinidaMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "raca", ignore = true)
    @Mapping(target = "vantagemConfig", ignore = true)
    RacaVantagemPreDefinida toEntity(RacaVantagemPreDefinidaRequest request);

    @Mapping(target = "racaId", source = "raca.id")
    @Mapping(target = "vantagemConfigId", expression = "java(ReferenciaExcluida.id(entity.getVantagemConfig(), VantagemConfig::getId))")
    @Mapping(target = "vantagemConfigNome", expression = "java(ReferenciaExcluida.ler(entity.getVantagemConfig(), VantagemConfig::getNome))")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    RacaVantagemPreDefinidaResponse toResponse(RacaVantagemPreDefinida entity);

    List<RacaVantagemPreDefinidaResponse> toResponseList(List<RacaVantagemPreDefinida> entities);
}
