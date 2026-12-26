package br.com.hydroom.rpg.fichacontrolador.dto.response;

import java.util.List;

public record ItensDoPadraoResultado(int criados, int restaurados, int ignorados, List<String> avisos) {
}
