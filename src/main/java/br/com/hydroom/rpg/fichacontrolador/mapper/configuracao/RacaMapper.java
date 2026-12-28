package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateRacaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateRacaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.RacaBonusAtributoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.RacaClassePermitidaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.RacaResponse;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.RacaBonusAtributo;
import br.com.hydroom.rpg.fichacontrolador.model.RacaClassePermitida;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ImagemCadastroResponse;
import org.mapstruct.*;

import java.util.List;
import java.util.Set;

/**
 * Mapper para conversão entre Raca e seus DTOs.
 */
@Mapper(uses = TextoOpcional.class, imports = {AtributoConfig.class, ClassePersonagem.class, ReferenciaExcluida.class, ImagemCadastroResponse.class},
        componentModel = MappingConstants.ComponentModel.SPRING)
public interface RacaMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    @Mapping(target = "imagem", expression = "java(ImagemCadastroResponse.de(\"racas\", entity.getId(), entity.getImagem()))")
    RacaResponse toResponse(Raca entity);

    default List<RacaBonusAtributoResponse> atributosEmOrdem(Set<RacaBonusAtributo> linhas) {
        List<RacaBonusAtributo> emOrdem = ReferenciaExcluida.emOrdem(linhas, RacaBonusAtributo::getAtributo,
                AtributoConfig::getOrdemExibicao, RacaBonusAtributo::getId);
        return emOrdem == null ? null : emOrdem.stream().map(this::toBonusAtributoResponse).toList();
    }

    default List<RacaClassePermitidaResponse> classesEmOrdem(Set<RacaClassePermitida> linhas) {
        List<RacaClassePermitida> emOrdem = ReferenciaExcluida.emOrdem(linhas, RacaClassePermitida::getClasse,
                ClassePersonagem::getOrdemExibicao, RacaClassePermitida::getId);
        return emOrdem == null ? null : emOrdem.stream().map(this::toClassePermitidaResponse).toList();
    }

    @Mapping(target = "atributoId", expression = "java(ReferenciaExcluida.id(rba.getAtributo(), AtributoConfig::getId))")
    @Mapping(target = "atributoNome", expression = "java(ReferenciaExcluida.ler(rba.getAtributo(), AtributoConfig::getNome))")
    RacaBonusAtributoResponse toBonusAtributoResponse(RacaBonusAtributo rba);

    @Mapping(target = "classeId", expression = "java(ReferenciaExcluida.id(rcp.getClasse(), ClassePersonagem::getId))")
    @Mapping(target = "classeNome", expression = "java(ReferenciaExcluida.ler(rcp.getClasse(), ClassePersonagem::getNome))")
    RacaClassePermitidaResponse toClassePermitidaResponse(RacaClassePermitida rcp);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "alturaMin", ignore = true)
    @Mapping(target = "alturaMax", ignore = true)
    @Mapping(target = "idadeMin", ignore = true)
    @Mapping(target = "idadeMax", ignore = true)
    @Mapping(target = "pesoMin", ignore = true)
    @Mapping(target = "pesoMax", ignore = true)
    @Mapping(target = "coresOlhos", ignore = true)
    @Mapping(target = "coresCabelo", ignore = true)
    @Mapping(target = "coresPele", ignore = true)
    @Mapping(target = "imagem", ignore = true)
    Raca toEntity(CreateRacaRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "descricao", qualifiedByName = "vazioApaga")
    @Mapping(target = "alturaMin", ignore = true)
    @Mapping(target = "alturaMax", ignore = true)
    @Mapping(target = "idadeMin", ignore = true)
    @Mapping(target = "idadeMax", ignore = true)
    @Mapping(target = "pesoMin", ignore = true)
    @Mapping(target = "pesoMax", ignore = true)
    @Mapping(target = "coresOlhos", ignore = true)
    @Mapping(target = "coresCabelo", ignore = true)
    @Mapping(target = "coresPele", ignore = true)
    @Mapping(target = "imagem", ignore = true)
    void updateEntity(UpdateRacaRequest request, @MappingTarget Raca entity);
}
