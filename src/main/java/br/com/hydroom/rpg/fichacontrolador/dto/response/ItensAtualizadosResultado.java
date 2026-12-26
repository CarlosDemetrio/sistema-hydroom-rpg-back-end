package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

public record ItensAtualizadosResultado(int atualizados, int ignorados, List<String> avisos) {}
