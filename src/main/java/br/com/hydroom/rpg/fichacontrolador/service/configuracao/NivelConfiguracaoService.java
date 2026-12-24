package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import java.util.Locale;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.NivelConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoNivelRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service para gerenciamento de configurações de Níveis.
 *
 * <p>Níveis definem a progressão do personagem e requisitos de XP</p>
 *
 * @author Ficha Controlador Team
 * @since 1.0
 */
@Service
@Transactional(readOnly = true)
@Slf4j
public class NivelConfiguracaoService extends AbstractConfiguracaoService<NivelConfig, ConfiguracaoNivelRepository> {

    public NivelConfiguracaoService(ConfiguracaoNivelRepository repository) {
        super(repository, "Nível");
    }

    @Override
    public List<NivelConfig> listar(Long jogoId) {
        log.debug("Listando níveis para jogo ID: {}", jogoId);
        return repository.findByJogoIdOrderByNivel(jogoId);
    }

    @Override
    protected void validarAntesCriar(NivelConfig configuracao) {
        if (repository.existsByJogoIdAndNivel(configuracao.getJogo().getId(), configuracao.getNivel())) {
            throw new ConflictException("Já existe configuração para o nível " + configuracao.getNivel() + " neste jogo");
        }
        validarXpCrescente(configuracao.getJogo().getId(), null, configuracao);
    }

    @Override
    protected void validarAntesAtualizar(NivelConfig configuracaoExistente, NivelConfig configuracaoAtualizada) {
        if (!configuracaoExistente.getNivel().equals(configuracaoAtualizada.getNivel())) {
            if (repository.existsByJogoIdAndNivel(configuracaoExistente.getJogo().getId(), configuracaoAtualizada.getNivel())) {
                throw new ConflictException("Já existe configuração para o nível " + configuracaoAtualizada.getNivel() + " neste jogo");
            }
        }
        // Só quando o XP ou o nível mudam: tabela já fora de ordem continua editável no resto
        if (!configuracaoExistente.getNivel().equals(configuracaoAtualizada.getNivel())
                || !configuracaoExistente.getXpNecessaria().equals(configuracaoAtualizada.getXpNecessaria())) {
            validarXpCrescente(configuracaoExistente.getJogo().getId(), configuracaoExistente.getId(),
                    configuracaoAtualizada);
        }
    }

    /** O XP tem de ficar acima do nível anterior e abaixo do seguinte. */
    private void validarXpCrescente(Long jogoId, Long idProprio, NivelConfig nivel) {
        List<NivelConfig> outros = repository.findByJogoIdOrderByNivel(jogoId).stream()
                .filter(n -> !n.getId().equals(idProprio))
                .toList();
        Long piso = outros.stream().filter(n -> n.getNivel() < nivel.getNivel())
                .reduce((primeiro, segundo) -> segundo).map(NivelConfig::getXpNecessaria).orElse(null);
        Long teto = outros.stream().filter(n -> n.getNivel() > nivel.getNivel())
                .findFirst().map(NivelConfig::getXpNecessaria).orElse(null);
        long xp = nivel.getXpNecessaria();
        if ((piso == null || xp > piso) && (teto == null || xp < teto)) {
            return;
        }
        String faixa = piso == null ? "ser menor que " + milhar(teto)
                : teto == null ? "ser maior que " + milhar(piso)
                : "ficar entre " + milhar(piso) + " e " + milhar(teto);
        throw new BusinessException("O XP do nível " + nivel.getNivel() + " deve " + faixa);
    }

    private static String milhar(long valor) {
        return String.format(Locale.of("pt", "BR"), "%,d", valor);
    }

    @Override
    protected boolean afetaCalculo() {
        return true;
    }

    @Override
    protected void recalcularFichas(RecalculoFichasService recalculo, Long jogoId) {
        recalculo.recalcularRefazendoNivel(jogoId);
    }

    @Override
    protected void atualizarCampos(NivelConfig existente, NivelConfig atualizado) {
        existente.setNivel(atualizado.getNivel());
        existente.setXpNecessaria(atualizado.getXpNecessaria());
        existente.setPontosAtributo(atualizado.getPontosAtributo());
        existente.setPontosAptidao(atualizado.getPontosAptidao());
        existente.setLimitadorAtributo(atualizado.getLimitadorAtributo());
        if (atualizado.getPermitirRenascimento() != null) {
            existente.setPermitirRenascimento(atualizado.getPermitirRenascimento());
        }
    }
}
