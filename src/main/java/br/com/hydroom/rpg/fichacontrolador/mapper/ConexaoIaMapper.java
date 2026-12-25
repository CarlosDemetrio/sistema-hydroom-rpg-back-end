package br.com.hydroom.rpg.fichacontrolador.mapper;

import br.com.hydroom.rpg.fichacontrolador.dto.response.ia.ConexaoIaResponse;
import br.com.hydroom.rpg.fichacontrolador.model.ia.ConexaoIa;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ConexaoIaMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "jogoNome", source = "jogo.nome")
    @Mapping(target = "dataCriacao", source = "createdAt")
    ConexaoIaResponse toResponse(ConexaoIa conexao);
}
