package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.model.TipoAptidao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateAptidaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateAptidaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.AptidaoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.AptidaoConfig;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.AptidaoRequisitoResponse;
import org.mapstruct.*;

import java.util.List;

/**
 * Mapper para conversão entre AptidaoConfig e seus DTOs.
 */
@Mapper(uses = TextoOpcional.class, imports = {ReferenciaExcluida.class, TipoAptidao.class},
        componentModel = MappingConstants.ComponentModel.SPRING)
public interface AptidaoConfigMapper {

    @Mapping(target = "id", source = "entity.id")
    @Mapping(target = "nome", source = "entity.nome")
    @Mapping(target = "descricao", source = "entity.descricao")
    @Mapping(target = "ordemExibicao", source = "entity.ordemExibicao")
    @Mapping(target = "jogoId", source = "entity.jogo.id")
    @Mapping(target = "tipoAptidaoId", source = "entity.tipoAptidao.id")
    @Mapping(target = "tipoAptidaoNome", expression = "java(ReferenciaExcluida.ler(entity.getTipoAptidao(), TipoAptidao::getNome))")
    @Mapping(target = "dataCriacao", source = "entity.createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "entity.updatedAt")
    AptidaoResponse toResponse(AptidaoConfig entity, List<AptidaoRequisitoResponse> requisitos);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "tipoAptidao", ignore = true)

    AptidaoConfig toEntity(CreateAptidaoRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "tipoAptidao", ignore = true)

    @Mapping(target = "descricao", qualifiedByName = "vazioApaga")
    void updateEntity(UpdateAptidaoRequest request, @MappingTarget AptidaoConfig entity);
}
