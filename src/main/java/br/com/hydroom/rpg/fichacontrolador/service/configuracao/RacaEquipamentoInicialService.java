package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaEquipamentoInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaEquipamentoInicialUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.RacaEquipamentoInicial;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.RacaEquipamentoInicialRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service para gerenciamento de equipamentos iniciais de raças.
 *
 * <p>Valida que o item pertence ao mesmo jogo da raça (RN-T3-01).</p>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RacaEquipamentoInicialService {

    private final RacaEquipamentoInicialRepository equipamentoRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final ItemConfigRepository itemConfigRepository;
    private final Eventos eventos;

    /**
     * Lista todos os equipamentos iniciais de uma raça com itens carregados.
     */
    public List<RacaEquipamentoInicial> listar(Long racaId) {
        log.debug("Listando equipamentos iniciais da raça ID: {}", racaId);
        if (!racaRepository.existsById(racaId)) {
            throw new ResourceNotFoundException("Raca", racaId);
        }
        return naOrdemDaRota(equipamentoRepository.findByRacaIdWithItems(racaId));
    }

    /** As de várias raças numa consulta só, cada uma na ordem de {@link #listar}. */
    public List<RacaEquipamentoInicial> listarDeVarias(List<Long> ids) {
        return naOrdemDaRota(equipamentoRepository.findDeVarios(ids));
    }

    // A ordem por nome é feita aqui: ordenar na consulta esconderia a linha de item excluído.
    private static List<RacaEquipamentoInicial> naOrdemDaRota(List<RacaEquipamentoInicial> equipamentos) {
        return equipamentos.stream()
                .sorted(java.util.Comparator
                        .comparing((RacaEquipamentoInicial e) -> !e.isObrigatorio())
                        .thenComparing(RacaEquipamentoInicial::getGrupoEscolha,
                                java.util.Comparator.nullsFirst(java.util.Comparator.<Integer>naturalOrder()))
                        .thenComparing(e -> br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida
                                .ler(e.getItemConfig(), ItemConfig::getNome)))
                .toList();
    }

    /**
     * Cria um novo equipamento inicial para uma raça.
     *
     * <p>RN-T3-01: o item deve pertencer ao mesmo jogo que a raça.</p>
     */
    @Transactional
    public RacaEquipamentoInicial criar(Long racaId, RacaEquipamentoInicialRequest request) {
        log.debug("Criando equipamento inicial para raça ID: {}, item ID: {}", racaId, request.itemConfigId());

        Raca raca = racaRepository.findById(racaId)
                .orElseThrow(() -> new ResourceNotFoundException("Raca", racaId));

        ItemConfig itemConfig = itemConfigRepository.findById(request.itemConfigId())
                .filter(doJogo(raca.getJogo().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("ItemConfig", request.itemConfigId()));


        int quantidade = request.quantidade() > 0 ? request.quantidade() : 1;

        RacaEquipamentoInicial equipamento = RacaEquipamentoInicial.builder()
                .raca(raca)
                .itemConfig(itemConfig)
                .obrigatorio(request.obrigatorio())
                .grupoEscolha(GrupoDeEscolha.conferir(request.obrigatorio(), request.grupoEscolha()))
                .quantidade(quantidade)
                .build();

        RacaEquipamentoInicial salvo = equipamentoRepository.save(equipamento);
        log.info("Equipamento inicial criado. ID: {}, Raça: {}, Item: {}", salvo.getId(), racaId, request.itemConfigId());
        eventos.regras(raca.getJogo().getId());
        return salvo;
    }

    /**
     * Atualiza campos de um equipamento inicial existente.
     */
    @Transactional
    public RacaEquipamentoInicial atualizar(Long racaId, Long id, RacaEquipamentoInicialUpdateRequest request) {
        log.debug("Atualizando equipamento inicial ID: {} da raça ID: {}", id, racaId);

        RacaEquipamentoInicial equipamento = equipamentoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RacaEquipamentoInicial", id));

        if (!equipamento.getRaca().getId().equals(racaId)) {
            throw new ValidationException("O equipamento não pertence à raça informada");
        }

        boolean obrigatorio = request.obrigatorio() != null ? request.obrigatorio() : equipamento.isObrigatorio();
        // Conferido antes de mexer na entidade: a recusa não deixa a linha pela metade
        Integer grupo = GrupoDeEscolha.conferir(obrigatorio,
                request.grupoEscolha() != null ? request.grupoEscolha() : equipamento.getGrupoEscolha());
        equipamento.setObrigatorio(obrigatorio);
        equipamento.setGrupoEscolha(grupo);
        if (request.quantidade() != null) {
            equipamento.setQuantidade(request.quantidade());
        }

        RacaEquipamentoInicial atualizado = equipamentoRepository.save(equipamento);
        log.info("Equipamento inicial ID: {} atualizado com sucesso", id);
        eventos.regras(equipamento.getRaca().getJogo().getId());
        return atualizado;
    }

    /**
     * Realiza soft delete de um equipamento inicial.
     */
    @Transactional
    public void deletar(Long racaId, Long id) {
        log.debug("Deletando equipamento inicial ID: {} da raça ID: {}", id, racaId);

        RacaEquipamentoInicial equipamento = equipamentoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RacaEquipamentoInicial", id));

        if (!equipamento.getRaca().getId().equals(racaId)) {
            throw new ValidationException("O equipamento não pertence à raça informada");
        }

        equipamento.delete();
        equipamentoRepository.save(equipamento);
        log.info("Equipamento inicial ID: {} deletado (soft delete) da raça ID: {}", id, racaId);
        eventos.regras(equipamento.getRaca().getJogo().getId());
    }
}
