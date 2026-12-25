package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;

import java.util.Map;

/** Regra comum aos equipamentos iniciais de classe e de raça. */
final class GrupoDeEscolha {

    private static final String MENSAGEM = "Informe o grupo de escolha";

    private GrupoDeEscolha() {
    }

    /** Fixo não tem grupo; o opcional precisa de um. */
    static Integer conferir(boolean obrigatorio, Integer grupo) {
        if (obrigatorio) {
            return null;
        }
        if (grupo == null || grupo < 1) {
            throw new CampoForaDaRegraException(MENSAGEM, Map.of("grupoEscolha", MENSAGEM));
        }
        return grupo;
    }
}
