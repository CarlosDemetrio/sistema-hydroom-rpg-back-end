package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record AparenciaResponse(
    Integer altura,
    BigDecimal peso,
    Integer idade,
    String olhos,
    String cabelo,
    String pele,
    String origem,
    Boolean foraDaRacaLiberado,
    List<Violacao> foraDaRaca
) {
    /** Um valor que a raça da ficha não permite. */
    public record Violacao(String campo, String mensagem) {}
}
