package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaVantagemPreDefinidaRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.RacaVantagemPreDefinida;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RacaVantagemPreDefinidaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

/**
 * Service para gerenciamento de vantagens pré-definidas por raça/nível.
 *
 * <p>RN-015-06: VantagemConfig deve pertencer ao mesmo jogo da Raca.</p>
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RacaVantagemPreDefinidaService {

    private final RacaVantagemPreDefinidaRepository repository;
    private final RegistrosExcluidos registrosExcluidos;
    private final ConfiguracaoRacaRepository racaRepository;
    private final VantagemConfigRepository vantagemConfigRepository;
    private final Eventos eventos;

    public List<RacaVantagemPreDefinida> listarPorRaca(Long racaId) {
        return repository.findByRacaIdOrderByNivelAscIdAsc(racaId);
    }

    /** De várias de uma vez, numa consulta só; quem chama separa por dono. */
    public List<RacaVantagemPreDefinida> listarPorRacas(Collection<Long> racaIds) {
        return repository.findByRacaIdInOrderByNivelAscIdAsc(racaIds);
    }

    @Transactional
    public RacaVantagemPreDefinida criar(Long racaId, RacaVantagemPreDefinidaRequest request) {
        Raca raca = racaRepository.findById(racaId)
            .orElseThrow(() -> new ResourceNotFoundException("Raca", racaId));

        VantagemConfig vantagem = vantagemConfigRepository.findById(request.vantagemConfigId())
            .filter(doJogo(raca.getJogo().getId()))
            .orElseThrow(() -> new ResourceNotFoundException("VantagemConfig", request.vantagemConfigId()));


        if (repository.existsByRacaIdAndNivelAndVantagemConfigId(
                racaId, request.nivel(), request.vantagemConfigId())) {
            throw new ConflictException(
                "Vantagem '" + vantagem.getNome() + "' já está pré-definida para o nível " + request.nivel());
        }

        RacaVantagemPreDefinida predefinida = RacaVantagemPreDefinida.builder()
            .raca(raca)
            .nivel(request.nivel())
            .vantagemConfig(vantagem)
            .build();

        registrosExcluidos.apagar("raca_vantagem_predefinida", java.util.Map.of(
            "raca_id", racaId, "nivel", request.nivel(), "vantagem_config_id", vantagem.getId()));
        eventos.regras(raca.getJogo().getId());
        return repository.save(predefinida);
    }

    @Transactional
    public void deletar(Long racaId, Long predefinidaId) {
        RacaVantagemPreDefinida existente = repository.findById(predefinidaId)
            .orElseThrow(() -> new ResourceNotFoundException("RacaVantagemPreDefinida", predefinidaId));

        if (!existente.getRaca().getId().equals(racaId)) {
            throw new ValidationException("RacaVantagemPreDefinida não pertence à raça informada.");
        }

        existente.delete();
        repository.save(existente);
        eventos.regras(existente.getRaca().getJogo().getId());
    }
}
