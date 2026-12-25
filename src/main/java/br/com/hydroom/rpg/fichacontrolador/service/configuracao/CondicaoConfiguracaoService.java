package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.EfeitoAlvo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.CondicaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.service.NomesDosAlvos;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class CondicaoConfiguracaoService
        extends AbstractConfiguracaoService<CondicaoConfig, CondicaoConfigRepository> {

    private static final int VALOR_MAXIMO = 999;
    private static final int RODADAS_MAXIMAS = 99;
    private static final int EFEITOS_MAXIMOS = 30;

    private final NomesDosAlvos nomesDosAlvos;
    private final PartesDoJogoService partesDoJogoService;

    public CondicaoConfiguracaoService(CondicaoConfigRepository repository, NomesDosAlvos nomesDosAlvos,
                                       PartesDoJogoService partesDoJogoService) {
        super(repository, "Condição");
        this.nomesDosAlvos = nomesDosAlvos;
        this.partesDoJogoService = partesDoJogoService;
    }

    @Override
    public List<CondicaoConfig> listar(Long jogoId) {
        return repository.findByJogoIdOrderByOrdemExibicao(jogoId);
    }

    @Override
    @Transactional
    public CondicaoConfig criar(CondicaoConfig configuracao) {
        if (configuracao.getOrdemExibicao() == null || configuracao.getOrdemExibicao() == 0) {
            configuracao.setOrdemExibicao(
                    calcularProximaOrdemExibicao(configuracao.getJogo().getId(), "CondicaoConfig"));
        }
        return super.criar(configuracao);
    }

    @Override
    protected void validarAntesCriar(CondicaoConfig configuracao) {
        if (repository.existsByJogoIdAndNomeIgnoreCase(configuracao.getJogo().getId(), configuracao.getNome())) {
            throw new ConflictException(
                    "Já existe uma condição com o nome '" + configuracao.getNome() + "' neste jogo");
        }
        conferir(configuracao);
        exigirPartes(configuracao.getJogo().getId(), configuracao.getEfeitos(), List.of());
    }

    @Override
    protected void validarAntesAtualizar(CondicaoConfig existente, CondicaoConfig atualizado) {
        if (atualizado.getNome() != null && !existente.getNome().equalsIgnoreCase(atualizado.getNome())
                && repository.existsByJogoIdAndNomeIgnoreCaseAndIdNot(
                        existente.getJogo().getId(), atualizado.getNome(), existente.getId())) {
            throw new ConflictException(
                    "Já existe uma condição com o nome '" + atualizado.getNome() + "' neste jogo");
        }
        conferir(atualizado);
        // Efeito que já estava continua valendo: senão a condição não se edita com a parte desligada
        exigirPartes(existente.getJogo().getId(), atualizado.getEfeitos(), existente.getEfeitos());
    }

    @Override
    protected boolean atualizacaoAfetaCalculo(CondicaoConfig existente, CondicaoConfig atualizado) {
        return !List.copyOf(existente.getEfeitos()).equals(List.copyOf(atualizado.getEfeitos()));
    }

    @Override
    protected void atualizarCampos(CondicaoConfig existente, CondicaoConfig atualizado) {
        existente.setNome(atualizado.getNome());
        existente.setDescricao(atualizado.getDescricao());
        existente.setCor(atualizado.getCor());
        existente.setDuracaoTipo(atualizado.getDuracaoTipo());
        existente.setDuracaoRodadas(atualizado.getDuracaoRodadas());
        existente.setAcumula(atualizado.getAcumula());
        existente.setJogadorPodeAplicar(atualizado.getJogadorPodeAplicar());
        existente.setDanoPorRodada(atualizado.getDanoPorRodada());
        existente.setOrdemExibicao(atualizado.getOrdemExibicao());
        if (!existente.getEfeitos().equals(atualizado.getEfeitos())) {
            List<EfeitoAlvo> novos = new ArrayList<>(atualizado.getEfeitos());
            existente.getEfeitos().clear();
            existente.getEfeitos().addAll(novos);
        }
    }

    @Override
    protected void copiarSubRegistros(CondicaoConfig restaurada, CondicaoConfig nova) {
        // A lista antiga já saiu do banco em RegistrosExcluidos
        restaurada.getEfeitos().clear();
        restaurada.getEfeitos().addAll(nova.getEfeitos());
    }

    /**
     * Confere e acerta o que vale para cadastro, edição e arquivo importado: apaga as rodadas fora de
     * RODADAS e o alvo de configuração em vida, essência e ameaça.
     */
    public void conferir(CondicaoConfig c) {
        if (c.getNome() == null || c.getNome().isBlank() || c.getNome().length() > 50) {
            throw new BusinessException("O nome da condição tem de 1 a 50 caracteres.");
        }
        if (c.getDescricao() != null && c.getDescricao().length() > 500) {
            throw new BusinessException("A descrição tem no máximo 500 caracteres.");
        }
        if (c.getCor() == null || !c.getCor().matches("#[0-9A-Fa-f]{6}")) {
            throw new BusinessException("A cor deve estar no formato #RRGGBB.");
        }
        if (c.getDuracaoTipo() == null) {
            throw new BusinessException("Informe quanto a condição dura.");
        }
        if (c.getDuracaoTipo() != DuracaoCondicao.RODADAS) {
            c.setDuracaoRodadas(null);
        } else if (c.getDuracaoRodadas() == null || c.getDuracaoRodadas() < 1
                || c.getDuracaoRodadas() > RODADAS_MAXIMAS) {
            throw new BusinessException("Informe por quantas rodadas (1 a " + RODADAS_MAXIMAS + ").");
        }
        if (c.getDanoPorRodada() != null && (c.getDanoPorRodada() < 0 || c.getDanoPorRodada() > VALOR_MAXIMO)) {
            throw new BusinessException("O dano por rodada vai de 0 a " + VALOR_MAXIMO + ".");
        }
        if (c.getDanoPorRodada() != null && c.getDanoPorRodada() == 0) {
            c.setDanoPorRodada(null);
        }
        if (c.getAcumula() == null) {
            c.setAcumula(false);
        }
        if (c.getJogadorPodeAplicar() == null) {
            c.setJogadorPodeAplicar(false);
        }
        conferirEfeitos(c);
    }

    private void conferirEfeitos(CondicaoConfig c) {
        List<EfeitoAlvo> efeitos = c.getEfeitos();
        if (efeitos.size() > EFEITOS_MAXIMOS) {
            throw new BusinessException("Uma condição tem no máximo " + EFEITOS_MAXIMOS + " efeitos.");
        }
        if (efeitos.isEmpty()) {
            return;
        }
        Map<AlvoEfeito, Map<Long, String>> nomes = nomesDosAlvos.doJogo(c.getJogo().getId());
        Set<String> alvos = new HashSet<>();
        for (EfeitoAlvo efeito : efeitos) {
            if (efeito == null || efeito.getAlvo() == null) {
                throw new BusinessException("Há um efeito sem alvo.");
            }
            if (efeito.getValor() == 0 || efeito.getValor() < -VALOR_MAXIMO || efeito.getValor() > VALOR_MAXIMO) {
                throw new BusinessException("O valor deve ser diferente de zero, entre -"
                        + VALOR_MAXIMO + " e " + VALOR_MAXIMO + ".");
            }
            if (!efeito.getAlvo().temConfig()) {
                efeito.setAlvoConfigId(null);
            } else if (efeito.getAlvoConfigId() == null
                    || !nomes.get(efeito.getAlvo()).containsKey(efeito.getAlvoConfigId())) {
                throw new BusinessException("Escolha um alvo que exista neste jogo.");
            }
            if (!alvos.add(efeito.getAlvo() + ":" + efeito.getAlvoConfigId())) {
                throw new BusinessException("O mesmo alvo aparece duas vezes na condição.");
            }
        }
    }

    private void exigirPartes(Long jogoId, List<EfeitoAlvo> efeitos, List<EfeitoAlvo> jaEstavam) {
        for (EfeitoAlvo efeito : efeitos) {
            ParteDoJogo parte = ParteDoJogo.doAlvo(efeito.getAlvo());
            if (parte != null && jaEstavam.stream().noneMatch(a -> a.getAlvo() == efeito.getAlvo())) {
                partesDoJogoService.exigir(jogoId, parte);
            }
        }
    }
}
