package br.com.hydroom.rpg.fichacontrolador.mapper;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarImagemRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaImagemResponse;
import br.com.hydroom.rpg.fichacontrolador.model.FichaImagem;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

/**
 * Mapper para conversão entre FichaImagem e seus DTOs.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface FichaImagemMapper {

    @Mapping(target = "fichaId", source = "ficha.id")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    @Mapping(target = "url", expression = "java(caminhoDoArquivo(imagem))")
    @Mapping(target = "urlMiniatura", expression = "java(caminhoDoArquivo(imagem) + \"?tamanho=miniatura\")")
    FichaImagemResponse toResponse(FichaImagem imagem);

    /**
     * Atualiza os metadados — campos nulos são ignorados. O arquivo é imutável e o tipo
     * só muda no serviço, que garante um retrato por ficha.
     */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "tipoImagem", ignore = true)
    void atualizarEntidade(AtualizarImagemRequest request, @MappingTarget FichaImagem imagem);

    default String caminhoDoArquivo(FichaImagem imagem) {
        return "/api/v1/fichas/" + imagem.getFicha().getId() + "/imagens/" + imagem.getId() + "/arquivo";
    }
}
