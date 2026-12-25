package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemKit;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoMovimentoMoeda;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.MoedaConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/** Dinheiro inicial da classe e da raça, entregue junto do kit enquanto a ficha é rascunho. */
@Component
@RequiredArgsConstructor
@Transactional
public class DinheiroDoKit {

    private final DinheiroInicialRepository inicialRepository;
    private final MoedaConfigRepository moedaRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final FichaMoedaMovimentoRepository movimentoRepository;
    private final FichaRepository fichaRepository;
    private final CarteiraLancamentos lancamentos;

    public record Linha(MoedaConfig moeda, long quantidade, OrigemKit origem, String origemNome) {}

    /** O que a classe e a raça atuais dão, classe primeiro, cada uma na ordem das moedas. */
    public List<Linha> previsto(Ficha ficha) {
        if (Boolean.TRUE.equals(ficha.getKitFechado())) {
            return List.of();
        }
        List<Linha> linhas = new ArrayList<>();
        List<MoedaConfig> moedas = moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(ficha.getJogo().getId());
        // Classe ou raça excluída não dá dinheiro; só o id é lido antes, o resto da referência lançaria
        if (ficha.getClasse() != null && classeRepository.existsById(ficha.getClasse().getId())) {
            somar(linhas, moedas, inicialRepository.findByClasseId(ficha.getClasse().getId()),
                    OrigemKit.CLASSE, ficha.getClasse().getNome());
        }
        if (ficha.getRaca() != null && racaRepository.existsById(ficha.getRaca().getId())) {
            somar(linhas, moedas, inicialRepository.findByRacaId(ficha.getRaca().getId()),
                    OrigemKit.RACA, ficha.getRaca().getNome());
        }
        return linhas;
    }

    private static void somar(List<Linha> linhas, List<MoedaConfig> moedas, List<DinheiroInicial> dados,
                              OrigemKit origem, String origemNome) {
        Map<Long, Long> quantidades = dados.stream()
                .collect(Collectors.toMap(DinheiroInicial::getMoedaId, DinheiroInicial::getQuantidade));
        moedas.stream()
                .filter(m -> quantidades.containsKey(m.getId()))
                .forEach(m -> linhas.add(new Linha(m, quantidades.get(m.getId()), origem, origemNome)));
    }

    /**
     * Lança a diferença entre o que a ficha deveria ter recebido e o que já recebeu. Só tira o que
     * sobrou do dinheiro inicial; o que foi gasto continua contado como recebido e desconta do próximo
     * dinheiro inicial, nunca do que o Mestre deu ou o personagem ganhou. Fora do rascunho, ou com o kit fechado, não faz nada.
     */
    public void reconciliar(Ficha ficha) {
        if (ficha.getStatus() != FichaStatus.RASCUNHO || Boolean.TRUE.equals(ficha.getKitFechado())) {
            return;
        }
        Map<Long, Long> desejado = new HashMap<>();
        if (!Boolean.TRUE.equals(ficha.getKitPulado())) {
            previsto(ficha).forEach(l -> desejado.merge(l.moeda().getId(), l.quantidade(), Long::sum));
        }
        Long fichaId = ficha.getId();
        if (desejado.isEmpty()
                && movimentoRepository.findByFichaIdAndTipoOrderById(fichaId, TipoMovimentoMoeda.INICIAL).isEmpty()) {
            return;
        }
        // Antes de ler saldo: quem está mexendo na carteira termina primeiro
        fichaRepository.findByIdParaAlterar(fichaId);
        Map<Long, Long> recebido = movimentoRepository
                .findByFichaIdAndTipoOrderById(fichaId, TipoMovimentoMoeda.INICIAL).stream()
                .collect(Collectors.toMap(FichaMoedaMovimento::getMoedaId, FichaMoedaMovimento::getDelta, Long::sum));
        Map<Long, Long> saldos = lancamentos.saldos(fichaId);
        Map<Long, Long> sobra = lancamentos.iniciaisRestantes(fichaId);

        String movimentoId = UUID.randomUUID().toString();
        String autor = null;
        List<MoedaConfig> doJogo =
                moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(ficha.getJogo().getId());
        lancamentos.travar(doJogo.stream().map(MoedaConfig::getId).toList());
        for (MoedaConfig moeda : doJogo) {
            long saldo = saldos.getOrDefault(moeda.getId(), 0L);
            long diferenca = desejado.getOrDefault(moeda.getId(), 0L) - recebido.getOrDefault(moeda.getId(), 0L);
            diferenca = Math.max(-sobra.getOrDefault(moeda.getId(), 0L),
                    Math.min(diferenca, MoedaConfigService.MAXIMO - saldo));
            if (diferenca != 0) {
                autor = autor == null ? lancamentos.autor() : autor;
                lancamentos.lancar(fichaId, moeda.getId(), diferenca, TipoMovimentoMoeda.INICIAL, movimentoId,
                        "Dinheiro inicial", autor);
            }
        }
    }
}
