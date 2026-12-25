package br.com.hydroom.rpg.fichacontrolador.mapper;

import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ParticipanteResponse;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * Mapper para conversão entre JogoParticipante e seus DTOs.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface JogoParticipanteMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "usuarioId", source = "usuario.id")
    @Mapping(target = "nomeUsuario", source = "usuario.nome")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    @Mapping(target = "fotoUrl", expression = "java(fotoDe(entity))")
    ParticipanteResponse toResponse(JogoParticipante entity);

    /** A própria só abre para jogo em comum aprovado: fora disso, a do Google. */
    default String fotoDe(JogoParticipante entity) {
        return entity.getStatus() == StatusParticipante.APROVADO
                ? entity.getUsuario().urlDaFotoPequena()
                : entity.getUsuario().getImagemUrl();
    }
}
