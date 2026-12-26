package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.repository.ClassePontosConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoNivelRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.PontosVantagemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RacaPontosConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Único cálculo dos pontos que uma ficha tem para distribuir.
 *
 * <p>Os pontos são por nível e se acumulam: somam tudo até o nível atual da ficha,
 * mais o que ela guardou de ciclos anteriores.</p>
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PontosFichaService {

    private final ConfiguracaoNivelRepository nivelConfigRepository;
    private final PontosVantagemConfigRepository pontosVantagemConfigRepository;
    private final ClassePontosConfigRepository classePontosConfigRepository;
    private final RacaPontosConfigRepository racaPontosConfigRepository;
    private final FichaVantagemRepository fichaVantagemRepository;

    /**
     * Totais concedidos à ficha.
     *
     * @param temNivelConfigurado falso quando o jogo não tem nenhum nível até o atual;
     *                            nesse caso não há limite de atributo e aptidão a validar
     */
    public record PontosFicha(int atributo, int aptidao, int vantagem, boolean temNivelConfigurado) {}

    public PontosFicha calcularTotais(Ficha ficha) {
        PontosFicha daTabela = ateONivel(ficha, ficha.getNivel() != null ? ficha.getNivel() : 1);
        int devolvidos = ficha.getId() == null ? 0 : fichaVantagemRepository.somarPontosDevolvidos(ficha.getId());
        return new PontosFicha(daTabela.atributo() + valor(ficha.getPontosAtributoGuardados()),
                daTabela.aptidao() + valor(ficha.getPontosAptidaoGuardados()),
                daTabela.vantagem() + devolvidos + valor(ficha.getPontosVantagemGuardados()),
                daTabela.temNivelConfigurado());
    }

    /** O que nível, classe e raça dão até este nível, sem os guardados nem os devolvidos. */
    public PontosFicha ateONivel(Ficha ficha, int nivelAtual) {
        Long jogoId = ficha.getJogo().getId();

        List<NivelConfig> niveis = nivelConfigRepository.findByJogoIdAndNivelLessThanEqual(jogoId, nivelAtual);
        int atributo = niveis.stream().mapToInt(n -> valor(n.getPontosAtributo())).sum();
        // Aptidão vem só do nível: independe de classe e raça
        int aptidao = niveis.stream().mapToInt(n -> valor(n.getPontosAptidao())).sum();

        int vantagem = pontosVantagemConfigRepository.findByJogoIdOrderByNivel(jogoId).stream()
                .filter(p -> p.getNivel() != null && p.getNivel() <= nivelAtual)
                .mapToInt(p -> valor(p.getPontosGanhos()))
                .sum();

        if (ficha.getClasse() != null) {
            List<ClassePontosConfig> daClasse = classePontosConfigRepository
                    .findByClassePersonagemIdAndNivelLessThanEqual(ficha.getClasse().getId(), nivelAtual);
            atributo += daClasse.stream().mapToInt(c -> valor(c.getPontosAtributo())).sum();
            vantagem += daClasse.stream().mapToInt(c -> valor(c.getPontosVantagem())).sum();
        }

        if (ficha.getRaca() != null) {
            List<RacaPontosConfig> daRaca = racaPontosConfigRepository
                    .findByRacaIdAndNivelLessThanEqual(ficha.getRaca().getId(), nivelAtual);
            atributo += daRaca.stream().mapToInt(r -> valor(r.getPontosAtributo())).sum();
            vantagem += daRaca.stream().mapToInt(r -> valor(r.getPontosVantagem())).sum();
        }

        return new PontosFicha(atributo, aptidao, vantagem, !niveis.isEmpty());
    }

    public static int atributosGastos(List<FichaAtributo> atributos) {
        return atributos.stream().mapToInt(a -> valor(a.getBase()) + valor(a.getNivel())).sum();
    }

    public static int aptidoesGastas(List<FichaAptidao> aptidoes) {
        return aptidoes.stream().mapToInt(a -> valor(a.getBase())).sum();
    }

    public static int vantagensGastas(List<FichaVantagem> vantagens) {
        return vantagens.stream().mapToInt(v -> valor(v.getCustoPago())).sum();
    }

    private static int valor(Integer numero) {
        return numero != null ? numero : 0;
    }
}
