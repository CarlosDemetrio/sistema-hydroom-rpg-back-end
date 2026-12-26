package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateNpcDificuldadeConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateNpcDificuldadeConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.NpcDificuldadeAtributoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.NpcDificuldadeConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.model.NpcDificuldadeAtributo;
import br.com.hydroom.rpg.fichacontrolador.model.NpcDificuldadeConfig;
import org.mapstruct.*;

/**
 * Mapper para conversão entre NpcDificuldadeConfig e seus DTOs.
 */
@Mapper(uses = {TextoOpcional.class, br.com.hydroom.rpg.fichacontrolador.service.PercentualNpc.class}, imports = {AtributoConfig.class, ReferenciaExcluida.class},
        componentModel = MappingConstants.ComponentModel.SPRING)
public interface NpcDificuldadeConfigMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    @Mapping(target = "percentual", source = "entity", qualifiedByName = "percentualEfetivo")
    NpcDificuldadeConfigResponse toResponse(NpcDificuldadeConfig entity);

    @Mapping(target = "atributoId", expression = "java(ReferenciaExcluida.id(atributo.getAtributoConfig(), AtributoConfig::getId))")
    @Mapping(target = "atributoNome", expression = "java(ReferenciaExcluida.ler(atributo.getAtributoConfig(), AtributoConfig::getNome))")
    @Mapping(target = "atributoAbreviacao", expression = "java(ReferenciaExcluida.ler(atributo.getAtributoConfig(), AtributoConfig::getAbreviacao))")
    NpcDificuldadeAtributoResponse toAtributoResponse(NpcDificuldadeAtributo atributo);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "valoresAtributo", ignore = true)
    NpcDificuldadeConfig toEntity(CreateNpcDificuldadeConfigRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "valoresAtributo", ignore = true)
    @Mapping(target = "descricao", qualifiedByName = "vazioApaga")
    void updateEntity(UpdateNpcDificuldadeConfigRequest request, @MappingTarget NpcDificuldadeConfig entity);
}
