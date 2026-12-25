package br.com.hydroom.rpg.fichacontrolador.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** A única porta dos efeitos temporários para o cálculo da ficha. */
@Service
@RequiredArgsConstructor
public class EfeitosTemporariosService {

    private final List<FonteEfeitosTemporarios> fontes;

    public List<EfeitoTemporario> daFicha(Long fichaId) {
        return fontes.stream().flatMap(fonte -> fonte.daFicha(fichaId).stream()).toList();
    }
}
