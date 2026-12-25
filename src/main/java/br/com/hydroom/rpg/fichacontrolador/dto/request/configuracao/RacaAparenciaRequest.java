package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import java.math.BigDecimal;
import java.util.List;

/** Estado inteiro da aparência da raça: o que vier nulo fica livre. Altura em cm, peso em kg. */
public record RacaAparenciaRequest(
    Integer alturaMin,
    Integer alturaMax,
    Integer idadeMin,
    Integer idadeMax,
    BigDecimal pesoMin,
    BigDecimal pesoMax,
    List<String> coresOlhos,
    List<String> coresCabelo,
    List<String> coresPele
) {}
