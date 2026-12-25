package br.com.hydroom.rpg.fichacontrolador.service.imagens;

import java.io.InputStream;

/** Imagem pronta para sair em fluxo, com o tipo lido dos primeiros bytes. */
public record ImagemAberta(InputStream fluxo, long tamanho, String tipo) {
}
