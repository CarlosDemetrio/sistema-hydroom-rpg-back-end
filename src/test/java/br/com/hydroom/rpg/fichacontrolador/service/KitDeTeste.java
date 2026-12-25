package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.KitInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.KitInicialResponse;

/** Para os testes que concluem ficha com classe padrão: escolhe a primeira opção de cada grupo do kit. */
public final class KitDeTeste {

    private KitDeTeste() {
    }

    public static void escolher(KitInicialFichaService kits, Long fichaId, Long usuarioId) {
        KitInicialResponse kit = kits.obter(fichaId, usuarioId);
        if (!kit.editavel()) {
            return;
        }
        kits.salvar(fichaId, new KitInicialRequest(null, kit.grupos().stream()
                .map(g -> new KitInicialRequest.ItemDoKit(g.origem(), g.opcoes().getFirst().equipamentoId()))
                .toList(), null), usuarioId);
    }
}
