package br.com.hydroom.rpg.fichacontrolador.mapper;

import br.com.hydroom.rpg.fichacontrolador.dto.response.DadoVantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaVantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVantagem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.List;

/**
 * Mapper para conversão entre FichaVantagem e seus DTOs.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface FichaVantagemMapper {

    @Mapping(target = "id", source = "fichaVantagem.id")
    @Mapping(target = "nivelAtual", source = "fichaVantagem.nivelAtual")
    @Mapping(target = "custoPago", source = "fichaVantagem.custoPago")
    @Mapping(target = "concedidoPeloMestre", source = "fichaVantagem.concedidoPeloMestre")
    @Mapping(target = "vantagemConfigId", source = "fichaVantagem.vantagemConfig.id")
    @Mapping(target = "nomeVantagem", source = "fichaVantagem.vantagemConfig.nome")
    @Mapping(target = "nivelMaximo", source = "fichaVantagem.vantagemConfig.nivelMaximo")
    @Mapping(target = "categoriaNome", source = "fichaVantagem.vantagemConfig.categoriaVantagem.nome")
    @Mapping(target = "tipoVantagem", source = "fichaVantagem.vantagemConfig.tipoVantagem")
    @Mapping(target = "origem", expression = "java(fichaVantagem.getOrigem() != null ? fichaVantagem.getOrigem().name() : null)")
    @Mapping(target = "custoProximoNivel", source = "custoProximoNivel")
    @Mapping(target = "dados", source = "dados")
    @Mapping(target = "concedidaPor", source = "concedidaPor")
    @Mapping(target = "pontosDevolvidos", expression = "java(fichaVantagem.getPontosDevolvidos() == null ? 0 : fichaVantagem.getPontosDevolvidos())")
    @Mapping(target = "pelosItens", source = "fichaVantagem.pelosItens")
    @Mapping(target = "nivelComprado", expression = "java(fichaVantagem.nivelComprado())")
    FichaVantagemResponse toResponse(FichaVantagem fichaVantagem, Integer custoProximoNivel,
                                     List<DadoVantagemResponse> dados, String concedidaPor);
}
