package br.com.hydroom.rpg.fichacontrolador.mapper;

import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaAptidaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RequisitoDaFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAptidao;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.List;

/**
 * Mapper para conversão entre FichaAptidao e seus DTOs.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface FichaAptidaoMapper {

    @Mapping(target = "id", source = "fichaAptidao.id")
    @Mapping(target = "aptidaoConfigId", source = "fichaAptidao.aptidaoConfig.id")
    @Mapping(target = "aptidaoNome", source = "fichaAptidao.aptidaoConfig.nome")
    @Mapping(target = "base", source = "fichaAptidao.base")
    @Mapping(target = "sorte", source = "fichaAptidao.sorte")
    @Mapping(target = "classe", source = "fichaAptidao.classe")
    @Mapping(target = "total", source = "fichaAptidao.total")
    FichaAptidaoResponse toResponse(FichaAptidao fichaAptidao, List<RequisitoDaFichaResponse> requisitos);
}
