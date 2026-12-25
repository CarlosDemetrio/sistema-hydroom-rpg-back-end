package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.List;

/** Quem tem efeitos temporários sobre uma ficha implementa isto; o cálculo não muda. */
public interface FonteEfeitosTemporarios {

    List<EfeitoTemporario> daFicha(Long fichaId);
}
