package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.HabilidadeConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade;

import java.util.List;

/** O que o personagem pode pôr agora e o que ainda vem. */
public record HabilidadeProgressaoResponse(EntregaHabilidade entrega, boolean podeAdicionar,
        List<HabilidadeConfigResponse> disponiveis, List<HabilidadeConfigResponse> proximas) {}
