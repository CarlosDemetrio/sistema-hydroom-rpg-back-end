package br.com.hydroom.rpg.fichacontrolador.model.ia;

import java.util.Set;

/** O que uma IA pode pedir pelo login. */
public final class EscoposIa {

    public static final String LER = "jogo:ler";
    public static final String PROPOR = "jogo:propor";
    /** Pedido por alguns clientes para receber renovação. Aceito, sem dar poder nenhum. */
    public static final String RENOVAR = "offline_access";

    public static final Set<String> DO_JOGO = Set.of(LER, PROPOR);

    private EscoposIa() {
    }
}
