package br.com.hydroom.rpg.fichacontrolador.mapper;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResponse;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import org.mapstruct.*;

/**
 * Mapper para conversão entre Ficha e seus DTOs.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface FichaMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "racaId", source = "raca.id")
    @Mapping(target = "racaNome", source = "raca.nome")
    @Mapping(target = "classeId", source = "classe.id")
    @Mapping(target = "classeNome", source = "classe.nome")
    @Mapping(target = "generoId", source = "genero.id")
    @Mapping(target = "generoNome", source = "genero.nome")
    @Mapping(target = "indoleId", source = "indole.id")
    @Mapping(target = "indoleNome", source = "indole.nome")
    @Mapping(target = "presencaId", source = "presenca.id")
    @Mapping(target = "presencaNome", source = "presenca.nome")
    @Mapping(target = "status", expression = "java(ficha.getStatus() != null ? ficha.getStatus().name() : null)")
    @Mapping(target = "visivelGlobalmente", expression = "java(ficha.isNpc() ? ficha.isVisivelGlobalmente() : null)")
    @Mapping(target = "semLimiteDePontos", expression = "java(ficha.isNpc() || ficha.ehCompanheiro() ? Boolean.TRUE.equals(ficha.getSemLimiteDePontos()) : null)")
    @Mapping(target = "jogadorTemAcessoStats", ignore = true)
    @Mapping(target = "avatarImagemId", ignore = true)
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    // A entidade expõe "npc" e o record "isNpc": sem isto a resposta saía sempre falsa
    @Mapping(target = "isNpc", source = "npc")
    // Vem de outra tabela: a controller preenche
    @Mapping(target = "titulo", ignore = true)
    // Trava contra vazamento: as tags de NPC só entram na controller, para o Mestre
    @Mapping(target = "tags", ignore = true)
    // Idem: o dono de um NPC nunca chega ao Jogador
    @Mapping(target = "donoFichaId", ignore = true)
    @Mapping(target = "donoNome", ignore = true)
    @Mapping(target = "tipoCompanheiro", ignore = true)
    // Depende de quem lê: a controller preenche
    @Mapping(target = "contaBanida", ignore = true)
    FichaResponse toResponse(Ficha ficha);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "raca", ignore = true)
    @Mapping(target = "classe", ignore = true)
    @Mapping(target = "genero", ignore = true)
    @Mapping(target = "indole", ignore = true)
    @Mapping(target = "presenca", ignore = true)
    @Mapping(target = "nivel", constant = "1")
    @Mapping(target = "xp", constant = "0L")
    @Mapping(target = "renascimentos", constant = "0")
    @Mapping(target = "descricao", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "visivelGlobalmente", ignore = true)
    @Mapping(target = "tituloExibidoVantagemId", ignore = true)
    @Mapping(target = "tituloExibidoAvulsoId", ignore = true)
    @Mapping(target = "tags", ignore = true)
    @Mapping(target = "donoFichaId", ignore = true)
    @Mapping(target = "tipoCompanheiro", ignore = true)
    Ficha toEntity(CreateFichaRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "jogadorId", ignore = true)
    @Mapping(target = "raca", ignore = true)
    @Mapping(target = "classe", ignore = true)
    @Mapping(target = "genero", ignore = true)
    @Mapping(target = "indole", ignore = true)
    @Mapping(target = "presenca", ignore = true)
    @Mapping(target = "nivel", ignore = true)
    @Mapping(target = "npc", ignore = true)
    @Mapping(target = "descricao", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "visivelGlobalmente", ignore = true)
    @Mapping(target = "tituloExibidoVantagemId", ignore = true)
    @Mapping(target = "tituloExibidoAvulsoId", ignore = true)
    @Mapping(target = "tags", ignore = true)
    @Mapping(target = "donoFichaId", ignore = true)
    @Mapping(target = "tipoCompanheiro", ignore = true)
    void updateEntity(UpdateFichaRequest request, @MappingTarget Ficha ficha);
}
