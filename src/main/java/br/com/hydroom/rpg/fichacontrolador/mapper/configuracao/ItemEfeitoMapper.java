package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.RegraEfeitoItem;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ItemEfeitoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.ItemEfeito;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * Mapper para ItemEfeito.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, uses = RegraEfeitoItem.class)
public interface ItemEfeitoMapper {

    @Mapping(target = "atributoAlvoId", source = "atributoAlvo.id")
    @Mapping(target = "aptidaoAlvoId", source = "aptidaoAlvo.id")
    @Mapping(target = "bonusAlvoId", source = "bonusAlvo.id")
    @Mapping(target = "problema", source = "entity")
    @Mapping(target = "vantagemAlvoId", source = "dadiva.vantagemAlvo.id")
    @Mapping(target = "vantagemAlvoNome", source = "dadiva.vantagemAlvo.nome")
    @Mapping(target = "vantagemNivel", source = "dadiva.vantagemNivel")
    @Mapping(target = "condicaoAlvoId", source = "dadiva.condicaoAlvo.id")
    @Mapping(target = "condicaoAlvoNome", source = "dadiva.condicaoAlvo.nome")
    @Mapping(target = "habilidadeAlvoId", source = "dadiva.habilidadeAlvo.id")
    @Mapping(target = "habilidadeAlvoNome", source = "dadiva.habilidadeAlvo.nome")
    @Mapping(target = "habilidadeNome", source = "dadiva.habilidadeNome")
    @Mapping(target = "habilidadeDano", source = "dadiva.habilidadeDano")
    @Mapping(target = "habilidadeDescricao", source = "dadiva.habilidadeDescricao")
    @Mapping(target = "habilidadeCusto", source = "dadiva.habilidadeCusto")
    ItemEfeitoResponse toResponse(ItemEfeito entity);
}
