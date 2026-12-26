package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateCompanheiroModeloConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateCompanheiroModeloConfigRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.CompanheiroModeloAtributoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.CompanheiroModeloConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloAtributo;
import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloConfig;
import org.mapstruct.*;

/**
 * Mapper para conversão entre CompanheiroModeloConfig e seus DTOs.
 */
@Mapper(uses = TextoOpcional.class, imports = {AtributoConfig.class, ReferenciaExcluida.class},
        componentModel = MappingConstants.ComponentModel.SPRING)
public interface CompanheiroModeloConfigMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    CompanheiroModeloConfigResponse toResponse(CompanheiroModeloConfig entity);

    @Mapping(target = "atributoId", expression = "java(ReferenciaExcluida.id(atributo.getAtributoConfig(), AtributoConfig::getId))")
    @Mapping(target = "atributoNome", expression = "java(ReferenciaExcluida.ler(atributo.getAtributoConfig(), AtributoConfig::getNome))")
    @Mapping(target = "atributoAbreviacao", expression = "java(ReferenciaExcluida.ler(atributo.getAtributoConfig(), AtributoConfig::getAbreviacao))")
    CompanheiroModeloAtributoResponse toAtributoResponse(CompanheiroModeloAtributo atributo);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "valoresAtributo", ignore = true)
    CompanheiroModeloConfig toEntity(CreateCompanheiroModeloConfigRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "valoresAtributo", ignore = true)
    @Mapping(target = "descricao", qualifiedByName = "vazioApaga")
    void updateEntity(UpdateCompanheiroModeloConfigRequest request, @MappingTarget CompanheiroModeloConfig entity);
}
