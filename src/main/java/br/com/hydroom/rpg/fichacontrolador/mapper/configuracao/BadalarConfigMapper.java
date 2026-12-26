package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateBadalarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateBadalarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.BadalarResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.model.BadalarConfig;
import org.mapstruct.*;

@Mapper(uses = TextoOpcional.class, componentModel = MappingConstants.ComponentModel.SPRING)
public interface BadalarConfigMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    BadalarResponse toResponse(BadalarConfig entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    BadalarConfig toEntity(CreateBadalarRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "descricao", qualifiedByName = "vazioApaga")
    @Mapping(target = "bonusUsados", qualifiedByName = "vazioApaga")
    @Mapping(target = "bonusConcedido", qualifiedByName = "vazioApaga")
    @Mapping(target = "efeitoEscala", qualifiedByName = "vazioApaga")
    @Mapping(target = "contramedida", qualifiedByName = "vazioApaga")
    @Mapping(target = "treino", qualifiedByName = "vazioApaga")
    void updateEntity(UpdateBadalarRequest request, @MappingTarget BadalarConfig entity);
}
