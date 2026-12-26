package br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;

/** {@code secreto}: a vantagem exigida não é conhecida por quem pede, e vai sem id, nome e nível. */
public record AptidaoRequisitoResponse(
    Long id,
    Integer grupo,
    TipoPreRequisito tipo,
    Long requisitoId,
    String requisitoNome,
    Integer nivelMinimo,
    Long racaId,
    String racaNome,
    Long classeId,
    String classeNome,
    Long atributoId,
    String atributoNome,
    String atributoAbreviacao,
    Long aptidaoId,
    String aptidaoNome,
    Integer valorMinimo,
    boolean secreto
) {}
