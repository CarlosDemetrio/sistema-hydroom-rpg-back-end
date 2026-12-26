package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaMoedaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaMoedaMovimentoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.DinheiroInicialRepository;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.MoedaConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.MoedaConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Moedas do jogo. Toda mudança recalcula o valor das moedas; nenhuma mexe no que as fichas têm. */
@Service
@Transactional(readOnly = true)
public class MoedaConfigService extends AbstractConfiguracaoService<MoedaConfig, MoedaConfigRepository> {

    /** Teto de qualquer valor ou saldo em dinheiro. */
    public static final long MAXIMO = 1_000_000_000_000L;

    private final FichaMoedaRepository saldoRepository;
    private final FichaMoedaMovimentoRepository movimentoRepository;
    private final DinheiroInicialRepository dinheiroRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public MoedaConfigService(MoedaConfigRepository repository, FichaMoedaRepository saldoRepository,
                              FichaMoedaMovimentoRepository movimentoRepository,
                              DinheiroInicialRepository dinheiroRepository) {
        super(repository, "Moeda");
        this.saldoRepository = saldoRepository;
        this.movimentoRepository = movimentoRepository;
        this.dinheiroRepository = dinheiroRepository;
    }

    /** Bronze, Prata (100), Ouro (100, preço do catálogo) e Joia (1000). */
    public static List<MoedaConfig> padrao(Jogo jogo) {
        return List.of(
                moeda(jogo, "Bronze", "#b08d57", 1, 1, 1, false),
                moeda(jogo, "Prata", "#c0c0c0", 2, 100, 100, false),
                moeda(jogo, "Ouro", "#d4af37", 3, 100, 10_000, true),
                moeda(jogo, "Joia", "#7b61c9", 4, 1000, 10_000_000, false));
    }

    /** As quatro de {@link #padrao}, com o preço do catálogo no Bronze: é como um jogo novo nasce. */
    public static List<MoedaConfig> padraoDeJogoNovo(Jogo jogo) {
        return comPrecoEm(jogo, "Bronze");
    }

    private static List<MoedaConfig> comPrecoEm(Jogo jogo, String nome) {
        List<MoedaConfig> moedas = padrao(jogo);
        moedas.forEach(m -> m.setPrecoCatalogo(m.getNome().equals(nome)));
        return moedas;
    }

    private static MoedaConfig moeda(Jogo jogo, String nome, String cor, int ordem, long relacao,
                                     long valorBase, boolean precoCatalogo) {
        return MoedaConfig.builder().jogo(jogo).nome(nome).cor(cor).ordemExibicao(ordem)
                .relacao(relacao).valorBase(valorBase).precoCatalogo(precoCatalogo).build();
    }

    @Override
    public List<MoedaConfig> listar(Long jogoId) {
        return repository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoId);
    }

    @Transactional
    public List<MoedaConfig> criarPadrao(Jogo jogo) {
        if (repository.existsByJogoId(jogo.getId())) {
            throw new ConflictException("Este jogo já tem moedas.");
        }
        padrao(jogo).forEach(this::criar);
        return listar(jogo.getId());
    }

    @Override
    @Transactional
    public MoedaConfig criar(MoedaConfig moeda) {
        repository.travarDoJogo(moeda.getJogo().getId());
        if (moeda.getOrdemExibicao() == 0) {
            moeda.setOrdemExibicao(calcularProximaOrdemExibicao(moeda.getJogo().getId(), "MoedaConfig"));
        }
        MoedaConfig criada = super.criar(moeda);
        acertar(criada);
        return criada;
    }

    @Override
    @Transactional
    public MoedaConfig atualizar(Long id, MoedaConfig dados) {
        travarDoJogoDa(id);
        MoedaConfig atualizada = super.atualizar(id, dados);
        acertar(atualizada);
        return atualizada;
    }

    @Override
    @Transactional
    public void deletar(Long id) {
        // Antes de conferir o uso: quem está lançando nesta moeda termina primeiro
        travarDoJogoDa(id);
        Long jogoId = buscarPorId(id).getJogo().getId();
        super.deletar(id);
        recalcular(jogoId);
    }

    /**
     * Na importação: se o jogo só tem as quatro padrão (preço no Ouro, na Prata ou no Bronze), sem mudança e sem
     * uso (ou não tem moeda), elas
     * saem para a lista do arquivo entrar no lugar. Roda dentro da transação de quem importa.
     */
    public boolean descartarPadraoIntactas(Jogo jogo) {
        repository.travarDoJogo(jogo.getId());
        List<MoedaConfig> atuais = listar(jogo.getId());
        if (atuais.isEmpty()) {
            return true;
        }
        if (!padraoSemUso(jogo.getId())) {
            return false;
        }
        atuais.forEach(MoedaConfig::delete);
        repository.saveAllAndFlush(atuais);
        // Fora do cache: a de mesmo nome no arquivo é restaurada lendo do banco, sem a marca de excluída
        atuais.forEach(entityManager::detach);
        return true;
    }

    /** Sem moeda, ou só as quatro padrão, sem mudança e sem uso: é o que a importação substitui. */
    public boolean padraoSemUso(Long jogoId) {
        List<MoedaConfig> atuais = listar(jogoId);
        if (atuais.isEmpty()) {
            return true;
        }
        Jogo jogo = atuais.get(0).getJogo();
        // Jogos já nasceram com o preço na Prata, e criar as padrão depois marca o Ouro
        return Stream.of("Bronze", "Prata", "Ouro").anyMatch(nome -> intactas(atuais, comPrecoEm(jogo, nome)))
                && atuais.stream().noneMatch(moeda -> usada(moeda.getId()));
    }

    private static boolean intactas(List<MoedaConfig> atuais, List<MoedaConfig> padrao) {
        return atuais.size() == padrao.size()
                && IntStream.range(0, padrao.size()).allMatch(i -> igual(atuais.get(i), padrao.get(i)));
    }

    private static boolean igual(MoedaConfig a, MoedaConfig b) {
        return a.getNome().equals(b.getNome()) && a.getCor().equalsIgnoreCase(b.getCor())
                && a.getOrdemExibicao() == b.getOrdemExibicao() && Objects.equals(a.getRelacao(), b.getRelacao())
                && a.isPrecoCatalogo() == b.isPrecoCatalogo();
    }

    private boolean usada(Long moedaId) {
        return saldoRepository.existsByMoedaId(moedaId) || movimentoRepository.existsByMoedaId(moedaId)
                || dinheiroRepository.existsByMoedaId(moedaId);
    }

    /**
     * Antes de ler ou mudar qualquer moeda: toda mudança recalcula várias, e quem lança trava na
     * mesma ordem (a de id), para um não esperar o outro em círculo.
     */
    private void travarDoJogoDa(Long moedaId) {
        repository.jogoDaMoeda(moedaId).ifPresent(repository::travarDoJogo);
    }

    /** Uma só marcada para o preço do catálogo, e os valores em dia. */
    private void acertar(MoedaConfig moeda) {
        if (moeda.isPrecoCatalogo()) {
            listar(moeda.getJogo().getId()).stream()
                    .filter(outra -> !outra.getId().equals(moeda.getId()))
                    .forEach(outra -> outra.setPrecoCatalogo(false));
        }
        recalcular(moeda.getJogo().getId());
    }

    /**
     * A primeira moeda com relação vale 1; cada seguinte vale a relação vezes a anterior com valor.
     * A relação da primeira fica guardada: desfeita a mudança de ordem, o valor volta.
     * Sem {@code @Transactional} próprio: só roda dentro de uma gravação, que é quem avisa as telas.
     */
    public void recalcular(Long jogoId) {
        Long abaixo = null;
        for (MoedaConfig moeda : listar(jogoId)) {
            if (moeda.getRelacao() == null) {
                moeda.setValorBase(null);
                continue;
            }
            if (abaixo == null) {
                abaixo = 1L;
            } else {
                // Comparado antes de multiplicar: o produto pode passar até do Long
                if (moeda.getRelacao() > MAXIMO / abaixo) {
                    throw new CampoForaDaRegraException("Valor grande demais",
                            Map.of("relacao", "Valor grande demais"));
                }
                abaixo = moeda.getRelacao() * abaixo;
            }
            moeda.setValorBase(abaixo);
        }
    }

    @Override
    protected void validarAntesCriar(MoedaConfig moeda) {
        if (repository.existsByJogoIdAndNomeIgnoreCase(moeda.getJogo().getId(), moeda.getNome())) {
            throw new ConflictException("Já existe uma moeda com o nome '" + moeda.getNome() + "' neste jogo");
        }
    }

    @Override
    protected void validarAntesAtualizar(MoedaConfig existente, MoedaConfig atualizado) {
        if (!existente.getNome().equalsIgnoreCase(atualizado.getNome())) {
            validarAntesCriar(atualizado);
        }
    }

    @Override
    protected void validarAntesExcluir(MoedaConfig moeda) {
        super.validarAntesExcluir(moeda);
        if (moeda.isPrecoCatalogo() && listar(moeda.getJogo().getId()).stream()
                .anyMatch(outra -> !Objects.equals(outra.getId(), moeda.getId()))) {
            throw new ConflictException("Não é possível excluir: escolha outra para o preço do catálogo.");
        }
    }

    @Override
    protected void atualizarCampos(MoedaConfig existente, MoedaConfig atualizado) {
        existente.setNome(atualizado.getNome());
        existente.setCor(atualizado.getCor());
        existente.setOrdemExibicao(atualizado.getOrdemExibicao());
        existente.setRelacao(atualizado.getRelacao());
        existente.setPrecoCatalogo(atualizado.isPrecoCatalogo());
    }
}
