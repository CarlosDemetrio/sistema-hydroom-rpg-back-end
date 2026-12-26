package br.com.hydroom.rpg.fichacontrolador.mapper.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.AptidaoRequisitoResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Nomes lidos por {@link ReferenciaExcluida}: o exigido pode ter sido excluído. */
@Component
public class AptidaoRequisitoMapper {

    /** Se a vantagem de id dado é segredo para quem pede; só é perguntado em condição de vantagem. */
    public List<AptidaoRequisitoResponse> toResponse(List<AptidaoRequisito> requisitos, Predicate<Long> segredo) {
        return requisitos.stream()
                .map(r -> toResponse(r, r.getRequisito() != null
                        && segredo.test(ReferenciaExcluida.id(r.getRequisito(), VantagemConfig::getId))))
                .toList();
    }

    public AptidaoRequisitoResponse toResponse(AptidaoRequisito r, boolean secreto) {
        return new AptidaoRequisitoResponse(
                r.getId(), r.getGrupo(), r.getTipo(),
                secreto ? null : ReferenciaExcluida.id(r.getRequisito(), VantagemConfig::getId),
                secreto ? null : ReferenciaExcluida.ler(r.getRequisito(), VantagemConfig::getNome),
                secreto ? null : r.getNivelMinimo(),
                ReferenciaExcluida.id(r.getRaca(), Raca::getId),
                ReferenciaExcluida.ler(r.getRaca(), Raca::getNome),
                ReferenciaExcluida.id(r.getClasse(), ClassePersonagem::getId),
                ReferenciaExcluida.ler(r.getClasse(), ClassePersonagem::getNome),
                ReferenciaExcluida.id(r.getAtributo(), AtributoConfig::getId),
                ReferenciaExcluida.ler(r.getAtributo(), AtributoConfig::getNome),
                ReferenciaExcluida.ler(r.getAtributo(), AtributoConfig::getAbreviacao),
                ReferenciaExcluida.id(r.getAptidao(), AptidaoConfig::getId),
                ReferenciaExcluida.ler(r.getAptidao(), AptidaoConfig::getNome),
                r.getValorMinimo(),
                secreto);
    }
}
