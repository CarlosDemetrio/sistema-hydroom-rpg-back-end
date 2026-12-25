package br.com.hydroom.rpg.fichacontrolador.mapper;

import br.com.hydroom.rpg.fichacontrolador.dto.response.AvisoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.Aviso;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AvisoMapper {

    @Mapping(target = "autorNome", source = "aviso.autor.nome")
    @Mapping(target = "criadoEm", source = "aviso.createdAt")
    AvisoResponse toResponse(Aviso aviso, boolean novo);
}
