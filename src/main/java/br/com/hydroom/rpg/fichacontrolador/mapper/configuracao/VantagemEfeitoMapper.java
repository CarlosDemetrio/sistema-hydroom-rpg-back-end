package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.AptidaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.BonusConfig;
import br.com.hydroom.rpg.fichacontrolador.model.MembroCorpoConfig;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.VantagemEfeitoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemEfeito;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * Mapper para VantagemEfeito.
 */
@Mapper(imports = {AptidaoConfig.class, AtributoConfig.class, BonusConfig.class, MembroCorpoConfig.class, ReferenciaExcluida.class},
        componentModel = MappingConstants.ComponentModel.SPRING)
public interface VantagemEfeitoMapper {

    @Mapping(target = "vantagemConfigId", source = "vantagemConfig.id")
    @Mapping(target = "atributoAlvoId", expression = "java(ReferenciaExcluida.id(entity.getAtributoAlvo(), AtributoConfig::getId))")
    @Mapping(target = "atributoAlvoNome", expression = "java(ReferenciaExcluida.ler(entity.getAtributoAlvo(), AtributoConfig::getNome))")
    @Mapping(target = "aptidaoAlvoId", expression = "java(ReferenciaExcluida.id(entity.getAptidaoAlvo(), AptidaoConfig::getId))")
    @Mapping(target = "aptidaoAlvoNome", expression = "java(ReferenciaExcluida.ler(entity.getAptidaoAlvo(), AptidaoConfig::getNome))")
    @Mapping(target = "bonusAlvoId", expression = "java(ReferenciaExcluida.id(entity.getBonusAlvo(), BonusConfig::getId))")
    @Mapping(target = "bonusAlvoNome", expression = "java(ReferenciaExcluida.ler(entity.getBonusAlvo(), BonusConfig::getNome))")
    @Mapping(target = "membroAlvoId", expression = "java(ReferenciaExcluida.id(entity.getMembroAlvo(), MembroCorpoConfig::getId))")
    @Mapping(target = "membroAlvoNome", expression = "java(ReferenciaExcluida.ler(entity.getMembroAlvo(), MembroCorpoConfig::getNome))")
    @Mapping(target = "dataCriacao", source = "createdAt")
    VantagemEfeitoResponse toResponse(VantagemEfeito entity);
}
