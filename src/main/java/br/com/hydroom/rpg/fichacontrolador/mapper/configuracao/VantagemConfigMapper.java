package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.model.AptidaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.CategoriaVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateVantagemRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateVantagemRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.VantagemEfeitoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.VantagemPreRequisitoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.VantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.model.BonusConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemPreRequisito;
import org.mapstruct.*;

/**
 * Mapper para conversão entre VantagemConfig e seus DTOs.
 */
@Mapper(imports = {AptidaoConfig.class, AtributoConfig.class, BonusConfig.class, CategoriaVantagem.class, ClassePersonagem.class, Raca.class, ReferenciaExcluida.class, VantagemConfig.class},
        componentModel = MappingConstants.ComponentModel.SPRING, uses = {TextoOpcional.class, VantagemEfeitoMapper.class})
public interface VantagemConfigMapper {

    @Mapping(target = "jogoId", source = "jogo.id")
    @Mapping(target = "categoriaVantagemId", source = "categoriaVantagem.id")
    @Mapping(target = "categoriaNome", expression = "java(ReferenciaExcluida.ler(entity.getCategoriaVantagem(), CategoriaVantagem::getNome))")
    @Mapping(target = "dataCriacao", source = "createdAt")
    @Mapping(target = "dataUltimaAtualizacao", source = "updatedAt")
    @Mapping(target = "efeitos", source = "efeitos")
    @Mapping(target = "permiteEscolhaJogador", expression = "java(Boolean.TRUE.equals(entity.getPermiteEscolhaJogador()))")
    @Mapping(target = "pontosDevolvidos", expression = "java(entity.getPontosDevolvidos() == null ? 0 : entity.getPontosDevolvidos())")
    @Mapping(target = "soDeItem", expression = "java(Boolean.TRUE.equals(entity.getSoDeItem()))")
    VantagemResponse toResponse(VantagemConfig entity);

    @Mapping(target = "requisitoId", expression = "java(ReferenciaExcluida.id(pr.getRequisito(), VantagemConfig::getId))")
    @Mapping(target = "requisitoNome", expression = "java(ReferenciaExcluida.ler(pr.getRequisito(), VantagemConfig::getNome))")
    @Mapping(target = "racaId", expression = "java(ReferenciaExcluida.id(pr.getRaca(), Raca::getId))")
    @Mapping(target = "racaNome", expression = "java(ReferenciaExcluida.ler(pr.getRaca(), Raca::getNome))")
    @Mapping(target = "classeId", expression = "java(ReferenciaExcluida.id(pr.getClasse(), ClassePersonagem::getId))")
    @Mapping(target = "classeNome", expression = "java(ReferenciaExcluida.ler(pr.getClasse(), ClassePersonagem::getNome))")
    @Mapping(target = "atributoId", expression = "java(ReferenciaExcluida.id(pr.getAtributo(), AtributoConfig::getId))")
    @Mapping(target = "atributoNome", expression = "java(ReferenciaExcluida.ler(pr.getAtributo(), AtributoConfig::getNome))")
    @Mapping(target = "atributoAbreviacao", expression = "java(ReferenciaExcluida.ler(pr.getAtributo(), AtributoConfig::getAbreviacao))")
    @Mapping(target = "aptidaoId", expression = "java(ReferenciaExcluida.id(pr.getAptidao(), AptidaoConfig::getId))")
    @Mapping(target = "aptidaoNome", expression = "java(ReferenciaExcluida.ler(pr.getAptidao(), AptidaoConfig::getNome))")
    @Mapping(target = "bonusId", expression = "java(ReferenciaExcluida.id(pr.getBonus(), BonusConfig::getId))")
    @Mapping(target = "bonusNome", expression = "java(ReferenciaExcluida.ler(pr.getBonus(), BonusConfig::getNome))")
    @Mapping(target = "bonusSigla", expression = "java(ReferenciaExcluida.ler(pr.getBonus(), BonusConfig::getSigla))")
    VantagemPreRequisitoResponse toPreRequisitoResponse(VantagemPreRequisito pr);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "categoriaVantagem", ignore = true)
    @Mapping(target = "tipoVantagem", defaultValue = "VANTAGEM")
    VantagemConfig toEntity(CreateVantagemRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "jogo", ignore = true)
    @Mapping(target = "categoriaVantagem", ignore = true)
    @Mapping(target = "descricao", qualifiedByName = "vazioApaga")
    @Mapping(target = "sigla", qualifiedByName = "vazioApaga")
    @Mapping(target = "descricaoEfeito", qualifiedByName = "vazioApaga")
    void updateEntity(UpdateVantagemRequest request, @MappingTarget VantagemConfig entity);
}
