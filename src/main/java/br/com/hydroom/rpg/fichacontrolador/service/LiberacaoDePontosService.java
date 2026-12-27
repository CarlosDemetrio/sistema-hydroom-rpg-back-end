package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Passagem única para a trava de pontos: NPC e companheiro sem escolha gravada ficam travados, menos os que já
 * passam dos pontos, para nenhuma ficha quebrar.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LiberacaoDePontosService {

    private final FichaRepository fichaRepository;
    private final FichaAtributoRepository fichaAtributoRepository;
    private final FichaAptidaoRepository fichaAptidaoRepository;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final PontosFichaService pontosFichaService;
    private final PartesDoJogoService partesDoJogoService;

    @Transactional
    public void liberarQuemJaPassa() {
        List<Ficha> semEscolha = fichaRepository.findNpcsECompanheirosSemEscolhaDeLimite();
        int liberadas = 0;
        for (Ficha ficha : semEscolha) {
            boolean passa = jaPassa(ficha);
            ficha.setSemLimiteDePontos(passa);
            liberadas += passa ? 1 : 0;
        }
        if (!semEscolha.isEmpty()) {
            log.info("Trava de pontos: {} NPC(s) e companheiro(s) conferidos, {} sem limite",
                    semEscolha.size(), liberadas);
        }
    }

    private boolean jaPassa(Ficha ficha) {
        PontosFichaService.PontosFicha totais = pontosFichaService.calcularTotais(ficha);
        boolean tabela = totais.temNivelConfigurado();
        return tabela && PontosFichaService.atributosGastos(
                        fichaAtributoRepository.findByFichaIdWithConfig(ficha.getId())) > totais.atributo()
                || tabela && partesDoJogoService.ligada(ficha.getJogo().getId(),
                        br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo.APTIDOES)
                        && PontosFichaService.aptidoesGastas(
                                fichaAptidaoRepository.findByFichaIdWithConfig(ficha.getId())) > totais.aptidao()
                || PontosFichaService.vantagensGastas(
                        fichaVantagemRepository.findByFichaIdWithConfig(ficha.getId())) > totais.vantagem();
    }
}
