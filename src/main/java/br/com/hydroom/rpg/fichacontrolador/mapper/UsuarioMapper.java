package br.com.hydroom.rpg.fichacontrolador.mapper;

import br.com.hydroom.rpg.fichacontrolador.dto.response.UsuarioResponse;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * Mapper para conversão entre Usuario e DTOs.
 * MapStruct gera a implementação automaticamente.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UsuarioMapper {

    @Mapping(target = "imagemUrl", expression = "java(usuario.urlDaFoto())")
    @Mapping(target = "fotoPerfil", expression = "java(usuario.urlDaFoto())")
    @Mapping(target = "fotoPropria", expression = "java(usuario.temFotoPropria())")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    @Mapping(target = "ativo", expression = "java(usuario.isActive())")
    @Mapping(target = "jogoAtivo", ignore = true)
    @Mapping(target = "jogos", ignore = true)
    @Mapping(target = "preferencias", ignore = true)
    UsuarioResponse toResponse(Usuario usuario);
}
