package br.com.hydroom.rpg.fichacontrolador.mapper;

import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaHabilidadeResponse;
import br.com.hydroom.rpg.fichacontrolador.model.FichaHabilidade;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface FichaHabilidadeMapper {

    @Mapping(target = "habilidadeConfigId", source = "habilidadeConfig.id")
    @Mapping(target = "propria", expression = "java(habilidade.daPropriaFicha())")
    @Mapping(target = "nome", expression = "java(habilidade.nomeVigente())")
    @Mapping(target = "danoEfeito", expression = "java(habilidade.danoVigente())")
    @Mapping(target = "descricao", expression = "java(habilidade.descricaoVigente())")
    @Mapping(target = "custoEssencia", expression = "java(habilidade.custoVigente())")
    @Mapping(target = "daClasse", expression = "java(habilidade.daClasse())")
    @Mapping(target = "pelosItens", expression = "java(java.util.List.of())")
    FichaHabilidadeResponse toResponse(FichaHabilidade habilidade);
}
