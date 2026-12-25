package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaAjuste;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoOrigem;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAjusteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/** Só leitura, para o cálculo não depender de quem grava os ajustes. */
@Component
@RequiredArgsConstructor
public class AjustesDaFichaFonte implements FonteEfeitosTemporarios {

    private final FichaAjusteRepository ajusteRepository;

    @Override
    public List<EfeitoTemporario> daFicha(Long fichaId) {
        return ajusteRepository.findByFichaIdOrderById(fichaId).stream()
                .map(a -> new EfeitoTemporario(a.getAlvo(), a.getAlvoConfigId(), a.getValor(),
                        a.getCategoria() == CategoriaAjuste.GLORIA ? TipoOrigem.GLORIA : TipoOrigem.AJUSTE,
                        a.getNome()))
                .toList();
    }
}
