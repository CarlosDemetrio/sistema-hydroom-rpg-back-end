package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.FichaAjuste;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaAjuste;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAjusteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaBonusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.stream.Stream;

/** A Glória de um ciclo. Cada ascensão é um ciclo; antes da primeira, cada renascimento. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class GloriaDoCiclo {

    private final FichaAjusteRepository ajusteRepository;
    private final FichaBonusRepository bonusRepository;

    public static boolean doCiclo(FichaAjuste ajuste, int renascimentos, int ascensoes) {
        if (ajuste.getCicloAscensoes() == null) {
            return false;
        }
        return ascensoes > 0
                ? ajuste.getCicloAscensoes() == ascensoes
                : ajuste.getCicloAscensoes() == 0 && Objects.equals(ajuste.getCicloRenascimentos(), renascimentos);
    }

    /** {@code semEste} é o ajuste que está sendo gravado; nulo soma todos. */
    public int noCiclo(Long fichaId, int renascimentos, int ascensoes, Long semEste) {
        return gloriaDaFicha(fichaId)
                .filter(a -> !a.getId().equals(semEste) && doCiclo(a, renascimentos, ascensoes))
                .mapToInt(FichaAjuste::getValor).sum();
    }

    /** Tudo que já soma, inclusive a antiga e a anotada direto no bônus. */
    public int total(Long fichaId) {
        return gloriaDaFicha(fichaId).mapToInt(FichaAjuste::getValor).sum()
                + bonusRepository.findByFichaIdWithConfig(fichaId).stream()
                .mapToInt(b -> Objects.requireNonNullElse(b.getGloria(), 0)).sum();
    }

    private Stream<FichaAjuste> gloriaDaFicha(Long fichaId) {
        return ajusteRepository.findByFichaIdOrderById(fichaId).stream()
                .filter(a -> a.getCategoria() == CategoriaAjuste.GLORIA);
    }
}
