package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

public record AvancoRodadaResponse(Long fichaId, List<String> sairam, List<String> avisos) {}
